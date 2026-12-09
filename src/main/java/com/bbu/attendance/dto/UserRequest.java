package com.bbu.attendance.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserRequest(
        @NotBlank(message = "ឈ្មោះមិនអាចទទេបានទេ (Name is required)")
        String name,

        @Email(message = "ទម្រង់ Email មិនត្រឹមត្រូវ (Invalid email format)")
        String email,

        @NotBlank(message = "Password មិនអាចទទេបានទេ (Password is required)")
        @Size(min = 8, message = "Password ត្រូវមានយ៉ាងតិច ៨ ខ្ទង់")
        String password,

        @NotNull(message = "Role ID មិនអាចទទេបានទេ (Role ID is required)")
        Long roleId,

        String phone,
        String studentCode,
        String employeeCode
) {}
