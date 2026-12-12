package com.bbu.attendance.controller;

import com.bbu.attendance.dto.ApiResponse;
import com.bbu.attendance.dto.LinkCardRequest;
import com.bbu.attendance.dto.StudentDirectoryResponse;
import com.bbu.attendance.dto.UserRequest;
import com.bbu.attendance.dto.UserResponse;
import com.bbu.attendance.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
    public ResponseEntity<ApiResponse<UserResponse>> createUser(@Valid @RequestBody UserRequest request) {
        UserResponse createdUser = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("បង្កើតគណនីអ្នកប្រើប្រាស់បានជោគជ័យ!", createdUser));
    }

    // GET /api/users/me - អ្នកប្រើប្រាស់ដែលបាន Login ទាញយក Profile ផ្ទាល់ខ្លួន (Web/Mobile)
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<UserResponse>> getMyProfile(Authentication authentication) {
        UserResponse profile = userService.getUserByEmail(authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("ទាញយកព័ត៌មានគណនីផ្ទាល់ខ្លួនបានជោគជ័យ!", profile));
    }

    // GET /api/users/students?q=... - ADMIN មើលគ្រប់សិស្សគ្រប់ថ្នាក់, TEACHER មើលតែសិស្សក្នុងថ្នាក់របស់ខ្លួន
    @GetMapping("/students")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<ApiResponse<List<StudentDirectoryResponse>>> getStudentsDirectory(
            @RequestParam(required = false) String q,
            Authentication authentication) {
        List<StudentDirectoryResponse> students = userService.getStudentsDirectory(q, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("ទាញយកបញ្ជីសិស្សបានជោគជ័យ!", students));
    }

    // PUT /api/users/me/card - និស្សិតភ្ជាប់ Card UID (ឧ. TB00081) ចូលគណនីខ្លួនឯងពេលទទួលបានកាតថ្មី
    @PutMapping("/me/card")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<UserResponse>> linkMyCard(
            @Valid @RequestBody LinkCardRequest request,
            Authentication authentication) {
        UserResponse updated = userService.linkMyCard(request, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success("ភ្ជាប់អត្តលេខកាតនិស្សិតបានជោគជ័យ!", updated));
    }

    // GET /api/users/{email} - ADMIN និង TEACHER អាចមើល User ទាំងអស់បាន ចំណែក STUDENT មើលបានតែ Profile ផ្ទាល់ខ្លួនប៉ុណ្ណោះ
    @GetMapping("/{email}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER') or #email == authentication.name")
    public ResponseEntity<ApiResponse<UserResponse>> getUserByEmail(@PathVariable String email) {
        UserResponse user = userService.getUserByEmail(email);
        return ResponseEntity.ok(ApiResponse.success("ទាញយកព័ត៌មានអ្នកប្រើប្រាស់បានជោគជ័យ!", user));
    }
}
