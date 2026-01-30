package com.truepay.gateway.controller;

import com.truepay.gateway.dto.request.ClientAuthRequest;
import com.truepay.gateway.dto.response.ApiResponse;
import com.truepay.gateway.dto.response.ClientAuthResponse;
import com.truepay.gateway.entity.ClientApp;
import com.truepay.gateway.security.JwtService;
import com.truepay.gateway.service.ClientAppService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/developer/auth")
@RequiredArgsConstructor
public class ClientAuthController {

    private final ClientAppService clientAppService;
    private final JwtService jwtService;

    @PostMapping("/client")
    public ResponseEntity<ApiResponse<ClientAuthResponse>> authenticateClient(@Valid @RequestBody ClientAuthRequest request) {
        ClientApp clientApp = clientAppService.getClientAppBySecret(request.getClientSecret())
                .orElseThrow(() -> new RuntimeException("Invalid client secret"));

        String token = jwtService.generateToken(clientApp.getUsername());

        ClientAuthResponse response = new ClientAuthResponse(token);
        return ResponseEntity.ok(ApiResponse.success("Authentication successful", response));
    }
}