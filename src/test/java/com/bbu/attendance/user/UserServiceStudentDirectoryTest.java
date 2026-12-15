package com.bbu.attendance.user;

import com.bbu.attendance.clazz.entity.ClassEntity;
import com.bbu.attendance.clazz.entity.ClassStudent;
import com.bbu.attendance.clazz.repository.ClassStudentRepository;
import com.bbu.attendance.dto.StudentDirectoryResponse;
import com.bbu.attendance.entity.Role;
import com.bbu.attendance.entity.User;
import com.bbu.attendance.repository.RoleRepository;
import com.bbu.attendance.repository.UserRepository;
import com.bbu.attendance.service.UserService;
import com.bbu.attendance.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Unit Tests for Student Directory & Role-Scoped Class Visibility")
class UserServiceStudentDirectoryTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private ClassStudentRepository classStudentRepository;

    private UserService userService;

    private User adminUser;
    private User teacherA;
    private User teacherB;
    private User student1;
    private User student2;
    private ClassEntity classA;
    private ClassEntity classB;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(userRepository, roleRepository, passwordEncoder, classStudentRepository);

        Role adminRole = Role.builder().id(3L).name("ADMIN").build();
        Role teacherRole = Role.builder().id(2L).name("TEACHER").build();
        Role studentRole = Role.builder().id(1L).name("STUDENT").build();

        adminUser = User.builder().id(1L).name("Admin").email("admin@bbu.edu.kh").role(adminRole).status("ACTIVE").build();
        teacherA = User.builder().id(2L).name("Teacher A").email("teachera@bbu.edu.kh").role(teacherRole).status("ACTIVE").build();
        teacherB = User.builder().id(3L).name("Teacher B").email("teacherb@bbu.edu.kh").role(teacherRole).status("ACTIVE").build();

        student1 = User.builder().id(10L).name("Sokha").email("sokha@bbu.edu.kh").studentCode("BBU-001").role(studentRole).status("ACTIVE").build();
        student2 = User.builder().id(11L).name("Dara").email("dara@bbu.edu.kh").studentCode("BBU-002").role(studentRole).status("ACTIVE").build();

        classA = ClassEntity.builder().id(100L).code("CS-301").name("Software Engineering").teacher(teacherA).build();
        classB = ClassEntity.builder().id(101L).code("IT-201").name("Database Systems").teacher(teacherB).build();
    }

    @Test
    @DisplayName("1. ADMIN should see all students and all their enrolled classes")
    void testGetStudentsDirectory_asAdmin_shouldSeeAllStudentsAndClasses() {
        when(userRepository.findByEmail("admin@bbu.edu.kh")).thenReturn(Optional.of(adminUser));
        when(userRepository.findByRoleName("STUDENT")).thenReturn(List.of(student1, student2));
        when(classStudentRepository.findAllWithClassAndTeacher()).thenReturn(List.of(
                ClassStudent.builder().classEntity(classA).student(student1).status("ENROLLED").build(),
                ClassStudent.builder().classEntity(classB).student(student1).status("ENROLLED").build(),
                ClassStudent.builder().classEntity(classB).student(student2).status("ENROLLED").build()
        ));

        List<StudentDirectoryResponse> result = userService.getStudentsDirectory(null, "admin@bbu.edu.kh");

        assertEquals(2, result.size());
        assertEquals(2, result.get(0).enrolledClasses().size());
        assertEquals(1, result.get(1).enrolledClasses().size());
    }

    @Test
    @DisplayName("2. ADMIN search by studentCode should filter accurately")
    void testGetStudentsDirectory_asAdminWithQuery_shouldFilterByStudentCode() {
        when(userRepository.findByEmail("admin@bbu.edu.kh")).thenReturn(Optional.of(adminUser));
        when(userRepository.findByRoleName("STUDENT")).thenReturn(List.of(student1, student2));
        when(classStudentRepository.findAllWithClassAndTeacher()).thenReturn(List.of());

        List<StudentDirectoryResponse> result = userService.getStudentsDirectory("BBU-001", "admin@bbu.edu.kh");

        assertEquals(1, result.size());
        assertEquals("Sokha", result.get(0).name());
    }

    @Test
    @DisplayName("3. TEACHER should only see students in their own classes and never another teacher's classes")
    void testGetStudentsDirectory_asTeacher_shouldScopeToOwnClassesOnly() {
        when(userRepository.findByEmail("teachera@bbu.edu.kh")).thenReturn(Optional.of(teacherA));
        // Teacher A only manages classA, which only has student1
        when(classStudentRepository.findByTeacherId(teacherA.getId())).thenReturn(List.of(
                ClassStudent.builder().classEntity(classA).student(student1).status("ENROLLED").build()
        ));

        List<StudentDirectoryResponse> result = userService.getStudentsDirectory(null, "teachera@bbu.edu.kh");

        assertEquals(1, result.size());
        assertEquals("Sokha", result.get(0).name());
        assertEquals(1, result.get(0).enrolledClasses().size());
        assertEquals("CS-301", result.get(0).enrolledClasses().get(0).classCode());
        verify(userRepository, never()).findByRoleName("STUDENT");
    }

    @Test
    @DisplayName("4. STUDENT should be denied access to students directory")
    void testGetStudentsDirectory_asStudent_shouldThrowAccessDenied() {
        when(userRepository.findByEmail("sokha@bbu.edu.kh")).thenReturn(Optional.of(student1));

        assertThrows(AccessDeniedException.class, () ->
                userService.getStudentsDirectory(null, "sokha@bbu.edu.kh"));
    }

    @Test
    @DisplayName("5. Search query should match phone-only temporary students by phone or major")
    void testGetStudentsDirectory_searchByPhoneOrMajor_shouldMatchTemporaryStudent() {
        User tempStudent = User.builder()
                .id(50L)
                .name("Sovann Temporary")
                .phone("098 112 233")
                .major("Information Technology")
                .status("ACTIVE")
                .build();
        when(userRepository.findByEmail("teachera@bbu.edu.kh")).thenReturn(Optional.of(teacherA));
        when(classStudentRepository.findByTeacherId(teacherA.getId())).thenReturn(List.of(
                ClassStudent.builder().classEntity(classA).student(tempStudent).status("ENROLLED").build()
        ));

        List<StudentDirectoryResponse> byPhone = userService.getStudentsDirectory("098112233", "teachera@bbu.edu.kh");
        List<StudentDirectoryResponse> byMajor = userService.getStudentsDirectory("information tech", "teachera@bbu.edu.kh");

        assertEquals(1, byPhone.size());
        assertEquals("Sovann Temporary", byPhone.get(0).name());
        assertEquals(1, byMajor.size());
    }
}
