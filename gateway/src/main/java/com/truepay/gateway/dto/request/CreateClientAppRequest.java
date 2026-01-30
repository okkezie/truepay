package com.truepay.gateway.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class CreateClientAppRequest {

    @NotBlank
    private String name;

    private List<String> permissions;
}