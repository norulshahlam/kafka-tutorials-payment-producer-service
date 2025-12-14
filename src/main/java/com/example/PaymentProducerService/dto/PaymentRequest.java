package com.example.PaymentProducerService.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRequest {

    @Schema(type = "integer", example = "1", description = "Unique identifier")
    private Integer id;
    @NotBlank
    @Schema(type = "string", example = "ACC123456", description = "Account number")
    private String accountNumber;
    @Schema(type = "number", format = "decimal", example = "1500.75", description = "Payment amount")
    private BigDecimal amount;
    @NotBlank
    @Schema(type = "string", example = "PENDING", description = "Payment status")
    private String status;
    @JsonFormat(pattern = "dd-MM-yyyy'T'HH:mm:ssXXX")
    @Schema(type = "string", example = "2025-12-14T17:37:06.396Z", description = "Creation timestamp")
    private OffsetDateTime createdAt;
    @Schema(type = "string", example = "2025-12-15T18:00:00.000Z", description = "Last update timestamp")
    @JsonFormat(pattern = "dd-MM-yyyy'T'HH:mm:ssXXX")
    private OffsetDateTime updatedAt;
}
