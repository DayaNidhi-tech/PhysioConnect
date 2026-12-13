package com.physioconnect.service;

import com.physioconnect.dto.CreateReviewRequest;
import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Doctor;
import com.physioconnect.entity.Patient;
import com.physioconnect.entity.Review;
import com.physioconnect.entity.User;
import com.physioconnect.entity.enums.AppointmentStatus;
import com.physioconnect.entity.enums.Role;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.repository.AppointmentRepository;
import com.physioconnect.repository.DoctorRepository;
import com.physioconnect.repository.PatientRepository;
import com.physioconnect.repository.ReviewRepository;
import com.physioconnect.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {
    @Mock private ReviewRepository reviewRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private UserPrincipal principal;

    private ReviewService service;
    private Patient patient;
    private Doctor doctor;
    private Appointment appointment;

    @BeforeEach
    void setUp() {
        service = new ReviewService(reviewRepository, appointmentRepository, patientRepository, doctorRepository);
        User patientUser = User.builder().id(7L).fullName("Patient One").email("patient@example.com")
                .phone("9876543210").role(Role.PATIENT).build();
        User doctorUser = User.builder().id(9L).fullName("Doctor One").email("doctor@example.com")
                .phone("9876543211").role(Role.DOCTOR).build();
        patient = Patient.builder().id(3L).user(patientUser).build();
        doctor = Doctor.builder().id(5L).user(doctorUser).averageRating(BigDecimal.ZERO).build();
        appointment = Appointment.builder().id(11L).patient(patient).doctor(doctor)
                .status(AppointmentStatus.COMPLETED).build();
        when(principal.getId()).thenReturn(7L);
    }

    @Test
    void patientCanReviewOwnCompletedAppointment() {
        when(patientRepository.findByUserId(7L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.findById(11L)).thenReturn(Optional.of(appointment));
        when(reviewRepository.findByAppointmentId(11L)).thenReturn(Optional.empty());
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> {
            Review review = invocation.getArgument(0);
            review.setId(21L);
            return review;
        });
        when(reviewRepository.calculateVisibleAverage(5L)).thenReturn(4.5);

        var result = service.create(principal, new CreateReviewRequest(11L, 5, "Great care"));

        assertEquals(21L, result.reviewId());
        assertEquals(5, result.rating());
        verify(doctorRepository).save(doctor);
        assertEquals(new BigDecimal("4.5"), doctor.getAverageRating());
    }

    @Test
    void incompleteAppointmentCannotBeReviewed() {
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        when(patientRepository.findByUserId(7L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.findById(11L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class,
                () -> service.create(principal, new CreateReviewRequest(11L, 5, "Feedback")));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void duplicateReviewIsRejected() {
        when(patientRepository.findByUserId(7L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.findById(11L)).thenReturn(Optional.of(appointment));
        when(reviewRepository.findByAppointmentId(11L)).thenReturn(Optional.of(Review.builder().id(21L).build()));

        assertThrows(BadRequestException.class,
                () -> service.create(principal, new CreateReviewRequest(11L, 4, "Feedback")));
        verify(reviewRepository, never()).save(any());
    }
}
