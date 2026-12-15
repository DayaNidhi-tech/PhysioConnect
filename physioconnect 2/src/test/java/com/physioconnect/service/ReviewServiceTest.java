package com.physioconnect.service;

import com.physioconnect.dto.CreateReviewRequest;
import com.physioconnect.entity.Appointment;
import com.physioconnect.entity.Doctor;
import com.physioconnect.entity.Patient;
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

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ReviewServiceTest {
    private AppointmentRepository appointmentRepository;
    private PatientRepository patientRepository;
    private DoctorRepository doctorRepository;
    private ReviewRepository reviewRepository;
    private ReviewService reviewService;

    @BeforeEach
    void setUp() {
        appointmentRepository = mock(AppointmentRepository.class);
        patientRepository = mock(PatientRepository.class);
        doctorRepository = mock(DoctorRepository.class);
        reviewRepository = mock(ReviewRepository.class);
        reviewService = new ReviewService(appointmentRepository, patientRepository, doctorRepository, reviewRepository);
    }

    @Test
    void rejectsNonPatientBeforeLookingUpPatientProfile() {
        UserPrincipal doctorPrincipal = principal(10L, Role.DOCTOR);
        assertThrows(BadRequestException.class,
                () -> reviewService.createReview(doctorPrincipal, 100L, new CreateReviewRequest(5, "Good")));
        verifyNoInteractions(patientRepository, appointmentRepository, reviewRepository, doctorRepository);
    }

    @Test
    void rejectsReviewWhenAppointmentIsNotCompleted() {
        UserPrincipal patientPrincipal = principal(10L, Role.PATIENT);
        Patient patient = Patient.builder().id(20L).user(user(10L, Role.PATIENT)).build();
        Appointment appointment = Appointment.builder().id(100L).patient(patient)
                .status(AppointmentStatus.CONFIRMED).build();
        when(patientRepository.findByUserId(10L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class,
                () -> reviewService.createReview(patientPrincipal, 100L, new CreateReviewRequest(5, "Good")));
        verify(reviewRepository, never()).existsByAppointmentId(anyLong());
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void rejectsReviewForAnotherPatientsAppointment() {
        UserPrincipal patientPrincipal = principal(10L, Role.PATIENT);
        Patient currentPatient = Patient.builder().id(20L).user(user(10L, Role.PATIENT)).build();
        Patient otherPatient = Patient.builder().id(21L).user(user(11L, Role.PATIENT)).build();
        Appointment appointment = Appointment.builder().id(100L).patient(otherPatient)
                .status(AppointmentStatus.COMPLETED).build();
        when(patientRepository.findByUserId(10L)).thenReturn(Optional.of(currentPatient));
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));

        assertThrows(BadRequestException.class,
                () -> reviewService.createReview(patientPrincipal, 100L, new CreateReviewRequest(5, "Good")));
        verify(reviewRepository, never()).existsByAppointmentId(anyLong());
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void rejectsSecondReviewForSameAppointment() {
        UserPrincipal patientPrincipal = principal(10L, Role.PATIENT);
        Patient patient = Patient.builder().id(20L).user(user(10L, Role.PATIENT)).build();
        Doctor doctor = Doctor.builder().id(30L).build();
        Appointment appointment = Appointment.builder().id(100L).patient(patient).doctor(doctor)
                .status(AppointmentStatus.COMPLETED).build();
        when(patientRepository.findByUserId(10L)).thenReturn(Optional.of(patient));
        when(appointmentRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(appointment));
        when(reviewRepository.existsByAppointmentId(100L)).thenReturn(true);

        assertThrows(BadRequestException.class,
                () -> reviewService.createReview(patientPrincipal, 100L, new CreateReviewRequest(5, "Good")));
        verify(reviewRepository, never()).save(any());
        verify(doctorRepository, never()).save(any());
    }

    private UserPrincipal principal(Long id, Role role) {
        return UserPrincipal.from(user(id, role));
    }

    private User user(Long id, Role role) {
        return User.builder().id(id).email("user" + id + "@example.com")
                .passwordHash("test-hash").role(role).isActive(true).build();
    }
}
