package com.bbu.attendance.attendance.controller;

import com.bbu.attendance.attendance.dto.CreateSessionRequest;
import com.bbu.attendance.attendance.dto.SessionResponse;
import com.bbu.attendance.attendance.service.AttendanceSessionService;
import com.bbu.attendance.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class AttendanceSessionController {

    private final AttendanceSessionService sessionService;

    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse<SessionResponse>> createSession(
            @Valid @RequestBody CreateSessionRequest request,
            Authentication authentication) {
        SessionResponse response = sessionService.createSession(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("បានបើក Session កត់វត្តមានដោយជោគជ័យ!", response));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<SessionResponse>>> getMySessions(Authentication authentication) {
        List<SessionResponse> sessions = sessionService.getMySessions(authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("ទាញយកបញ្ជី Session បានជោគជ័យ!", sessions));
    }

    @GetMapping("/{sessionId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse<SessionResponse>> getSessionById(
            @PathVariable Long sessionId,
            Authentication authentication) {
        SessionResponse session = sessionService.getSessionById(sessionId, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("ទាញយកព័ត៌មាន Session បានជោគជ័យ!", session));
    }

    @PatchMapping("/{sessionId}/close")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<ApiResponse<SessionResponse>> closeSession(
            @PathVariable Long sessionId,
            Authentication authentication) {
        SessionResponse session = sessionService.closeSession(sessionId, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("បានបិទ Session កត់វត្តមានដោយជោគជ័យ!", session));
    }
}
