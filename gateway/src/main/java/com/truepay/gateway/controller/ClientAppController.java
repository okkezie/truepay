package com.truepay.gateway.controller;

import com.truepay.gateway.dto.request.CreateClientAppRequest;
import com.truepay.gateway.dto.request.UpdateClientAppRequest;
import com.truepay.gateway.dto.response.ApiResponse;
import com.truepay.gateway.dto.response.ClientAppResponse;
import com.truepay.gateway.entity.ClientApp;
import com.truepay.gateway.security.JwtService;
import com.truepay.gateway.service.ClientAppService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/developer/client-apps")
@RequiredArgsConstructor
public class ClientAppController {

    private final ClientAppService clientAppService;
    private final JwtService jwtService;
    private final ModelMapper modelMapper;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ClientAppResponse>>> getClientApps(@RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader) {
        String username = extractUsername(authHeader);
        List<ClientApp> clientApps = clientAppService.getClientAppsByUsername(username);
        List<ClientAppResponse> responses = clientApps.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success(responses));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ClientAppResponse>> createClientApp(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @Valid @RequestBody CreateClientAppRequest request) {
        String username = extractUsername(authHeader);
        ClientApp clientApp = modelMapper.map(request, ClientApp.class);
        clientApp.setUsername(username);
        ClientApp saved = clientAppService.createClientApp(clientApp);
        ClientAppResponse response = convertToResponse(saved);
        return ResponseEntity.ok(ApiResponse.success("Client app created successfully", response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ClientAppResponse>> updateClientApp(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateClientAppRequest request) {
        String username = extractUsername(authHeader);
        ClientApp existing = clientAppService.getClientAppById(id)
                .filter(app -> app.getUsername().equals(username))
                .orElseThrow(() -> new RuntimeException("Client app not found"));
        modelMapper.map(request, existing);
        ClientApp updated = clientAppService.updateClientApp(existing);
        ClientAppResponse response = convertToResponse(updated);
        return ResponseEntity.ok(ApiResponse.success("Client app updated successfully", response));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<String>> deleteClientApp(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @PathVariable UUID id) {
        String username = extractUsername(authHeader);
        ClientApp existing = clientAppService.getClientAppById(id)
                .filter(app -> app.getUsername().equals(username))
                .orElseThrow(() -> new RuntimeException("Client app not found"));
        clientAppService.deleteClientApp(id);
        return ResponseEntity.ok(ApiResponse.success("Client app deleted successfully"));
    }

    private String extractUsername(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return jwtService.extractUsername(token);
        }
        throw new RuntimeException("Invalid authorization header");
    }

    private ClientAppResponse convertToResponse(ClientApp clientApp) {
        return modelMapper.map(clientApp, ClientAppResponse.class);
    }
}