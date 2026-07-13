package com.example.customerservice.controller;

import com.example.customerservice.dto.CustomerRequest;
import com.example.customerservice.dto.CustomerResponse;
import com.example.customerservice.entity.Customer;
import com.example.customerservice.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CustomerControllerIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void shouldCreateAndVerifyCustomer() {
        CustomerRequest request = new CustomerRequest();
        request.setFullName("Alice Johnson");
        request.setEmail("alice@example.com");
        request.setMobileNumber("9876543210");
        request.setAddress("123 Main Street");
        request.setAadhaarNumber("123456789012");
        request.setPanNumber("ABCDE1234F");
        request.setKycStatus("PENDING");

        ResponseEntity<CustomerResponse> createResponse = restTemplate.postForEntity(
                "/api/customers",
                request,
                CustomerResponse.class
        );

        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(createResponse.getBody()).isNotNull();
        assertThat(customerRepository.count()).isEqualTo(1);

        Customer created = customerRepository.findAll().get(0);
        assertThat(created.getKycStatus()).isEqualTo(Customer.KycStatus.PENDING);

        request.setKycStatus("VERIFIED");
        HttpEntity<CustomerRequest> updateEntity = new HttpEntity<>(request);
        ResponseEntity<CustomerResponse> updateResponse = restTemplate.exchange(
                "/api/customers/{id}",
                HttpMethod.PUT,
                updateEntity,
                CustomerResponse.class,
                created.getCustomerId()
        );

        assertThat(updateResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updateResponse.getBody()).isNotNull();
        assertThat(updateResponse.getBody().getKycStatus()).isEqualTo("VERIFIED");

        Customer updated = customerRepository.findById(created.getCustomerId()).orElseThrow();
        assertThat(updated.getKycStatus()).isEqualTo(Customer.KycStatus.VERIFIED);
    }
}
