package com.winterhealth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TrackRequest(
        @NotBlank @Pattern(regexp = "WHA-[A-F0-9]{10}") String tokenNumber,
        @NotBlank @Pattern(regexp = "[0-9]{8}") String verificationCode
) {
}
