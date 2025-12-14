package com.example.PaymentProducerService.repository;

import com.example.PaymentProducerService.entity.PaymentTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<PaymentTransactionEntity, Long> {

}
