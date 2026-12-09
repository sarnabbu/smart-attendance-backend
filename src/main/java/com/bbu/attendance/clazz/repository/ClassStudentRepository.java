package com.bbu.attendance.clazz.repository;

import com.bbu.attendance.clazz.entity.ClassStudent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClassStudentRepository extends JpaRepository<ClassStudent, Long> {
    boolean existsByClassEntityIdAndStudentId(Long classId, Long studentId);

    boolean existsByClassEntityTeacherIdAndStudentId(Long teacherId, Long studentId);

    long countByClassEntityId(Long classId);

    @Query("SELECT cs FROM ClassStudent cs JOIN FETCH cs.student WHERE cs.classEntity.id = :classId")
    List<ClassStudent> findByClassEntityId(Long classId);

    @Query("SELECT cs FROM ClassStudent cs JOIN FETCH cs.classEntity c JOIN FETCH c.teacher WHERE cs.student.id = :studentId")
    List<ClassStudent> findByStudentId(Long studentId);

    @Query("SELECT cs FROM ClassStudent cs JOIN FETCH cs.student s JOIN FETCH cs.classEntity c JOIN FETCH c.teacher WHERE c.teacher.id = :teacherId")
    List<ClassStudent> findByTeacherId(Long teacherId);

    @Query("SELECT cs FROM ClassStudent cs JOIN FETCH cs.student s JOIN FETCH cs.classEntity c JOIN FETCH c.teacher")
    List<ClassStudent> findAllWithClassAndTeacher();
}
