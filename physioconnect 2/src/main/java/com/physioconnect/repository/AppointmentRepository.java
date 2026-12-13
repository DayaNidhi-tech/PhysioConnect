package com.physioconnect.repository;

import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Patient;
import com.physioconnect.entity.enums.AppointmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    Optional<Appointment> findByReferenceNo(String referenceNo);
    List<Appointment> findByStatusAndSlot_HeldUntilBefore(AppointmentStatus status, LocalDateTime now);
    List<Appointment> findByStatusAndSlot_SlotDateBetween(AppointmentStatus status, LocalDate from, LocalDate to);
    long countByStatus(AppointmentStatus status);

    @Query("""
        select a.doctor.id as doctorId, a.doctor.user.fullName as doctorName,
               count(a.id) as totalAppointments,
               sum(case when a.status = com.physioconnect.entity.enums.AppointmentStatus.COMPLETED then 1 else 0 end) as completedAppointments
        from Appointment a
        group by a.doctor.id, a.doctor.user.fullName
        order by count(a.id) desc
        """)
    List<DoctorPerformanceProjection> getDoctorPerformance();

    @Query("""
        select a.location.id as locationId, a.location.name as locationName, a.location.city as city,
               count(a.id) as totalAppointments,
               sum(case when a.status = com.physioconnect.entity.enums.AppointmentStatus.COMPLETED then 1 else 0 end) as completedAppointments
        from Appointment a
        group by a.location.id, a.location.name, a.location.city
        order by count(a.id) desc
        """)
    List<LocationPerformanceProjection> getLocationPerformance();
    List<Appointment> findBySlot_SlotDateBetween(LocalDate fromDate, LocalDate toDate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id")
    Optional<Appointment> findByIdForUpdate(@Param("id") Long id);

    Page<Appointment> findByPatientId(Long patientId, Pageable pageable);
    Page<Appointment> findByPatientIdAndStatus(Long patientId, AppointmentStatus status, Pageable pageable);
    Page<Appointment> findByDoctorIdAndStatus(Long doctorId, AppointmentStatus status, Pageable pageable);

    @Query("""
            select a from Appointment a
            join a.slot s
            where a.doctor.user.id = :userId
              and (:status is null or a.status = :status)
              and (:fromDate is null or s.slotDate >= :fromDate)
              and (:toDate is null or s.slotDate <= :toDate)
            """)
    Page<Appointment> findDoctorAppointments(
            @Param("userId") Long userId,
            @Param("status") AppointmentStatus status,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            Pageable pageable
    );

    @Query("""
            select a from Appointment a
            join a.slot s
            where (:status is null or a.status = :status)
              and (:doctorId is null or a.doctor.id = :doctorId)
              and (:patientId is null or a.patient.id = :patientId)
              and (:locationId is null or a.location.id = :locationId)
              and (:fromDate is null or s.slotDate >= :fromDate)
              and (:toDate is null or s.slotDate <= :toDate)
            """)
    Page<Appointment> searchAdminAppointments(
            @Param("status") AppointmentStatus status,
            @Param("doctorId") Long doctorId,
            @Param("patientId") Long patientId,
            @Param("locationId") Long locationId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            Pageable pageable
    );

    @Query("select distinct a.patient from Appointment a where a.doctor.user.id = :doctorUserId")
    Page<Patient> findPatientsForDoctor(@Param("doctorUserId") Long doctorUserId, Pageable pageable);

    @Query("select a from Appointment a where a.doctor.user.id = :doctorUserId and a.patient.id = :patientId")
    Page<Appointment> findDoctorPatientAppointments(@Param("doctorUserId") Long doctorUserId,
            @Param("patientId") Long patientId, Pageable pageable);

    List<Appointment> findByPatientIdAndDoctorIdAndStatusIn(
            Long patientId,
            Long doctorId,
            Collection<AppointmentStatus> statuses
    );
}
