package com.example.customerservice.mapper;

import com.example.customerservice.dto.CustomerRequest;
import com.example.customerservice.dto.CustomerResponse;
import com.example.customerservice.entity.Customer;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapper {
    public Customer toEntity(CustomerRequest request) {
        Customer customer = new Customer();
        customer.setFullName(request.getFullName());
        customer.setEmail(request.getEmail());
        customer.setMobileNumber(request.getMobileNumber());
        customer.setAddress(request.getAddress());
        customer.setAadhaarNumber(request.getAadhaarNumber());
        customer.setPanNumber(request.getPanNumber());
        if (request.getKycStatus() != null) {
            customer.setKycStatus(Customer.KycStatus.valueOf(request.getKycStatus().toUpperCase()));
        }
        return customer;
    }

    public void updateEntity(Customer customer, CustomerRequest request) {
        customer.setFullName(request.getFullName());
        customer.setEmail(request.getEmail());
        customer.setMobileNumber(request.getMobileNumber());
        customer.setAddress(request.getAddress());
        customer.setAadhaarNumber(request.getAadhaarNumber());
        customer.setPanNumber(request.getPanNumber());
        if (request.getKycStatus() != null) {
            customer.setKycStatus(Customer.KycStatus.valueOf(request.getKycStatus().toUpperCase()));
        }
    }

    public CustomerResponse toResponse(Customer customer) {
        CustomerResponse response = new CustomerResponse();
        response.setCustomerId(customer.getCustomerId());
        response.setFullName(customer.getFullName());
        response.setEmail(customer.getEmail());
        response.setMobileNumber(customer.getMobileNumber());
        response.setAddress(customer.getAddress());
        response.setAadhaarNumber(customer.getAadhaarNumber());
        response.setPanNumber(customer.getPanNumber());
        response.setKycStatus(customer.getKycStatus().name());
        return response;
    }
}
