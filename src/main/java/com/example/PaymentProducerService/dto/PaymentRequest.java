package com.example.PaymentProducerService.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
public class PaymentRequest {

    @Schema(type = "integer", example = "1", description = "Unique identifier")
    private Long id;
    @NotBlank
    @Schema(type = "string", example = "ACC123456", description = "Account number")
    private String accountNumber;
    @Schema(type = "number", format = "decimal", example = "1500.75", description = "Payment amount")
    private BigDecimal amount;
    @NotBlank
    @Schema(type = "string", example = "PENDING", description = "Payment status")
    private String status;
    @NotNull
    private LocalDateTime createdAt;
    @NotNull
    private LocalDateTime updatedAt;
}
