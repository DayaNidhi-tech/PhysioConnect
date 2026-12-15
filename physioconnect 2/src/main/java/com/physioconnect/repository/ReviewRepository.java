package com.physioconnect.repository;

import com.physioconnect.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    Page<Review> findByDoctorIdAndIsVisibleTrue(Long doctorId, Pageable pageable);
    Optional<Review> findByAppointmentId(Long appointmentId);
    boolean existsByAppointmentId(Long appointmentId);

    @Query("select avg(r.rating) from Review r where r.doctor.id = :doctorId and r.isVisible = true")
    Double findAverageRatingByDoctorId(@Param("doctorId") Long doctorId);
}