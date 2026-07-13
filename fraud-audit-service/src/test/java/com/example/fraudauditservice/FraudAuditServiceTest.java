package com.example.fraudauditservice;

import com.example.fraudauditservice.dto.FraudAlertDto;
import com.example.fraudauditservice.repository.AuditLogRepository;
import com.example.fraudauditservice.repository.FraudAlertRepository;
import com.example.fraudauditservice.service.FraudAuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class FraudAuditServiceTest {

    @Autowired
    private FraudAlertRepository fraudAlertRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private FraudAuditService fraudAuditService;

    @BeforeEach
    void setUp() {
        fraudAuditService = new FraudAuditService(fraudAlertRepository, auditLogRepository);
    }

    @Test
    void shouldCreateFraudAlertWhenAmountExceedsThreshold() {
        FraudAlertDto alert = fraudAuditService.evaluateFraud(
                1L,
                new BigDecimal("250001"),
                "transfer-service",
                "TRANSFER",
                "SUCCESS"
        );

        assertThat(alert).isNotNull();
        assertThat(alert.getRuleName()).isEqualTo("AMOUNT_THRESHOLD");
        assertThat(fraudAlertRepository.findAll()).hasSize(1);
        assertThat(auditLogRepository.findAll()).hasSize(1);
    }
}
