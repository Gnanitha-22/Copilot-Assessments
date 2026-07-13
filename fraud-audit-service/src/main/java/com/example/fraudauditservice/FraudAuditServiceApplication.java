package com.example.fraudauditservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class FraudAuditServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(FraudAuditServiceApplication.class, args);
    }
}
