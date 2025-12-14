package com.example.PaymentProducerService.service;

import com.example.PaymentProducerService.dto.PaymentRequest;

public interface PaymentService {
    void processPayment(PaymentRequest request);
}
