package com.rxbuddy.billing.dto;

import com.rxbuddy.billing.Bill;
import com.rxbuddy.billing.BillItem;
import com.rxbuddy.billing.BillPayment;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillResponse {

    private Long id;
    private Long tenantId;
    private Long storeId;
    private String billNumber;
    private Long customerId;
    private String customerName;
    private Long doctorId;
    private String doctorName;
    private LocalDate billDate;
    private BigDecimal subtotal;
    private BigDecimal taxAmount;
    private BigDecimal cgstAmount;
    private BigDecimal sgstAmount;
    private BigDecimal discountPercentage;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;
    private BigDecimal paidAmount;
    private BigDecimal walletAmountUsed;
    private BigDecimal balanceAmount;
    private BigDecimal roundOff;
    private String status;
    private Boolean isDraft;
    private String notes;
    private Long createdByUserId;
    private String createdByName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ItemResponse> items;
    private List<PaymentResponse> payments;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemResponse {
        private Long id;
        private Long productId;
        private Long batchId;
        private String productName;
        private String hsnCode;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal discountPercentage;
        private BigDecimal discountAmount;
        private BigDecimal taxPercentage;
        private BigDecimal cgstPercentage;
        private BigDecimal sgstPercentage;
        private BigDecimal taxAmount;
        private BigDecimal totalAmount;
        private BigDecimal walletPointsEarned;
        private LocalDateTime createdAt;

        public static ItemResponse fromEntity(BillItem item) {
            return ItemResponse.builder()
                    .id(item.getId())
                    .productId(item.getProductId())
                    .batchId(item.getBatchId())
                    .productName(item.getProductName())
                    .hsnCode(item.getHsnCode())
                    .quantity(item.getQuantity())
                    .unitPrice(item.getUnitPrice())
                    .discountPercentage(item.getDiscountPercentage())
                    .discountAmount(item.getDiscountAmount())
                    .taxPercentage(item.getTaxPercentage())
                    .cgstPercentage(item.getCgstPercentage())
                    .sgstPercentage(item.getSgstPercentage())
                    .taxAmount(item.getTaxAmount())
                    .totalAmount(item.getTotalAmount())
                    .walletPointsEarned(item.getWalletPointsEarned())
                    .createdAt(item.getCreatedAt())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaymentResponse {
        private Long id;
        private String paymentMode;
        private BigDecimal amount;
        private LocalDateTime paymentDate;
        private String referenceNumber;
        private Long receivedBy;
        private String notes;
        private LocalDateTime createdAt;

        public static PaymentResponse fromEntity(BillPayment payment) {
            return PaymentResponse.builder()
                    .id(payment.getId())
                    .paymentMode(payment.getPaymentMode())
                    .amount(payment.getAmount())
                    .paymentDate(payment.getPaymentDate())
                    .referenceNumber(payment.getReferenceNumber())
                    .receivedBy(payment.getReceivedBy())
                    .notes(payment.getNotes())
                    .createdAt(payment.getCreatedAt())
                    .build();
        }
    }

    public static BillResponse fromEntity(Bill bill) {
        return BillResponse.builder()
                .id(bill.getId())
                .tenantId(bill.getTenantId())
                .storeId(bill.getStoreId())
                .billNumber(bill.getBillNumber())
                .customerId(bill.getCustomerId())
                .doctorId(bill.getDoctorId())
                .billDate(bill.getBillDate())
                .subtotal(bill.getSubtotal())
                .taxAmount(bill.getTaxAmount())
                .cgstAmount(bill.getCgstAmount())
                .sgstAmount(bill.getSgstAmount())
                .discountPercentage(bill.getDiscountPercentage())
                .discountAmount(bill.getDiscountAmount())
                .totalAmount(bill.getTotalAmount())
                .paidAmount(bill.getPaidAmount())
                .walletAmountUsed(bill.getWalletAmountUsed())
                .balanceAmount(bill.getBalanceAmount())
                .roundOff(bill.getRoundOff())
                .status(bill.getStatus())
                .isDraft(bill.getIsDraft())
                .notes(bill.getNotes())
                .createdByUserId(bill.getCreatedByUserId())
                .createdAt(bill.getCreatedAt())
                .updatedAt(bill.getUpdatedAt())
                .items(bill.getItems() != null
                        ? bill.getItems().stream().map(ItemResponse::fromEntity).collect(Collectors.toList())
                        : List.of())
                .payments(bill.getPayments() != null
                        ? bill.getPayments().stream().map(PaymentResponse::fromEntity).collect(Collectors.toList())
                        : List.of())
                .build();
    }
}
