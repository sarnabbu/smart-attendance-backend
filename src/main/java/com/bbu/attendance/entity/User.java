package com.bbu.attendance.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "student_code", unique = true, length = 50)
    private String studentCode;

    @Column(name = "employee_code", unique = true, length = 50)
    private String employeeCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(unique = true, length = 150)
    private String email;

    @Column(unique = true, length = 30)
    private String phone;

    @Column(name = "date_of_birth", length = 60)
    private String dateOfBirth;

    @Column(length = 150)
    private String faculty;

    @Column(length = 100)
    private String degree;

    @Column(length = 150)
    private String major;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(length = 30)
    @Builder.Default
    private String status = "ACTIVE"; // ACTIVE, SUSPENDED

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public String resolvePrincipal() {
        if (email != null && !email.isBlank()) {
            return email;
        }
        if (studentCode != null && !studentCode.isBlank()) {
            return studentCode;
        }
        if (phone != null && !phone.isBlank()) {
            return phone;
        }
        return employeeCode;
    }
}