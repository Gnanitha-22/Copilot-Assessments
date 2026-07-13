package com.example.gatewayservice.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public GroupedOpenApi authApi() {
        return GroupedOpenApi.builder()
                .group("auth")
                .pathsToMatch("/api/auth/**")
                .build();
    }

    @Bean
    public GroupedOpenApi customerApi() {
        return GroupedOpenApi.builder()
                .group("customers")
                .pathsToMatch("/api/customers/**")
                .build();
    }

    @Bean
    public GroupedOpenApi accountApi() {
        return GroupedOpenApi.builder()
                .group("accounts")
                .pathsToMatch("/api/accounts/**")
                .build();
    }

    @Bean
    public GroupedOpenApi transferApi() {
        return GroupedOpenApi.builder()
                .group("transfers")
                .pathsToMatch("/api/transfers/**")
                .build();
    }

    @Bean
    public GroupedOpenApi fraudAuditApi() {
        return GroupedOpenApi.builder()
                .group("fraud-audit")
                .pathsToMatch("/api/fraud-audit/**")
                .build();
    }
}
