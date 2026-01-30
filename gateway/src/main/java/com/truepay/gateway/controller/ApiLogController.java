package com.truepay.gateway.controller;

import com.truepay.gateway.dto.request.ApiLogFilterRequest;
import com.truepay.gateway.dto.response.ApiLogResponse;
import com.truepay.gateway.dto.response.PagedResponse;
import com.truepay.gateway.entity.ApiLog;
import com.truepay.gateway.security.JwtService;
import com.truepay.gateway.service.ApiLogService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/developer/logs")
@RequiredArgsConstructor
public class ApiLogController {

    private final ApiLogService apiLogService;
    private final JwtService jwtService;
    private final ModelMapper modelMapper;

    @GetMapping
    public ResponseEntity<PagedResponse<ApiLogResponse>> getLogs(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
            @ModelAttribute ApiLogFilterRequest filter) {
        String username = extractUsername(authHeader);
        Pageable pageable = PageRequest.of(filter.getPage(), filter.getSize());
        Page<ApiLog> logs;
        if (filter.getStartDate() != null && filter.getEndDate() != null) {
            logs = apiLogService.getLogsByUsernameAndDateRange(username, filter.getStartDate(), filter.getEndDate(), pageable);
        } else {
            logs = apiLogService.getLogsByUsername(username, pageable);
        }
        Page<ApiLogResponse> responsePage = logs.map(this::convertToResponse);
        PagedResponse<ApiLogResponse> response = PagedResponse.of(responsePage, "/api/v1/developer/logs");
        return ResponseEntity.ok(response);
    }

    private String extractUsername(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return jwtService.extractUsername(token);
        }
        throw new RuntimeException("Invalid authorization header");
    }

    private ApiLogResponse convertToResponse(ApiLog apiLog) {
        return modelMapper.map(apiLog, ApiLogResponse.class);
    }
}