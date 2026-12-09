package com.bbu.attendance.attendance.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record SessionResponse(
        Long id,
        Long classId,
        String classCode,
        String className,
        Long teacherId,
        String teacherName,
        Long roomId,
        String roomCode,
        LocalDate sessionDate,
        OffsetDateTime startTime,
        OffsetDateTime endTime,
        Integer lateThresholdMinutes,
        String status,
        OffsetDateTime createdAt,
        OffsetDateTime closedAt
) {}
