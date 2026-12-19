package com.winterhealth.dto;

import com.winterhealth.entity.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalTime;

public record TrackingResponse(
        String tokenNumber,
        String doctorName,
        LocalDate appointmentDate,
        LocalTime appointmentTime,
        AppointmentStatus status,
        int estimatedWaitingTimeMinutes,
        String waitingTimeNote
) {
}
