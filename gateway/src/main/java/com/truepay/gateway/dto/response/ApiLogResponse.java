package com.truepay.gateway.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class ApiLogResponse {

    private UUID id;

    private String requestMethod;

    private String requestUri;

    private String requestPath;

    private String queryParams;

    private String requestHeaders;

    private Integer responseStatus;

    private String responseHeaders;

    private Long duration;

    private String username;

    private String clientAppSecret;

    private String errorMessage;

    private LocalDateTime timestamp;
}