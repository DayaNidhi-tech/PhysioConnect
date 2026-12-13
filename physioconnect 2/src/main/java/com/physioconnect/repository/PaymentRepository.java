package com.physioconnect.repository;

import com.physioconnect.entity.Payment;
import com.physioconnect.entity.enums.PaymentMethod;
import com.physioconnect.entity.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByAppointmentId(Long appointmentId);
    List<Payment> findByCreatedAtBetween(LocalDateTime fromDate, LocalDateTime toDate);
    @Query("select sum(p.amount) from Payment p where p.status = com.physioconnect.entity.enums.PaymentStatus.SUCCESS")
    BigDecimal sumSuccessfulPayments();
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.razorpayOrderId = :orderId")
    Optional<Payment> findByRazorpayOrderIdForUpdate(@Param("orderId") String orderId);
    Page<Payment> findByAppointmentPatientUserId(Long userId, Pageable pageable);
    Page<Payment> findByAppointmentDoctorUserId(Long userId, Pageable pageable);
    long countByAppointmentDoctorUserIdAndStatus(Long userId, PaymentStatus status);
    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.appointment.doctor.user.id = :userId and p.status = com.physioconnect.entity.enums.PaymentStatus.SUCCESS")
    BigDecimal sumDoctorSuccessfulPayments(@Param("userId") Long userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") Long id);
    @Query("""
        select p from Payment p
        where (:status is null or p.status = :status)
          and (:method is null or p.paymentMethod = :method)
          and (:fromDate is null or p.createdAt >= :fromDate)
          and (:toDate is null or p.createdAt < :toDate)
          and (:doctorId is null or p.appointment.doctor.id = :doctorId)
          and (:locationId is null or p.appointment.location.id = :locationId)
        """)
    Page<Payment> searchAdminPayments(@Param("status") PaymentStatus status, @Param("method") PaymentMethod method,
            @Param("fromDate") LocalDateTime fromDate, @Param("toDate") LocalDateTime toDate,
            @Param("doctorId") Long doctorId, @Param("locationId") Long locationId, Pageable pageable);
}
