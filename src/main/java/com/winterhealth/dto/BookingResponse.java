package com.winterhealth.dto;

import com.winterhealth.entity.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalTime;

public record BookingResponse(
        String tokenNumber,
        String verificationCode,
        String doctorName,
        LocalDate appointmentDate,
        LocalTime appointmentTime,
        AppointmentStatus status
) {
}
