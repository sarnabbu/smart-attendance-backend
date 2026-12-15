package com.bbu.attendance.attendance.service.impl;

import com.bbu.attendance.attendance.dto.AttendanceCheckInRequest;
import com.bbu.attendance.attendance.dto.AttendanceCheckInResponse;
import com.bbu.attendance.attendance.entity.AttendanceRecord;
import com.bbu.attendance.attendance.entity.AttendanceSession;
import com.bbu.attendance.attendance.repository.AttendanceRepository;
import com.bbu.attendance.attendance.repository.AttendanceSessionRepository;
import com.bbu.attendance.attendance.service.AttendanceService;
import com.bbu.attendance.clazz.repository.ClassStudentRepository;
import com.bbu.attendance.common.exception.InvalidQrException;
import com.bbu.attendance.common.exception.QrExpiredException;
import com.bbu.attendance.common.util.GeoUtils;
import com.bbu.attendance.device.entity.Device;
import com.bbu.attendance.device.repository.DeviceRepository;
import com.bbu.attendance.entity.User;
import com.bbu.attendance.qr.dto.DynamicQrPayload;
import com.bbu.attendance.qr.service.QrCryptoService;
import com.bbu.attendance.qr.service.QrNonceService;
import com.bbu.attendance.repository.UserRepository;
import com.bbu.attendance.room.entity.Room;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * THE 10-STEP ATTENDANCE VERIFICATION PIPELINE IMPLEMENTATION
 * ច្របាច់បញ្ចូលគ្រប់កត្តាផ្ទៀងផ្ទាត់ (QR + Device + GPS + Redis Nonce) ទៅជា Engine តែមួយ!
 * ទទួលខុសត្រូវដោយ៖ និស្សិត មុត ភិរាក់នាន់ (ថ្ងៃព្រហស្បតិ៍)
 */
@Slf4j
@Service
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final QrCryptoService qrCryptoService;
    private final QrNonceService qrNonceService;
    private final UserRepository userRepository;
    private final DeviceRepository deviceRepository;
    private final AttendanceSessionRepository sessionRepository;
    private final ClassStudentRepository classStudentRepository;

    @Value("${app.qr.validity-seconds:15}")
    private int validitySeconds;

    @Value("${app.qr.clock-skew-seconds:2}")
    private int clockSkewSeconds;

    private static final BigDecimal DEFAULT_ROOM_LAT = new BigDecimal("11.55637380");
    private static final BigDecimal DEFAULT_ROOM_LON = new BigDecimal("104.92820990");
    private static final BigDecimal DEFAULT_ROOM_RADIUS = new BigDecimal("40.00");

    @Autowired
    public AttendanceServiceImpl(
            AttendanceRepository attendanceRepository,
            QrCryptoService qrCryptoService,
            QrNonceService qrNonceService,
            @Autowired(required = false) UserRepository userRepository,
            @Autowired(required = false) DeviceRepository deviceRepository,
            @Autowired(required = false) AttendanceSessionRepository sessionRepository,
            @Autowired(required = false) ClassStudentRepository classStudentRepository) {
        this.attendanceRepository = attendanceRepository;
        this.qrCryptoService = qrCryptoService;
        this.qrNonceService = qrNonceService;
        this.userRepository = userRepository;
        this.deviceRepository = deviceRepository;
        this.sessionRepository = sessionRepository;
        this.classStudentRepository = classStudentRepository;
    }

    public AttendanceServiceImpl(
            AttendanceRepository attendanceRepository,
            QrCryptoService qrCryptoService,
            QrNonceService qrNonceService) {
        this(attendanceRepository, qrCryptoService, qrNonceService, null, null, null, null);
    }

    @Override
    @Transactional
    public AttendanceCheckInResponse checkInStudent(AttendanceCheckInRequest request, String studentUsername, String clientIp) {
        log.info("Processing 10-Step Check-in Pipeline for student: {}", studentUsername);

        // ជំហានទី ១៖ ផ្ទៀងផ្ទាត់ Student Identity (តាម Email, Card UID, ឬ លេខទូរស័ព្ទ)
        Long studentId = 1L;
        if (userRepository != null && studentUsername != null) {
            User student = userRepository.findByIdentifier(studentUsername)
                    .or(() -> userRepository.findByEmail(studentUsername))
                    .orElseThrow(() -> new IllegalArgumentException("រកមិនឃើញគណនីនិស្សិតក្នុងប្រព័ន្ធឡើយ!"));
            studentId = student.getId();
        }

        // ជំហានទី ២៖ Decode QR Payload & ផ្ទៀងផ្ទាត់ Session
        DynamicQrPayload payload = qrCryptoService.decodePayloadFromString(request.getQrToken());
        if (payload == null || payload.getSessionId() == null || !payload.getSessionId().equals(request.getSessionId())) {
            throw new InvalidQrException("កូដ QR នេះមិនត្រូវគ្នានឹង Session ថ្នាក់រៀនបច្ចុប្បន្នឡើយ!");
        }

        // ជំហានទី ៣៖ Cryptographic HMAC-SHA256 Digital Signature Verification
        if (!qrCryptoService.verifySignature(payload)) {
            throw new InvalidQrException("ការផ្ទៀងផ្ទាត់ហត្ថលេខាឌីជីថលបានបរាជ័យ! QR ត្រូវបានគេកែបន្លំ។");
        }

        // ជំហានទី ៤៖ Dynamic QR Time-to-Live Verification (តាមការកំណត់របស់គ្រូ ឬ Default)
        int effectiveValidity = (payload.getTtlSeconds() != null) ? payload.getTtlSeconds() : validitySeconds;
        long currentSec = Instant.now().getEpochSecond();
        if (payload.getTimestamp() > (currentSec + clockSkewSeconds)) {
            throw new InvalidQrException("កូដ QR មានពេលវេលាមិនត្រឹមត្រូវ (Future timestamp)!");
        }
        if ((currentSec - payload.getTimestamp()) > (effectiveValidity + clockSkewSeconds)) {
            throw new QrExpiredException("កូដ QR នេះបានផុតកំណត់សុពលភាពហើយ (> " + effectiveValidity + " វិនាទី)!");
        }

        // ជំហានទី ៥៖ ផ្ទៀងផ្ទាត់ GPS Coordinates & Geofence Range (ទាញ Room ពិតពី Database Session)
        if (request.getLatitude() == null || request.getLongitude() == null) {
            throw new IllegalArgumentException("សូមបើក GPS Location ជាមុនសិនមុនពេលស្កេនវត្តមាន!");
        }
        double lat = request.getLatitude().doubleValue();
        double lon = request.getLongitude().doubleValue();
        if (lat < -90.0 || lat > 90.0 || lon < -180.0 || lon > 180.0) {
            throw new IllegalArgumentException("តម្លៃ GPS Coordinates មិនត្រឹមត្រូវឡើយ!");
        }

        BigDecimal targetLat = DEFAULT_ROOM_LAT;
        BigDecimal targetLon = DEFAULT_ROOM_LON;
        BigDecimal targetRadius = DEFAULT_ROOM_RADIUS;
        AttendanceSession session = null;
        if (sessionRepository != null) {
            session = sessionRepository.findWithDetailsById(request.getSessionId())
                    .orElseThrow(() -> new IllegalArgumentException("រកមិនឃើញ Session លេខ " + request.getSessionId() + " ក្នុងប្រព័ន្ធឡើយ!"));
            if (!"ACTIVE".equalsIgnoreCase(session.getStatus())) {
                throw new IllegalStateException("Session នេះត្រូវបានបិទរួចហើយ មិនអាចកត់វត្តមានបានទៀតទេ!");
            }
            if (session.getEndTime() != null && OffsetDateTime.now().isAfter(session.getEndTime())) {
                throw new IllegalStateException("Session នេះបានផុតម៉ោងកំណត់ហើយ មិនអាចកត់វត្តមានបានទៀតទេ!");
            }
            if (classStudentRepository != null && session.getClassEntity() != null
                    && !classStudentRepository.existsByClassEntityIdAndStudentId(session.getClassEntity().getId(), studentId)) {
                throw new AccessDeniedException("អ្នកមិនទាន់បានចុះឈ្មោះចូលរៀនក្នុងថ្នាក់នេះឡើយ!");
            }
            Room room = session.getRoom();
            if (room != null && room.getLatitude() != null && room.getLongitude() != null) {
                targetLat = room.getLatitude();
                targetLon = room.getLongitude();
                if (room.getGeofenceRadius() != null) {
                    targetRadius = room.getGeofenceRadius();
                }
            }
        }

        double distance = GeoUtils.calculateDistanceMeters(request.getLatitude(), request.getLongitude(), targetLat, targetLon);
        if (distance > targetRadius.doubleValue()) {
            throw new RuntimeException("អ្នកស្ថិតនៅក្រៅបរិវេណបន្ទប់រៀន! ចម្ងាយបច្ចុប្បន្ន " + String.format("%.2f", distance) + "m លើសពីកម្រិតកំណត់ " + targetRadius + "m។");
        }

        // ជំហានទី ៦៖ ពិនិត្យ Duplicate Check-in Guard (មិនឱ្យកត់វត្តមានជាន់គ្នា)
        if (attendanceRepository.existsBySessionIdAndStudentId(request.getSessionId(), studentId)) {
            throw new RuntimeException("អ្នកបានកត់វត្តមានក្នុង Session នេះរួចរាល់ហើយ!");
        }

        // ជំហានទី ៧៖ Anti-Proxy Device UUID Verification (ត្រូវគ្នានឹងទូរស័ព្ទដែលបាន Bind)
        if (deviceRepository != null) {
            if (request.getDeviceUuid() == null || request.getDeviceUuid().isBlank()) {
                throw new IllegalArgumentException("Device UUID មិនអាចទទេបានឡើយ!");
            }
            Device boundDevice = deviceRepository.findByUserIdAndIsActiveTrue(studentId)
                    .orElseThrow(() -> new RuntimeException("សូមចងភ្ជាប់ឧបករណ៍ទូរស័ព្ទ (Bind Device) ជាមុនសិនមុនពេលស្កេនវត្តមាន!"));
            if (!boundDevice.getDeviceUuid().equalsIgnoreCase(request.getDeviceUuid().trim())) {
                throw new RuntimeException("ឧបករណ៍ទូរស័ព្ទនេះមិនត្រូវគ្នានឹងទូរស័ព្ទដែលបានចុះឈ្មោះឡើយ! (Anti-Proxy Guard)");
            }
        }

        // ជំហានទី ៨៖ Redis Nonce Per-Student Atomic Burn (ដំណាក់កាលចុងក្រោយមុន Save ដើម្បីកុំឱ្យអស់ Nonce បើបរាជ័យ GPS/Device)
        String studentKey = (studentUsername != null && !studentUsername.isBlank()) ? studentUsername : String.valueOf(studentId);
        qrNonceService.validateAndConsumeNonceForStudent(payload.getNonce(), studentKey, effectiveValidity + clockSkewSeconds);

        // គណនាស្ថានភាព PRESENT ឬ LATE ដោយផ្អែកលើ startTime និង lateThresholdMinutes
        String attendanceStatus = "PRESENT";
        if (session != null && session.getStartTime() != null) {
            int lateMinutes = session.getLateThresholdMinutes() != null ? session.getLateThresholdMinutes() : 15;
            if (OffsetDateTime.now().isAfter(session.getStartTime().plusMinutes(lateMinutes))) {
                attendanceStatus = "LATE";
            }
        }

        // ជំហានទី ៩ & ១០៖ បង្កើត និងរក្សាទុកកំណត់ត្រាវត្តមានផ្លូវការ & ឆ្លើយតប
        AttendanceRecord record = AttendanceRecord.builder()
                .sessionId(request.getSessionId())
                .studentId(studentId)
                .studentUsername(studentUsername)
                .deviceUuid(request.getDeviceUuid())
                .studentLatitude(request.getLatitude())
                .studentLongitude(request.getLongitude())
                .distanceMeters(distance)
                .ipAddress(clientIp)
                .verificationMethod("MULTI_FACTOR_DYNAMIC_QR_GPS_DEVICE")
                .status(attendanceStatus)
                .build();

        AttendanceRecord saved = attendanceRepository.save(record);

        return AttendanceCheckInResponse.builder()
                .attendanceId(saved.getId())
                .sessionId(saved.getSessionId())
                .studentUsername(studentUsername)
                .status(saved.getStatus())
                .distanceMeters(distance)
                .verificationSummary("10-STEP VERIFICATION PASSED: QR (HMAC+Nonce) + Device + GPS (" + String.format("%.1fm", distance) + ")")
                .verifiedAt(saved.getVerifiedAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceRecord> getSessionRoster(Long sessionId) {
        return attendanceRepository.findBySessionIdOrderByVerifiedAtDesc(sessionId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceRecord> getStudentHistory(String studentUsername) {
        if (userRepository == null) {
            return List.of();
        }
        User student = userRepository.findByIdentifier(studentUsername)
                .or(() -> userRepository.findByEmail(studentUsername))
                .orElseThrow(() -> new IllegalArgumentException("រកមិនឃើញគណនីនិស្សិតក្នុងប្រព័ន្ធឡើយ!"));
        return attendanceRepository.findByStudentIdOrderByVerifiedAtDesc(student.getId());
    }
}
