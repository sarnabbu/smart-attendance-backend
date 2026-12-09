package com.bbu.attendance.attendance.service;

import com.bbu.attendance.attendance.dto.CreateSessionRequest;
import com.bbu.attendance.attendance.dto.SessionResponse;

import java.util.List;

public interface AttendanceSessionService {
    SessionResponse createSession(CreateSessionRequest request, String requesterPrincipal);
    List<SessionResponse> getMySessions(String requesterPrincipal);
    SessionResponse getSessionById(Long sessionId, String requesterPrincipal);
    SessionResponse closeSession(Long sessionId, String requesterPrincipal);
}
