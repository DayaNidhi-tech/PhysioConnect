package com.physioconnect.service;

import com.physioconnect.dto.CreateReviewRequest;
import com.physioconnect.dto.ReviewResponse;
import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Doctor;
import com.physioconnect.entity.Patient;
import com.physioconnect.entity.Review;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.exception.ResourceNotFoundException;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.DoctorRepository;
import com.physioconnect.repository.PatientRepository;
import com.physioconnect.repository.ReviewRepository;
import com.physioconnect.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    public ReviewService(ReviewRepository reviewRepository, AppointmentRepository appointmentRepository,
            PatientRepository patientRepository, DoctorRepository doctorRepository) {
        this.reviewRepository = reviewRepository;
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
    }

    @Transactional
    public ReviewResponse create(UserPrincipal principal, CreateReviewRequest request) {
        Patient patient = patientRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
        Appointment appointment = appointmentRepository.findById(request.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (!appointment.getPatient().getId().equals(patient.getId()))
            throw new BadRequestException("You can only review your own appointments");
        if (appointment.getStatus() != AppointmentStatus.COMPLETED)
            throw new BadRequestException("Only completed appointments can be reviewed");
        if (reviewRepository.findByAppointmentId(appointment.getId()).isPresent())
            throw new BadRequestException("A review already exists for this appointment");
        Review review = Review.builder().appointment(appointment).patient(patient)
                .doctor(appointment.getDoctor()).rating(request.rating())
                .comment(request.comment() == null ? null : request.comment().trim())
                .isVisible(true).build();
        review = reviewRepository.save(review);
        updateDoctorRating(appointment.getDoctor());
        return ReviewResponse.from(review);
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getDoctorReviews(Long doctorId, Pageable pageable) {
        return reviewRepository.findByDoctorIdAndIsVisibleTrue(doctorId, pageable).map(ReviewResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getMyReviews(UserPrincipal principal, Pageable pageable) {
        Doctor doctor = doctorRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
        return reviewRepository.findByDoctorIdAndIsVisibleTrue(doctor.getId(), pageable)
                .map(ReviewResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getAdminReviews(Pageable pageable) {
        return reviewRepository.findAllByOrderByCreatedAtDesc(pageable).map(ReviewResponse::from);
    }

    @Transactional
    public ReviewResponse setVisibility(Long reviewId, boolean visible) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
        review.setIsVisible(visible);
        review = reviewRepository.save(review);
        updateDoctorRating(review.getDoctor());
        return ReviewResponse.from(review);
    }

    private void updateDoctorRating(Doctor doctor) {
        Double average = reviewRepository.calculateVisibleAverage(doctor.getId());
        doctor.setAverageRating(java.math.BigDecimal.valueOf(average == null ? 0 : average)
                .setScale(1, java.math.RoundingMode.HALF_UP));
        doctorRepository.save(doctor);
    }
}
