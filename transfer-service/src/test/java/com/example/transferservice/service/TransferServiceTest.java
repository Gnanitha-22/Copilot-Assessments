package com.example.transferservice.service;

import com.example.transferservice.dto.TransactionHistoryDto;
import com.example.transferservice.dto.TransferRequestDto;
import com.example.transferservice.dto.TransferResponseDto;
import com.example.transferservice.entity.TransactionHistory;
import com.example.transferservice.entity.TransferRequest;
import com.example.transferservice.exception.BusinessRuleViolationException;
import com.example.transferservice.exception.ResourceNotFoundException;
import com.example.transferservice.repository.TransactionHistoryRepository;
import com.example.transferservice.repository.TransferRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private TransferRequestRepository transferRequestRepository;

    @Mock
    private TransactionHistoryRepository transactionHistoryRepository;

    @Mock
    private AccountServiceClient accountServiceClient;

    @Mock
    private FraudAuditClient fraudAuditClient;

    @InjectMocks
    private TransferService transferService;

    @Test
    void transferFunds_shouldCompleteTransferAndRecordHistory() {
        TransferRequestDto request = new TransferRequestDto();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(new BigDecimal("100"));
        request.setRequestReference("REF-001");

        when(transferRequestRepository.findByRequestReference("REF-001")).thenReturn(Optional.empty());
        when(transferRequestRepository.findByFromAccountIdAndRequestDateBetween(eq(1L), any(), any())).thenReturn(List.of());
        when(accountServiceClient.getAccount(1L)).thenReturn(Map.of("status", "ACTIVE", "balance", new BigDecimal("500")));
        when(accountServiceClient.getAccount(2L)).thenReturn(Map.of("status", "ACTIVE", "balance", new BigDecimal("100")));
        when(transferRequestRepository.save(any(TransferRequest.class))).thenAnswer(invocation -> {
            TransferRequest transfer = invocation.getArgument(0);
            transfer.setId(77L);
            return transfer;
        });
        when(transactionHistoryRepository.save(any(TransactionHistory.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TransferResponseDto response = transferService.transferFunds(request);

        assertThat(response.getStatus()).isEqualTo("COMPLETED");
        verify(accountServiceClient).updateBalance(1L, "withdraw", new BigDecimal("100"));
        verify(accountServiceClient).updateBalance(2L, "deposit", new BigDecimal("100"));
        verify(transactionHistoryRepository, times(2)).save(any(TransactionHistory.class));
        verify(fraudAuditClient).logEvent(1L, "transfer-service", "TRANSFER", "SUCCESS");
    }

    @Test
    void transferFunds_shouldThrow_whenSourceAndDestinationAccountsAreSame() {
        TransferRequestDto request = new TransferRequestDto();
        request.setFromAccountId(1L);
        request.setToAccountId(1L);
        request.setAmount(new BigDecimal("100"));
        request.setRequestReference("REF-002");

        assertThrows(BusinessRuleViolationException.class, () -> transferService.transferFunds(request));
    }

    @Test
    void transferFunds_shouldThrow_whenReferenceAlreadyExists() {
        TransferRequestDto request = new TransferRequestDto();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(new BigDecimal("100"));
        request.setRequestReference("REF-003");

        when(transferRequestRepository.findByRequestReference("REF-003")).thenReturn(Optional.of(new TransferRequest()));

        assertThrows(BusinessRuleViolationException.class, () -> transferService.transferFunds(request));
    }

    @Test
    void transferFunds_shouldThrow_whenDailyLimitIsExceeded() {
        TransferRequestDto request = new TransferRequestDto();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(new BigDecimal("100"));
        request.setRequestReference("REF-004");

        TransferRequest existing = new TransferRequest();
        existing.setAmount(new BigDecimal("500000"));
        existing.setStatus(TransferRequest.TransferStatus.COMPLETED);

        when(transferRequestRepository.findByRequestReference("REF-004")).thenReturn(Optional.empty());
        when(transferRequestRepository.findByFromAccountIdAndRequestDateBetween(eq(1L), any(), any())).thenReturn(List.of(existing));

        assertThrows(BusinessRuleViolationException.class, () -> transferService.transferFunds(request));
    }

    @Test
    void transferFunds_shouldThrow_whenBalanceIsInsufficient() {
        TransferRequestDto request = new TransferRequestDto();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(new BigDecimal("100"));
        request.setRequestReference("REF-005");

        when(transferRequestRepository.findByRequestReference("REF-005")).thenReturn(Optional.empty());
        when(transferRequestRepository.findByFromAccountIdAndRequestDateBetween(eq(1L), any(), any())).thenReturn(List.of());
        when(accountServiceClient.getAccount(1L)).thenReturn(Map.of("status", "ACTIVE", "balance", new BigDecimal("50")));
        when(accountServiceClient.getAccount(2L)).thenReturn(Map.of("status", "ACTIVE", "balance", new BigDecimal("100")));

        assertThrows(BusinessRuleViolationException.class, () -> transferService.transferFunds(request));
    }

    @Test
    void transferFunds_shouldThrow_whenAccountIsNotActive() {
        TransferRequestDto request = new TransferRequestDto();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(new BigDecimal("100"));
        request.setRequestReference("REF-006");

        when(transferRequestRepository.findByRequestReference("REF-006")).thenReturn(Optional.empty());
        when(transferRequestRepository.findByFromAccountIdAndRequestDateBetween(eq(1L), any(), any())).thenReturn(List.of());
        when(accountServiceClient.getAccount(1L)).thenReturn(Map.of("status", "CLOSED", "balance", new BigDecimal("500")));

        assertThrows(BusinessRuleViolationException.class, () -> transferService.transferFunds(request));
    }

    @Test
    void transferFunds_shouldThrow_whenAccountIsMissing() {
        TransferRequestDto request = new TransferRequestDto();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(new BigDecimal("100"));
        request.setRequestReference("REF-007");

        when(transferRequestRepository.findByRequestReference("REF-007")).thenReturn(Optional.empty());
        when(transferRequestRepository.findByFromAccountIdAndRequestDateBetween(eq(1L), any(), any())).thenReturn(List.of());
        when(accountServiceClient.getAccount(1L)).thenReturn(null);

        assertThrows(ResourceNotFoundException.class, () -> transferService.transferFunds(request));
    }

    @Test
    void getTransfer_shouldThrow_whenTransferDoesNotExist() {
        when(transferRequestRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> transferService.getTransfer(404L));
    }

    @Test
    void getTransactionHistory_shouldReturnMappedHistory() {
        TransactionHistory history = new TransactionHistory();
        history.setId(12L);
        history.setAccountId(1L);
        history.setCounterpartyAccountId(2L);
        history.setAmount(new BigDecimal("100"));
        history.setTransactionDate(Instant.now());
        history.setTransactionType("TRANSFER");
        history.setStatus("COMPLETED");

        when(transactionHistoryRepository.findByAccountId(1L)).thenReturn(List.of(history));

        List<TransactionHistoryDto> historyDtos = transferService.getTransactionHistory(1L);

        assertThat(historyDtos).hasSize(1);
        assertThat(historyDtos.get(0).getAccountId()).isEqualTo(1L);
    }
}
