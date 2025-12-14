package com.example.PaymentProducerService.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentEvent {
    private Long id;
    private String accountNumber;
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdAt;
}
