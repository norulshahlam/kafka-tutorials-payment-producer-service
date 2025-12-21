package com.example.PaymentProducerService.service;

import com.example.PaymentProducerService.dto.PaymentRequest;
import com.fasterxml.jackson.core.JsonProcessingException;

public interface PaymentService {
    PaymentRequest processPayment(PaymentRequest request) throws JsonProcessingException;;

    void sendTransaction() throws JsonProcessingException;
}
