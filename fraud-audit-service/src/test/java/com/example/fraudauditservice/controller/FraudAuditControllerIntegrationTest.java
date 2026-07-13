package com.example.fraudauditservice.controller;

import com.example.fraudauditservice.dto.AuditLogDto;
import com.example.fraudauditservice.dto.FraudAlertDto;
import com.example.fraudauditservice.repository.AuditLogRepository;
import com.example.fraudauditservice.repository.FraudAlertRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FraudAuditControllerIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private FraudAlertRepository fraudAlertRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void shouldEvaluateFraudAndPersistAuditRecords() {
        ResponseEntity<FraudAlertDto> response = restTemplate.postForEntity(
                "/api/fraud-audit/evaluate?userId=77&amount=300000&serviceName=transfer-service&action=TRANSFER&status=SUCCESS",
                null,
                FraudAlertDto.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(fraudAlertRepository.count()).isEqualTo(1);
        assertThat(auditLogRepository.findByUserId(77L)).isNotEmpty();

        ResponseEntity<List> logsResponse = restTemplate.getForEntity(
                "/api/fraud-audit/logs/77",
                List.class
        );
        assertThat(logsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(logsResponse.getBody()).isNotEmpty();
    }
}
