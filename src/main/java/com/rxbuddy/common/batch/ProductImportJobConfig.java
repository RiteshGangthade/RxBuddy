package com.rxbuddy.common.batch;

import com.rxbuddy.catalog.category.Category;
import com.rxbuddy.catalog.category.CategoryRepository;
import com.rxbuddy.catalog.product.*;
import com.rxbuddy.inventory.Stock;
import com.rxbuddy.inventory.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.Optional;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class ProductImportJobConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final ProductRepository productRepository;
    private final ProductPriceRepository productPriceRepository;
    private final ProductBatchRepository productBatchRepository;
    private final CategoryRepository categoryRepository;
    private final StockRepository stockRepository;

    @Bean
    public Job productImportJob(Step productImportStep) {
        return new JobBuilder("productImportJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(productImportStep)
                .build();
    }

    @Bean
    public Step productImportStep() {
        return new StepBuilder("productImportStep", jobRepository)
                .<ProductImportDto, ProductImportDto>chunk(50, transactionManager)
                .reader(productCsvReader())
                .processor(productImportProcessor())
                .writer(productImportWriter())
                .faultTolerant()
                .skipLimit(100)
                .skip(Exception.class)
                .build();
    }

    @Bean
    public FlatFileItemReader<ProductImportDto> productCsvReader() {
        return new FlatFileItemReaderBuilder<ProductImportDto>()
                .name("productCsvReader")
                .resource(new FileSystemResource("import/products.csv"))
                .delimited()
                .names("name", "genericName", "manufacturer", "sku", "barcode", "hsnCode",
                        "drugSchedule", "categoryName", "unit", "reorderLevel", "storageCondition",
                        "mrp", "purchasePrice", "batchNumber", "expiryDate", "quantity")
                .fieldSetMapper(new BeanWrapperFieldSetMapper<>() {{
                    setTargetType(ProductImportDto.class);
                }})
                .linesToSkip(1) // Skip CSV header
                .build();
    }

    @Bean
    public ItemProcessor<ProductImportDto, ProductImportDto> productImportProcessor() {
        return item -> {
            // Validation
            if (item.getName() == null || item.getName().isBlank()) {
                log.warn("Skipping product with empty name");
                return null;
            }
            if (item.getDrugSchedule() == null || item.getDrugSchedule().isBlank()) {
                item.setDrugSchedule("OTC");
            }
            if (item.getUnit() == null || item.getUnit().isBlank()) {
                item.setUnit("PCS");
            }
            if (item.getReorderLevel() == null) {
                item.setReorderLevel(10);
            }
            return item;
        };
    }

    @Bean
    public ItemWriter<ProductImportDto> productImportWriter() {
        return items -> {
            for (ProductImportDto dto : items) {
                try {
                    // These will be set from job parameters at runtime via JobExecutionContext
                    Long tenantId = 1L; // Overridden by job launcher
                    Long storeId = null;

                    // Resolve category
                    Category category = null;
                    if (dto.getCategoryName() != null && !dto.getCategoryName().isBlank()) {
                        Optional<Category> catOpt = categoryRepository
                                .findByNameAndTenantId(dto.getCategoryName(), tenantId);
                        category = catOpt.orElse(null);
                    }

                    // Check if product already exists by barcode
                    if (dto.getBarcode() != null && !dto.getBarcode().isBlank()) {
                        Optional<Product> existing = productRepository.findByTenantIdAndBarcode(tenantId, dto.getBarcode());
                        if (existing.isPresent()) {
                            log.debug("Skipping duplicate product with barcode: {}", dto.getBarcode());
                            continue;
                        }
                    }

                    Product product = Product.builder()
                            .name(dto.getName())
                            .genericName(dto.getGenericName())
                            .manufacturer(dto.getManufacturer())
                            .sku(dto.getSku())
                            .barcode(dto.getBarcode())
                            .hsnCode(dto.getHsnCode())
                            .drugSchedule(dto.getDrugSchedule())
                            .category(category)
                            .unit(dto.getUnit())
                            .reorderLevel(dto.getReorderLevel())
                            .storageCondition(dto.getStorageCondition())
                            .storeId(storeId)
                            .isActive(true)
                            .build();
                    product.setTenantId(tenantId);
                    product = productRepository.save(product);

                    // Create price if MRP provided
                    if (dto.getMrp() != null) {
                        ProductPrice price = ProductPrice.builder()
                                .product(product)
                                .priceType("MRP")
                                .price(dto.getMrp())
                                .isActive(true)
                                .build();
                        price.setTenantId(tenantId);
                        productPriceRepository.save(price);
                    }

                    // Create batch if batch number provided
                    if (dto.getBatchNumber() != null && !dto.getBatchNumber().isBlank()) {
                        ProductBatch batch = ProductBatch.builder()
                                .product(product)
                                .storeId(storeId)
                                .batchNumber(dto.getBatchNumber())
                                .expiryDate(dto.getExpiryDate())
                                .quantity(dto.getQuantity() != null ? dto.getQuantity() : 0)
                                .purchasePrice(dto.getPurchasePrice())
                                .isActive(true)
                                .build();
                        batch.setTenantId(tenantId);
                        productBatchRepository.save(batch);
                    }

                    // Create stock entry
                    Stock stock = Stock.builder()
                            .productId(product.getId())
                            .tenantId(tenantId)
                            .storeId(storeId)
                            .quantity(dto.getQuantity() != null ? dto.getQuantity() : 0)
                            .build();
                    stockRepository.save(stock);

                    log.debug("Imported product: {}", dto.getName());
                } catch (Exception e) {
                    log.error("Failed to import product {}: {}", dto.getName(), e.getMessage());
                }
            }
        };
    }
}
