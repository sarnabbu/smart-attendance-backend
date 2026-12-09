package com.bbu.attendance.controller;

import com.bbu.attendance.dto.LinkCardRequest;
import com.bbu.attendance.dto.StudentDirectoryResponse;
import com.bbu.attendance.dto.UserRequest;
import com.bbu.attendance.dto.UserResponse;
import com.bbu.attendance.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    // POST /api/users - បង្កើត User ដោយផ្ទាល់ អនុញ្ញាតតែ ADMIN ប៉ុណ្ណោះ
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody UserRequest request) {
        UserResponse createdUser = userService.createUser(request);
        return ResponseEntity.ok(createdUser);
    }

    // GET /api/users/students?q=... - ADMIN មើលគ្រប់សិស្សគ្រប់ថ្នាក់, TEACHER មើលតែសិស្សក្នុងថ្នាក់របស់ខ្លួន
    @GetMapping("/students")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<List<StudentDirectoryResponse>> getStudentsDirectory(
            @RequestParam(required = false) String q,
            Authentication authentication) {
        List<StudentDirectoryResponse> students = userService.getStudentsDirectory(q, authentication.getName());
        return ResponseEntity.ok(students);
    }

    // PUT /api/users/me/card - និស្សិតភ្ជាប់ Card UID (ឧ. TB00081) ចូលគណនីខ្លួនឯងពេលទទួលបានកាតថ្មី
    @PutMapping("/me/card")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<UserResponse> linkMyCard(
            @Valid @RequestBody LinkCardRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(userService.linkMyCard(request, authentication.getName()));
    }

    // GET /api/users/{email} - ADMIN និង TEACHER អាចមើល User ទាំងអស់បាន ចំណែក STUDENT មើលបានតែ Profile ផ្ទាល់ខ្លួនប៉ុណ្ណោះ
    @GetMapping("/{email}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER') or #email == authentication.name")
    public ResponseEntity<UserResponse> getUserByEmail(@PathVariable String email) {
        UserResponse user = userService.getUserByEmail(email);
        return ResponseEntity.ok(user);
    }
}
