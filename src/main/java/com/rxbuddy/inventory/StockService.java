package com.rxbuddy.inventory;

import com.rxbuddy.catalog.product.Product;
import com.rxbuddy.catalog.product.ProductRepository;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.inventory.dto.StockAdjustmentRequest;
import com.rxbuddy.inventory.dto.StockMovementResponse;
import com.rxbuddy.inventory.dto.StockResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StockService {

    private final StockRepository stockRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ProductRepository productRepository;

    public List<StockResponse> getStockByTenant(Long tenantId) {
        List<Stock> stocks = stockRepository.findByTenantId(tenantId);

        // Batch-load product info
        List<Long> productIds = stocks.stream().map(Stock::getProductId).toList();
        Map<Long, Product> productMap = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, p -> p));

        return stocks.stream()
                .map(stock -> {
                    Product product = productMap.get(stock.getProductId());
                    return StockResponse.fromStock(
                            stock,
                            product != null ? product.getName() : null,
                            product != null ? product.getBarcode() : null,
                            product != null ? product.getReorderLevel() : null
                    );
                })
                .toList();
    }

    public StockResponse getStockByProduct(Long productId, Long tenantId) {
        Stock stock = stockRepository.findByProductIdAndTenantId(productId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Stock", "productId", productId));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        return StockResponse.fromStock(stock, product.getName(), product.getBarcode(), product.getReorderLevel());
    }

    public PageResponse<StockMovementResponse> getMovements(Long tenantId, Pageable pageable) {
        Page<StockMovement> page = stockMovementRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);

        // Batch-load product names
        List<Long> productIds = page.getContent().stream().map(StockMovement::getProductId).distinct().toList();
        Map<Long, String> productNames = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Product::getName));

        List<StockMovementResponse> responses = page.getContent().stream()
                .map(m -> StockMovementResponse.fromEntity(m, productNames.getOrDefault(m.getProductId(), null)))
                .toList();

        return PageResponse.from(page, responses);
    }

    public PageResponse<StockMovementResponse> getMovementsByProduct(Long productId, Long tenantId, Pageable pageable) {
        Page<StockMovement> page = stockMovementRepository.findByProductIdAndTenantIdOrderByCreatedAtDesc(productId, tenantId, pageable);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        List<StockMovementResponse> responses = page.getContent().stream()
                .map(m -> StockMovementResponse.fromEntity(m, product.getName()))
                .toList();

        return PageResponse.from(page, responses);
    }

    @Transactional
    public StockResponse adjustStock(StockAdjustmentRequest request, Long tenantId, Long userId) {
        Product product = productRepository.findByIdAndTenantIdAndDeletedAtIsNull(request.getProductId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", request.getProductId()));

        // Find or create stock entry
        Stock stock = stockRepository.findByProductIdAndTenantId(request.getProductId(), tenantId)
                .orElseGet(() -> {
                    Stock newStock = Stock.builder()
                            .productId(request.getProductId())
                            .tenantId(tenantId)
                            .storeId(product.getStoreId())
                            .quantity(0)
                            .build();
                    return stockRepository.save(newStock);
                });

        // Calculate new quantity based on movement type
        int quantityDelta;
        switch (request.getMovementType().toUpperCase()) {
            case "IN":
                quantityDelta = request.getQuantity();
                break;
            case "OUT":
                quantityDelta = -request.getQuantity();
                if (stock.getQuantity() + quantityDelta < 0) {
                    throw new BadRequestException("Insufficient stock. Available: " + stock.getQuantity());
                }
                break;
            case "ADJUSTMENT":
                // For adjustment, quantity is the absolute new value
                quantityDelta = request.getQuantity() - stock.getQuantity();
                break;
            default:
                throw new BadRequestException("Invalid movement type: " + request.getMovementType());
        }

        stock.setQuantity(stock.getQuantity() + quantityDelta);
        stock.setUpdatedAt(LocalDateTime.now());
        stockRepository.save(stock);

        // Create stock movement record
        StockMovement movement = StockMovement.builder()
                .productId(request.getProductId())
                .tenantId(tenantId)
                .storeId(stock.getStoreId())
                .batchId(request.getBatchId())
                .movementType(request.getMovementType().toUpperCase())
                .quantity(request.getQuantity())
                .reason(request.getReason())
                .referenceType("MANUAL")
                .performedBy(userId)
                .notes(request.getNotes())
                .createdAt(LocalDateTime.now())
                .build();
        stockMovementRepository.save(movement);

        return StockResponse.fromStock(stock, product.getName(), product.getBarcode(), product.getReorderLevel());
    }

    /**
     * Internal method for updating stock quantity, used by billing and other services.
     */
    @Transactional
    public void updateStockQuantity(Long productId, Long tenantId, Long storeId, int quantityDelta) {
        Stock stock = stockRepository.findByProductIdAndTenantId(productId, tenantId)
                .orElseGet(() -> {
                    Stock newStock = Stock.builder()
                            .productId(productId)
                            .tenantId(tenantId)
                            .storeId(storeId)
                            .quantity(0)
                            .build();
                    return stockRepository.save(newStock);
                });

        stock.setQuantity(stock.getQuantity() + quantityDelta);
        stock.setUpdatedAt(LocalDateTime.now());
        stockRepository.save(stock);
    }
}
