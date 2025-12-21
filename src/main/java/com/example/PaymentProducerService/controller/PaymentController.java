package com.example.PaymentProducerService.controller;

import com.example.PaymentProducerService.dto.PaymentRequest;
import com.example.PaymentProducerService.service.PaymentService;
import com.fasterxml.jackson.core.JsonProcessingException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Random;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Operation(summary = "Create a new payment transaction. Status will be set to PENDING as default.")
    @PostMapping
    public ResponseEntity<PaymentRequest> createPayment(@RequestBody @Valid PaymentRequest request) throws JsonProcessingException {
        return ResponseEntity.ok(paymentService.processPayment(request));
    }

    @Operation(summary = "Send 50 sample payment transaction to Kafka TRANSACTIONS topic.")
    @PostMapping("/fraud-test")
    public String sendTransaction() throws Exception {
        paymentService.sendTransaction();
        return "✅ Transaction sent to Kafka!";
    }
}
