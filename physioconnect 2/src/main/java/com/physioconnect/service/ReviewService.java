package com.physioconnect.service;

import com.physioconnect.dto.CreateReviewRequest;
import com.physioconnect.dto.ReviewResponse;
import com.physioconnect.entity.Appointment;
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

import java.math.RoundingMode;
import java.util.Optional;

@Service
public class ReviewService {
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final ReviewRepository reviewRepository;

    public ReviewService(
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            ReviewRepository reviewRepository
    ) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.reviewRepository = reviewRepository;
    }

    @Transactional
    public ReviewResponse createReview(UserPrincipal principal, Long appointmentId, CreateReviewRequest request) {
        Patient patient = getPatient(principal);
        Appointment appointment = appointmentRepository.findByIdForUpdate(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (!appointment.getPatient().getId().equals(patient.getId())) {
            throw new BadRequestException("You can only review your own appointments");
        }
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new BadRequestException("A review can only be submitted after the appointment is completed");
        }
        if (reviewRepository.existsByAppointmentId(appointmentId)) {
            throw new BadRequestException("A review has already been submitted for this appointment");
        }

        Review review = Review.builder()
                .appointment(appointment)
                .patient(patient)
                .doctor(appointment.getDoctor())
                .rating(request.rating())
                .comment(request.comment() == null ? null : request.comment().trim())
                .isVisible(true)
                .build();
        review = reviewRepository.save(review);

        Double average = reviewRepository.findAverageRatingByDoctorId(appointment.getDoctor().getId());
        appointment.getDoctor().setAverageRating(
                average == null ? java.math.BigDecimal.ZERO
                        : java.math.BigDecimal.valueOf(average).setScale(1, RoundingMode.HALF_UP)
        );
        doctorRepository.save(appointment.getDoctor());
        return ReviewResponse.from(review);
    }

    @Transactional(readOnly = true)
    public ReviewResponse getMyReview(UserPrincipal principal, Long appointmentId) {
        Patient patient = getPatient(principal);
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (!appointment.getPatient().getId().equals(patient.getId())) {
            throw new BadRequestException("You can only view reviews for your own appointments");
        }
        Optional<Review> review = reviewRepository.findByAppointmentId(appointmentId);
        return review.filter(item -> Boolean.TRUE.equals(item.getIsVisible()))
                .map(ReviewResponse::from)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getDoctorReviews(Long doctorId, Pageable pageable) {
        if (!doctorRepository.existsById(doctorId)) {
            throw new ResourceNotFoundException("Doctor not found");
        }
        return reviewRepository.findByDoctorIdAndIsVisibleTrue(doctorId, pageable)
                .map(ReviewResponse::from);
    }

    private Patient getPatient(UserPrincipal principal) {
        boolean patientRole = principal.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_PATIENT".equals(authority.getAuthority()));
        if (!patientRole) {
            throw new BadRequestException("Only patients can submit or view their appointment reviews");
        }
        return patientRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
    }
}