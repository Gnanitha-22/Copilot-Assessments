package com.example.transferservice.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.transferservice.dto.TransactionHistoryDto;
import com.example.transferservice.dto.TransferRequestDto;
import com.example.transferservice.dto.TransferResponseDto;
import com.example.transferservice.entity.TransactionHistory;
import com.example.transferservice.entity.TransferRequest;
import com.example.transferservice.entity.TransferRequest.TransferStatus;
import com.example.transferservice.exception.BusinessRuleViolationException;
import com.example.transferservice.exception.ResourceNotFoundException;
import com.example.transferservice.repository.TransactionHistoryRepository;
import com.example.transferservice.repository.TransferRequestRepository;

@Service
public class TransferService {
    private static final Logger log = LoggerFactory.getLogger(TransferService.class);
    private static final BigDecimal DAILY_TRANSFER_LIMIT = BigDecimal.valueOf(500000);

    private final TransferRequestRepository transferRequestRepository;
    private final TransactionHistoryRepository transactionHistoryRepository;
    private final AccountServiceClient accountServiceClient;
    private final FraudAuditClient fraudAuditClient;

    public TransferService(TransferRequestRepository transferRequestRepository,
                           TransactionHistoryRepository transactionHistoryRepository,
                           AccountServiceClient accountServiceClient,
                           FraudAuditClient fraudAuditClient) {
        this.transferRequestRepository = transferRequestRepository;
        this.transactionHistoryRepository = transactionHistoryRepository;
        this.accountServiceClient = accountServiceClient;
        this.fraudAuditClient = fraudAuditClient;
    }

    @Transactional
    public TransferResponseDto transferFunds(TransferRequestDto requestDto) {
        if (requestDto.getFromAccountId().equals(requestDto.getToAccountId())) {
            throw new BusinessRuleViolationException("Source and destination accounts must differ");
        }

        transferRequestRepository.findByRequestReference(requestDto.getRequestReference()).ifPresent(existing -> {
            throw new BusinessRuleViolationException("Duplicate transfer request reference");
        });

        validateDailyLimit(requestDto.getFromAccountId(), requestDto.getAmount());

        Map<String, Object> sourceAccount = accountServiceClient.getAccount(requestDto.getFromAccountId());
        Map<String, Object> beneficiaryAccount = accountServiceClient.getAccount(requestDto.getToAccountId());
        validateAccountStatus(sourceAccount, "source");
        validateAccountStatus(beneficiaryAccount, "beneficiary");

        BigDecimal currentBalance = new BigDecimal(sourceAccount.get("balance").toString());
        if (currentBalance.compareTo(requestDto.getAmount()) < 0) {
            throw new BusinessRuleViolationException("Insufficient balance in source account");
        }

        TransferRequest transferRequest = new TransferRequest();
        transferRequest.setFromAccountId(requestDto.getFromAccountId());
        transferRequest.setToAccountId(requestDto.getToAccountId());
        transferRequest.setAmount(requestDto.getAmount());
        transferRequest.setRequestReference(requestDto.getRequestReference());
        transferRequest.setRequestDate(Instant.now());
        transferRequest.setStatus(TransferStatus.PENDING);
        transferRequestRepository.save(transferRequest);

        try {
            accountServiceClient.updateBalance(requestDto.getFromAccountId(), "withdraw", requestDto.getAmount());
            accountServiceClient.updateBalance(requestDto.getToAccountId(), "deposit", requestDto.getAmount());
            transferRequest.setStatus(TransferStatus.COMPLETED);
            transferRequestRepository.save(transferRequest);
            recordTransactionHistory(requestDto, "TRANSFER", "COMPLETED");
            fraudAuditClient.logEvent(requestDto.getFromAccountId(), "transfer-service", "TRANSFER", "SUCCESS");
        } catch (RuntimeException ex) {
            transferRequest.setStatus(TransferStatus.REJECTED);
            transferRequestRepository.save(transferRequest);
            recordTransactionHistory(requestDto, "TRANSFER", "REJECTED");
            fraudAuditClient.logEvent(requestDto.getFromAccountId(), "transfer-service", "TRANSFER", "FAILED");
            throw ex;
        }

        return toResponse(transferRequest);
    }

    public TransferResponseDto getTransfer(Long id) {
        return transferRequestRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer not found with id: " + id));
    }

    public List<TransactionHistoryDto> getTransactionHistory(Long accountId) {
        return transactionHistoryRepository.findByAccountId(accountId).stream()
                .map(this::toHistoryDto)
                .collect(Collectors.toList());
    }

    private void validateDailyLimit(Long fromAccountId, BigDecimal amount) {
        Instant startOfDay = LocalDate.now().atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant endOfDay = LocalDate.now().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        BigDecimal totalTransferredToday = transferRequestRepository
                .findByFromAccountIdAndRequestDateBetween(fromAccountId, startOfDay, endOfDay).stream()
                .filter(transfer -> transfer.getStatus() == TransferStatus.COMPLETED)
                .map(TransferRequest::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalTransferredToday.add(amount).compareTo(DAILY_TRANSFER_LIMIT) > 0) {
            throw new BusinessRuleViolationException("Daily transfer limit exceeded");
        }
    }

    private void validateAccountStatus(Map<String, Object> accountData, String accountType) {
        if (accountData == null) {
            throw new ResourceNotFoundException(accountType + " account not found");
        }
        String status = accountData.get("status").toString();
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            throw new BusinessRuleViolationException("" + accountType + " account is not active");
        }
    }

    private void recordTransactionHistory(TransferRequestDto requestDto, String type, String status) {
        TransactionHistory debitHistory = new TransactionHistory();
        debitHistory.setAccountId(requestDto.getFromAccountId());
        debitHistory.setCounterpartyAccountId(requestDto.getToAccountId());
        debitHistory.setAmount(requestDto.getAmount().negate());
        debitHistory.setTransactionType(type + "-DEBIT");
        debitHistory.setStatus(status);
        transactionHistoryRepository.save(debitHistory);

        TransactionHistory creditHistory = new TransactionHistory();
        creditHistory.setAccountId(requestDto.getToAccountId());
        creditHistory.setCounterpartyAccountId(requestDto.getFromAccountId());
        creditHistory.setAmount(requestDto.getAmount());
        creditHistory.setTransactionType(type + "-CREDIT");
        creditHistory.setStatus(status);
        transactionHistoryRepository.save(creditHistory);
    }

    private TransferResponseDto toResponse(TransferRequest transferRequest) {
        TransferResponseDto response = new TransferResponseDto();
        response.setId(transferRequest.getId());
        response.setFromAccountId(transferRequest.getFromAccountId());
        response.setToAccountId(transferRequest.getToAccountId());
        response.setAmount(transferRequest.getAmount());
        response.setStatus(transferRequest.getStatus().name());
        response.setRequestDate(transferRequest.getRequestDate());
        response.setRequestReference(transferRequest.getRequestReference());
        return response;
    }

    private TransactionHistoryDto toHistoryDto(TransactionHistory history) {
        TransactionHistoryDto dto = new TransactionHistoryDto();
        dto.setId(history.getId());
        dto.setAccountId(history.getAccountId());
        dto.setCounterpartyAccountId(history.getCounterpartyAccountId());
        dto.setAmount(history.getAmount());
        dto.setTransactionDate(history.getTransactionDate());
        dto.setTransactionType(history.getTransactionType());
        dto.setStatus(history.getStatus());
        return dto;
    }
}
