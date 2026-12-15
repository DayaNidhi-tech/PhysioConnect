package com.physioconnect.service;

import com.physioconnect.dto.RegisterRequest;
import com.physioconnect.entity.EmailVerificationToken;
import com.physioconnect.entity.Patient;
import com.physioconnect.entity.User;
import com.physioconnect.entity.enums.Role;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.repository.EmailVerificationTokenRepository;
import com.physioconnect.repository.PatientRepository;
import com.physioconnect.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private UserRepository userRepository;
    private PatientRepository patientRepository;
    private EmailVerificationTokenRepository tokenRepository;
    private PasswordEncoder passwordEncoder;
    private MailService mailService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        patientRepository = mock(PatientRepository.class);
        tokenRepository = mock(EmailVerificationTokenRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        mailService = mock(MailService.class);
        authService = new AuthService(
                userRepository, patientRepository, tokenRepository,
                passwordEncoder, mailService, "https://physioconnect.example"
        );
    }

    @Test
    void registrationNormalizesEmailAndAlwaysCreatesPatientRole() {
        RegisterRequest request = new RegisterRequest(
                "  Test Patient  ", "  PATIENT@EXAMPLE.COM  ",
                "9876543210", "password123"
        );
        when(userRepository.existsByEmail("patient@example.com")).thenReturn(false);
        when(userRepository.existsByPhone("9876543210")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(55L);
            return user;
        });

        User registered = authService.register(request);

        assertEquals("patient@example.com", registered.getEmail());
        assertEquals("Test Patient", registered.getFullName());
        assertEquals(Role.PATIENT, registered.getRole());
        assertEquals("encoded-password", registered.getPasswordHash());
        assertEquals(false, registered.getIsActive());
        assertEquals(false, registered.getIsEmailVerified());
        verify(patientRepository).save(any(Patient.class));
        verify(tokenRepository).invalidatePendingForUser(eq(registered), any());
        verify(tokenRepository).save(any(EmailVerificationToken.class));
        verify(mailService).send(eq("patient@example.com"),
                eq("Verify your PhysioConnect account"), contains("/api/v1/auth/verify-email?token="));
    }

    @Test
    void duplicateEmailIsRejectedBeforeCreatingAnyAccountRecords() {
        RegisterRequest request = new RegisterRequest(
                "Test Patient", "patient@example.com", null, "password123"
        );
        when(userRepository.existsByEmail("patient@example.com")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));
        verify(patientRepository, never()).save(any(Patient.class));
        verifyNoInteractions(tokenRepository, mailService, passwordEncoder);
    }

    @Test
    void duplicatePhoneIsRejectedBeforeCreatingAnyAccountRecords() {
        RegisterRequest request = new RegisterRequest(
                "Test Patient", "patient@example.com", "9876543210", "password123"
        );
        when(userRepository.existsByEmail("patient@example.com")).thenReturn(false);
        when(userRepository.existsByPhone("9876543210")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));
        verify(patientRepository, never()).save(any(Patient.class));
        verifyNoInteractions(tokenRepository, mailService, passwordEncoder);
    }
}
