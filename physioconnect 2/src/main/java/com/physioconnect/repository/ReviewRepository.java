package com.physioconnect.repository;

import com.physioconnect.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    Page<Review> findByDoctorIdAndIsVisibleTrue(Long doctorId, Pageable pageable);
    Optional<Review> findByAppointmentId(Long appointmentId);
    Page<Review> findAllByOrderByCreatedAtDesc(Pageable pageable);
    @Query("select coalesce(avg(r.rating), 0) from Review r where r.doctor.id = :doctorId and r.isVisible = true")
    Double calculateVisibleAverage(@Param("doctorId") Long doctorId);
}
