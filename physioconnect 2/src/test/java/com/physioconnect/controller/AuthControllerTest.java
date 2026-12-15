package com.physioconnect.controller;

import com.physioconnect.dto.LoginRequest;
import com.physioconnect.entity.RefreshToken;
import com.physioconnect.entity.User;
import com.physioconnect.entity.enums.Role;
import com.physioconnect.security.JwtService;
import com.physioconnect.service.AuthService;
import com.physioconnect.service.JwtRevocationService;
import com.physioconnect.service.RefreshTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthControllerTest {

    @Test
    void productionRefreshCookieIncludesSecureAttribute() {
        AuthController controller = controller(true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.login(new LoginRequest("patient@example.com", "password123"), response);

        String cookie = response.getHeader("Set-Cookie");
        assertTrue(cookie.contains("Secure"));
        assertTrue(cookie.contains("HttpOnly"));
        assertTrue(cookie.contains("SameSite=Strict"));
        assertTrue(cookie.contains("Path=/api/v1/auth"));
    }

    @Test
    void localDevelopmentRefreshCookieCanUsePlainHttp() {
        AuthController controller = controller(false);
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.login(new LoginRequest("patient@example.com", "password123"), response);

        String cookie = response.getHeader("Set-Cookie");
        assertTrue(!cookie.contains("; Secure"));
        assertTrue(cookie.contains("HttpOnly"));
        assertTrue(cookie.contains("SameSite=Strict"));
    }

    private AuthController controller(boolean secureCookie) {
        AuthService authService = mock(AuthService.class);
        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
        JwtService jwtService = mock(JwtService.class);
        RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);
        JwtRevocationService jwtRevocationService = mock(JwtRevocationService.class);

        User user = User.builder()
                .id(42L)
                .fullName("Test Patient")
                .email("patient@example.com")
                .passwordHash("encoded")
                .role(Role.PATIENT)
                .isActive(true)
                .isEmailVerified(true)
                .build();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(mock(org.springframework.security.core.Authentication.class));
        when(authService.getByEmail("patient@example.com")).thenReturn(user);
        when(jwtService.generateAccessToken(user)).thenReturn("access-token");
        when(refreshTokenService.createRefreshToken(user))
                .thenReturn(RefreshToken.builder().token("refresh-token").user(user).build());

        return new AuthController(
                authService, authenticationManager, jwtService,
                refreshTokenService, jwtRevocationService, secureCookie
        );
    }
}
