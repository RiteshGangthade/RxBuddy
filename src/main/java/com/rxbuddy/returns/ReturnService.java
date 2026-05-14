package com.rxbuddy.returns;

import com.rxbuddy.billing.Bill;
import com.rxbuddy.billing.BillRepository;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.inventory.Stock;
import com.rxbuddy.inventory.StockMovement;
import com.rxbuddy.inventory.StockMovementRepository;
import com.rxbuddy.inventory.StockRepository;
import com.rxbuddy.returns.dto.CreditDebitNoteResponse;
import com.rxbuddy.returns.dto.ReturnRequest;
import com.rxbuddy.returns.dto.ReturnResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReturnService {

    private final SaleReturnRepository saleReturnRepository;
    private final CreditDebitNoteRepository creditDebitNoteRepository;
    private final BillRepository billRepository;
    private final StockRepository stockRepository;
    private final StockMovementRepository stockMovementRepository;

    @Transactional(readOnly = true)
    public PageResponse<ReturnResponse> getReturns(Long tenantId, Pageable pageable) {
        Page<SaleReturn> page = saleReturnRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        return PageResponse.from(page, page.getContent().stream()
                .map(ReturnResponse::fromEntity)
                .collect(Collectors.toList()));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReturnResponse> getReturnsByStatus(Long tenantId, String status, Pageable pageable) {
        Page<SaleReturn> page = saleReturnRepository.findByTenantIdAndStatusOrderByCreatedAtDesc(
                tenantId, status.toUpperCase(), pageable);
        return PageResponse.from(page, page.getContent().stream()
                .map(ReturnResponse::fromEntity)
                .collect(Collectors.toList()));
    }

    @Transactional(readOnly = true)
    public ReturnResponse getReturnById(Long id, Long tenantId) {
        SaleReturn saleReturn = saleReturnRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("SaleReturn", "id", id));

        String billNumber = billRepository.findByIdWithItemsAndPayments(
                saleReturn.getOriginalBillId(), tenantId)
                .map(Bill::getBillNumber)
                .orElse(null);

        return ReturnResponse.fromEntity(saleReturn, billNumber);
    }

    @Transactional
    public ReturnResponse createReturn(ReturnRequest request, Long tenantId, Long storeId, Long userId) {
        // Validate bill exists and belongs to tenant
        Bill bill = billRepository.findByIdWithItemsAndPayments(request.getOriginalBillId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill", "id", request.getOriginalBillId()));

        if ("CANCELLED".equals(bill.getStatus())) {
            throw new BadRequestException("Cannot create return for a cancelled bill");
        }

        // Build the sale return entity
        SaleReturn saleReturn = SaleReturn.builder()
                .storeId(storeId)
                .originalBillId(bill.getId())
                .customerId(bill.getCustomerId())
                .returnDate(request.getReturnDate() != null ? request.getReturnDate() : LocalDate.now())
                .reason(request.getReason())
                .status("PENDING")
                .build();
        saleReturn.setTenantId(tenantId);

        // Add items and calculate total
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (ReturnRequest.ReturnItemRequest itemReq : request.getItems()) {
            BigDecimal unitPrice = itemReq.getUnitPrice() != null
                    ? itemReq.getUnitPrice()
                    : resolveUnitPriceFromBill(bill, itemReq.getProductId());

            BigDecimal itemTotal = unitPrice.multiply(BigDecimal.valueOf(itemReq.getQuantity()));

            SaleReturnItem item = SaleReturnItem.builder()
                    .productId(itemReq.getProductId())
                    .batchId(itemReq.getBatchId())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(unitPrice)
                    .totalAmount(itemTotal)
                    .reason(itemReq.getReason())
                    .restock(itemReq.getRestock() != null ? itemReq.getRestock() : true)
                    .build();

            saleReturn.addItem(item);
            totalAmount = totalAmount.add(itemTotal);
        }

        saleReturn.setTotalAmount(totalAmount);
        saleReturn.setReturnNumber("RET-" + System.currentTimeMillis());

        SaleReturn saved = saleReturnRepository.save(saleReturn);

        // Update return number to use the ID for readability
        saved.setReturnNumber("RET-" + saved.getId());
        saved = saleReturnRepository.save(saved);

        log.info("Created sale return {} for bill {} in tenant {}",
                saved.getReturnNumber(), bill.getBillNumber(), tenantId);

        return ReturnResponse.fromEntity(saved, bill.getBillNumber());
    }

    @Transactional
    public ReturnResponse approveReturn(Long id, Long tenantId, Long userId) {
        SaleReturn saleReturn = saleReturnRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("SaleReturn", "id", id));

        if (!"PENDING".equals(saleReturn.getStatus())) {
            throw new BadRequestException("Only PENDING returns can be approved. Current status: " + saleReturn.getStatus());
        }

        saleReturn.setStatus("COMPLETED");
        saleReturn.setProcessedBy(userId);
        saleReturn.setRefundAmount(saleReturn.getTotalAmount());

        // Restock items where restock=true
        for (SaleReturnItem item : saleReturn.getItems()) {
            if (Boolean.TRUE.equals(item.getRestock())) {
                restockItem(item, tenantId, saleReturn.getStoreId(), userId, saleReturn.getId());
            }
        }

        // Create credit note
        CreditDebitNote creditNote = CreditDebitNote.builder()
                .noteType("CREDIT")
                .customerId(saleReturn.getCustomerId())
                .originalBillId(saleReturn.getOriginalBillId())
                .returnId(saleReturn.getId())
                .amount(saleReturn.getTotalAmount())
                .reason("Credit note for return " + saleReturn.getReturnNumber())
                .status("ISSUED")
                .build();
        creditNote.setTenantId(tenantId);
        creditNote.setNoteNumber("CN-" + System.currentTimeMillis());

        CreditDebitNote savedNote = creditDebitNoteRepository.save(creditNote);
        savedNote.setNoteNumber("CN-" + savedNote.getId());
        creditDebitNoteRepository.save(savedNote);

        SaleReturn saved = saleReturnRepository.save(saleReturn);

        log.info("Approved sale return {} and created credit note {} in tenant {}",
                saved.getReturnNumber(), savedNote.getNoteNumber(), tenantId);

        return ReturnResponse.fromEntity(saved);
    }

    @Transactional
    public ReturnResponse rejectReturn(Long id, Long tenantId, Long userId) {
        SaleReturn saleReturn = saleReturnRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("SaleReturn", "id", id));

        if (!"PENDING".equals(saleReturn.getStatus())) {
            throw new BadRequestException("Only PENDING returns can be rejected. Current status: " + saleReturn.getStatus());
        }

        saleReturn.setStatus("REJECTED");
        saleReturn.setProcessedBy(userId);

        SaleReturn saved = saleReturnRepository.save(saleReturn);

        log.info("Rejected sale return {} in tenant {}", saved.getReturnNumber(), tenantId);

        return ReturnResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<CreditDebitNoteResponse> getCreditDebitNotes(Long tenantId, Pageable pageable) {
        Page<CreditDebitNote> page = creditDebitNoteRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        return PageResponse.from(page, page.getContent().stream()
                .map(CreditDebitNoteResponse::fromEntity)
                .collect(Collectors.toList()));
    }

    private void restockItem(SaleReturnItem item, Long tenantId, Long storeId, Long userId, Long returnId) {
        Stock stock = stockRepository.findByProductIdAndTenantId(item.getProductId(), tenantId)
                .orElse(Stock.builder()
                        .productId(item.getProductId())
                        .tenantId(tenantId)
                        .storeId(storeId)
                        .quantity(0)
                        .build());

        stock.setQuantity(stock.getQuantity() + item.getQuantity());
        stockRepository.save(stock);

        StockMovement movement = StockMovement.builder()
                .productId(item.getProductId())
                .tenantId(tenantId)
                .storeId(storeId)
                .batchId(item.getBatchId())
                .movementType("IN")
                .quantity(item.getQuantity())
                .reason("Return restock")
                .referenceType("RETURN")
                .referenceId(returnId)
                .performedBy(userId)
                .notes("Restocked via return approval")
                .createdAt(LocalDateTime.now())
                .build();
        stockMovementRepository.save(movement);

        log.debug("Restocked {} units of product {} for return {}",
                item.getQuantity(), item.getProductId(), returnId);
    }

    private BigDecimal resolveUnitPriceFromBill(Bill bill, Long productId) {
        if (bill.getItems() != null) {
            return bill.getItems().stream()
                    .filter(bi -> bi.getProductId().equals(productId))
                    .findFirst()
                    .map(bi -> bi.getUnitPrice())
                    .orElse(BigDecimal.ZERO);
        }
        return BigDecimal.ZERO;
    }
}
