package com.example.customerservice.service;

import com.example.customerservice.dto.CustomerRequest;
import com.example.customerservice.dto.CustomerResponse;
import com.example.customerservice.entity.Customer;
import com.example.customerservice.mapper.CustomerMapper;
import com.example.customerservice.repository.CustomerRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerMapper customerMapper;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void createCustomer_shouldSaveAndReturnResponse() {
        CustomerRequest request = new CustomerRequest();
        Customer customer = new Customer();
        CustomerResponse response = new CustomerResponse();
        response.setCustomerId(7L);

        when(customerMapper.toEntity(request)).thenReturn(customer);
        when(customerRepository.save(customer)).thenReturn(customer);
        when(customerMapper.toResponse(customer)).thenReturn(response);

        CustomerResponse result = customerService.createCustomer(request);

        assertThat(result.getCustomerId()).isEqualTo(7L);
        verify(customerRepository).save(customer);
    }

    @Test
    void updateCustomer_shouldUpdateAndReturnResponse_whenCustomerExists() {
        CustomerRequest request = new CustomerRequest();
        Customer customer = new Customer();
        CustomerResponse response = new CustomerResponse();
        response.setCustomerId(10L);

        when(customerRepository.findById(10L)).thenReturn(Optional.of(customer));
        when(customerRepository.save(customer)).thenReturn(customer);
        when(customerMapper.toResponse(customer)).thenReturn(response);

        CustomerResponse result = customerService.updateCustomer(10L, request);

        assertThat(result.getCustomerId()).isEqualTo(10L);
        verify(customerMapper).updateEntity(customer, request);
        verify(customerRepository).save(customer);
    }

    @Test
    void updateCustomer_shouldThrow_whenCustomerDoesNotExist() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> customerService.updateCustomer(99L, new CustomerRequest()));
    }

    @Test
    void getCustomer_shouldReturnMappedCustomer_whenFound() {
        Customer customer = new Customer();
        CustomerResponse response = new CustomerResponse();
        response.setCustomerId(3L);

        when(customerRepository.findById(3L)).thenReturn(Optional.of(customer));
        when(customerMapper.toResponse(customer)).thenReturn(response);

        CustomerResponse result = customerService.getCustomer(3L);

        assertThat(result.getCustomerId()).isEqualTo(3L);
    }

    @Test
    void getAllCustomers_shouldReturnAllMappedResponses() {
        Customer first = new Customer();
        Customer second = new Customer();
        CustomerResponse firstResponse = new CustomerResponse();
        firstResponse.setCustomerId(1L);
        CustomerResponse secondResponse = new CustomerResponse();
        secondResponse.setCustomerId(2L);

        when(customerRepository.findAll()).thenReturn(List.of(first, second));
        when(customerMapper.toResponse(first)).thenReturn(firstResponse);
        when(customerMapper.toResponse(second)).thenReturn(secondResponse);

        List<CustomerResponse> responses = customerService.getAllCustomers();

        assertThat(responses).hasSize(2);
        assertThat(responses).extracting(CustomerResponse::getCustomerId).containsExactly(1L, 2L);
    }

    @Test
    void deleteCustomer_shouldDelete_whenCustomerExists() {
        Customer customer = new Customer();
        when(customerRepository.findById(4L)).thenReturn(Optional.of(customer));

        customerService.deleteCustomer(4L);

        verify(customerRepository).delete(customer);
    }
}
