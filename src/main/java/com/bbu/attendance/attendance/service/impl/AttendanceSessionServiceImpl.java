package com.bbu.attendance.attendance.service.impl;

import com.bbu.attendance.attendance.dto.CreateSessionRequest;
import com.bbu.attendance.attendance.dto.SessionResponse;
import com.bbu.attendance.attendance.entity.AttendanceSession;
import com.bbu.attendance.attendance.repository.AttendanceSessionRepository;
import com.bbu.attendance.attendance.service.AttendanceSessionService;
import com.bbu.attendance.clazz.entity.ClassEntity;
import com.bbu.attendance.clazz.repository.ClassRepository;
import com.bbu.attendance.entity.User;
import com.bbu.attendance.repository.UserRepository;
import com.bbu.attendance.room.entity.Room;
import com.bbu.attendance.room.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttendanceSessionServiceImpl implements AttendanceSessionService {

    private final AttendanceSessionRepository sessionRepository;
    private final ClassRepository classRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public SessionResponse createSession(CreateSessionRequest request, String requesterPrincipal) {
        User requester = findUserByPrincipal(requesterPrincipal);
        ClassEntity clazz = classRepository.findById(request.classId())
                .orElseThrow(() -> new IllegalArgumentException("រកមិនឃើញថ្នាក់រៀនលេខ " + request.classId() + " ឡើយ!"));

        boolean isAdmin = "ADMIN".equals(requester.getRole().getName());
        if (!isAdmin && !clazz.getTeacher().getId().equals(requester.getId())) {
            throw new AccessDeniedException("អ្នកមិនមានសិទ្ធិបើក Session សម្រាប់ថ្នាក់រៀនរបស់គ្រូផ្សេងឡើយ!");
        }

        Room room = roomRepository.findById(request.roomId())
                .orElseThrow(() -> new IllegalArgumentException("រកមិនឃើញបន្ទប់លេខ " + request.roomId() + " ឡើយ!"));
        if (!"ACTIVE".equalsIgnoreCase(room.getStatus())) {
            throw new IllegalStateException("បន្ទប់រៀននេះមិនស្ថិតក្នុងស្ថានភាព ACTIVE ឡើយ!");
        }

        OffsetDateTime now = OffsetDateTime.now();
        if (request.endTime() != null && !request.endTime().isAfter(now)) {
            throw new IllegalArgumentException("ម៉ោងបញ្ចប់ Session (endTime) ត្រូវតែធំជាងម៉ោងបច្ចុប្បន្ន!");
        }
        AttendanceSession session = AttendanceSession.builder()
                .classEntity(clazz)
                .teacher(clazz.getTeacher())
                .room(room)
                .sessionDate(LocalDate.now())
                .startTime(now)
                .endTime(request.endTime())
                .lateThresholdMinutes(request.lateThresholdMinutes() != null ? request.lateThresholdMinutes() : 15)
                .qrSecretSalt(UUID.randomUUID().toString())
                .status("ACTIVE")
                .build();

        return mapToResponse(sessionRepository.save(session));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SessionResponse> getMySessions(String requesterPrincipal) {
        User requester = findUserByPrincipal(requesterPrincipal);
        List<AttendanceSession> sessions = "ADMIN".equals(requester.getRole().getName())
                ? sessionRepository.findAllWithDetails()
                : sessionRepository.findByTeacherIdWithDetails(requester.getId());
        return sessions.stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SessionResponse getSessionById(Long sessionId, String requesterPrincipal) {
        User requester = findUserByPrincipal(requesterPrincipal);
        AttendanceSession session = sessionRepository.findWithDetailsById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("រកមិនឃើញ Session លេខ " + sessionId + " ក្នុងប្រព័ន្ធឡើយ!"));
        assertOwnerOrAdmin(session, requester);
        return mapToResponse(session);
    }

    @Override
    @Transactional
    public SessionResponse closeSession(Long sessionId, String requesterPrincipal) {
        User requester = findUserByPrincipal(requesterPrincipal);
        AttendanceSession session = sessionRepository.findWithDetailsById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("រកមិនឃើញ Session លេខ " + sessionId + " ក្នុងប្រព័ន្ធឡើយ!"));
        assertOwnerOrAdmin(session, requester);

        if ("CLOSED".equalsIgnoreCase(session.getStatus())) {
            return mapToResponse(session);
        }

        session.setStatus("CLOSED");
        session.setClosedAt(OffsetDateTime.now());
        if (session.getEndTime() == null) {
            session.setEndTime(session.getClosedAt());
        }
        return mapToResponse(sessionRepository.save(session));
    }

    private User findUserByPrincipal(String principal) {
        return userRepository.findByIdentifier(principal)
                .or(() -> userRepository.findByEmail(principal))
                .orElseThrow(() -> new IllegalArgumentException("រកមិនឃើញគណនីអ្នកប្រើប្រាស់!"));
    }

    private void assertOwnerOrAdmin(AttendanceSession session, User requester) {
        boolean isAdmin = "ADMIN".equals(requester.getRole().getName());
        boolean isOwner = session.getTeacher() != null && session.getTeacher().getId().equals(requester.getId());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("អ្នកមិនមានសិទ្ធិចូលប្រើ Session របស់គ្រូផ្សេងឡើយ!");
        }
    }

    private SessionResponse mapToResponse(AttendanceSession session) {
        return new SessionResponse(
                session.getId(),
                session.getClassEntity().getId(),
                session.getClassEntity().getCode(),
                session.getClassEntity().getName(),
                session.getTeacher().getId(),
                session.getTeacher().getName(),
                session.getRoom().getId(),
                session.getRoom().getRoomCode(),
                session.getSessionDate(),
                session.getStartTime(),
                session.getEndTime(),
                session.getLateThresholdMinutes(),
                session.getStatus(),
                session.getCreatedAt(),
                session.getClosedAt()
        );
    }
}
