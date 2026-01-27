package com.truepay.gateway.config;

import com.truepay.gateway.filter.OAuth2HeaderFilter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    private final OAuth2HeaderFilter oAuth2HeaderFilter;

    public GatewayConfig(OAuth2HeaderFilter oAuth2HeaderFilter) {
        this.oAuth2HeaderFilter = oAuth2HeaderFilter;
    }

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("wallet-service", r -> r
                        .path("/api/v1/**")
                        .filters(f -> f.filter(oAuth2HeaderFilter))
                        .uri("http://localhost:8080"))
                .route("swagger-ui", r -> r
                        .path("/swagger-ui.html", "/swagger-ui/**")
                        .uri("http://localhost:8080"))
                .route("api-docs", r -> r
                        .path("/v3/api-docs/**")
                        .uri("http://localhost:8080"))
                .route("webjars", r -> r
                        .path("/webjars/**")
                        .uri("http://localhost:8080"))
                .build();
    }
}