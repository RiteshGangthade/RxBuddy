package com.rxbuddy.billing;

import com.rxbuddy.billing.dto.BillRequest;
import com.rxbuddy.billing.dto.BillResponse;
import com.rxbuddy.catalog.product.Product;
import com.rxbuddy.catalog.product.ProductRepository;
import com.rxbuddy.common.config.MetricsConfig;
import com.rxbuddy.common.event.EventPublisher;
import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.inventory.Stock;
import com.rxbuddy.inventory.StockMovementRepository;
import com.rxbuddy.inventory.StockRepository;
import com.rxbuddy.tax.TaxConfigurationRepository;
import io.micrometer.core.instrument.Counter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Bill Service Tests")
class BillServiceTest {

    @Mock private BillRepository billRepository;
    @Mock private BillSequenceRepository billSequenceRepository;
    @Mock private BillPaymentRepository billPaymentRepository;
    @Mock private ProductRepository productRepository;
    @Mock private StockRepository stockRepository;
    @Mock private StockMovementRepository stockMovementRepository;
    @Mock private TaxConfigurationRepository taxConfigurationRepository;
    @Mock private GstCalculationService gstCalculationService;
    @Mock private com.rxbuddy.doctor.DoctorService doctorService;
    @Mock private com.rxbuddy.loyalty.LoyaltyService loyaltyService;
    @Mock private EventPublisher eventPublisher;
    @Mock private BillPostProcessingService billPostProcessingService;
    @Mock private MetricsConfig metricsConfig;
    @Mock private Counter mockCounter;

    @InjectMocks
    private BillService billService;

    private static final Long TENANT_ID = 1L;
    private static final Long STORE_ID = 1L;
    private static final Long USER_ID = 1L;

    @BeforeEach
    void setUp() {
        lenient().when(metricsConfig.getBillsCreatedCounter()).thenReturn(mockCounter);
        lenient().when(metricsConfig.getBillsCancelledCounter()).thenReturn(mockCounter);
    }

    @Test
    @DisplayName("Should create bill with single item and PAID status")
    void shouldCreateBillWithSingleItem() {
        // Arrange
        Product product = Product.builder().name("Paracetamol").hsnCode("3004").build();
        product.setId(1L);

        BillRequest.BillItemRequest itemReq = new BillRequest.BillItemRequest();
        itemReq.setProductId(1L);
        itemReq.setQuantity(10);
        itemReq.setUnitPrice(new BigDecimal("50.00"));
        itemReq.setTaxPercentage(new BigDecimal("12"));

        BillRequest.PaymentRequest payReq = new BillRequest.PaymentRequest();
        payReq.setPaymentMode("CASH");
        payReq.setAmount(new BigDecimal("560"));

        BillRequest request = new BillRequest();
        request.setItems(List.of(itemReq));
        request.setPayments(List.of(payReq));

        BillSequence seq = BillSequence.builder()
                .tenantId(TENANT_ID).storeId(STORE_ID)
                .currentSequence(0L).prefix("INV").financialYear("2026-27").build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(billSequenceRepository.findByTenantIdAndStoreIdAndFinancialYearForUpdate(any(), any(), any()))
                .thenReturn(Optional.of(seq));
        when(gstCalculationService.calculateGst(any(), any()))
                .thenReturn(GstCalculationService.GstBreakdown.builder()
                        .cgstPercentage(new BigDecimal("6.00"))
                        .sgstPercentage(new BigDecimal("6.00"))
                        .cgstAmount(new BigDecimal("30.00"))
                        .sgstAmount(new BigDecimal("30.00"))
                        .totalTax(new BigDecimal("60.00"))
                        .build());
        when(billRepository.save(any(Bill.class))).thenAnswer(inv -> {
            Bill bill = inv.getArgument(0);
            bill.setId(100L);
            return bill;
        });
        when(stockRepository.findByProductIdAndTenantId(any(), any()))
                .thenReturn(Optional.of(Stock.builder().productId(1L).quantity(100).build()));

        // Act
        BillResponse response = billService.createBill(request, TENANT_ID, STORE_ID, USER_ID);

        // Assert
        assertNotNull(response);
        assertEquals("PAID", response.getStatus());
        verify(billRepository, times(1)).save(any(Bill.class));
        verify(eventPublisher).publishBillEvent(any());
        verify(mockCounter).increment(); // metricsConfig.getBillsCreatedCounter()
    }

    @Test
    @DisplayName("Should not publish event for draft bills")
    void shouldNotPublishEventForDraftBills() {
        Product product = Product.builder().name("Amoxicillin").hsnCode("3004").build();
        product.setId(1L);

        BillRequest.BillItemRequest itemReq = new BillRequest.BillItemRequest();
        itemReq.setProductId(1L);
        itemReq.setQuantity(5);
        itemReq.setUnitPrice(new BigDecimal("100.00"));
        itemReq.setTaxPercentage(BigDecimal.ZERO);

        BillRequest request = new BillRequest();
        request.setItems(List.of(itemReq));
        request.setIsDraft(true);

        BillSequence seq = BillSequence.builder()
                .tenantId(TENANT_ID).storeId(STORE_ID)
                .currentSequence(0L).prefix("INV").financialYear("2026-27").build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(billSequenceRepository.findByTenantIdAndStoreIdAndFinancialYearForUpdate(any(), any(), any()))
                .thenReturn(Optional.of(seq));
        when(gstCalculationService.calculateGst(any(), any()))
                .thenReturn(GstCalculationService.GstBreakdown.builder()
                        .cgstPercentage(BigDecimal.ZERO).sgstPercentage(BigDecimal.ZERO)
                        .cgstAmount(BigDecimal.ZERO).sgstAmount(BigDecimal.ZERO)
                        .totalTax(BigDecimal.ZERO).build());
        when(billRepository.save(any(Bill.class))).thenAnswer(inv -> {
            Bill bill = inv.getArgument(0);
            bill.setId(101L);
            return bill;
        });

        BillResponse response = billService.createBill(request, TENANT_ID, STORE_ID, USER_ID);

        assertEquals("DRAFT", response.getStatus());
        verify(eventPublisher, never()).publishBillEvent(any());
        verify(stockRepository, never()).findByProductIdAndTenantId(any(), any());
    }

    @Test
    @DisplayName("Should cancel bill and restore stock")
    void shouldCancelBillAndRestoreStock() {
        Bill bill = Bill.builder()
                .storeId(STORE_ID).billNumber("INV/2026-27/00001").status("PAID")
                .isDraft(false).totalAmount(new BigDecimal("1000.00"))
                .billDate(java.time.LocalDate.now())
                .build();
        bill.setId(1L);
        bill.setTenantId(TENANT_ID);

        BillItem item = BillItem.builder()
                .productId(1L).quantity(5).build();
        bill.setItems(new java.util.HashSet<>(Set.of(item)));
        bill.setPayments(new java.util.HashSet<>());

        when(billRepository.findByIdWithItemsAndPayments(1L, TENANT_ID)).thenReturn(Optional.of(bill));
        when(billRepository.save(any(Bill.class))).thenReturn(bill);
        when(stockRepository.findByProductIdAndTenantId(1L, TENANT_ID))
                .thenReturn(Optional.of(Stock.builder().productId(1L).quantity(95).build()));

        BillResponse response = billService.cancelBill(1L, TENANT_ID, STORE_ID, USER_ID);

        assertEquals("CANCELLED", response.getStatus());
        verify(stockRepository).save(any(Stock.class));
        verify(stockMovementRepository).save(any());
        verify(eventPublisher).publishBillCancelledEvent(any());
    }

    @Test
    @DisplayName("Should throw exception when cancelling already cancelled bill")
    void shouldThrowForAlreadyCancelledBill() {
        Bill bill = Bill.builder().status("CANCELLED").build();
        bill.setId(1L);
        bill.setTenantId(TENANT_ID);

        when(billRepository.findByIdWithItemsAndPayments(1L, TENANT_ID)).thenReturn(Optional.of(bill));

        assertThrows(BadRequestException.class, () ->
                billService.cancelBill(1L, TENANT_ID, STORE_ID, USER_ID));
    }

    @Test
    @DisplayName("Should throw when adding payment to fully paid bill")
    void shouldThrowWhenAddingPaymentToFullyPaidBill() {
        Bill bill = Bill.builder().status("PAID").build();
        bill.setId(1L);
        bill.setTenantId(TENANT_ID);

        when(billRepository.findByIdWithItemsAndPayments(1L, TENANT_ID)).thenReturn(Optional.of(bill));

        BillRequest.PaymentRequest payReq = new BillRequest.PaymentRequest();
        payReq.setAmount(new BigDecimal("100"));
        payReq.setPaymentMode("CASH");

        assertThrows(BadRequestException.class, () ->
                billService.addPayment(1L, payReq, TENANT_ID, USER_ID));
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException for non-existent bill")
    void shouldThrowForNonExistentBill() {
        when(billRepository.findByIdWithItemsAndPayments(999L, TENANT_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                billService.getBillById(999L, TENANT_ID));
    }
}
