package com.example.accountservice.controller;

import com.example.accountservice.dto.AccountResponse;
import com.example.accountservice.dto.OpenAccountRequest;
import com.example.accountservice.dto.TransactionRequest;
import com.example.accountservice.entity.BankAccount;
import com.example.accountservice.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AccountControllerIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private AccountRepository accountRepository;

    @Test
    void shouldOpenAccountAndProcessTransactions() {
        OpenAccountRequest openRequest = new OpenAccountRequest();
        openRequest.setCustomerId(1001L);
        openRequest.setAccountType("SAVINGS");

        ResponseEntity<AccountResponse> openResponse = restTemplate.postForEntity(
                "/api/accounts",
                openRequest,
                AccountResponse.class
        );

        assertThat(openResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(openResponse.getBody()).isNotNull();
        BankAccount saved = accountRepository.findAll().get(0);
        assertThat(saved.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);

        TransactionRequest depositRequest = new TransactionRequest();
        depositRequest.setAccountId(saved.getAccountId());
        depositRequest.setAmount(BigDecimal.valueOf(2500));
        ResponseEntity<AccountResponse> depositResponse = restTemplate.postForEntity(
                "/api/accounts/" + saved.getAccountId() + "/deposit",
                depositRequest,
                AccountResponse.class
        );
        assertThat(depositResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(depositResponse.getBody().getBalance()).isEqualByComparingTo("2500");

        TransactionRequest withdrawRequest = new TransactionRequest();
        withdrawRequest.setAccountId(saved.getAccountId());
        withdrawRequest.setAmount(BigDecimal.valueOf(500));
        ResponseEntity<AccountResponse> withdrawResponse = restTemplate.postForEntity(
                "/api/accounts/" + saved.getAccountId() + "/withdraw",
                withdrawRequest,
                AccountResponse.class
        );
        assertThat(withdrawResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(withdrawResponse.getBody().getBalance()).isEqualByComparingTo("2000");

        ResponseEntity<AccountResponse> balanceResponse = restTemplate.getForEntity(
                "/api/accounts/" + saved.getAccountId() + "/balance",
                AccountResponse.class
        );
        assertThat(balanceResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(balanceResponse.getBody().getBalance()).isEqualByComparingTo("2000");
    }
}
