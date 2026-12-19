package com.winterhealth.dto;

import com.winterhealth.entity.AppointmentStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(@NotNull AppointmentStatus status) {
}
