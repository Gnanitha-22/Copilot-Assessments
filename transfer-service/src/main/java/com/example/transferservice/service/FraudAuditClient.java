package com.example.transferservice.service;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Component
public class FraudAuditClient {
    private static final Logger log = LoggerFactory.getLogger(FraudAuditClient.class);

    private final DiscoveryClient discoveryClient;
    private final RestTemplate restTemplate;

    public FraudAuditClient(DiscoveryClient discoveryClient, RestTemplate restTemplate) {
        this.discoveryClient = discoveryClient;
        this.restTemplate = restTemplate;
    }

    public void logEvent(Long userId, String serviceName, String action, String status) {
        try {
            String url = getServiceUrl() + "/api/fraud-audit/evaluate?userId=" + userId
                    + "&amount=0&serviceName=" + serviceName + "&action=" + action + "&status=" + status;
            ResponseEntity<Map> response = restTemplate.postForEntity(url, null, Map.class);
            if (!response.getStatusCode().is2xxSuccessful()) {
                log.warn("Fraud audit service returned non-success status {}", response.getStatusCode());
            }
        } catch (ResourceAccessException | IllegalStateException ex) {
            log.warn("Fraud audit service unavailable, continuing without alerting: {}", ex.getMessage());
        }
    }

    private String getServiceUrl() {
        return discoveryClient.getInstances("fraud-audit-service").stream()
                .findFirst()
                .map(si -> si.getUri().toString())
                .orElseThrow(() -> new IllegalStateException("Fraud audit service instance not available"));
    }
}
