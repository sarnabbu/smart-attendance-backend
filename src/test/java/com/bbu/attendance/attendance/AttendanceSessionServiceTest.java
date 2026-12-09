package com.bbu.attendance.attendance;

import com.bbu.attendance.attendance.dto.CreateSessionRequest;
import com.bbu.attendance.attendance.dto.SessionResponse;
import com.bbu.attendance.attendance.entity.AttendanceSession;
import com.bbu.attendance.attendance.repository.AttendanceSessionRepository;
import com.bbu.attendance.attendance.service.impl.AttendanceSessionServiceImpl;
import com.bbu.attendance.clazz.entity.ClassEntity;
import com.bbu.attendance.clazz.repository.ClassRepository;
import com.bbu.attendance.entity.Role;
import com.bbu.attendance.entity.User;
import com.bbu.attendance.repository.UserRepository;
import com.bbu.attendance.room.entity.Room;
import com.bbu.attendance.room.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Unit Tests for AttendanceSessionService")
class AttendanceSessionServiceTest {

    @Mock
    private AttendanceSessionRepository sessionRepository;
    @Mock
    private ClassRepository classRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private UserRepository userRepository;

    private AttendanceSessionServiceImpl sessionService;

    private User teacher;
    private User otherTeacher;
    private ClassEntity clazz;
    private Room activeRoom;

    @BeforeEach
    void setUp() {
        sessionService = new AttendanceSessionServiceImpl(sessionRepository, classRepository, roomRepository, userRepository);
        Role teacherRole = Role.builder().id(2L).name("TEACHER").build();
        teacher = User.builder().id(10L).name("Teacher A").email("teacher@bbu.edu.kh").role(teacherRole).build();
        otherTeacher = User.builder().id(11L).name("Teacher B").email("other@bbu.edu.kh").role(teacherRole).build();
        clazz = ClassEntity.builder().id(100L).code("CS-301").name("Software Engineering").teacher(teacher).build();
        activeRoom = Room.builder().id(1L).roomCode("ROOM-402").status("ACTIVE").build();
    }

    @Test
    @DisplayName("createSession by class owner should create ACTIVE session")
    void createSession_byOwner_shouldSucceed() {
        CreateSessionRequest request = new CreateSessionRequest(100L, 1L, 15, null);
        when(userRepository.findByIdentifier("teacher@bbu.edu.kh")).thenReturn(Optional.of(teacher));
        when(classRepository.findById(100L)).thenReturn(Optional.of(clazz));
        when(roomRepository.findById(1L)).thenReturn(Optional.of(activeRoom));
        when(sessionRepository.save(any(AttendanceSession.class))).thenAnswer(inv -> {
            AttendanceSession s = inv.getArgument(0);
            s.setId(500L);
            return s;
        });

        SessionResponse response = sessionService.createSession(request, "teacher@bbu.edu.kh");

        assertNotNull(response);
        assertEquals(500L, response.id());
        assertEquals("ACTIVE", response.status());
        assertEquals("CS-301", response.classCode());
        assertEquals("ROOM-402", response.roomCode());
        assertEquals(15, response.lateThresholdMinutes());
    }

    @Test
    @DisplayName("createSession by another teacher should throw AccessDeniedException")
    void createSession_byNonOwner_shouldThrowAccessDenied() {
        CreateSessionRequest request = new CreateSessionRequest(100L, 1L, 15, null);
        when(userRepository.findByIdentifier("other@bbu.edu.kh")).thenReturn(Optional.of(otherTeacher));
        when(classRepository.findById(100L)).thenReturn(Optional.of(clazz));

        assertThrows(AccessDeniedException.class,
                () -> sessionService.createSession(request, "other@bbu.edu.kh"));
    }

    @Test
    @DisplayName("closeSession by owner should mark session CLOSED")
    void closeSession_byOwner_shouldClose() {
        AttendanceSession session = AttendanceSession.builder()
                .id(500L)
                .classEntity(clazz)
                .teacher(teacher)
                .room(activeRoom)
                .sessionDate(LocalDate.now())
                .startTime(OffsetDateTime.now().minusMinutes(30))
                .status("ACTIVE")
                .build();

        when(userRepository.findByIdentifier("teacher@bbu.edu.kh")).thenReturn(Optional.of(teacher));
        when(sessionRepository.findWithDetailsById(500L)).thenReturn(Optional.of(session));
        when(sessionRepository.save(any(AttendanceSession.class))).thenAnswer(inv -> inv.getArgument(0));

        SessionResponse response = sessionService.closeSession(500L, "teacher@bbu.edu.kh");

        assertEquals("CLOSED", response.status());
        assertNotNull(response.closedAt());
    }
}
