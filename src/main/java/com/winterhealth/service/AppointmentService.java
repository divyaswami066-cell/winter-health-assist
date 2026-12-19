package com.winterhealth.service;

import com.winterhealth.dto.AppointmentRequest;
import com.winterhealth.dto.BookingResponse;
import com.winterhealth.dto.TrackRequest;
import com.winterhealth.dto.TrackingResponse;
import com.winterhealth.entity.Appointment;
import com.winterhealth.entity.AppointmentStatus;
import com.winterhealth.repository.AppointmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AppointmentService {

    private static final List<AppointmentStatus> ACTIVE_STATUSES =
            List.of(AppointmentStatus.WAITING, AppointmentStatus.CONSULTING);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppointmentRepository appointmentRepository;
    private final PasswordEncoder passwordEncoder;

    public AppointmentService(AppointmentRepository appointmentRepository, PasswordEncoder passwordEncoder) {
        this.appointmentRepository = appointmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public BookingResponse book(AppointmentRequest request) {
        Appointment appointment = new Appointment();
        copyDetails(request, appointment);
        appointment.setTokenNumber(generateTokenNumber());

        String verificationCode = generateVerificationCode();
        appointment.setVerificationCode(passwordEncoder.encode(verificationCode));
        appointment.setStatus(AppointmentStatus.WAITING);

        Appointment saved = appointmentRepository.save(appointment);
        return new BookingResponse(saved.getTokenNumber(), verificationCode, saved.getDoctorName(),
                saved.getAppointmentDate(), saved.getAppointmentTime(), saved.getStatus());
    }

    @Transactional(readOnly = true)
    public TrackingResponse track(TrackRequest request) {
        Appointment appointment = appointmentRepository.findByTokenNumber(request.tokenNumber())
                .filter(saved -> passwordEncoder.matches(request.verificationCode(), saved.getVerificationCode()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No appointment matches that token and verification code."));

        int patientsAhead = 0;
        if (appointment.getStatus() == AppointmentStatus.WAITING) {
            List<Appointment> queue = appointmentRepository
                    .findByDoctorNameIgnoreCaseAndAppointmentDateAndStatusInOrderByAppointmentTimeAscCreatedAtAsc(
                            appointment.getDoctorName(), appointment.getAppointmentDate(), ACTIVE_STATUSES);
            for (Appointment queued : queue) {
                if (queued.getId().equals(appointment.getId())) {
                    break;
                }
                patientsAhead++;
            }
        }

        int estimate = patientsAhead * 10;
        return new TrackingResponse(appointment.getTokenNumber(), appointment.getDoctorName(),
                appointment.getAppointmentDate(), appointment.getAppointmentTime(), appointment.getStatus(),
                estimate, "Estimate only; actual wait depends on clinic activity.");
    }

    @Transactional(readOnly = true)
    public List<Appointment> getQueue(String doctorName, java.time.LocalDate date) {
        return appointmentRepository
                .findByDoctorNameIgnoreCaseAndAppointmentDateAndStatusInOrderByAppointmentTimeAscCreatedAtAsc(
                        doctorName, date, ACTIVE_STATUSES);
    }

    private String generateTokenNumber() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String token = "WHA-" + UUID.randomUUID().toString()
                    .replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
            if (!appointmentRepository.existsByTokenNumber(token)) {
                return token;
            }
        }
        throw new IllegalStateException("Could not generate a unique appointment token.");
    }

    private String generateVerificationCode() {
        return String.format(Locale.ROOT, "%08d", RANDOM.nextInt(100_000_000));
    }

    public void copyDetails(AppointmentRequest request, Appointment appointment) {
        appointment.setPatientName(request.patientName().trim());
        appointment.setAge(request.age());
        appointment.setPhone(request.phone().trim());
        appointment.setDoctorName(request.doctorName().trim());
        appointment.setDepartment(request.department());
        appointment.setAppointmentDate(request.appointmentDate());
        appointment.setAppointmentTime(request.appointmentTime());
        appointment.setReason(request.reason().trim());
    }
}
