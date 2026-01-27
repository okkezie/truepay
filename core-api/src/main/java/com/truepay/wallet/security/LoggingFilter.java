package com.truepay.wallet.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
@Slf4j
public class LoggingFilter extends OncePerRequestFilter {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String requestId = UUID.randomUUID().toString();
        MDC.put("requestId", requestId);

        ContentCachingRequestWrapper requestWrapper = new ContentCachingRequestWrapper(request, 1024 * 1024); // 1MB buffer
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);

        long startTime = System.currentTimeMillis();

        try {
            filterChain.doFilter(requestWrapper, responseWrapper);

            long duration = System.currentTimeMillis() - startTime;
            MDC.put("duration", String.valueOf(duration));

            logRequest(requestWrapper);
            logResponse(responseWrapper);
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            MDC.put("duration", String.valueOf(duration));
            MDC.put("error", e.getMessage());
            logRequest(requestWrapper);
            logResponse(responseWrapper);
            throw e;
        } finally {
            responseWrapper.copyBodyToResponse();
            MDC.clear();
        }
    }

    private void logRequest(ContentCachingRequestWrapper request) {
        Map<String, Object> logData = new HashMap<>();
        logData.put("type", "request");
        logData.put("method", request.getMethod());
        logData.put("uri", request.getRequestURI());
        logData.put("queryString", request.getQueryString());
        logData.put("headers", getSafeHeaders(request));
        logData.put("remoteAddr", request.getRemoteAddr());

        byte[] content = request.getContentAsByteArray();
        if (content.length > 0) {
            logData.put("body", new String(content, java.nio.charset.StandardCharsets.UTF_8));
        }

        try {
            log.info(objectMapper.writeValueAsString(logData));
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize request log", e);
        }
    }

    private void logResponse(ContentCachingResponseWrapper response) {
        Map<String, Object> logData = new HashMap<>();
        logData.put("type", "response");
        logData.put("status", response.getStatus());
        logData.put("headers", getSafeHeaders(response));

        byte[] content = response.getContentAsByteArray();
        if (content.length > 0) {
            logData.put("body", new String(content, java.nio.charset.StandardCharsets.UTF_8));
        }

        try {
            log.info(objectMapper.writeValueAsString(logData));
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize response log", e);
        }
    }

    private Map<String, String> getSafeHeaders(HttpServletRequest request) {
        Map<String, String> headers = new HashMap<>();
        request.getHeaderNames().asIterator().forEachRemaining(name -> {
            if (!name.equalsIgnoreCase("authorization") && !name.equalsIgnoreCase("cookie")) {
                headers.put(name, request.getHeader(name));
            }
        });
        return headers;
    }

    private Map<String, String> getSafeHeaders(HttpServletResponse response) {
        Map<String, String> headers = new HashMap<>();
        response.getHeaderNames().forEach(name -> {
            if (!name.equalsIgnoreCase("authorization") && !name.equalsIgnoreCase("cookie")) {
                headers.put(name, response.getHeader(name));
            }
        });
        return headers;
    }
}