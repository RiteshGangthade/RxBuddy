package com.rxbuddy.common.batch;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductImportDto {

    private String name;
    private String genericName;
    private String manufacturer;
    private String sku;
    private String barcode;
    private String hsnCode;
    private String drugSchedule;
    private String categoryName;
    private String unit;
    private Integer reorderLevel;
    private String storageCondition;
    private BigDecimal mrp;
    private BigDecimal purchasePrice;
    private String batchNumber;
    private LocalDate expiryDate;
    private Integer quantity;
}
