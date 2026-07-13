package com.example.transferservice.controller;

import com.example.transferservice.dto.TransactionHistoryDto;
import com.example.transferservice.dto.TransferRequestDto;
import com.example.transferservice.dto.TransferResponseDto;
import com.example.transferservice.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transfers")
@Tag(name = "Transfer Service", description = "Fund transfers and transaction history")
public class TransferController {
    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    @Operation(summary = "Execute fund transfer")
    public ResponseEntity<TransferResponseDto> transferFunds(@Valid @RequestBody TransferRequestDto requestDto) {
        return ResponseEntity.ok(transferService.transferFunds(requestDto));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get transfer details")
    public ResponseEntity<TransferResponseDto> getTransfer(@PathVariable Long id) {
        return ResponseEntity.ok(transferService.getTransfer(id));
    }

    @GetMapping("/history/{accountId}")
    @Operation(summary = "Get account transaction history")
    public ResponseEntity<List<TransactionHistoryDto>> getTransactionHistory(@PathVariable Long accountId) {
        return ResponseEntity.ok(transferService.getTransactionHistory(accountId));
    }
}
