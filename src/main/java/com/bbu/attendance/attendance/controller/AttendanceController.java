package com.bbu.attendance.attendance.controller;

import com.bbu.attendance.attendance.dto.AttendanceCheckInRequest;
import com.bbu.attendance.attendance.dto.AttendanceCheckInResponse;
import com.bbu.attendance.attendance.entity.AttendanceRecord;
import com.bbu.attendance.attendance.service.AttendanceService;
import com.bbu.attendance.audit.service.AuditLogService;
import com.bbu.attendance.dto.ApiResponse;
import com.bbu.attendance.security.SessionAccessGuard;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final AuditLogService auditLogService;
    @Autowired(required = false)
    private SessionAccessGuard sessionAccessGuard;

    @PostMapping("/check-in")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<AttendanceCheckInResponse>> checkIn(
            @Valid @RequestBody AttendanceCheckInRequest request,
            Authentication authentication,
            HttpServletRequest servletRequest) {

        long start = System.currentTimeMillis();
        String studentUsername = authentication.getName();
        String clientIp = servletRequest.getRemoteAddr();

        AttendanceCheckInResponse response = attendanceService.checkInStudent(request, studentUsername, clientIp);
        auditLogService.logAsync(null, studentUsername, "ATTENDANCE_CHECK_IN",
                "Session=" + request.getSessionId() + ", Distance=" + String.format("%.1fm", response.getDistanceMeters()),
                clientIp, System.currentTimeMillis() - start, "SUCCESS");
        return ResponseEntity.ok(ApiResponse.success("វត្តមានត្រូវបានកត់ត្រាជោគជ័យ ១០០%", response));
    }

    @GetMapping("/my-history")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<List<AttendanceRecord>>> getMyAttendanceHistory(Authentication authentication) {
        List<AttendanceRecord> history = attendanceService.getStudentHistory(authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("ទាញយកប្រវត្តិវត្តមានផ្ទាល់ខ្លួនបានជោគជ័យ!", history));
    }

    @GetMapping("/session/{sessionId}/roster")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<AttendanceRecord>>> getSessionRoster(
            @PathVariable Long sessionId,
            Authentication authentication) {
        if (sessionAccessGuard != null) {
            sessionAccessGuard.requireAccessibleSession(sessionId, authentication);
        }
        List<AttendanceRecord> roster = attendanceService.getSessionRoster(sessionId);
        return ResponseEntity.ok(ApiResponse.success("បញ្ជីឈ្មោះសិស្សមានវត្តមាន", roster));
    }
}