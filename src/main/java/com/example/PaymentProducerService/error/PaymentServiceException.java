package com.example.PaymentProducerService.error;

public class PaymentServiceException extends RuntimeException {
    public PaymentServiceException(Throwable cause) {
        super(cause);
    }

    public PaymentServiceException(String message) {
        super(message);
    }
}
