package com.bbu.attendance.security;

import com.bbu.attendance.attendance.entity.AttendanceSession;
import com.bbu.attendance.attendance.repository.AttendanceSessionRepository;
import com.bbu.attendance.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SessionAccessGuard {

    private final AttendanceSessionRepository sessionRepository;

    public AttendanceSession requireAccessibleSession(Long sessionId, Authentication authentication) {
        AttendanceSession session = sessionRepository.findWithDetailsById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("រកមិនឃើញ Session លេខ " + sessionId + " ក្នុងប្រព័ន្ធឡើយ!"));

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("សូមចូលប្រើប្រាស់គណនីជាមុនសិន!");
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (isAdmin) {
            return session;
        }

        User teacher = session.getTeacher();
        String principal = authentication.getName();
        boolean isOwner = teacher != null && (
                principal.equalsIgnoreCase(teacher.resolvePrincipal()) ||
                (teacher.getEmail() != null && principal.equalsIgnoreCase(teacher.getEmail()))
        );
        if (!isOwner) {
            throw new AccessDeniedException("អ្នកមិនមានសិទ្ធិចូលប្រើ Session របស់គ្រូផ្សេងឡើយ!");
        }
        return session;
    }
}
