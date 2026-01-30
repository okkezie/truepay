package com.truepay.gateway.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
public class ClientAppResponse {

    private UUID id;

    private String name;

    private String secret;

    private List<String> permissions;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}