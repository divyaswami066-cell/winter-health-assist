package com.winterhealth.service;

import com.winterhealth.dto.AppointmentRequest;
import com.winterhealth.dto.TrackRequest;
import com.winterhealth.entity.Appointment;
import com.winterhealth.entity.AppointmentStatus;
import com.winterhealth.repository.AppointmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.mockito.ArgumentCaptor;

class AppointmentServiceTest {

    private AppointmentRepository repository;
    private BCryptPasswordEncoder passwordEncoder;
    private AppointmentService service;

    @BeforeEach
    void setUp() {
        repository = mock(AppointmentRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        service = new AppointmentService(repository, passwordEncoder);
    }

    @Test
    void bookingReturnsTokenAndCodeButStoresOnlyCodeHash() {
        when(repository.existsByTokenNumber(anyString())).thenReturn(false);
        when(repository.save(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AppointmentRequest request = new AppointmentRequest("Taylor Patient", 30, "5551234567",
                "Dr Winter", "General Medicine", LocalDate.now().plusDays(1), LocalTime.of(10, 30), "Cough");

        var result = service.book(request);

        assertTrue(result.tokenNumber().matches("WHA-[A-F0-9]{10}"));
        assertTrue(result.verificationCode().matches("[0-9]{8}"));
        assertEquals(AppointmentStatus.WAITING, result.status());
        ArgumentCaptor<Appointment> savedAppointment = ArgumentCaptor.forClass(Appointment.class);
        verify(repository).save(savedAppointment.capture());
        Appointment saved = savedAppointment.getValue();
        assertFalse(saved.getVerificationCode().equals(result.verificationCode()));
        assertTrue(passwordEncoder.matches(result.verificationCode(), saved.getVerificationCode()));
    }

    @Test
    void trackingEstimatesTenMinutesForEachEarlierPatientInSameDoctorQueue() {
        Appointment target = appointment(2L, "WHA-ABCDEF1234", "12345678", LocalTime.of(11, 0));
        Appointment ahead = appointment(1L, "WHA-1234567890", "87654321", LocalTime.of(10, 30));
        when(repository.findByTokenNumber(target.getTokenNumber())).thenReturn(Optional.of(target));
        when(repository.findByDoctorNameIgnoreCaseAndAppointmentDateAndStatusInOrderByAppointmentTimeAscCreatedAtAsc(
                "Dr Winter", target.getAppointmentDate(), List.of(AppointmentStatus.WAITING, AppointmentStatus.CONSULTING)))
                .thenReturn(List.of(ahead, target));

        var result = service.track(new TrackRequest(target.getTokenNumber(), "12345678"));

        assertEquals(10, result.estimatedWaitingTimeMinutes());
        assertTrue(result.waitingTimeNote().contains("Estimate only"));
    }

    @Test
    void trackingDoesNotRevealWhetherTokenOrCodeWasWrong() {
        Appointment appointment = appointment(1L, "WHA-ABCDEF1234", "12345678", LocalTime.NOON);
        when(repository.findByTokenNumber(appointment.getTokenNumber())).thenReturn(Optional.of(appointment));

        assertThrows(ResponseStatusException.class,
                () -> service.track(new TrackRequest(appointment.getTokenNumber(), "00000000")));
    }

    private Appointment appointment(Long id, String token, String code, LocalTime time) {
        Appointment appointment = new Appointment();
        ReflectionTestUtils.setField(appointment, "id", id);
        appointment.setTokenNumber(token);
        appointment.setVerificationCode(passwordEncoder.encode(code));
        appointment.setPatientName("Test Patient");
        appointment.setAge(30);
        appointment.setPhone("5551234567");
        appointment.setDoctorName("Dr Winter");
        appointment.setDepartment("General Medicine");
        appointment.setAppointmentDate(LocalDate.now().plusDays(1));
        appointment.setAppointmentTime(time);
        appointment.setReason("Check-up");
        appointment.setStatus(AppointmentStatus.WAITING);
        ReflectionTestUtils.setField(appointment, "createdAt", LocalDate.now().atStartOfDay());
        return appointment;
    }
}
