package com.truepay.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class OAuth2HeaderFilter implements GatewayFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return ReactiveSecurityContextHolder.getContext()
                .map(securityContext -> securityContext.getAuthentication())
                .flatMap(authentication -> {
                    ServerWebExchange mutatedExchange = exchange;
                    if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
                        String userId = jwt.getClaimAsString("user_id");
                        String clientId = jwt.getClaimAsString("client_id");

                        if (userId != null) {
                            mutatedExchange = exchange.mutate()
                                    .request(exchange.getRequest().mutate()
                                            .header("X-User-Id", userId)
                                            .build())
                                    .build();
                        }
                        if (clientId != null) {
                            mutatedExchange = exchange.mutate()
                                    .request(exchange.getRequest().mutate()
                                            .header("X-Client-Id", clientId)
                                            .build())
                                    .build();
                        }
                    }
                    return chain.filter(mutatedExchange);
                })
                .switchIfEmpty(chain.filter(exchange));
    }
}