package com.truepay.gateway.filter;

import com.truepay.gateway.security.JwtService;
import com.truepay.gateway.service.ApiLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpResponse;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@TestPropertySource(properties = {
    "security.enabled=false",
    "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration,org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration,org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration,org.springframework.boot.autoconfigure.security.oauth2.client.reactive.ReactiveOAuth2ClientAutoConfiguration,org.springframework.boot.autoconfigure.security.reactive.ReactiveSecurityAutoConfiguration,org.springframework.security.config.annotation.web.reactive.WebFluxSecurityConfiguration",
    "spring.cloud.gateway.routes[0].id=test-route",
    "spring.cloud.gateway.routes[0].uri=http://httpbin.org",
    "spring.cloud.gateway.routes[0].predicates[0]=Path=/test/**"
})
public class LoggingFilterTest {

    @Mock
    private ApiLogService apiLogService;

    @Mock
    private JwtService jwtService;

    @Mock
    private GatewayFilterChain chain;

    private LoggingFilter loggingFilter;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        loggingFilter = new LoggingFilter(apiLogService, jwtService);
    }

    @Test
    void testFilterLogsRequestAndResponse() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/test")
                .header("Authorization", "Bearer token")
                .build();
        MockServerHttpResponse response = new MockServerHttpResponse();
        response.setStatusCode(org.springframework.http.HttpStatus.OK);
        ServerWebExchange exchange = MockServerWebExchange.from(request);
        exchange = exchange.mutate().response(response).build();

        when(chain.filter(exchange)).thenReturn(Mono.empty());
        when(jwtService.extractUsername("token")).thenReturn("testuser");
        doNothing().when(apiLogService).saveLog(any());

        Mono<Void> result = loggingFilter.filter(exchange, chain);

        StepVerifier.create(result)
                .verifyComplete();

        verify(apiLogService).saveLog(any());
    }

    @Test
    public void contextLoads() {
        // Test that the application context loads with the filter
    }
}