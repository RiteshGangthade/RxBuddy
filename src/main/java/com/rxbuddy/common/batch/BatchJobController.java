package com.rxbuddy.common.batch;

import com.rxbuddy.common.dto.ApiResponse;
import com.rxbuddy.common.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RestController
@RequestMapping("/v1/bulk-import")
@RequiredArgsConstructor
public class BatchJobController {

    private final BulkImportService bulkImportService;

    @PostMapping("/products")
    @PreAuthorize("hasAuthority('PRODUCT_CREATE')")
    public ResponseEntity<ApiResponse<BulkImportResult>> importProducts(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("File is empty"));
        }
        if (!isValidCsv(file)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Only CSV files are allowed"));
        }

        log.info("Product bulk import started by user {} for tenant {}", principal.getId(), principal.getTenantId());

        BulkImportResult result = bulkImportService.importProducts(
                file, principal.getTenantId(), principal.getStoreId());

        String message = String.format("Import complete: %d created, %d updated, %d failed out of %d rows",
                result.getCreated(), result.getUpdated(), result.getFailed(), result.getTotalRows());

        return ResponseEntity.ok(ApiResponse.success(message, result));
    }

    @PostMapping("/customers")
    @PreAuthorize("hasAuthority('CUSTOMER_CREATE')")
    public ResponseEntity<ApiResponse<BulkImportResult>> importCustomers(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal) {

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("File is empty"));
        }
        if (!isValidCsv(file)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Only CSV files are allowed"));
        }

        log.info("Customer bulk import started by user {} for tenant {}", principal.getId(), principal.getTenantId());

        BulkImportResult result = bulkImportService.importCustomers(file, principal.getTenantId());

        String message = String.format("Import complete: %d created, %d updated, %d failed out of %d rows",
                result.getCreated(), result.getUpdated(), result.getFailed(), result.getTotalRows());

        return ResponseEntity.ok(ApiResponse.success(message, result));
    }

    private boolean isValidCsv(MultipartFile file) {
        String filename = file.getOriginalFilename();
        return filename != null && filename.toLowerCase().endsWith(".csv");
    }
}
