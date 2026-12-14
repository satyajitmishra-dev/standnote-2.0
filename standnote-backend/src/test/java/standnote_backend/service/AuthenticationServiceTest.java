package standnote_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import standnote_backend.dtos.auth.AuthResponseDto;
import standnote_backend.dtos.auth.TokenRefreshRequestDto;
import standnote_backend.dtos.auth.UserLoginRequestDto;
import standnote_backend.dtos.auth.UserRegisterRequestDto;
import standnote_backend.dtos.auth.UserResponseDto;
import standnote_backend.entity.user.User;
import standnote_backend.entity.user.UserStatus;
import standnote_backend.exception.ApiException;
import standnote_backend.repository.UserRepository;
import standnote_backend.email.config.EmailProperties;
import standnote_backend.verification.dto.RegisterVerificationResponseDto;
import standnote_backend.verification.service.EmailVerificationService;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private EmailVerificationService emailVerificationService;

    @Mock
    private EmailProperties emailProperties;

    @InjectMocks
    private AuthenticationService authenticationService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(UUID.randomUUID())
                .fullName("Alice Architect")
                .email("alice@standnote.tech")
                .passwordHash("bcrypt-hashed-password")
                .status(UserStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("Should register new user with hashed password and normalized email")
    void shouldRegisterNewUser() {
        UserRegisterRequestDto request = UserRegisterRequestDto.builder()
                .fullName("  Alice Architect  ")
                .email("  ALICE@standnote.tech  ")
                .password("SecureP@ss123")
                .build();

        when(userRepository.existsByEmail("alice@standnote.tech")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("alice@standnote.tech")).thenReturn(false);
        when(passwordEncoder.encode("SecureP@ss123")).thenReturn("bcrypt-hashed-password");
        when(userRepository.saveAndFlush(any(User.class))).thenReturn(testUser);
        when(emailVerificationService.issueChallengeAndQueueEmail(any(User.class))).thenReturn(
                new EmailVerificationService.IssuedChallenge(UUID.randomUUID(), "PENDING"));
        when(emailProperties.getVerification()).thenReturn(new EmailProperties.Verification());

        RegisterVerificationResponseDto response = authenticationService.register(request);

        assertNotNull(response);
        assertTrue(response.isSuccess());
        assertNotNull(response.getData());
        assertEquals("alice@standnote.tech", response.getData().getEmail());
        assertFalse(response.getData().isEmailVerified());
        assertTrue(response.getData().isVerificationRequired());

        verify(passwordEncoder).encode("SecureP@ss123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Should reject registration if email is already taken")
    void shouldRejectDuplicateEmail() {
        UserRegisterRequestDto request = UserRegisterRequestDto.builder()
                .fullName("Alice Duplicate")
                .email("alice@standnote.tech")
                .password("Password123")
                .build();

        when(userRepository.existsByEmail("alice@standnote.tech")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () ->
                authenticationService.register(request)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should successfully authenticate user and return access + refresh tokens")
    void shouldLoginSuccessfully() {
        UserLoginRequestDto request = UserLoginRequestDto.builder()
                .email("alice@standnote.tech")
                .password("SecureP@ss123")
                .build();

        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(userRepository.findByEmail("alice@standnote.tech")).thenReturn(Optional.of(testUser));
        when(jwtService.generateAccessToken(testUser)).thenReturn("sample.jwt.access-token");
        when(refreshTokenService.createRefreshToken(testUser)).thenReturn("raw-refresh-token-xyz");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        AuthResponseDto response = authenticationService.login(request);

        assertNotNull(response);
        assertEquals("sample.jwt.access-token", response.getAccessToken());
        assertEquals("raw-refresh-token-xyz", response.getRefreshToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(900L, response.getExpiresIn());
        assertEquals(testUser.getId(), response.getUser().getId());
    }

    @Test
    @DisplayName("Should reject login with invalid credentials using generic error")
    void shouldRejectInvalidCredentials() {
        UserLoginRequestDto request = UserLoginRequestDto.builder()
                .email("alice@standnote.tech")
                .password("WrongPassword")
                .build();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        ApiException ex = assertThrows(ApiException.class, () ->
                authenticationService.login(request)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        assertEquals("Invalid email or password", ex.getMessage());
    }

    @Test
    @DisplayName("Should reject login for non-active account")
    void shouldRejectInactiveAccount() {
        testUser.setStatus(UserStatus.SUSPENDED);

        UserLoginRequestDto request = UserLoginRequestDto.builder()
                .email("alice@standnote.tech")
                .password("SecureP@ss123")
                .build();

        Authentication auth = mock(Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(userRepository.findByEmail("alice@standnote.tech")).thenReturn(Optional.of(testUser));

        ApiException ex = assertThrows(ApiException.class, () ->
                authenticationService.login(request)
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    @DisplayName("Should rotate refresh token and issue new access token")
    void shouldRefreshTokenSuccessfully() {
        TokenRefreshRequestDto request = new TokenRefreshRequestDto("valid-refresh-token");
        RefreshTokenService.TokenRotationResult rotationResult =
                new RefreshTokenService.TokenRotationResult("new-raw-refresh-token", testUser);

        when(refreshTokenService.rotateRefreshToken("valid-refresh-token")).thenReturn(rotationResult);
        when(jwtService.generateAccessToken(testUser)).thenReturn("new.access.token");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        AuthResponseDto response = authenticationService.refreshToken(request);

        assertNotNull(response);
        assertEquals("new.access.token", response.getAccessToken());
        assertEquals("new-raw-refresh-token", response.getRefreshToken());
        assertEquals(testUser.getId(), response.getUser().getId());
    }

    @Test
    @DisplayName("Should successfully retrieve current user profile")
    void shouldGetCurrentUserProfile() {
        when(userRepository.findById(testUser.getId())).thenReturn(Optional.of(testUser));

        UserResponseDto response = authenticationService.getCurrentUser(testUser.getId());

        assertNotNull(response);
        assertEquals(testUser.getId(), response.getId());
        assertEquals(testUser.getEmail(), response.getEmail());
    }
}

