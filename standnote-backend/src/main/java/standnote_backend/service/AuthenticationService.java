package standnote_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import standnote_backend.dtos.auth.AuthResponseDto;
import standnote_backend.dtos.auth.TokenRefreshRequestDto;
import standnote_backend.dtos.auth.UserLoginRequestDto;
import standnote_backend.dtos.auth.UserRegisterRequestDto;
import standnote_backend.dtos.auth.UserResponseDto;
import standnote_backend.entity.user.User;
import standnote_backend.entity.user.UserStatus;
import standnote_backend.exception.ApiException;
import standnote_backend.exception.EmailAlreadyExistsException;
import standnote_backend.repository.UserRepository;
import standnote_backend.verification.dto.RegisterVerificationResponseDto;
import standnote_backend.verification.service.EmailVerificationService;

import java.time.OffsetDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final EmailVerificationService emailVerificationService;
    private final standnote_backend.email.config.EmailProperties emailProperties;

    /**
     * Registers a new user account with normalized email, hashed password, and default active status.
     * Rejects duplicate registrations before persistence and catches concurrent uniqueness collisions safely.
     */
    @Transactional
    public RegisterVerificationResponseDto register(UserRegisterRequestDto request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail) || userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EmailAlreadyExistsException("An account with this email already exists. Please log in or use another email.");
        }

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .status(UserStatus.PENDING)
                .emailVerified(false)
                .createdAt(OffsetDateTime.now())
                .build();

        try {
            User savedUser = userRepository.saveAndFlush(user);
            var issued = emailVerificationService.issueChallengeAndQueueEmail(savedUser);
            log.info("Registered unverified user account: {}", savedUser.getId());

            return RegisterVerificationResponseDto.builder()
                    .success(true)
                    .message("Your account has been created. Please verify your email address.")
                    .data(RegisterVerificationResponseDto.RegisterData.builder()
                            .email(savedUser.getEmail())
                            .emailVerified(false)
                            .verificationRequired(true)
                            .verificationChallengeId(issued.challengeId())
                            .emailStatus(issued.emailDeliveryStatus())
                            .resendAvailableInSeconds(emailProperties.getVerification().getResendCooldownSeconds())
                            .build())
                    .build();
        } catch (DataIntegrityViolationException ex) {
            log.warn("Database unique constraint violation during registration for email: {}", normalizedEmail);
            throw new EmailAlreadyExistsException("An account with this email already exists. Please log in or use another email.");
        }
    }

    /**
     * Authenticates credentials via Spring Security and returns access and refresh tokens.
     */
    @Transactional
    public AuthResponseDto login(UserLoginRequestDto request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
            );

            if (!authentication.isAuthenticated()) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
            }
        } catch (BadCredentialsException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!user.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Please verify your email address before signing in.");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_NOT_ACTIVE", "Account is not active");
        }

        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = refreshTokenService.createRefreshToken(user);

        return AuthResponseDto.builder()
                .accessToken(accessToken)
                .refreshToken(rawRefreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessTokenExpirationSeconds())
                .user(UserResponseDto.from(user))
                .build();
    }

    /**
     * Rotates a refresh token and generates a new access token.
     */
    @Transactional
    public AuthResponseDto refreshToken(TokenRefreshRequestDto request) {
        RefreshTokenService.TokenRotationResult result = refreshTokenService.rotateRefreshToken(request.getRefreshToken());
        User user = result.user();

        String newAccessToken = jwtService.generateAccessToken(user);

        return AuthResponseDto.builder()
                .accessToken(newAccessToken)
                .refreshToken(result.rawRefreshToken())
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessTokenExpirationSeconds())
                .user(UserResponseDto.from(user))
                .build();
    }

    /**
     * Revokes the provided refresh token.
     */
    @Transactional
    public void logout(TokenRefreshRequestDto request) {
        refreshTokenService.revokeRefreshToken(request.getRefreshToken());
    }

    /**
     * Retrieves the safe profile DTO for the currently authenticated user.
     */
    @Transactional(readOnly = true)
    public UserResponseDto getCurrentUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return UserResponseDto.from(user);
    }
}

