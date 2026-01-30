package com.truepay.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("wallet-service", r -> r
                        .path("/api/v1/wallet/**", "/api/v1/auth/**")
                        .uri("lb://wallet-service"))
                .route("swagger-ui", r -> r
                        .path("/swagger-ui.html", "/swagger-ui/**")
                        .uri("lb://wallet-service"))
                .route("api-docs", r -> r
                        .path("/v3/api-docs/**")
                        .uri("lb://wallet-service"))
                .route("webjars", r -> r
                        .path("/webjars/**")
                        .uri("lb://wallet-service"))
                .build();
    }
}