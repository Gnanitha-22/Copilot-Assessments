package com.example.gatewayservice.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RouteConfig {

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("auth-service", r -> r.path("/api/auth/**")
                        .uri("lb://auth-service"))
                .route("customer-service", r -> r.path("/api/customers/**")
                        .uri("lb://customer-service"))
                .route("account-service", r -> r.path("/api/accounts/**")
                        .uri("lb://account-service"))
                .route("transfer-service", r -> r.path("/api/transfers/**")
                        .uri("lb://transfer-service"))
                .route("fraud-audit-service", r -> r.path("/api/fraud-audit/**")
                        .uri("lb://fraud-audit-service"))
                .route("auth-docs", r -> r.path("/v3/api-docs/auth/**")
                        .filters(f -> f.rewritePath("/v3/api-docs/auth(?<segment>/.*)?", "/v3/api-docs${segment}"))
                        .uri("lb://auth-service"))
                .route("customer-docs", r -> r.path("/v3/api-docs/customers/**")
                        .filters(f -> f.rewritePath("/v3/api-docs/customers(?<segment>/.*)?", "/v3/api-docs${segment}"))
                        .uri("lb://customer-service"))
                .route("account-docs", r -> r.path("/v3/api-docs/accounts/**")
                        .filters(f -> f.rewritePath("/v3/api-docs/accounts(?<segment>/.*)?", "/v3/api-docs${segment}"))
                        .uri("lb://account-service"))
                .route("transfer-docs", r -> r.path("/v3/api-docs/transfers/**")
                        .filters(f -> f.rewritePath("/v3/api-docs/transfers(?<segment>/.*)?", "/v3/api-docs${segment}"))
                        .uri("lb://transfer-service"))
                .route("fraud-audit-docs", r -> r.path("/v3/api-docs/fraud-audit/**")
                        .filters(f -> f.rewritePath("/v3/api-docs/fraud-audit(?<segment>/.*)?", "/v3/api-docs${segment}"))
                        .uri("lb://fraud-audit-service"))
                .build();
    }
}
