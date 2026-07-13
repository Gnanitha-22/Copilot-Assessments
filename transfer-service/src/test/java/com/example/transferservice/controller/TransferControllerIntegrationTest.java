package com.example.transferservice.controller;

import com.example.transferservice.dto.TransferRequestDto;
import com.example.transferservice.dto.TransferResponseDto;
import com.example.transferservice.entity.TransactionHistory;
import com.example.transferservice.entity.TransferRequest;
import com.example.transferservice.repository.TransactionHistoryRepository;
import com.example.transferservice.repository.TransferRequestRepository;
import com.example.transferservice.service.AccountServiceClient;
import com.example.transferservice.service.FraudAuditClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class TransferControllerIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private TransferRequestRepository transferRequestRepository;

    @Autowired
    private TransactionHistoryRepository transactionHistoryRepository;

    @MockBean
    private AccountServiceClient accountServiceClient;

    @MockBean
    private FraudAuditClient fraudAuditClient;

    @Test
    void shouldCreateTransferAndPersistHistory() {
        given(accountServiceClient.getAccount(1L)).willReturn(Map.of("status", "ACTIVE", "balance", BigDecimal.valueOf(1000)));
        given(accountServiceClient.getAccount(2L)).willReturn(Map.of("status", "ACTIVE", "balance", BigDecimal.valueOf(1000)));
        TransferRequestDto request = new TransferRequestDto();
        request.setFromAccountId(1L);
        request.setToAccountId(2L);
        request.setAmount(BigDecimal.valueOf(150));
        request.setRequestReference("TRX-1001");

        ResponseEntity<TransferResponseDto> response = restTemplate.postForEntity(
                "/api/transfers",
                request,
                TransferResponseDto.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(transferRequestRepository.count()).isEqualTo(1);
        List<TransactionHistory> history = transactionHistoryRepository.findByAccountId(1L);
        assertThat(history).isNotEmpty();
    }
}
