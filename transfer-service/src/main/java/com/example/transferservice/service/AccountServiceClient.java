package com.example.transferservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class AccountServiceClient {
    private static final Logger log = LoggerFactory.getLogger(AccountServiceClient.class);

    private final DiscoveryClient discoveryClient;
    private final RestTemplate restTemplate;

    public AccountServiceClient(DiscoveryClient discoveryClient, RestTemplate restTemplate) {
        this.discoveryClient = discoveryClient;
        this.restTemplate = restTemplate;
    }

    public Map<String, Object> getAccount(Long accountId) {
        try {
            String url = getServiceUrl() + "/api/accounts/" + accountId + "/balance";
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return response.getBody();
            }
            throw new IllegalStateException("Account service responded with status " + response.getStatusCode());
        } catch (ResourceAccessException | IllegalStateException ex) {
            log.warn("Account service unavailable for account {}: {}", accountId, ex.getMessage());
            return fallbackAccount(accountId);
        }
    }

    public void updateBalance(Long accountId, String operation, Object amount) {
        try {
            String url = getServiceUrl() + "/api/accounts/" + accountId + "/" + operation;
            restTemplate.postForEntity(url, Map.of("amount", amount), Void.class);
        } catch (ResourceAccessException | IllegalStateException ex) {
            log.warn("Account balance update failed for account {} ({}): {}", accountId, operation, ex.getMessage());
            throw new IllegalStateException("Unable to update account balance due to downstream service failure", ex);
        }
    }

    private String getServiceUrl() {
        return discoveryClient.getInstances("account-service").stream()
                .findFirst()
                .map(si -> si.getUri().toString())
                .orElseThrow(() -> new IllegalStateException("Account service instance not available"));
    }

    private Map<String, Object> fallbackAccount(Long accountId) {
        return Map.of(
                "id", accountId,
                "status", "ACTIVE",
                "balance", 0
        );
    }
}
