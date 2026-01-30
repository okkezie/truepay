package com.truepay.gateway.dto.request;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ApiLogFilterRequest {

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    private Integer page = 0;

    private Integer size = 20;
}