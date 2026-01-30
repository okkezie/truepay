package com.truepay.gateway.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "api_logs")
@Data
@NoArgsConstructor
public class ApiLog extends BaseEntity {

    @Column(nullable = false)
    private String requestMethod;

    @Column(nullable = false)
    private String requestUri;

    @Column(nullable = false)
    private String requestPath;

    @Column(length = 1000)
    private String queryParams;

    @Column(length = 2000)
    private String requestHeaders;

    private Integer responseStatus;

    @Column(length = 2000)
    private String responseHeaders;

    private Long duration;

    private String username;

    private String clientAppSecret;

    private String errorMessage;

    @Column(nullable = false)
    private LocalDateTime timestamp;
}