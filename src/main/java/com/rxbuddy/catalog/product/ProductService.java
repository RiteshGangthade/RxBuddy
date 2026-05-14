package com.rxbuddy.catalog.product;

import com.rxbuddy.catalog.category.Category;
import com.rxbuddy.catalog.category.CategoryRepository;
import com.rxbuddy.catalog.product.dto.ProductRequest;
import com.rxbuddy.catalog.product.dto.ProductResponse;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.exception.DuplicateResourceException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.inventory.Stock;
import com.rxbuddy.inventory.StockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductPriceRepository productPriceRepository;
    private final ProductBatchRepository productBatchRepository;
    private final CategoryRepository categoryRepository;
    private final StockRepository stockRepository;

    public PageResponse<ProductResponse> getAll(Long tenantId, Pageable pageable) {
        Page<Product> page = productRepository.findByTenantIdAndDeletedAtIsNull(tenantId, pageable);
        List<ProductResponse> responses = page.getContent().stream()
                .map(p -> ProductResponse.fromEntity(p, getStockQuantity(p.getId(), tenantId)))
                .toList();
        return PageResponse.from(page, responses);
    }

    public PageResponse<ProductResponse> getActive(Long tenantId, Pageable pageable) {
        Page<Product> page = productRepository.findByTenantIdAndIsActiveTrueAndDeletedAtIsNull(tenantId, pageable);
        List<ProductResponse> responses = page.getContent().stream()
                .map(p -> ProductResponse.fromEntity(p, getStockQuantity(p.getId(), tenantId)))
                .toList();
        return PageResponse.from(page, responses);
    }

    public PageResponse<ProductResponse> search(Long tenantId, String query, Pageable pageable) {
        Page<Product> page = productRepository.search(tenantId, query, pageable);
        List<ProductResponse> responses = page.getContent().stream()
                .map(p -> ProductResponse.fromEntity(p, getStockQuantity(p.getId(), tenantId)))
                .toList();
        return PageResponse.from(page, responses);
    }

    public ProductResponse getById(Long id, Long tenantId) {
        Product product = productRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        return ProductResponse.fromEntity(product, getStockQuantity(id, tenantId));
    }

    public ProductResponse getByBarcode(Long tenantId, String barcode) {
        Product product = productRepository.findByTenantIdAndBarcode(tenantId, barcode)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "barcode", barcode));
        return ProductResponse.fromEntity(product, getStockQuantity(product.getId(), tenantId));
    }

    public List<ProductResponse> getLowStock(Long tenantId) {
        return productRepository.findLowStock(tenantId).stream()
                .map(p -> ProductResponse.fromEntity(p, getStockQuantity(p.getId(), tenantId)))
                .toList();
    }

    @Transactional
    public ProductResponse create(ProductRequest request, Long tenantId) {
        // Check barcode uniqueness
        if (request.getBarcode() != null && !request.getBarcode().isBlank()) {
            Optional<Product> existing = productRepository.findByTenantIdAndBarcode(tenantId, request.getBarcode());
            if (existing.isPresent()) {
                throw new DuplicateResourceException("barcode", request.getBarcode());
            }
        }

        // Resolve category
        Category category = null;
        if (request.getCategoryId() != null) {
            category = categoryRepository.findByIdAndTenantIdAndDeletedAtIsNull(request.getCategoryId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));
        }

        Product product = Product.builder()
                .name(request.getName())
                .genericName(request.getGenericName())
                .manufacturer(request.getManufacturer())
                .sku(request.getSku())
                .barcode(request.getBarcode())
                .hsnCode(request.getHsnCode())
                .drugSchedule(request.getDrugSchedule() != null ? request.getDrugSchedule() : "OTC")
                .category(category)
                .description(request.getDescription())
                .unit(request.getUnit() != null ? request.getUnit() : "PCS")
                .reorderLevel(request.getReorderLevel() != null ? request.getReorderLevel() : 0)
                .storageCondition(request.getStorageCondition())
                .storeId(request.getStoreId())
                .isActive(true)
                .build();
        product.setTenantId(tenantId);

        product = productRepository.save(product);

        // Create prices
        if (request.getPrices() != null) {
            for (ProductRequest.PriceEntry priceEntry : request.getPrices()) {
                ProductPrice price = ProductPrice.builder()
                        .product(product)
                        .priceType(priceEntry.getPriceType())
                        .price(priceEntry.getPrice())
                        .isActive(true)
                        .build();
                price.setTenantId(tenantId);
                product.getPrices().add(price);
            }
        }

        // Create batches
        if (request.getBatches() != null) {
            for (ProductRequest.BatchEntry batchEntry : request.getBatches()) {
                ProductBatch batch = ProductBatch.builder()
                        .product(product)
                        .storeId(request.getStoreId())
                        .batchNumber(batchEntry.getBatchNumber())
                        .manufacturingDate(batchEntry.getManufacturingDate())
                        .expiryDate(batchEntry.getExpiryDate())
                        .quantity(batchEntry.getQuantity() != null ? batchEntry.getQuantity() : 0)
                        .purchasePrice(batchEntry.getPurchasePrice())
                        .isActive(true)
                        .build();
                batch.setTenantId(tenantId);
                product.getBatches().add(batch);
            }
        }

        product = productRepository.save(product);

        // Create initial Stock entry with quantity 0
        Stock stock = Stock.builder()
                .productId(product.getId())
                .tenantId(tenantId)
                .storeId(request.getStoreId())
                .quantity(0)
                .build();
        stockRepository.save(stock);

        return ProductResponse.fromEntity(product, 0);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request, Long tenantId) {
        Product product = productRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        // Check barcode uniqueness if changed
        if (request.getBarcode() != null && !request.getBarcode().isBlank()) {
            Optional<Product> existing = productRepository.findByTenantIdAndBarcode(tenantId, request.getBarcode());
            if (existing.isPresent() && !existing.get().getId().equals(id)) {
                throw new DuplicateResourceException("barcode", request.getBarcode());
            }
        }

        // Resolve category
        Category category = null;
        if (request.getCategoryId() != null) {
            category = categoryRepository.findByIdAndTenantIdAndDeletedAtIsNull(request.getCategoryId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));
        }

        product.setName(request.getName());
        product.setGenericName(request.getGenericName());
        product.setManufacturer(request.getManufacturer());
        product.setSku(request.getSku());
        product.setBarcode(request.getBarcode());
        product.setHsnCode(request.getHsnCode());
        product.setDrugSchedule(request.getDrugSchedule() != null ? request.getDrugSchedule() : product.getDrugSchedule());
        product.setCategory(category);
        product.setDescription(request.getDescription());
        product.setUnit(request.getUnit() != null ? request.getUnit() : product.getUnit());
        product.setReorderLevel(request.getReorderLevel() != null ? request.getReorderLevel() : product.getReorderLevel());
        product.setStorageCondition(request.getStorageCondition());
        product.setStoreId(request.getStoreId() != null ? request.getStoreId() : product.getStoreId());

        // Replace prices: delete old, insert new
        if (request.getPrices() != null) {
            product.getPrices().clear();
            productRepository.flush();

            for (ProductRequest.PriceEntry priceEntry : request.getPrices()) {
                ProductPrice price = ProductPrice.builder()
                        .product(product)
                        .priceType(priceEntry.getPriceType())
                        .price(priceEntry.getPrice())
                        .isActive(true)
                        .build();
                price.setTenantId(tenantId);
                product.getPrices().add(price);
            }
        }

        // Add new batches
        if (request.getBatches() != null) {
            for (ProductRequest.BatchEntry batchEntry : request.getBatches()) {
                ProductBatch batch = ProductBatch.builder()
                        .product(product)
                        .storeId(request.getStoreId() != null ? request.getStoreId() : product.getStoreId())
                        .batchNumber(batchEntry.getBatchNumber())
                        .manufacturingDate(batchEntry.getManufacturingDate())
                        .expiryDate(batchEntry.getExpiryDate())
                        .quantity(batchEntry.getQuantity() != null ? batchEntry.getQuantity() : 0)
                        .purchasePrice(batchEntry.getPurchasePrice())
                        .isActive(true)
                        .build();
                batch.setTenantId(tenantId);
                product.getBatches().add(batch);
            }
        }

        product = productRepository.save(product);
        return ProductResponse.fromEntity(product, getStockQuantity(id, tenantId));
    }

    @Transactional
    public void delete(Long id, Long tenantId, Long userId) {
        Product product = productRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        product.softDelete(userId);
        productRepository.save(product);
    }

    private Integer getStockQuantity(Long productId, Long tenantId) {
        return stockRepository.findByProductIdAndTenantId(productId, tenantId)
                .map(Stock::getQuantity)
                .orElse(0);
    }
}
