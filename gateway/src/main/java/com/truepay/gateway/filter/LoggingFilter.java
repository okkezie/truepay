package com.truepay.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.truepay.gateway.entity.ApiLog;
import com.truepay.gateway.service.ApiLogService;
import com.truepay.gateway.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class LoggingFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(LoggingFilter.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final ApiLogService apiLogService;
    private final JwtService jwtService;

    public LoggingFilter(ApiLogService apiLogService, JwtService jwtService) {
        this.apiLogService = apiLogService;
        this.jwtService = jwtService;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String requestId = UUID.randomUUID().toString();
        MDC.put("requestId", requestId);

        // Log incoming request
        logRequest(exchange);

        long startTime = System.currentTimeMillis();
        ApiLog apiLog = createApiLog(exchange);

        return chain.filter(exchange)
                .doOnSuccess(aVoid -> {
                    long duration = System.currentTimeMillis() - startTime;
                    MDC.put("duration", String.valueOf(duration));
                    logResponse(exchange);
                    completeApiLog(apiLog, exchange, duration, null);
                    apiLogService.saveLog(apiLog);
                    MDC.clear();
                })
                .doOnError(throwable -> {
                    long duration = System.currentTimeMillis() - startTime;
                    MDC.put("duration", String.valueOf(duration));
                    MDC.put("error", throwable.getMessage());
                    logResponse(exchange);
                    completeApiLog(apiLog, exchange, duration, throwable.getMessage());
                    apiLogService.saveLog(apiLog);
                    MDC.clear();
                });
    }

    private ApiLog createApiLog(ServerWebExchange exchange) {
        ApiLog apiLog = new ApiLog();
        apiLog.setTimestamp(LocalDateTime.now());
        apiLog.setRequestMethod(exchange.getRequest().getMethod().name());
        apiLog.setRequestUri(exchange.getRequest().getURI().toString());
        apiLog.setRequestPath(exchange.getRequest().getPath().value());
        apiLog.setQueryParams(exchange.getRequest().getQueryParams().toString());
        apiLog.setRequestHeaders(getSafeHeadersAsString(exchange.getRequest().getHeaders()));

        // Extract username from JWT if present
        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                String username = jwtService.extractUsername(token);
                apiLog.setUsername(username);
            } catch (Exception e) {
                // Invalid token, ignore
            }
        }

        return apiLog;
    }

    private void completeApiLog(ApiLog apiLog, ServerWebExchange exchange, long duration, String error) {
        apiLog.setDuration(duration);
        apiLog.setResponseStatus(exchange.getResponse().getStatusCode() != null ? exchange.getResponse().getStatusCode().value() : null);
        apiLog.setResponseHeaders(getSafeHeadersAsString(exchange.getResponse().getHeaders()));
        apiLog.setErrorMessage(error);
    }

    private void logRequest(ServerWebExchange exchange) {
        Map<String, Object> logData = new HashMap<>();
        logData.put("type", "request");
        logData.put("method", exchange.getRequest().getMethod().name());
        logData.put("uri", exchange.getRequest().getURI().toString());
        logData.put("path", exchange.getRequest().getPath().value());
        logData.put("queryParams", exchange.getRequest().getQueryParams());
        logData.put("headers", getSafeHeaders(exchange.getRequest().getHeaders()));
        logData.put("remoteAddress", exchange.getRequest().getRemoteAddress());

        try {
            log.info(objectMapper.writeValueAsString(logData));
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize request log", e);
        }
    }

    private void logResponse(ServerWebExchange exchange) {
        Map<String, Object> logData = new HashMap<>();
        logData.put("type", "response");
        logData.put("method", exchange.getRequest().getMethod().name());
        logData.put("uri", exchange.getRequest().getURI().toString());
        logData.put("status", exchange.getResponse().getStatusCode() != null ? exchange.getResponse().getStatusCode().value() : null);
        logData.put("headers", getSafeHeaders(exchange.getResponse().getHeaders()));

        try {
            log.info(objectMapper.writeValueAsString(logData));
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize response log", e);
        }
    }

    private Map<String, String> getSafeHeaders(HttpHeaders headers) {
        Map<String, String> safeHeaders = new HashMap<>();
        headers.forEach((key, values) -> {
            // Skip sensitive headers like Authorization
            if (!key.equalsIgnoreCase("authorization") && !key.equalsIgnoreCase("cookie")) {
                safeHeaders.put(key, String.join(", ", values));
            }
        });
        return safeHeaders;
    }

    private String getSafeHeadersAsString(HttpHeaders headers) {
        Map<String, String> safeHeaders = getSafeHeaders(headers);
        try {
            return objectMapper.writeValueAsString(safeHeaders);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    @Override
    public int getOrder() {
        return -1;
    }
}