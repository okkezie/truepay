package com.truepay.wallet.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.truepay.wallet.dto.request.LoginRequest;
import com.truepay.wallet.dto.request.RegisterRequest;
import com.truepay.wallet.dto.response.AuthResponse;
import com.truepay.wallet.dto.response.RegistrationResponse;
import com.truepay.wallet.dto.response.UserResponse;
import com.truepay.wallet.enums.Currency;
import com.truepay.wallet.enums.Role;
import com.truepay.wallet.exception.InvalidOperationException;
import com.truepay.wallet.exception.UnauthorizedException;
import com.truepay.wallet.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

import com.truepay.wallet.WalletServiceApplication;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = WalletServiceApplication.class, webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class AuthControllerTest {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void register_shouldReturn201_withoutToken() throws Exception {
        // Given
        RegisterRequest request = RegisterRequest.builder()
                .email("test@example.com")
                .password("password123")
                .firstName("John")
                .lastName("Doe")
                .initialWalletCurrency(Currency.USD)
                .build();

        RegistrationResponse registrationResponse = RegistrationResponse.builder()
                .accountId(UUID.randomUUID())
                .user(UserResponse.builder()
                        .id(UUID.randomUUID())
                        .email("test@example.com")
                        .firstName("John")
                        .lastName("Doe")
                        .role(Role.USER)
                        .emailVerified(false)
                        .build())
                .message("Registration successful. Please verify your email before logging in.")
                .build();

        when(authService.register(any(RegisterRequest.class))).thenReturn(registrationResponse);

        // When/Then
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accountId").exists())
                .andExpect(jsonPath("$.data.user.emailVerified").value(false))
                .andExpect(jsonPath("$.data.message").value("Registration successful. Please verify your email before logging in."))
                // No access token in registration response
                .andExpect(jsonPath("$.data.accessToken").doesNotExist());
    }

    @Test
    void register_shouldReturn400_whenEmailInvalid() throws Exception {
        // Given
        RegisterRequest request = RegisterRequest.builder()
                .email("invalid-email")
                .password("password123")
                .firstName("John")
                .lastName("Doe")
                .initialWalletCurrency(Currency.USD)
                .build();

        // When/Then
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    void register_shouldReturn400_whenPasswordTooShort() throws Exception {
        // Given
        RegisterRequest request = RegisterRequest.builder()
                .email("test@example.com")
                .password("short")
                .firstName("John")
                .lastName("Doe")
                .initialWalletCurrency(Currency.USD)
                .build();

        // When/Then
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"));
    }

    @Test
    void login_shouldReturn200_whenEmailIsVerified() throws Exception {
        // Given
        LoginRequest request = LoginRequest.builder()
                .email("test@example.com")
                .password("password123")
                .build();

        AuthResponse authResponse = AuthResponse.builder()
                .accessToken("jwt-token")
                .tokenType("Bearer")
                .expiresIn(86400000L)
                .accountId(UUID.randomUUID())
                .user(UserResponse.builder()
                        .emailVerified(true)
                        .build())
                .build();

        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse);

        // When/Then
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("jwt-token"))
                .andExpect(jsonPath("$.data.accountId").exists());
    }

    @Test
    void login_shouldReturn401_whenEmailIsNotVerified() throws Exception {
        // Given
        LoginRequest request = LoginRequest.builder()
                .email("test@example.com")
                .password("password123")
                .build();

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new UnauthorizedException("Email not verified. Please verify your email before logging in."));

        // When/Then
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email not verified. Please verify your email before logging in."));
    }

    @Test
    void login_shouldReturn400_whenEmailMissing() throws Exception {
        // Given
        LoginRequest request = LoginRequest.builder()
                .password("password123")
                .build();

        // When/Then
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void verifyEmail_shouldReturn200_whenTokenIsValid() throws Exception {
        // Given
        doNothing().when(authService).verifyEmail(anyString());

        // When/Then
        mockMvc.perform(get("/api/v1/auth/verify-email")
                        .param("token", "valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Email verified successfully. You can now log in."));
    }

    @Test
    void verifyEmail_shouldReturn400_whenTokenIsInvalid() throws Exception {
        // Given
        doThrow(new InvalidOperationException("Invalid verification token"))
                .when(authService).verifyEmail(anyString());

        // When/Then
        mockMvc.perform(get("/api/v1/auth/verify-email")
                        .param("token", "invalid-token"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Operation"))
                .andExpect(jsonPath("$.message").value("Invalid verification token"));
    }

    @Test
    void resendVerification_shouldReturn200_whenEmailIsValid() throws Exception {
        // Given
        doNothing().when(authService).resendVerificationEmail(anyString());

        // When/Then
        mockMvc.perform(post("/api/v1/auth/resend-verification")
                        .param("email", "test@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Verification email sent successfully"));
    }
}
