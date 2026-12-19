package com.winterhealth.controller;

import com.winterhealth.dto.AppointmentRequest;
import com.winterhealth.dto.BookingResponse;
import com.winterhealth.dto.TrackRequest;
import com.winterhealth.dto.TrackingResponse;
import com.winterhealth.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> book(@Valid @RequestBody AppointmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.book(request));
    }

    @PostMapping("/track")
    public TrackingResponse track(@Valid @RequestBody TrackRequest request) {
        return appointmentService.track(request);
    }
}
