package com.truepay.gateway.dto.request;

import lombok.Data;

import java.util.List;

@Data
public class UpdateClientAppRequest {

    private String name;

    private List<String> permissions;
}