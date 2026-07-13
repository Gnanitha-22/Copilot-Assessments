package com.example.fraudauditservice.controller;

import com.example.fraudauditservice.dto.AuditLogDto;
import com.example.fraudauditservice.dto.FraudAlertDto;
import com.example.fraudauditservice.service.FraudAuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/fraud-audit")
@Tag(name = "Fraud and Audit", description = "Fraud scoring, alerts and audit logs")
public class FraudAuditController {
    private final FraudAuditService fraudAuditService;

    public FraudAuditController(FraudAuditService fraudAuditService) {
        this.fraudAuditService = fraudAuditService;
    }

    @PostMapping("/evaluate")
    @Operation(summary = "Evaluate fraud for a transaction")
    public ResponseEntity<FraudAlertDto> evaluateFraud(@RequestParam Long userId,
                                                      @RequestParam BigDecimal amount,
                                                      @RequestParam String serviceName,
                                                      @RequestParam String action,
                                                      @RequestParam String status) {
        return ResponseEntity.ok(fraudAuditService.evaluateFraud(userId, amount, serviceName, action, status));
    }

    @PostMapping("/rate-limit")
    @Operation(summary = "Evaluate rate-limit fraud signals")
    public ResponseEntity<FraudAlertDto> evaluateRateLimit(@RequestParam Long userId,
                                                           @RequestParam String serviceName,
                                                           @RequestParam String action,
                                                           @RequestParam String status) {
        return ResponseEntity.ok(fraudAuditService.evaluateRateLimit(userId, serviceName, action, status));
    }

    @PostMapping("/repeated-failures")
    @Operation(summary = "Evaluate repeated-failure fraud signals")
    public ResponseEntity<FraudAlertDto> evaluateRepeatedFailures(@RequestParam Long userId,
                                                                  @RequestParam String serviceName,
                                                                  @RequestParam String action,
                                                                  @RequestParam String status) {
        return ResponseEntity.ok(fraudAuditService.evaluateRepeatedFailures(userId, serviceName, action, status));
    }

    @GetMapping("/alerts/{userId}")
    @Operation(summary = "Get fraud alerts for a user")
    public ResponseEntity<List<FraudAlertDto>> getAlerts(@PathVariable Long userId) {
        return ResponseEntity.ok(fraudAuditService.getAlerts(userId));
    }

    @GetMapping("/logs/{userId}")
    @Operation(summary = "Get audit logs for a user")
    public ResponseEntity<List<AuditLogDto>> getAuditLogs(@PathVariable Long userId) {
        return ResponseEntity.ok(fraudAuditService.getAuditLogs(userId));
    }
}
