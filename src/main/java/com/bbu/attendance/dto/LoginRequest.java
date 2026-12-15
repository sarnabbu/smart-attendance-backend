package com.bbu.attendance.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginRequest {

    @JsonAlias({"identifier", "username", "phone", "studentCode"})
    @NotBlank(message = "Email លេខទូរស័ព្ទ ឬអត្តលេខមិនអាចទទេបានទេ")
    private String email; // អាចប្រើ Email, Phone, Student ID (TB00081), ឬ Employee Code

    @NotBlank(message = "Password មិនអាចទទេបានទេ")
    private String password;
}