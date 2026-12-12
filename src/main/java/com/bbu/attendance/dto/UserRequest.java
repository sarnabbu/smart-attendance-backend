package com.bbu.attendance.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserRequest(
        @NotBlank(message = "ឈ្មោះមិនអាចទទេបានទេ (Name is required)")
        @Size(max = 150, message = "ឈ្មោះមិនអាចលើសពី ១៥០ តួអក្សរបានទេ")
        String name,

        @Email(message = "ទម្រង់ Email មិនត្រឹមត្រូវ (Invalid email format)")
        @Size(max = 150, message = "Email មិនអាចលើសពី ១៥០ តួអក្សរបានទេ")
        String email,

        @NotBlank(message = "Password មិនអាចទទេបានទេ (Password is required)")
        @Size(min = 8, max = 100, message = "Password ត្រូវមានចន្លោះពី ៨ ទៅ ១០០ ខ្ទង់")
        String password,

        @NotNull(message = "Role ID មិនអាចទទេបានទេ (Role ID is required)")
        Long roleId,

        @Size(max = 30, message = "លេខទូរស័ព្ទមិនអាចលើសពី ៣០ តួអក្សរបានទេ")
        String phone,

        @Size(max = 50, message = "អត្តលេខសិស្សមិនអាចលើសពី ៥០ តួអក្សរបានទេ")
        String studentCode,

        @Size(max = 50, message = "អត្តលេខបុគ្គលិកមិនអាចលើសពី ៥០ តួអក្សរបានទេ")
        String employeeCode
) {}
