package com.bbu.attendance.repository;

import com.bbu.attendance.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByEmailOrStudentCodeIgnoreCase(String email, String studentCode);

    @Query("SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:id) OR LOWER(u.studentCode) = LOWER(:id) OR u.phone = :id OR LOWER(u.employeeCode) = LOWER(:id)")
    Optional<User> findByIdentifier(@Param("id") String identifier);

    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
    boolean existsByStudentCode(String studentCode);
    boolean existsByEmployeeCode(String employeeCode);
    List<User> findByRoleName(String roleName);
}