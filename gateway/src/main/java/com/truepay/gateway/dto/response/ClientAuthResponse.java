package com.truepay.gateway.dto.response;

import lombok.Data;

@Data
public class ClientAuthResponse {

    private String token;

    public ClientAuthResponse(String token) {
        this.token = token;
    }
}