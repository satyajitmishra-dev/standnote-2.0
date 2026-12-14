package standnote_backend.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import standnote_backend.dtos.auth.AuthResponseDto;
import standnote_backend.dtos.auth.UserResponseDto;
import standnote_backend.entity.user.User;
import standnote_backend.entity.user.UserStatus;
import standnote_backend.service.AuthenticationService;
import standnote_backend.service.JwtService;
import standnote_backend.verification.dto.RegisterVerificationResponseDto;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthenticationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationService authenticationService;

    @Autowired
    private JwtService jwtService;

    @Test
    @DisplayName("POST /api/v1/auth/register - Should return 201 Created with valid request")
    void shouldRegisterSuccessfully() throws Exception {
        UUID challengeId = UUID.randomUUID();
        RegisterVerificationResponseDto registerDto = RegisterVerificationResponseDto.builder()
                .success(true)
                .message("Account created. Please verify your email address.")
                .data(RegisterVerificationResponseDto.RegisterData.builder()
                        .email("test.user@standnote.tech")
                        .emailVerified(false)
                        .verificationRequired(true)
                        .verificationChallengeId(challengeId)
                        .emailStatus("PENDING")
                        .resendAvailableInSeconds(60)
                        .build())
                .build();

        when(authenticationService.register(any())).thenReturn(registerDto);

        String jsonRequest = """
                {
                    "fullName": "Test User",
                    "email": "test.user@standnote.tech",
                    "password": "Password123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("test.user@standnote.tech"))
                .andExpect(jsonPath("$.data.verificationChallengeId").value(challengeId.toString()))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/v1/auth/register - Should return 400 Bad Request on invalid input")
    void shouldFailValidationOnBlankInput() throws Exception {
        String invalidJson = """
                {
                    "fullName": "",
                    "email": "invalid-email",
                    "password": "123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    @DisplayName("POST /api/v1/auth/login - Should return 200 OK with JWT and refresh token")
    void shouldLoginSuccessfully() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponseDto authResponse = AuthResponseDto.builder()
                .accessToken("mock.jwt.token")
                .refreshToken("mock-refresh-token")
                .tokenType("Bearer")
                .expiresIn(900)
                .user(UserResponseDto.builder().id(userId).email("login@standnote.tech").build())
                .build();

        when(authenticationService.login(any())).thenReturn(authResponse);

        String jsonRequest = """
                {
                    "email": "login@standnote.tech",
                    "password": "ValidPassword123"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("mock.jwt.token"))
                .andExpect(jsonPath("$.refreshToken").value("mock-refresh-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    @DisplayName("GET /api/v1/auth/me - Should return 401 Unauthorized without JWT")
    void shouldRejectUnauthenticatedProfileRequest() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    @DisplayName("GET /api/v1/auth/me - Should return 200 OK with valid JWT authentication")
    void shouldReturnProfileWithValidJwt() throws Exception {
        UUID userId = UUID.randomUUID();
        UserResponseDto userDto = UserResponseDto.builder()
                .id(userId)
                .fullName("Authenticated User")
                .email("auth.user@standnote.tech")
                .status("ACTIVE")
                .createdAt(OffsetDateTime.now())
                .build();

        when(authenticationService.getCurrentUser(userId)).thenReturn(userDto);

        mockMvc.perform(get("/api/v1/auth/me")
                        .with(jwt().jwt(builder -> builder.subject(userId.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.fullName").value("Authenticated User"))
                .andExpect(jsonPath("$.email").value("auth.user@standnote.tech"));
    }
}
