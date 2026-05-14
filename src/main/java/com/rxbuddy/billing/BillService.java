package com.rxbuddy.billing;

import com.rxbuddy.billing.dto.BillRequest;
import com.rxbuddy.billing.dto.BillResponse;
import com.rxbuddy.billing.dto.TodaySummaryResponse;
import com.rxbuddy.catalog.product.Product;
import com.rxbuddy.catalog.product.ProductRepository;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.config.MetricsConfig;
import com.rxbuddy.common.event.BillEvent;
import com.rxbuddy.common.event.EventPublisher;
import com.rxbuddy.common.event.StockMovementEvent;
import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.common.util.DateTimeUtil;
import com.rxbuddy.configuration.DiscountConfigurationService;
import com.rxbuddy.doctor.DoctorService;
import com.rxbuddy.loyalty.LoyaltyService;
import com.rxbuddy.inventory.Stock;
import com.rxbuddy.inventory.StockMovement;
import com.rxbuddy.inventory.StockMovementRepository;
import com.rxbuddy.inventory.StockRepository;
import com.rxbuddy.tax.TaxConfiguration;
import com.rxbuddy.tax.TaxConfigurationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final BillRepository billRepository;
    private final BillSequenceRepository billSequenceRepository;
    private final BillPaymentRepository billPaymentRepository;
    private final ProductRepository productRepository;
    private final StockRepository stockRepository;
    private final StockMovementRepository stockMovementRepository;
    private final TaxConfigurationRepository taxConfigurationRepository;
    private final GstCalculationService gstCalculationService;
    private final DoctorService doctorService;
    private final LoyaltyService loyaltyService;
    private final EventPublisher eventPublisher;
    private final BillPostProcessingService billPostProcessingService;
    private final MetricsConfig metricsConfig;
    private final DiscountConfigurationService discountConfigService;

    public PageResponse<BillResponse> getAllBills(Long tenantId, Pageable pageable) {
        Page<Bill> page = billRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        return PageResponse.from(page, page.getContent().stream()
                .map(BillResponse::fromEntity).collect(Collectors.toList()));
    }

    public PageResponse<BillResponse> getBillsByDateRange(Long tenantId, LocalDate startDate,
                                                          LocalDate endDate, Pageable pageable) {
        Page<Bill> page = billRepository.findByTenantIdAndBillDateBetweenOrderByBillDateDesc(
                tenantId, startDate, endDate, pageable);
        return PageResponse.from(page, page.getContent().stream()
                .map(BillResponse::fromEntity).collect(Collectors.toList()));
    }

    public PageResponse<BillResponse> getBillsByStatus(Long tenantId, String status, Pageable pageable) {
        Page<Bill> page = billRepository.findByTenantIdAndStatusOrderByCreatedAtDesc(
                tenantId, status, pageable);
        return PageResponse.from(page, page.getContent().stream()
                .map(BillResponse::fromEntity).collect(Collectors.toList()));
    }

    public PageResponse<BillResponse> getBillsByCustomer(Long tenantId, Long customerId, Pageable pageable) {
        Page<Bill> page = billRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(
                tenantId, customerId, pageable);
        return PageResponse.from(page, page.getContent().stream()
                .map(BillResponse::fromEntity).collect(Collectors.toList()));
    }

    public List<BillResponse> getRecentBillsByCustomer(Long tenantId, Long customerId) {
        return billRepository.findTop10ByTenantIdAndCustomerIdAndIsDraftFalseOrderByCreatedAtDesc(
                tenantId, customerId).stream()
                .map(BillResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<BillResponse> getDraftBills(Long tenantId) {
        return billRepository.findByTenantIdAndIsDraftTrueOrderByCreatedAtDesc(tenantId).stream()
                .map(BillResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public BillResponse getBillById(Long id, Long tenantId) {
        Bill bill = billRepository.findByIdWithItemsAndPayments(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill", "id", id));
        return BillResponse.fromEntity(bill);
    }

    public TodaySummaryResponse getTodaySummary(Long tenantId) {
        LocalDate today = DateTimeUtil.todayIST();
        long totalBills = billRepository.countTodayBills(tenantId, today);
        BigDecimal totalAmount = billRepository.sumTodayTotalAmount(tenantId, today);
        BigDecimal totalPaid = billRepository.sumTodayPaidAmount(tenantId, today);
        BigDecimal totalUnpaid = totalAmount.subtract(totalPaid);

        return TodaySummaryResponse.builder()
                .totalBills(totalBills)
                .totalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP))
                .totalPaid(totalPaid.setScale(2, RoundingMode.HALF_UP))
                .totalUnpaid(totalUnpaid.setScale(2, RoundingMode.HALF_UP))
                .build();
    }

    @Transactional
    public BillResponse createBill(BillRequest request, Long tenantId, Long storeId, Long userId) {
        // 1. Generate bill number
        String billNumber = generateBillNumber(tenantId, storeId);

        LocalDate billDate = request.getBillDate() != null ? request.getBillDate() : DateTimeUtil.todayIST();
        Boolean isDraft = request.getIsDraft() != null && request.getIsDraft();

        // 2. Build the bill
        Bill bill = Bill.builder()
                .storeId(storeId)
                .billNumber(billNumber)
                .customerId(request.getCustomerId())
                .doctorId(request.getDoctorId())
                .billDate(billDate)
                .isDraft(isDraft)
                .notes(request.getNotes())
                .createdByUserId(userId)
                .subtotal(BigDecimal.ZERO)
                .taxAmount(BigDecimal.ZERO)
                .cgstAmount(BigDecimal.ZERO)
                .sgstAmount(BigDecimal.ZERO)
                .discountAmount(BigDecimal.ZERO)
                .discountPercentage(request.getDiscountPercentage() != null
                        ? request.getDiscountPercentage() : BigDecimal.ZERO)
                .totalAmount(BigDecimal.ZERO)
                .paidAmount(BigDecimal.ZERO)
                .balanceAmount(BigDecimal.ZERO)
                .roundOff(BigDecimal.ZERO)
                .build();
        bill.setTenantId(tenantId);

        // 3. Process items
        BigDecimal billSubtotal = BigDecimal.ZERO;
        BigDecimal billTaxAmount = BigDecimal.ZERO;
        BigDecimal billCgstAmount = BigDecimal.ZERO;
        BigDecimal billSgstAmount = BigDecimal.ZERO;
        BigDecimal billItemDiscountTotal = BigDecimal.ZERO;

        for (BillRequest.BillItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "id", itemReq.getProductId()));

            // Calculate item amounts
            BigDecimal itemSubtotal = itemReq.getUnitPrice()
                    .multiply(BigDecimal.valueOf(itemReq.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            // Item discount — use manual if provided, otherwise auto-lookup from config
            BigDecimal itemDiscountPct = itemReq.getDiscountPercentage() != null
                    ? itemReq.getDiscountPercentage() : BigDecimal.ZERO;
            if (itemDiscountPct.compareTo(BigDecimal.ZERO) == 0) {
                // Auto-apply discount from configuration (product > category > default)
                Long catId = product.getCategory() != null ? product.getCategory().getId() : null;
                itemDiscountPct = discountConfigService.getApplicableDiscount(
                        tenantId, product.getId(), catId, null);
            }
            BigDecimal itemDiscountAmt = itemSubtotal.multiply(itemDiscountPct)
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP);
            BigDecimal taxableAmount = itemSubtotal.subtract(itemDiscountAmt);

            // Determine tax percentage
            BigDecimal taxPct = resolveItemTaxPercentage(itemReq.getTaxPercentage(),
                    product.getHsnCode(), tenantId);

            // Calculate GST
            GstCalculationService.GstBreakdown gst = gstCalculationService.calculateGst(taxableAmount, taxPct);

            BigDecimal itemTotal = taxableAmount.add(gst.getTotalTax());

            BillItem billItem = BillItem.builder()
                    .tenantId(tenantId)
                    .productId(product.getId())
                    .batchId(itemReq.getBatchId())
                    .productName(product.getName())
                    .hsnCode(product.getHsnCode())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(itemReq.getUnitPrice())
                    .discountPercentage(itemDiscountPct)
                    .discountAmount(itemDiscountAmt)
                    .taxPercentage(taxPct)
                    .cgstPercentage(gst.getCgstPercentage())
                    .sgstPercentage(gst.getSgstPercentage())
                    .taxAmount(gst.getTotalTax())
                    .totalAmount(itemTotal)
                    .createdAt(LocalDateTime.now())
                    .build();

            bill.addItem(billItem);

            billSubtotal = billSubtotal.add(itemSubtotal);
            billTaxAmount = billTaxAmount.add(gst.getTotalTax());
            billCgstAmount = billCgstAmount.add(gst.getCgstAmount());
            billSgstAmount = billSgstAmount.add(gst.getSgstAmount());
            billItemDiscountTotal = billItemDiscountTotal.add(itemDiscountAmt);
        }

        // 4. Apply bill-level discount
        BigDecimal billDiscountPct = bill.getDiscountPercentage();
        BigDecimal billDiscountAmt = billItemDiscountTotal;
        if (billDiscountPct.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal additionalDiscount = billSubtotal.multiply(billDiscountPct)
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP);
            billDiscountAmt = billDiscountAmt.add(additionalDiscount);
        }

        // 5. Calculate total
        BigDecimal totalBeforeRound = billSubtotal.subtract(billDiscountAmt).add(billTaxAmount);
        BigDecimal roundedTotal = totalBeforeRound.setScale(0, RoundingMode.HALF_UP);
        BigDecimal roundOff = roundedTotal.subtract(totalBeforeRound).setScale(2, RoundingMode.HALF_UP);

        bill.setSubtotal(billSubtotal.setScale(2, RoundingMode.HALF_UP));
        bill.setTaxAmount(billTaxAmount.setScale(2, RoundingMode.HALF_UP));
        bill.setCgstAmount(billCgstAmount.setScale(2, RoundingMode.HALF_UP));
        bill.setSgstAmount(billSgstAmount.setScale(2, RoundingMode.HALF_UP));
        bill.setDiscountAmount(billDiscountAmt.setScale(2, RoundingMode.HALF_UP));
        bill.setTotalAmount(roundedTotal.setScale(2, RoundingMode.HALF_UP));
        bill.setRoundOff(roundOff);

        // 6. Process payments
        BigDecimal totalPaid = BigDecimal.ZERO;
        if (request.getPayments() != null) {
            for (BillRequest.PaymentRequest payReq : request.getPayments()) {
                BillPayment payment = BillPayment.builder()
                        .tenantId(tenantId)
                        .paymentMode(payReq.getPaymentMode())
                        .amount(payReq.getAmount().setScale(2, RoundingMode.HALF_UP))
                        .referenceNumber(payReq.getReferenceNumber())
                        .receivedBy(userId)
                        .paymentDate(LocalDateTime.now())
                        .createdAt(LocalDateTime.now())
                        .build();
                bill.addPayment(payment);
                totalPaid = totalPaid.add(payReq.getAmount());
            }
        }

        // 6b. Handle wallet redemption
        BigDecimal walletUsed = BigDecimal.ZERO;
        if (request.getWalletRedeemAmount() != null && request.getWalletRedeemAmount().compareTo(BigDecimal.ZERO) > 0
                && request.getCustomerId() != null && !isDraft) {
            walletUsed = request.getWalletRedeemAmount().setScale(2, RoundingMode.HALF_UP);
        }
        bill.setWalletAmountUsed(walletUsed);

        BigDecimal effectivePaid = totalPaid.add(walletUsed);
        bill.setPaidAmount(effectivePaid.setScale(2, RoundingMode.HALF_UP));
        bill.setBalanceAmount(roundedTotal.subtract(effectivePaid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));

        // 7. Determine status
        if (isDraft) {
            bill.setStatus("DRAFT");
        } else {
            bill.setStatus(determineStatus(effectivePaid, roundedTotal));
        }

        // 8. Save bill (cascade saves items and payments)
        Bill savedBill = billRepository.save(bill);

        // 9. Deduct stock if not draft
        if (!isDraft) {
            deductStockForBill(savedBill, tenantId, storeId, userId);
        }

        // 9b-11. Async post-processing: wallet redemption, doctor commission, loyalty points
        if (!isDraft) {
            if (walletUsed.compareTo(BigDecimal.ZERO) > 0 && savedBill.getCustomerId() != null) {
                billPostProcessingService.processWalletRedemption(
                        savedBill.getCustomerId(), tenantId, walletUsed, savedBill.getId(), userId);
            }

            if (savedBill.getDoctorId() != null) {
                billPostProcessingService.processDoctorCommission(
                        savedBill.getDoctorId(), savedBill.getId(), savedBill.getTotalAmount(), tenantId);
            }

            if (savedBill.getCustomerId() != null) {
                billPostProcessingService.processLoyaltyEarning(
                        savedBill.getCustomerId(), tenantId, savedBill.getTotalAmount(), savedBill.getId(), userId);
            }
        }

        log.info("Bill created: {} for tenant: {}", savedBill.getBillNumber(), tenantId);
        metricsConfig.getBillsCreatedCounter().increment();

        // Publish bill created event to Kafka
        if (!isDraft) {
            eventPublisher.publishBillEvent(BillEvent.builder()
                    .eventType("CREATED")
                    .billId(savedBill.getId())
                    .billNumber(savedBill.getBillNumber())
                    .tenantId(tenantId)
                    .storeId(storeId)
                    .customerId(savedBill.getCustomerId())
                    .doctorId(savedBill.getDoctorId())
                    .userId(userId)
                    .totalAmount(savedBill.getTotalAmount())
                    .paidAmount(savedBill.getPaidAmount())
                    .status(savedBill.getStatus())
                    .billDate(savedBill.getBillDate())
                    .timestamp(LocalDateTime.now())
                    .itemCount(request.getItems().size())
                    .build());
        }

        return BillResponse.fromEntity(savedBill);
    }

    @Transactional
    public BillResponse addPayment(Long billId, BillRequest.PaymentRequest paymentRequest,
                                   Long tenantId, Long userId) {
        Bill bill = billRepository.findByIdWithItemsAndPayments(billId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill", "id", billId));

        if ("CANCELLED".equals(bill.getStatus())) {
            throw new BadRequestException("Cannot add payment to a cancelled bill");
        }
        if ("PAID".equals(bill.getStatus())) {
            throw new BadRequestException("Bill is already fully paid");
        }

        BillPayment payment = BillPayment.builder()
                .tenantId(tenantId)
                .paymentMode(paymentRequest.getPaymentMode())
                .amount(paymentRequest.getAmount().setScale(2, RoundingMode.HALF_UP))
                .referenceNumber(paymentRequest.getReferenceNumber())
                .receivedBy(userId)
                .paymentDate(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .build();

        bill.addPayment(payment);

        // Recalculate paid and balance
        BigDecimal newPaidTotal = bill.getPayments().stream()
                .map(BillPayment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        bill.setPaidAmount(newPaidTotal.setScale(2, RoundingMode.HALF_UP));
        bill.setBalanceAmount(bill.getTotalAmount().subtract(newPaidTotal).setScale(2, RoundingMode.HALF_UP));
        bill.setStatus(determineStatus(newPaidTotal, bill.getTotalAmount()));

        Bill savedBill = billRepository.save(bill);
        log.info("Payment added to bill: {} amount: {}", savedBill.getBillNumber(), paymentRequest.getAmount());
        return BillResponse.fromEntity(savedBill);
    }

    @Transactional
    public BillResponse cancelBill(Long billId, Long tenantId, Long storeId, Long userId) {
        Bill bill = billRepository.findByIdWithItemsAndPayments(billId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill", "id", billId));

        if ("CANCELLED".equals(bill.getStatus())) {
            throw new BadRequestException("Bill is already cancelled");
        }

        boolean wasDraft = Boolean.TRUE.equals(bill.getIsDraft());
        bill.setStatus("CANCELLED");

        // Restore stock if bill was not a draft (stock was deducted)
        if (!wasDraft) {
            restoreStockForBill(bill, tenantId, storeId, userId);
        }

        Bill savedBill = billRepository.save(bill);
        log.info("Bill cancelled: {} for tenant: {}", savedBill.getBillNumber(), tenantId);
        metricsConfig.getBillsCancelledCounter().increment();

        // Publish bill cancelled event to Kafka
        eventPublisher.publishBillCancelledEvent(BillEvent.builder()
                .eventType("CANCELLED")
                .billId(savedBill.getId())
                .billNumber(savedBill.getBillNumber())
                .tenantId(tenantId)
                .storeId(storeId)
                .userId(userId)
                .totalAmount(savedBill.getTotalAmount())
                .status("CANCELLED")
                .billDate(savedBill.getBillDate())
                .timestamp(LocalDateTime.now())
                .itemCount(bill.getItems().size())
                .build());

        return BillResponse.fromEntity(savedBill);
    }

    // ----- Private helpers -----

    private String generateBillNumber(Long tenantId, Long storeId) {
        String financialYear = DateTimeUtil.getCurrentFinancialYear();
        Long effectiveStoreId = storeId != null ? storeId : 0L;

        BillSequence sequence = billSequenceRepository
                .findByTenantIdAndStoreIdAndFinancialYearForUpdate(tenantId, effectiveStoreId, financialYear)
                .orElseGet(() -> {
                    BillSequence newSeq = BillSequence.builder()
                            .tenantId(tenantId)
                            .storeId(effectiveStoreId)
                            .currentSequence(0L)
                            .prefix("INV")
                            .financialYear(financialYear)
                            .build();
                    return billSequenceRepository.save(newSeq);
                });

        sequence.setCurrentSequence(sequence.getCurrentSequence() + 1);
        billSequenceRepository.save(sequence);

        return String.format("%s/%s/%05d", sequence.getPrefix(), financialYear, sequence.getCurrentSequence());
    }

    private BigDecimal resolveItemTaxPercentage(BigDecimal requestedTaxPct, String hsnCode, Long tenantId) {
        // If explicitly provided in request, use it
        if (requestedTaxPct != null) {
            return requestedTaxPct;
        }

        // Try to look up by HSN code from tax configuration
        if (hsnCode != null && !hsnCode.isBlank()) {
            List<TaxConfiguration> taxConfigs = taxConfigurationRepository
                    .findByTenantIdAndIsActiveTrueOrderByPercentageAsc(tenantId);
            for (TaxConfiguration config : taxConfigs) {
                if (config.getHsnCodes() != null) {
                    String[] codes = config.getHsnCodes().split(",");
                    for (String code : codes) {
                        if (code.trim().equals(hsnCode.trim())) {
                            return config.getPercentage();
                        }
                    }
                }
            }
        }

        // Fall back to default tax config
        Optional<TaxConfiguration> defaultTax = taxConfigurationRepository
                .findByTenantIdAndIsDefaultTrue(tenantId);
        return defaultTax.map(TaxConfiguration::getPercentage).orElse(BigDecimal.ZERO);
    }

    private void deductStockForBill(Bill bill, Long tenantId, Long storeId, Long userId) {
        for (BillItem item : bill.getItems()) {
            Optional<Stock> stockOpt = stockRepository.findByProductIdAndTenantId(item.getProductId(), tenantId);
            if (stockOpt.isPresent()) {
                Stock stock = stockOpt.get();
                stock.setQuantity(stock.getQuantity() - item.getQuantity());
                stockRepository.save(stock);
            } else {
                log.warn("No stock record found for product: {} tenant: {}, creating with negative quantity",
                        item.getProductId(), tenantId);
                Stock newStock = Stock.builder()
                        .productId(item.getProductId())
                        .tenantId(tenantId)
                        .storeId(storeId)
                        .quantity(-item.getQuantity())
                        .build();
                stockRepository.save(newStock);
            }

            StockMovement movement = StockMovement.builder()
                    .productId(item.getProductId())
                    .tenantId(tenantId)
                    .storeId(storeId)
                    .batchId(item.getBatchId())
                    .movementType("OUT")
                    .quantity(item.getQuantity())
                    .referenceType("SALE")
                    .referenceId(bill.getId())
                    .performedBy(userId)
                    .reason("Bill: " + bill.getBillNumber())
                    .createdAt(LocalDateTime.now())
                    .build();
            stockMovementRepository.save(movement);

            // Publish stock movement event
            eventPublisher.publishStockMovementEvent(StockMovementEvent.builder()
                    .tenantId(tenantId)
                    .storeId(storeId)
                    .productId(item.getProductId())
                    .batchId(item.getBatchId())
                    .movementType("OUT")
                    .quantity(item.getQuantity())
                    .referenceType("SALE")
                    .referenceId(bill.getId())
                    .performedBy(userId)
                    .reason("Bill: " + bill.getBillNumber())
                    .timestamp(LocalDateTime.now())
                    .build());
        }
    }

    private void restoreStockForBill(Bill bill, Long tenantId, Long storeId, Long userId) {
        for (BillItem item : bill.getItems()) {
            Optional<Stock> stockOpt = stockRepository.findByProductIdAndTenantId(item.getProductId(), tenantId);
            if (stockOpt.isPresent()) {
                Stock stock = stockOpt.get();
                stock.setQuantity(stock.getQuantity() + item.getQuantity());
                stockRepository.save(stock);
            }

            StockMovement movement = StockMovement.builder()
                    .productId(item.getProductId())
                    .tenantId(tenantId)
                    .storeId(storeId)
                    .batchId(item.getBatchId())
                    .movementType("IN")
                    .quantity(item.getQuantity())
                    .referenceType("RETURN")
                    .referenceId(bill.getId())
                    .performedBy(userId)
                    .reason("Cancelled bill: " + bill.getBillNumber())
                    .createdAt(LocalDateTime.now())
                    .build();
            stockMovementRepository.save(movement);
        }
    }

    private String determineStatus(BigDecimal paidAmount, BigDecimal totalAmount) {
        if (paidAmount.compareTo(totalAmount) >= 0) {
            return "PAID";
        } else if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            return "PARTIAL";
        }
        return "UNPAID";
    }
}
