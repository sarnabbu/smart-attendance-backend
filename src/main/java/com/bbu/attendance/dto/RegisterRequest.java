package com.bbu.attendance.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterRequest {

    @NotBlank(message = "ឈ្មោះមិនអាចទទេបានទេ (Name is required)")
    @Size(max = 150, message = "ឈ្មោះមិនអាចលើសពី ១៥០ តួអក្សរបានទេ")
    private String name;

    @Email(message = "ទម្រង់ Email មិនត្រឹមត្រូវ (Invalid email format)")
    @Size(max = 150, message = "Email មិនអាចលើសពី ១៥០ តួអក្សរបានទេ")
    private String email;

    @NotBlank(message = "Password មិនអាចទទេបានទេ (Password is required)")
    @Size(min = 8, max = 100, message = "Password ត្រូវមានចន្លោះពី ៨ ទៅ ១០០ ខ្ទង់")
    private String password;

    @NotBlank(message = "Role មិនអាចទទេបានទេ ត្រូវដាក់ STUDENT")
    private String role; // Public registration only assigns STUDENT; TEACHER/ADMIN are created by Admin

    @Size(max = 50, message = "អត្តលេខសិស្សមិនអាចលើសពី ៥០ តួអក្សរបានទេ")
    private String studentCode; // សម្រាប់សិស្ស (ឧ. TB00081)

    @Size(max = 30, message = "លេខទូរស័ព្ទមិនអាចលើសពី ៣០ តួអក្សរបានទេ")
    private String phone;

    @Size(max = 60, message = "ថ្ងៃខែឆ្នាំកំណើតមិនអាចលើសពី ៦០ តួអក្សរបានទេ")
    private String dateOfBirth;

    @Size(max = 150, message = "មហាវិទ្យាល័យមិនអាចលើសពី ១៥០ តួអក្សរបានទេ")
    private String faculty;

    @Size(max = 100, message = "កម្រិតសិក្សាមិនអាចលើសពី ១០០ តួអក្សរបានទេ")
    private String degree;

    @Size(max = 150, message = "ឯកទេសមិនអាចលើសពី ១៥០ តួអក្សរបានទេ")
    private String major;
}