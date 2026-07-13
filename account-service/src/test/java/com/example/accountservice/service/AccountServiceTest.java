package com.example.accountservice.service;

import com.example.accountservice.dto.AccountResponse;
import com.example.accountservice.dto.OpenAccountRequest;
import com.example.accountservice.entity.BankAccount;
import com.example.accountservice.repository.AccountRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountService accountService;

    @Test
    void openAccount_shouldCreateActiveAccountAndPersist() {
        OpenAccountRequest request = new OpenAccountRequest();
        request.setCustomerId(15L);
        request.setAccountType("savings");

        when(accountRepository.save(any(BankAccount.class))).thenAnswer(invocation -> {
            BankAccount account = invocation.getArgument(0);
            account.setAccountId(100L);
            return account;
        });

        AccountResponse response = accountService.openAccount(request);

        assertThat(response.getCustomerId()).isEqualTo(15L);
        assertThat(response.getAccountType()).isEqualTo("SAVINGS");
        assertThat(response.getStatus()).isEqualTo("ACTIVE");
        assertThat(response.getBalance()).isZero();

        ArgumentCaptor<BankAccount> captor = ArgumentCaptor.forClass(BankAccount.class);
        verify(accountRepository).save(captor.capture());
        assertThat(captor.getValue().getAccountNumber()).startsWith("ACC-");
    }

    @Test
    void closeAccount_shouldThrow_whenBalanceIsNotZero() {
        BankAccount account = new BankAccount();
        account.setAccountId(1L);
        account.setBalance(BigDecimal.valueOf(50));
        account.setStatus(BankAccount.AccountStatus.ACTIVE);

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        assertThrows(IllegalStateException.class, () -> accountService.closeAccount(1L));
    }

    @Test
    void deposit_shouldIncreaseBalance_whenAccountIsActive() {
        BankAccount account = new BankAccount();
        account.setAccountId(2L);
        account.setAccountType(BankAccount.AccountType.SAVINGS);
        account.setBalance(BigDecimal.valueOf(100));
        account.setStatus(BankAccount.AccountStatus.ACTIVE);

        when(accountRepository.findById(2L)).thenReturn(Optional.of(account));
        when(accountRepository.save(any(BankAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse response = accountService.deposit(2L, BigDecimal.valueOf(25));

        assertThat(response.getBalance()).isEqualByComparingTo("125");
    }

    @Test
    void withdraw_shouldDecreaseBalance_whenFundsAreSufficient() {
        BankAccount account = new BankAccount();
        account.setAccountId(3L);
        account.setAccountType(BankAccount.AccountType.SAVINGS);
        account.setBalance(BigDecimal.valueOf(120));
        account.setStatus(BankAccount.AccountStatus.ACTIVE);

        when(accountRepository.findById(3L)).thenReturn(Optional.of(account));
        when(accountRepository.save(any(BankAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AccountResponse response = accountService.withdraw(3L, BigDecimal.valueOf(40));

        assertThat(response.getBalance()).isEqualByComparingTo("80");
    }

    @Test
    void withdraw_shouldThrow_whenBalanceIsInsufficient() {
        BankAccount account = new BankAccount();
        account.setAccountId(4L);
        account.setBalance(BigDecimal.valueOf(20));
        account.setStatus(BankAccount.AccountStatus.ACTIVE);

        when(accountRepository.findById(4L)).thenReturn(Optional.of(account));

        assertThrows(IllegalStateException.class, () -> accountService.withdraw(4L, BigDecimal.valueOf(50)));
    }

    @Test
    void checkBalance_shouldThrow_whenAccountDoesNotExist() {
        when(accountRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> accountService.checkBalance(999L));
    }
}
