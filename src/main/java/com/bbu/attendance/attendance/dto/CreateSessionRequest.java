package com.bbu.attendance.attendance.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

public record CreateSessionRequest(
        @NotNull(message = "Class ID មិនអាចទទេបានទេ (Class ID is required)")
        Long classId,

        @NotNull(message = "Room ID មិនអាចទទេបានទេ (Room ID is required)")
        Long roomId,

        @Min(value = 0, message = "Late threshold មិនអាចតូចជាង 0 នាទីបានទេ")
        @Max(value = 120, message = "Late threshold មិនអាចលើសពី 120 នាទីបានទេ")
        Integer lateThresholdMinutes,

        OffsetDateTime endTime
) {}
