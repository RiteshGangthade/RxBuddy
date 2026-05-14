package com.rxbuddy.common.batch;

import com.rxbuddy.catalog.category.Category;
import com.rxbuddy.catalog.category.CategoryRepository;
import com.rxbuddy.catalog.product.*;
import com.rxbuddy.common.encryption.EncryptionService;
import com.rxbuddy.customer.Customer;
import com.rxbuddy.customer.CustomerRepository;
import com.rxbuddy.inventory.Stock;
import com.rxbuddy.inventory.StockRepository;
import com.rxbuddy.platform.tenant.Tenant;
import com.rxbuddy.platform.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class BulkImportService {

    private final ProductRepository productRepository;
    private final ProductPriceRepository productPriceRepository;
    private final ProductBatchRepository productBatchRepository;
    private final CategoryRepository categoryRepository;
    private final StockRepository stockRepository;
    private final CustomerRepository customerRepository;
    private final TenantRepository tenantRepository;
    private final EncryptionService encryptionService;

    private static final DateTimeFormatter[] DATE_FORMATS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy")
    };

    // ──────────────────────────────────────────────
    // PRODUCT IMPORT (upsert by barcode)
    // ──────────────────────────────────────────────

    @Transactional
    public BulkImportResult importProducts(MultipartFile file, Long tenantId, Long storeId) {
        BulkImportResult result = new BulkImportResult();
        List<String[]> rows = parseCsv(file);

        if (rows.isEmpty()) {
            result.addError(0, "CSV file is empty or has no data rows");
            return result;
        }

        // Category cache: name → Category entity (auto-create if missing)
        Map<String, Category> categoryCache = new HashMap<>();

        for (int i = 0; i < rows.size(); i++) {
            int rowNum = i + 2; // +2 because: 1 for header, 1 for 0-index
            String[] cols = rows.get(i);

            try {
                if (cols.length < 3) {
                    result.addError(rowNum, "Insufficient columns (need at least name, genericName, manufacturer)");
                    continue;
                }

                String name = safe(cols, 0);
                String genericName = safe(cols, 1);
                String manufacturer = safe(cols, 2);
                String barcode = safe(cols, 3);
                String hsnCode = safe(cols, 4);
                String categoryName = safe(cols, 5);
                String drugSchedule = safe(cols, 6);
                String unit = safe(cols, 7);
                String reorderLevelStr = safe(cols, 8);
                String mrpStr = safe(cols, 9);
                String purchasePriceStr = safe(cols, 10);
                String batchNumber = safe(cols, 11);
                String expiryDateStr = safe(cols, 12);
                String quantityStr = safe(cols, 13);

                if (name == null || name.isBlank()) {
                    result.addError(rowNum, "Product name is required");
                    continue;
                }

                // Resolve or create category
                Category category = null;
                if (categoryName != null && !categoryName.isBlank()) {
                    category = categoryCache.computeIfAbsent(categoryName.toLowerCase(), key -> {
                        Optional<Category> existing = categoryRepository.findByNameAndTenantId(categoryName, tenantId);
                        if (existing.isPresent()) return existing.get();

                        // Create new category
                        Category newCat = Category.builder()
                                .name(categoryName)
                                .isActive(true)
                                .build();
                        newCat.setTenantId(tenantId);
                        Category saved = categoryRepository.save(newCat);
                        log.info("Auto-created category: '{}' for tenant {}", categoryName, tenantId);
                        return saved;
                    });
                }

                // Upsert product: find by barcode or name
                Product product = null;
                if (barcode != null && !barcode.isBlank()) {
                    product = productRepository.findByTenantIdAndBarcode(tenantId, barcode).orElse(null);
                }
                if (product == null) {
                    // Try by name + manufacturer
                    product = productRepository.search(tenantId, name, org.springframework.data.domain.PageRequest.of(0, 1))
                            .getContent().stream()
                            .filter(p -> p.getName().equalsIgnoreCase(name)
                                    && (manufacturer == null || manufacturer.equalsIgnoreCase(p.getManufacturer())))
                            .findFirst().orElse(null);
                }

                boolean isNew = (product == null);
                if (isNew) {
                    product = Product.builder()
                            .name(name)
                            .isActive(true)
                            .build();
                    product.setTenantId(tenantId);
                }

                // Update fields
                product.setGenericName(genericName);
                product.setManufacturer(manufacturer);
                if (barcode != null && !barcode.isBlank()) product.setBarcode(barcode);
                product.setHsnCode(hsnCode);
                product.setCategory(category);
                product.setDrugSchedule(drugSchedule != null && !drugSchedule.isBlank() ? drugSchedule : "OTC");
                product.setUnit(unit != null && !unit.isBlank() ? unit : "PCS");
                product.setReorderLevel(parseIntSafe(reorderLevelStr, 10));
                product.setStoreId(storeId);

                product = productRepository.save(product);

                // Upsert MRP price
                if (mrpStr != null && !mrpStr.isBlank()) {
                    upsertPrice(product, "MRP", new BigDecimal(mrpStr.trim()), tenantId);
                }
                if (purchasePriceStr != null && !purchasePriceStr.isBlank()) {
                    upsertPrice(product, "PURCHASE", new BigDecimal(purchasePriceStr.trim()), tenantId);
                }

                // Add batch if provided
                if (batchNumber != null && !batchNumber.isBlank()) {
                    ProductBatch batch = ProductBatch.builder()
                            .product(product)
                            .storeId(storeId)
                            .batchNumber(batchNumber)
                            .expiryDate(parseDateSafe(expiryDateStr))
                            .quantity(parseIntSafe(quantityStr, 0))
                            .purchasePrice(purchasePriceStr != null && !purchasePriceStr.isBlank()
                                    ? new BigDecimal(purchasePriceStr.trim()) : null)
                            .isActive(true)
                            .build();
                    batch.setTenantId(tenantId);
                    productBatchRepository.save(batch);
                }

                // Upsert stock
                int qty = parseIntSafe(quantityStr, 0);
                Optional<Stock> stockOpt = stockRepository.findByProductIdAndTenantId(product.getId(), tenantId);
                if (stockOpt.isPresent()) {
                    if (isNew) {
                        Stock stock = stockOpt.get();
                        stock.setQuantity(stock.getQuantity() + qty);
                        stockRepository.save(stock);
                    }
                } else {
                    Stock stock = Stock.builder()
                            .productId(product.getId())
                            .tenantId(tenantId)
                            .storeId(storeId)
                            .quantity(qty)
                            .build();
                    stockRepository.save(stock);
                }

                if (isNew) result.incrementCreated();
                else result.incrementUpdated();

            } catch (Exception e) {
                result.addError(rowNum, e.getMessage());
                log.warn("Product import error at row {}: {}", rowNum, e.getMessage());
            }
        }

        result.setTotalRows(rows.size());
        log.info("Product import completed: {}", result);
        return result;
    }

    // ──────────────────────────────────────────────
    // CUSTOMER IMPORT (upsert by phone)
    // ──────────────────────────────────────────────

    @Transactional
    public BulkImportResult importCustomers(MultipartFile file, Long tenantId) {
        BulkImportResult result = new BulkImportResult();
        List<String[]> rows = parseCsv(file);

        if (rows.isEmpty()) {
            result.addError(0, "CSV file is empty or has no data rows");
            return result;
        }

        String encryptionKey = getEncryptionKey(tenantId);

        for (int i = 0; i < rows.size(); i++) {
            int rowNum = i + 2;
            String[] cols = rows.get(i);

            try {
                if (cols.length < 2) {
                    result.addError(rowNum, "Insufficient columns (need at least name, phone)");
                    continue;
                }

                String name = safe(cols, 0);
                String phone = safe(cols, 1);
                String email = safe(cols, 2);
                String addressLine = safe(cols, 3);
                String city = safe(cols, 4);
                String state = safe(cols, 5);
                String pincode = safe(cols, 6);
                String gender = safe(cols, 7);
                String customerType = safe(cols, 8);
                String allergies = safe(cols, 9);
                String notes = safe(cols, 10);

                if (name == null || name.isBlank()) {
                    result.addError(rowNum, "Customer name is required");
                    continue;
                }
                if (phone == null || phone.isBlank()) {
                    result.addError(rowNum, "Phone number is required");
                    continue;
                }

                phone = phone.replaceAll("[^0-9]", "");

                String phoneHash = encryptionService.hash(phone);

                // Upsert by phone hash
                Optional<Customer> existingOpt = customerRepository.findByTenantIdAndPhoneHash(tenantId, phoneHash);
                boolean isNew = existingOpt.isEmpty();
                Customer customer;

                if (isNew) {
                    customer = Customer.builder()
                            .name(name)
                            .phone(encryptionService.encrypt(phone, encryptionKey))
                            .phoneHash(phoneHash)
                            .email(encryptionService.encrypt(email, encryptionKey))
                            .addressLine(encryptionService.encrypt(addressLine, encryptionKey))
                            .city(city)
                            .state(state)
                            .pincode(pincode)
                            .gender(gender)
                            .customerType(customerType != null && !customerType.isBlank() ? customerType : "REGULAR")
                            .allergies(allergies)
                            .notes(notes)
                            .isActive(true)
                            .build();
                    customer.setTenantId(tenantId);
                } else {
                    customer = existingOpt.get();
                    customer.setName(name);
                    customer.setPhone(encryptionService.encrypt(phone, encryptionKey));
                    customer.setPhoneHash(phoneHash);
                    if (email != null) customer.setEmail(encryptionService.encrypt(email, encryptionKey));
                    if (addressLine != null) customer.setAddressLine(encryptionService.encrypt(addressLine, encryptionKey));
                    if (city != null) customer.setCity(city);
                    if (state != null) customer.setState(state);
                    if (pincode != null) customer.setPincode(pincode);
                    if (gender != null) customer.setGender(gender);
                    if (customerType != null && !customerType.isBlank()) customer.setCustomerType(customerType);
                    if (allergies != null) customer.setAllergies(allergies);
                    if (notes != null) customer.setNotes(notes);
                }

                customerRepository.save(customer);

                if (isNew) result.incrementCreated();
                else result.incrementUpdated();

            } catch (Exception e) {
                result.addError(rowNum, e.getMessage());
                log.warn("Customer import error at row {}: {}", rowNum, e.getMessage());
            }
        }

        result.setTotalRows(rows.size());
        log.info("Customer import completed: {}", result);
        return result;
    }

    // ──────────────────────────────────────────────
    // Helpers
    // ──────────────────────────────────────────────

    private void upsertPrice(Product product, String priceType, BigDecimal price, Long tenantId) {
        Optional<ProductPrice> existing = product.getPrices().stream()
                .filter(p -> priceType.equals(p.getPriceType()))
                .findFirst();
        if (existing.isPresent()) {
            existing.get().setPrice(price);
            existing.get().setIsActive(true);
        } else {
            ProductPrice pp = ProductPrice.builder()
                    .product(product)
                    .priceType(priceType)
                    .price(price)
                    .isActive(true)
                    .build();
            pp.setTenantId(tenantId);
            productPriceRepository.save(pp);
        }
    }

    private List<String[]> parseCsv(MultipartFile file) {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream()))) {
            String line;
            boolean isHeader = true;
            while ((line = reader.readLine()) != null) {
                if (isHeader) { isHeader = false; continue; } // skip header
                if (line.isBlank()) continue;
                rows.add(line.split(",", -1));
            }
        } catch (Exception e) {
            log.error("Failed to parse CSV: {}", e.getMessage());
        }
        return rows;
    }

    private String safe(String[] cols, int index) {
        if (index >= cols.length) return null;
        String val = cols[index].trim();
        // Remove surrounding quotes
        if (val.startsWith("\"") && val.endsWith("\"")) {
            val = val.substring(1, val.length() - 1);
        }
        return val.isEmpty() ? null : val;
    }

    private int parseIntSafe(String value, int defaultValue) {
        if (value == null || value.isBlank()) return defaultValue;
        try { return Integer.parseInt(value.trim()); } catch (NumberFormatException e) { return defaultValue; }
    }

    private LocalDate parseDateSafe(String value) {
        if (value == null || value.isBlank()) return null;
        for (DateTimeFormatter fmt : DATE_FORMATS) {
            try { return LocalDate.parse(value.trim(), fmt); } catch (DateTimeParseException ignored) {}
        }
        return null;
    }

    private String getEncryptionKey(Long tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found: " + tenantId));
        return tenant.getEncryptionKey();
    }
}
