package com.physioconnect.service;

import com.physioconnect.entity.RefreshToken;
import com.physioconnect.entity.User;
import com.physioconnect.exception.BadRequestException;
import com.physioconnect.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RefreshTokenServiceTest {

    private RefreshTokenRepository refreshTokenRepository;
    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenRepository = mock(RefreshTokenRepository.class);
        refreshTokenService = new RefreshTokenService(
                refreshTokenRepository,
                Duration.ofDays(7)
        );
    }

    @Test
    void rotationLocksAndRevokesCurrentTokenBeforeCreatingReplacement() {
        User user = mock(User.class);
        RefreshToken current = RefreshToken.builder()
                .id(1L)
                .user(user)
                .token("current-refresh-token")
                .expiresAt(LocalDateTime.now().plusDays(1))
                .build();

        when(refreshTokenRepository.findByTokenForUpdate("current-refresh-token"))
                .thenReturn(Optional.of(current));
        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RefreshToken replacement = refreshTokenService.rotate("current-refresh-token");

        assertNotNull(current.getRevokedAt());
        assertNotEquals("current-refresh-token", replacement.getToken());
        assertTrue(replacement.getExpiresAt().isAfter(LocalDateTime.now()));
        verify(refreshTokenRepository).findByTokenForUpdate("current-refresh-token");
        verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
    }

    @Test
    void rotationRejectsPreviouslyRevokedToken() {
        RefreshToken revoked = RefreshToken.builder()
                .id(2L)
                .token("revoked-refresh-token")
                .expiresAt(LocalDateTime.now().plusDays(1))
                .revokedAt(LocalDateTime.now().minusMinutes(1))
                .build();

        when(refreshTokenRepository.findByTokenForUpdate("revoked-refresh-token"))
                .thenReturn(Optional.of(revoked));

        assertThrows(BadRequestException.class,
                () -> refreshTokenService.rotate("revoked-refresh-token"));

        verify(refreshTokenRepository, never()).save(any(RefreshToken.class));
    }

    @Test
    void rotationRejectsExpiredToken() {
        RefreshToken expired = RefreshToken.builder()
                .id(3L)
                .token("expired-refresh-token")
                .expiresAt(LocalDateTime.now().minusMinutes(1))
                .build();

        when(refreshTokenRepository.findByTokenForUpdate("expired-refresh-token"))
                .thenReturn(Optional.of(expired));

        assertThrows(BadRequestException.class,
                () -> refreshTokenService.rotate("expired-refresh-token"));

        verify(refreshTokenRepository, never()).save(any(RefreshToken.class));
    }

    @Test
    void rotationRejectsMissingToken() {
        assertThrows(BadRequestException.class, () -> refreshTokenService.rotate(" "));
        verifyNoInteractions(refreshTokenRepository);
    }
}
