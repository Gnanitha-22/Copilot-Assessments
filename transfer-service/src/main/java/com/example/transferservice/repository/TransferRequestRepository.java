package com.example.transferservice.repository;

import com.example.transferservice.entity.TransferRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TransferRequestRepository extends JpaRepository<TransferRequest, Long> {
    Optional<TransferRequest> findByRequestReference(String requestReference);
    List<TransferRequest> findByFromAccountIdAndRequestDateBetween(Long fromAccountId, Instant start, Instant end);
}
