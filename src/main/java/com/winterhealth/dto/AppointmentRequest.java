package com.winterhealth.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentRequest(
        @NotBlank @Size(max = 100) String patientName,
        @NotNull @Min(0) @Max(120) Integer age,
        @NotBlank @Pattern(regexp = "(?=(?:[^0-9]*[0-9]){7,})[0-9+() -]{7,25}") String phone,
        @NotBlank @Size(max = 100) String doctorName,
        @NotBlank @Pattern(regexp = "General Medicine|Respiratory Care|Pediatrics|Dermatology")
        String department,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate appointmentDate,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime appointmentTime,
        @NotBlank @Size(max = 500) String reason
) {
}
