package com.truepay.wallet.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.truepay.wallet.dto.request.LoginRequest;
import com.truepay.wallet.dto.request.RegisterRequest;
import com.truepay.wallet.dto.response.ApiResponse;
import com.truepay.wallet.dto.response.AuthResponse;
import com.truepay.wallet.dto.response.Link;
import com.truepay.wallet.dto.response.RegistrationResponse;
import com.truepay.wallet.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication", description = "Authentication management APIs")
public class AuthController {

    private static final String BASE_URL = "/api/v1";
    
    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user", 
               description = "Creates a new user account with an initial wallet. User must verify email before logging in.")
    public ResponseEntity<ApiResponse<RegistrationResponse>> register(@Valid @RequestBody RegisterRequest request) {
        log.info("Registration request received for email: {}", request.getEmail());
        RegistrationResponse response = authService.register(request);
        
        ApiResponse<RegistrationResponse> apiResponse = ApiResponse.success(response.getMessage(), response)
                .addLink(Link.self(BASE_URL + "/auth/register", "POST"))
                .addLink("verify-email", BASE_URL + "/auth/verify-email", "GET")
                .addLink("resend-verification", BASE_URL + "/auth/resend-verification", "POST")
                .addLink("login", BASE_URL + "/auth/login", "POST");
        
        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }

    @PostMapping("/login")
    @Operation(summary = "Login user", 
               description = "Authenticates user with email and password, returns JWT token")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        log.info("Login request received for email: {}", request.getEmail());
        AuthResponse response = authService.login(request);
        
        ApiResponse<AuthResponse> apiResponse = ApiResponse.success("Login successful", response)
                .addLink(Link.self(BASE_URL + "/auth/login", "POST"))
                .addLink("account", BASE_URL + "/accounts/me")
                .addLink("wallets", BASE_URL + "/wallets");
        
        return ResponseEntity.ok(apiResponse);
    }



    @GetMapping("/verify-email")
    @Operation(summary = "Verify email address", 
               description = "Verifies user's email address using the token sent via email")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(@RequestParam String token) {
        log.info("Email verification request received with token: {}", token);
        authService.verifyEmail(token);
        
        ApiResponse<Void> apiResponse = ApiResponse.<Void>success("Email verified successfully. You can now log in.", null)
                .addLink(Link.self(BASE_URL + "/auth/verify-email"))
                .addLink("login", BASE_URL + "/auth/login", "POST");
        
        return ResponseEntity.ok(apiResponse);
    }

    @PostMapping("/resend-verification")
    @Operation(summary = "Resend verification email", 
               description = "Resends the verification email to the specified email address")
    public ResponseEntity<ApiResponse<Void>> resendVerificationEmail(
            @RequestParam @Email(message = "Invalid email format") String email) {
        log.info("Resend verification email request for: {}", email);
        authService.resendVerificationEmail(email);
        
        ApiResponse<Void> apiResponse = ApiResponse.<Void>success("Verification email sent successfully", null)
                .addLink(Link.self(BASE_URL + "/auth/resend-verification", "POST"))
                .addLink("verify-email", BASE_URL + "/auth/verify-email");
        
        return ResponseEntity.ok(apiResponse);
    }

    @PostMapping("/resend-verification/me")
    @Operation(summary = "Resend verification email for current user", 
               description = "Resends the verification email to the currently authenticated user")
    public ResponseEntity<ApiResponse<Void>> resendVerificationEmailForCurrentUser() {
        log.info("Resend verification email request for current user");
        authService.resendVerificationEmailForCurrentUser();
        
        ApiResponse<Void> apiResponse = ApiResponse.<Void>success("Verification email sent successfully", null)
                .addLink(Link.self(BASE_URL + "/auth/resend-verification/me", "POST"))
                .addLink("verify-email", BASE_URL + "/auth/verify-email");
        
        return ResponseEntity.ok(apiResponse);
    }
}
