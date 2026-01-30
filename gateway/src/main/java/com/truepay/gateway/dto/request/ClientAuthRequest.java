package com.truepay.gateway.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ClientAuthRequest {

    @NotBlank
    private String clientSecret;
}