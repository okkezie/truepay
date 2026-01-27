package com.truepay.gateway.config;

import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.List;

@Configuration
public class WalletServiceConfig {

    @Bean
    public ServiceInstanceListSupplier walletServiceInstanceListSupplier() {
        return new ServiceInstanceListSupplier() {
            @Override
            public String getServiceId() {
                return "wallet-service";
            }

            @Override
            public Flux<List<ServiceInstance>> get() {
                List<ServiceInstance> instances = Arrays.asList(
                        new DefaultServiceInstance("wallet-service-1", "wallet-service", "localhost", 8080, false)
                );
                return Flux.just(instances);
            }
        };
    }
}