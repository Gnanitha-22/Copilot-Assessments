package com.example.eurekaserver.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class EurekaServerStartupConfig {

    @Bean
    public ApplicationRunner startupMessage(Environment environment) {
        return args -> {
            String port = environment.getProperty("server.port", "8761");
            System.out.println("Eureka Discovery Server is running on port " + port);
        };
    }
}
