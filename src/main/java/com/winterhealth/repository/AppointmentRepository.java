package com.winterhealth.repository;

import com.winterhealth.entity.Appointment;
import com.winterhealth.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    boolean existsByTokenNumber(String tokenNumber);

    Optional<Appointment> findByTokenNumber(String tokenNumber);

    List<Appointment> findByDoctorNameIgnoreCaseAndAppointmentDateAndStatusInOrderByAppointmentTimeAscCreatedAtAsc(
            String doctorName, LocalDate appointmentDate, List<AppointmentStatus> statuses);
}
