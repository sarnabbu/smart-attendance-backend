package com.bbu.attendance.security;

import com.bbu.attendance.entity.Role;
import com.bbu.attendance.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Unit Tests for JWT Token Stability Across Card Linking & Employee Principal")
class JwtCardLinkValidityTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 86400000L);
    }

    @Test
    @DisplayName("1. Phone-only student linking studentCode (PUT /api/users/me/card) must NOT invalidate active JWT")
    void phoneOnlyStudentLinkingCard_keepsJwtValid() {
        Role studentRole = Role.builder().id(1L).name("STUDENT").build();
        User phoneOnlyStudent = User.builder()
                .id(42L)
                .name("Sovann Pich")
                .phone("098112233")
                .role(studentRole)
                .status("ACTIVE")
                .build();

        String tokenBeforeCardLink = jwtService.generateToken(phoneOnlyStudent);
        assertEquals("098112233", jwtService.extractUsername(tokenBeforeCardLink));

        // Student links their physical card TB00081 -> resolvePrincipal() changes to TB00081
        phoneOnlyStudent.setStudentCode("TB00081");
        assertEquals("TB00081", phoneOnlyStudent.resolvePrincipal());

        // Existing token must remain valid for the same user (userId=42)
        assertTrue(jwtService.isTokenValid(tokenBeforeCardLink, phoneOnlyStudent));

        // Must NOT be valid for a different user
        User otherUser = User.builder()
                .id(99L)
                .name("Other Student")
                .studentCode("TB99999")
                .role(studentRole)
                .build();
        assertFalse(jwtService.isTokenValid(tokenBeforeCardLink, otherUser));
    }

    @Test
    @DisplayName("2. Admin-created Teacher with only employeeCode resolves principal cleanly")
    void teacherWithEmployeeCodeOnly_resolvesPrincipal() {
        Role teacherRole = Role.builder().id(2L).name("TEACHER").build();
        User teacher = User.builder()
                .id(7L)
                .name("Prof. Sokha")
                .employeeCode("BBU-TCH-007")
                .role(teacherRole)
                .build();

        assertEquals("BBU-TCH-007", teacher.resolvePrincipal());
        String token = jwtService.generateToken(teacher);
        assertTrue(jwtService.isTokenValid(token, teacher));
    }
}
