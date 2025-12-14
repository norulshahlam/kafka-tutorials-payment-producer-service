package com.example.PaymentProducerService.repository;

import com.example.PaymentProducerService.entity.PaymentTransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends JpaRepository<PaymentTransactionEntity, Integer> {

}
