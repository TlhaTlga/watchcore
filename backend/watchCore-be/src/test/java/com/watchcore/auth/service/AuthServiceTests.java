package com.watchcore.auth.service;

import com.watchcore.auth.dto.LoginRequest;
import com.watchcore.auth.dto.LoginResponse;
import com.watchcore.auth.dto.RefreshTokenRequest;
import com.watchcore.auth.dto.ResetPasswordRequest;
import com.watchcore.auth.entity.PasswordResetToken;
import com.watchcore.auth.entity.RefreshToken;
import com.watchcore.auth.repository.EmailVerificationTokenRepository;
import com.watchcore.auth.repository.PasswordResetTokenRepository;
import com.watchcore.auth.repository.RefreshTokenRepository;
import com.watchcore.notification.service.EmailService;
import com.watchcore.security.jwt.JwtService;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AuthServiceTests {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);
    private final EmailVerificationTokenRepository verificationTokenRepository = mock(EmailVerificationTokenRepository.class);
    private final PasswordResetTokenRepository passwordResetTokenRepository = mock(PasswordResetTokenRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final JwtService jwtService = mock(JwtService.class);
    private final AuthTokenService authTokenService = new AuthTokenService();
    private final EmailService emailService = mock(EmailService.class);
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository,
                refreshTokenRepository,
                verificationTokenRepository,
                passwordResetTokenRepository,
                passwordEncoder,
                jwtService,
                authTokenService,
                emailService
        );
        ReflectionTestUtils.setField(authService, "refreshTokenDays", 30L);
        ReflectionTestUtils.setField(authService, "emailVerificationHours", 24L);
        ReflectionTestUtils.setField(authService, "passwordResetMinutes", 30L);
        ReflectionTestUtils.setField(authService, "frontendUrl", "http://localhost:5173");
    }

    @Test
    void loginCreatesHashedRefreshTokenAndAccessToken() {
        User user = enabledUser();
        LoginRequest request = new LoginRequest();
        request.setEmail(" OWNER@EXAMPLE.COM ");
        request.setPassword("password123");

        when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", user.getPassword())).thenReturn(true);
        when(jwtService.generateToken(user.getEmail())).thenReturn("access-token");
        when(jwtService.getExpirationMs()).thenReturn(3_600_000L);

        LoginResponse response = authService.login(request);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getRefreshToken()).isNotBlank();
        assertThat(captor.getValue().getToken()).isEqualTo(authTokenService.hash(response.getRefreshToken()));
        assertThat(captor.getValue().getToken()).isNotEqualTo(response.getRefreshToken());
        assertThat(user.getLastLoginAt()).isNotNull();
    }

    @Test
    void refreshRotatesTheExistingToken() {
        User user = enabledUser();
        String rawToken = "existing-refresh-token";
        RefreshToken currentToken = RefreshToken.builder()
                .user(user)
                .token(authTokenService.hash(rawToken))
                .expireAt(LocalDateTime.now().plusDays(1))
                .revoked(false)
                .build();
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken(rawToken);

        when(refreshTokenRepository.findByTokenAndRevokedFalse(authTokenService.hash(rawToken)))
                .thenReturn(Optional.of(currentToken));
        when(jwtService.generateToken(user.getEmail())).thenReturn("new-access-token");
        when(jwtService.getExpirationMs()).thenReturn(3_600_000L);

        LoginResponse response = authService.refresh(request);

        assertThat(currentToken.getRevoked()).isTrue();
        assertThat(response.getAccessToken()).isEqualTo("new-access-token");
        assertThat(response.getRefreshToken()).isNotEqualTo(rawToken);
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void resetPasswordInvalidatesExistingSessions() {
        User user = enabledUser();
        String rawToken = "password-reset-token";
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .user(user)
                .token(authTokenService.hash(rawToken))
                .expireAt(LocalDateTime.now().plusMinutes(10))
                .used(false)
                .build();
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setToken(rawToken);
        request.setPassword("new-password");

        when(passwordResetTokenRepository.findByTokenAndUsedFalse(authTokenService.hash(rawToken)))
                .thenReturn(Optional.of(resetToken));
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-new-password");

        authService.resetPassword(request);

        assertThat(user.getPassword()).isEqualTo("encoded-new-password");
        assertThat(resetToken.getUsed()).isTrue();
        verify(refreshTokenRepository).deleteAllByUser(user);
    }

    private User enabledUser() {
        return User.builder()
                .email("owner@example.com")
                .password("encoded-password")
                .enabled(true)
                .emailVerified(false)
                .build();
    }
}
