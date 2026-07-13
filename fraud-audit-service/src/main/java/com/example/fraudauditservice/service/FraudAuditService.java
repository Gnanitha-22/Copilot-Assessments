package com.example.fraudauditservice.service;

import com.example.fraudauditservice.dto.AuditLogDto;
import com.example.fraudauditservice.dto.FraudAlertDto;
import com.example.fraudauditservice.entity.AuditLog;
import com.example.fraudauditservice.entity.FraudAlert;
import com.example.fraudauditservice.repository.AuditLogRepository;
import com.example.fraudauditservice.repository.FraudAlertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FraudAuditService {
    private final FraudAlertRepository fraudAlertRepository;
    private final AuditLogRepository auditLogRepository;

    public FraudAuditService(FraudAlertRepository fraudAlertRepository, AuditLogRepository auditLogRepository) {
        this.fraudAlertRepository = fraudAlertRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public FraudAlertDto evaluateFraud(Long userId, BigDecimal amount, String serviceName, String action, String status) {
        FraudAlert alert = null;
        if (amount.compareTo(BigDecimal.valueOf(250000)) > 0) {
            alert = createAlert(userId, "AMOUNT_THRESHOLD", "Transaction amount exceeded 250000", amount);
        }

        auditLogRepository.save(createAuditLog(userId, action, serviceName, status));
        if (alert != null) {
            fraudAlertRepository.save(alert);
            return toFraudDto(alert);
        }
        return null;
    }

    @Transactional
    public FraudAlertDto evaluateRateLimit(Long userId, String serviceName, String action, String status) {
        List<AuditLog> recentLogs = auditLogRepository.findByUserId(userId).stream()
                .filter(log -> log.getTimestamp().isAfter(Instant.now().minus(1, ChronoUnit.MINUTES)))
                .collect(Collectors.toList());
        if (recentLogs.size() > 5) {
            FraudAlert alert = createAlert(userId, "RATE_LIMIT", "More than 5 transfers in one minute", BigDecimal.ZERO);
            fraudAlertRepository.save(alert);
            auditLogRepository.save(createAuditLog(userId, action, serviceName, status));
            return toFraudDto(alert);
        }
        auditLogRepository.save(createAuditLog(userId, action, serviceName, status));
        return null;
    }

    @Transactional
    public FraudAlertDto evaluateRepeatedFailures(Long userId, String serviceName, String action, String status) {
        List<AuditLog> recentFailures = auditLogRepository.findByUserId(userId).stream()
                .filter(log -> "FAILED".equalsIgnoreCase(log.getStatus()))
                .filter(log -> log.getTimestamp().isAfter(Instant.now().minus(10, ChronoUnit.MINUTES)))
                .collect(Collectors.toList());
        if (recentFailures.size() >= 3) {
            FraudAlert alert = createAlert(userId, "REPEATED_FAILURES", "Repeated failed transfers detected", BigDecimal.ZERO);
            fraudAlertRepository.save(alert);
            auditLogRepository.save(createAuditLog(userId, action, serviceName, status));
            return toFraudDto(alert);
        }
        auditLogRepository.save(createAuditLog(userId, action, serviceName, status));
        return null;
    }

    public List<FraudAlertDto> getAlerts(Long userId) {
        return fraudAlertRepository.findByUserId(userId).stream().map(this::toFraudDto).collect(Collectors.toList());
    }

    public List<AuditLogDto> getAuditLogs(Long userId) {
        return auditLogRepository.findByUserId(userId).stream().map(this::toAuditDto).collect(Collectors.toList());
    }

    private FraudAlert createAlert(Long userId, String ruleName, String description, BigDecimal amount) {
        FraudAlert alert = new FraudAlert();
        alert.setUserId(userId);
        alert.setRuleName(ruleName);
        alert.setDescription(description);
        alert.setAmount(amount);
        alert.setStatus("OPEN");
        return alert;
    }

    private AuditLog createAuditLog(Long userId, String action, String serviceName, String status) {
        AuditLog auditLog = new AuditLog();
        auditLog.setUserId(userId);
        auditLog.setAction(action);
        auditLog.setServiceName(serviceName);
        auditLog.setTimestamp(Instant.now());
        auditLog.setStatus(status);
        return auditLog;
    }

    private FraudAlertDto toFraudDto(FraudAlert alert) {
        FraudAlertDto dto = new FraudAlertDto();
        dto.setId(alert.getId());
        dto.setUserId(alert.getUserId());
        dto.setRuleName(alert.getRuleName());
        dto.setDescription(alert.getDescription());
        dto.setAmount(alert.getAmount());
        dto.setCreatedAt(alert.getCreatedAt());
        dto.setStatus(alert.getStatus());
        return dto;
    }

    private AuditLogDto toAuditDto(AuditLog auditLog) {
        AuditLogDto dto = new AuditLogDto();
        dto.setId(auditLog.getId());
        dto.setUserId(auditLog.getUserId());
        dto.setAction(auditLog.getAction());
        dto.setServiceName(auditLog.getServiceName());
        dto.setTimestamp(auditLog.getTimestamp());
        dto.setStatus(auditLog.getStatus());
        return dto;
    }
}
