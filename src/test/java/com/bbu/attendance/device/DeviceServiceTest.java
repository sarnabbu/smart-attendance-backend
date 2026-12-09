package com.bbu.attendance.device;

import com.bbu.attendance.device.dto.DeviceBindRequest;
import com.bbu.attendance.device.dto.DeviceResponse;
import com.bbu.attendance.device.entity.Device;
import com.bbu.attendance.device.repository.DeviceRepository;
import com.bbu.attendance.device.service.impl.DeviceServiceImpl;
import com.bbu.attendance.entity.Role;
import com.bbu.attendance.entity.User;
import com.bbu.attendance.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Unit Tests for DeviceService (Anti-Proxy Binding & Reset)")
class DeviceServiceTest {

    @Mock
    private DeviceRepository deviceRepository;
    @Mock
    private UserRepository userRepository;

    private DeviceServiceImpl deviceService;
    private User student;

    @BeforeEach
    void setUp() {
        deviceService = new DeviceServiceImpl(deviceRepository, userRepository);
        student = User.builder()
                .id(1L)
                .name("Sokha")
                .email("sokha@bbu.edu.kh")
                .studentCode("TB00081")
                .role(Role.builder().id(1L).name("STUDENT").build())
                .build();
    }

    @Test
    @DisplayName("bindDevice should reactivate and reassign an inactive/reset deviceUuid instead of inserting duplicate")
    void bindDevice_whenPreviousDeviceInactive_shouldReactivateExistingRow() {
        DeviceBindRequest request = new DeviceBindRequest("UUID-ABC-123", "iPhone 15", "iOS");
        Device oldInactiveDevice = Device.builder()
                .id(77L)
                .user(student)
                .deviceUuid("UUID-ABC-123")
                .deviceName("Old Phone")
                .platform("ANDROID")
                .isActive(false)
                .build();

        when(userRepository.findByIdentifier("sokha@bbu.edu.kh")).thenReturn(Optional.of(student));
        when(deviceRepository.findByUserIdAndIsActiveTrue(1L)).thenReturn(Optional.empty());
        when(deviceRepository.findByDeviceUuid("UUID-ABC-123")).thenReturn(Optional.of(oldInactiveDevice));
        when(deviceRepository.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

        DeviceResponse response = deviceService.bindDevice(request, "sokha@bbu.edu.kh");

        assertNotNull(response);
        assertEquals(77L, response.id());
        assertTrue(response.isActive());
        assertEquals("iPhone 15", response.deviceName());
        assertEquals("IOS", response.platform());
        verify(deviceRepository, times(1)).save(oldInactiveDevice);
    }

    @Test
    @DisplayName("bindDevice should reject if deviceUuid is actively bound to another student")
    void bindDevice_whenDeviceActiveForOtherStudent_shouldThrow() {
        DeviceBindRequest request = new DeviceBindRequest("UUID-SHARED", "Samsung S24", "Android");
        Device activeOther = Device.builder()
                .id(88L)
                .user(User.builder().id(2L).name("Other").build())
                .deviceUuid("UUID-SHARED")
                .isActive(true)
                .build();

        when(userRepository.findByIdentifier("sokha@bbu.edu.kh")).thenReturn(Optional.of(student));
        when(deviceRepository.findByUserIdAndIsActiveTrue(1L)).thenReturn(Optional.empty());
        when(deviceRepository.findByDeviceUuid("UUID-SHARED")).thenReturn(Optional.of(activeOther));

        assertThrows(RuntimeException.class, () -> deviceService.bindDevice(request, "sokha@bbu.edu.kh"));
        verify(deviceRepository, never()).save(any());
    }
}
