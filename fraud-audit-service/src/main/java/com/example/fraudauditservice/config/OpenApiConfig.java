package com.example.fraudauditservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI fraudAuditServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Fraud and Audit Service API")
                        .description("Fraud evaluation, alerts, and audit log endpoints for the digital banking platform")
                        .version("1.0.0"));
    }
}
