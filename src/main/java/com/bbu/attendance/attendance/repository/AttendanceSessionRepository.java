package com.bbu.attendance.attendance.repository;

import com.bbu.attendance.attendance.entity.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, Long> {

    @Query("SELECT s FROM AttendanceSession s " +
           "JOIN FETCH s.classEntity " +
           "JOIN FETCH s.teacher " +
           "JOIN FETCH s.room " +
           "WHERE s.id = :id")
    Optional<AttendanceSession> findWithDetailsById(Long id);

    @Query("SELECT s FROM AttendanceSession s " +
           "JOIN FETCH s.classEntity " +
           "JOIN FETCH s.teacher " +
           "JOIN FETCH s.room " +
           "WHERE s.teacher.id = :teacherId " +
           "ORDER BY s.createdAt DESC")
    List<AttendanceSession> findByTeacherIdWithDetails(Long teacherId);

    @Query("SELECT s FROM AttendanceSession s " +
           "JOIN FETCH s.classEntity " +
           "JOIN FETCH s.teacher " +
           "JOIN FETCH s.room " +
           "ORDER BY s.createdAt DESC")
    List<AttendanceSession> findAllWithDetails();
}
