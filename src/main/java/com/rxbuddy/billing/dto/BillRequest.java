package com.rxbuddy.billing.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillRequest {

    private Long customerId;

    private Long doctorId;

    private LocalDate billDate;

    @Builder.Default
    private Boolean isDraft = false;

    private String notes;

    private BigDecimal discountPercentage;

    private BigDecimal walletRedeemAmount;

    @NotEmpty(message = "Bill must have at least one item")
    @Valid
    private List<BillItemRequest> items;

    private List<@Valid PaymentRequest> payments;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BillItemRequest {

        @NotNull(message = "Product ID is required")
        private Long productId;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;

        @NotNull(message = "Unit price is required")
        private BigDecimal unitPrice;

        private BigDecimal discountPercentage;

        private BigDecimal taxPercentage;

        private Long batchId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentRequest {

        @NotBlank(message = "Payment mode is required")
        private String paymentMode;

        @NotNull(message = "Payment amount is required")
        private BigDecimal amount;

        private String referenceNumber;
    }
}
