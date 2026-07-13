package com.example.accountservice.service;

import com.example.accountservice.dto.AccountResponse;
import com.example.accountservice.dto.OpenAccountRequest;
import com.example.accountservice.dto.TransactionRequest;
import com.example.accountservice.entity.BankAccount;
import com.example.accountservice.repository.AccountRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Random;

@Service
public class AccountService {
    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional
    public AccountResponse openAccount(OpenAccountRequest request) {
        BankAccount account = new BankAccount();
        account.setCustomerId(request.getCustomerId());
        account.setAccountNumber(generateAccountNumber());
        account.setAccountType(BankAccount.AccountType.valueOf(request.getAccountType().toUpperCase()));
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(BankAccount.AccountStatus.ACTIVE);
        return toResponse(accountRepository.save(account));
    }

    @Transactional
    public AccountResponse closeAccount(Long accountId) {
        BankAccount account = findAccount(accountId);
        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalStateException("Cannot close an account with a non-zero balance");
        }
        account.setStatus(BankAccount.AccountStatus.CLOSED);
        return toResponse(accountRepository.save(account));
    }

    @Transactional
    public AccountResponse deposit(Long accountId, BigDecimal amount) {
        BankAccount account = findAccount(accountId);
        if (account.getStatus() != BankAccount.AccountStatus.ACTIVE) {
            throw new IllegalStateException("Account is not active");
        }
        account.setBalance(account.getBalance().add(amount));
        return toResponse(accountRepository.save(account));
    }

    @Transactional
    public AccountResponse withdraw(Long accountId, BigDecimal amount) {
        BankAccount account = findAccount(accountId);
        if (account.getStatus() != BankAccount.AccountStatus.ACTIVE) {
            throw new IllegalStateException("Account is not active");
        }
        if (account.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException("Insufficient balance");
        }
        account.setBalance(account.getBalance().subtract(amount));
        return toResponse(accountRepository.save(account));
    }

    public AccountResponse checkBalance(Long accountId) {
        return toResponse(findAccount(accountId));
    }

    private BankAccount findAccount(Long accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new EntityNotFoundException("Account not found with id: " + accountId));
    }

    private AccountResponse toResponse(BankAccount account) {
        AccountResponse response = new AccountResponse();
        response.setAccountId(account.getAccountId());
        response.setCustomerId(account.getCustomerId());
        response.setAccountNumber(account.getAccountNumber());
        response.setAccountType(account.getAccountType().name());
        response.setBalance(account.getBalance());
        response.setStatus(account.getStatus().name());
        return response;
    }

    private String generateAccountNumber() {
        return "ACC-" + new Random().nextInt(900000) + 100000;
    }
}
