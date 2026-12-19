package com.winterhealth.controller;

import com.winterhealth.dto.AppointmentRequest;
import com.winterhealth.dto.StatusUpdateRequest;
import com.winterhealth.entity.Appointment;
import com.winterhealth.entity.AppointmentStatus;
import com.winterhealth.repository.AppointmentRepository;
import com.winterhealth.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/admin/appointments")
public class AdminController {

    private final AppointmentRepository appointmentRepository;
    private final AppointmentService appointmentService;

    public AdminController(AppointmentRepository appointmentRepository, AppointmentService appointmentService) {
        this.appointmentRepository = appointmentRepository;
        this.appointmentService = appointmentService;
    }

    @GetMapping
    public List<Appointment> getAppointments(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String doctor,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) AppointmentStatus status
    ) {
        String searchTerm = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return appointmentRepository.findAll().stream()
                .filter(appointment -> searchTerm.isEmpty()
                        || appointment.getPatientName().toLowerCase(Locale.ROOT).contains(searchTerm)
                        || appointment.getTokenNumber().toLowerCase(Locale.ROOT).contains(searchTerm)
                        || appointment.getPhone().toLowerCase(Locale.ROOT).contains(searchTerm))
                .filter(appointment -> doctor == null || doctor.isBlank()
                        || appointment.getDoctorName().equalsIgnoreCase(doctor.trim()))
                .filter(appointment -> date == null || appointment.getAppointmentDate().equals(date))
                .filter(appointment -> status == null || appointment.getStatus() == status)
                .sorted(Comparator.comparing(Appointment::getAppointmentDate)
                        .thenComparing(Appointment::getAppointmentTime))
                .toList();
    }

    @GetMapping("/{id}")
    public Appointment getAppointment(@PathVariable Long id) {
        return findAppointment(id);
    }

    @PutMapping("/{id}")
    @Transactional
    public Appointment updateAppointment(@PathVariable Long id, @Valid @RequestBody AppointmentRequest request) {
        Appointment appointment = findAppointment(id);
        appointmentService.copyDetails(request, appointment);
        return appointmentRepository.save(appointment);
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public Appointment updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
        Appointment appointment = findAppointment(id);
        appointment.setStatus(request.status());
        return appointmentRepository.save(appointment);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAppointment(@PathVariable Long id) {
        appointmentRepository.delete(findAppointment(id));
        return ResponseEntity.noContent().build();
    }

    private Appointment findAppointment(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found."));
    }
}
