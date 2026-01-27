package com.truepay.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class LoggingFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(LoggingFilter.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String requestId = UUID.randomUUID().toString();
        MDC.put("requestId", requestId);

        // Cache request body for logging
        return DataBufferUtils.join(exchange.getRequest().getBody())
                .flatMap(dataBuffer -> {
                    byte[] bodyBytes = new byte[dataBuffer.readableByteCount()];
                    dataBuffer.read(bodyBytes);
                    DataBufferUtils.release(dataBuffer);

                    String requestBody = new String(bodyBytes, StandardCharsets.UTF_8);

                    // Log incoming request
                    logRequest(exchange, requestBody);

                    // Create a new request with cached body
                    ServerHttpRequest mutatedRequest = new ServerHttpRequestDecorator(exchange.getRequest()) {
                        @Override
                        public Flux<DataBuffer> getBody() {
                            return Flux.just(exchange.getResponse().bufferFactory().wrap(bodyBytes));
                        }
                    };

                    ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();

                    long startTime = System.currentTimeMillis();

                    return chain.filter(mutatedExchange)
                            .doOnSuccess(aVoid -> {
                                long duration = System.currentTimeMillis() - startTime;
                                MDC.put("duration", String.valueOf(duration));
                                logResponse(exchange);
                                MDC.clear();
                            })
                            .doOnError(throwable -> {
                                long duration = System.currentTimeMillis() - startTime;
                                MDC.put("duration", String.valueOf(duration));
                                MDC.put("error", throwable.getMessage());
                                logResponse(exchange);
                                MDC.clear();
                            });
                });
    }

    private void logRequest(ServerWebExchange exchange, String body) {
        Map<String, Object> logData = new HashMap<>();
        logData.put("type", "request");
        logData.put("method", exchange.getRequest().getMethod().name());
        logData.put("uri", exchange.getRequest().getURI().toString());
        logData.put("path", exchange.getRequest().getPath().value());
        logData.put("queryParams", exchange.getRequest().getQueryParams());
        logData.put("headers", getSafeHeaders(exchange.getRequest().getHeaders()));
        logData.put("remoteAddress", exchange.getRequest().getRemoteAddress());
        if (!body.isEmpty()) {
            logData.put("body", body);
        }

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

    @Override
    public int getOrder() {
        return -1;
    }
}