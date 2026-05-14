package com.rxbuddy.compliance;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.rxbuddy.billing.Bill;
import com.rxbuddy.billing.BillRepository;
import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.encryption.EncryptionService;
import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.compliance.dto.DataExportResponse;
import com.rxbuddy.customer.Customer;
import com.rxbuddy.customer.CustomerRepository;
import com.rxbuddy.loyalty.CustomerWallet;
import com.rxbuddy.loyalty.CustomerWalletRepository;
import com.rxbuddy.platform.tenant.Tenant;
import com.rxbuddy.platform.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataPortabilityService {

    private final DataExportRequestRepository exportRequestRepository;
    private final CustomerRepository customerRepository;
    private final BillRepository billRepository;
    private final CustomerWalletRepository customerWalletRepository;
    private final TenantRepository tenantRepository;
    private final EncryptionService encryptionService;

    @Transactional
    public DataExportResponse requestExport(Long tenantId, String dataSubjectType, Long dataSubjectId, Long requestedBy) {
        DataExportRequest exportRequest = DataExportRequest.builder()
                .tenantId(tenantId)
                .requestedBy(requestedBy)
                .dataSubjectType(dataSubjectType.toUpperCase())
                .dataSubjectId(dataSubjectId)
                .status("PENDING")
                .build();

        exportRequest = exportRequestRepository.save(exportRequest);

        // Process synchronously for now
        try {
            exportRequest.setStatus("PROCESSING");
            exportRequest = exportRequestRepository.save(exportRequest);

            String jsonData = generateExportData(tenantId, dataSubjectType.toUpperCase(), dataSubjectId);

            exportRequest.setFilePath(jsonData);
            exportRequest.setStatus("COMPLETED");
            exportRequest.setCompletedAt(LocalDateTime.now());
            exportRequest = exportRequestRepository.save(exportRequest);

            log.info("Data export completed for tenant={} subject={}:{} exportId={}",
                    tenantId, dataSubjectType, dataSubjectId, exportRequest.getId());

        } catch (Exception e) {
            log.error("Data export failed for tenant={} subject={}:{}", tenantId, dataSubjectType, dataSubjectId, e);
            exportRequest.setStatus("FAILED");
            exportRequest = exportRequestRepository.save(exportRequest);
        }

        return DataExportResponse.fromEntity(exportRequest);
    }

    @Transactional(readOnly = true)
    public PageResponse<DataExportResponse> getExportRequests(Long tenantId, Pageable pageable) {
        Page<DataExportRequest> page = exportRequestRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable);
        List<DataExportResponse> content = page.getContent().stream()
                .map(DataExportResponse::fromEntity)
                .collect(Collectors.toList());
        return PageResponse.from(page, content);
    }

    @Transactional(readOnly = true)
    public byte[] downloadExport(Long exportId, Long tenantId) {
        DataExportRequest exportRequest = exportRequestRepository.findByIdAndTenantId(exportId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("DataExportRequest", "id", exportId));

        if (!"COMPLETED".equals(exportRequest.getStatus())) {
            throw new BadRequestException("Export is not yet completed. Current status: " + exportRequest.getStatus());
        }

        if (exportRequest.getFilePath() == null || exportRequest.getFilePath().isEmpty()) {
            throw new BadRequestException("Export data is not available");
        }

        return exportRequest.getFilePath().getBytes(StandardCharsets.UTF_8);
    }

    private String generateExportData(Long tenantId, String dataSubjectType, Long dataSubjectId) {
        Map<String, Object> exportData = new LinkedHashMap<>();
        exportData.put("exportDate", LocalDateTime.now().toString());
        exportData.put("dataSubjectType", dataSubjectType);
        exportData.put("dataSubjectId", dataSubjectId);

        if ("CUSTOMER".equals(dataSubjectType)) {
            exportData.putAll(generateCustomerExport(tenantId, dataSubjectId));
        } else {
            exportData.put("note", "Export for " + dataSubjectType + " type is not yet implemented");
        }

        try {
            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());
            mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
            mapper.enable(SerializationFeature.INDENT_OUTPUT);
            return mapper.writeValueAsString(exportData);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize export data", e);
        }
    }

    private Map<String, Object> generateCustomerExport(Long tenantId, Long customerId) {
        Map<String, Object> data = new LinkedHashMap<>();

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant", "id", tenantId));

        // Customer personal data (decrypted)
        Customer customer = customerRepository.findByIdAndTenantIdAndDeletedAtIsNull(customerId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", customerId));

        Map<String, Object> personalData = new LinkedHashMap<>();
        personalData.put("name", customer.getName());
        personalData.put("phone", encryptionService.decrypt(customer.getPhone(), tenant.getEncryptionKey()));
        personalData.put("email", encryptionService.decrypt(customer.getEmail(), tenant.getEncryptionKey()));
        personalData.put("address", encryptionService.decrypt(customer.getAddressLine(), tenant.getEncryptionKey()));
        personalData.put("city", customer.getCity());
        personalData.put("state", customer.getState());
        personalData.put("pincode", customer.getPincode());
        personalData.put("dob", customer.getDob() != null ? customer.getDob().toString() : null);
        personalData.put("gender", customer.getGender());
        personalData.put("customerType", customer.getCustomerType());
        personalData.put("allergies", customer.getAllergies());
        data.put("personalData", personalData);

        // Purchase history
        Page<Bill> bills = billRepository.findByTenantIdAndCustomerIdOrderByCreatedAtDesc(
                tenantId, customerId, PageRequest.of(0, 1000));

        List<Map<String, Object>> purchases = bills.getContent().stream().map(bill -> {
            Map<String, Object> purchase = new LinkedHashMap<>();
            purchase.put("billNumber", bill.getBillNumber());
            purchase.put("billDate", bill.getBillDate() != null ? bill.getBillDate().toString() : null);
            purchase.put("totalAmount", bill.getTotalAmount());
            purchase.put("paidAmount", bill.getPaidAmount());
            purchase.put("status", bill.getStatus());
            return purchase;
        }).collect(Collectors.toList());
        data.put("purchaseHistory", purchases);

        // Wallet balance
        Optional<CustomerWallet> wallet = customerWalletRepository.findByCustomerIdAndTenantId(customerId, tenantId);
        Map<String, Object> walletData = new LinkedHashMap<>();
        walletData.put("balance", wallet.map(CustomerWallet::getBalance).orElse(BigDecimal.ZERO));
        walletData.put("totalEarned", wallet.map(CustomerWallet::getTotalEarned).orElse(BigDecimal.ZERO));
        walletData.put("totalRedeemed", wallet.map(CustomerWallet::getTotalRedeemed).orElse(BigDecimal.ZERO));
        data.put("walletInfo", walletData);

        return data;
    }
}
