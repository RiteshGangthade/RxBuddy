package com.rxbuddy.loyalty;

import com.rxbuddy.common.dto.PageResponse;
import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import com.rxbuddy.customer.Customer;
import com.rxbuddy.customer.CustomerRepository;
import com.rxbuddy.loyalty.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoyaltyService {

    private final CustomerWalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final LoyaltyPointConfigRepository configRepository;
    private final CustomerRepository customerRepository;

    @Transactional
    public CustomerWallet getOrCreateWallet(Long customerId, Long tenantId) {
        return walletRepository.findByCustomerIdAndTenantId(customerId, tenantId)
                .orElseGet(() -> {
                    CustomerWallet wallet = CustomerWallet.builder()
                            .customerId(customerId)
                            .tenantId(tenantId)
                            .balance(BigDecimal.ZERO)
                            .totalEarned(BigDecimal.ZERO)
                            .totalRedeemed(BigDecimal.ZERO)
                            .build();
                    return walletRepository.save(wallet);
                });
    }

    @Transactional
    public WalletResponse getWallet(Long customerId, Long tenantId) {
        Customer customer = customerRepository.findByIdAndTenantIdAndDeletedAtIsNull(customerId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", customerId));

        CustomerWallet wallet = getOrCreateWallet(customerId, tenantId);
        return WalletResponse.fromEntity(wallet, customer.getName());
    }

    @Transactional(readOnly = true)
    public PageResponse<WalletTransactionResponse> getTransactions(Long customerId, Long tenantId, Pageable pageable) {
        CustomerWallet wallet = walletRepository.findByCustomerIdAndTenantId(customerId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "customerId", customerId));

        Page<WalletTransaction> page = transactionRepository
                .findByWalletIdOrderByCreatedAtDesc(wallet.getId(), pageable);

        List<WalletTransactionResponse> content = page.getContent().stream()
                .map(WalletTransactionResponse::fromEntity)
                .collect(Collectors.toList());

        return PageResponse.from(page, content);
    }

    @Transactional
    public BigDecimal earnPoints(Long customerId, Long tenantId, BigDecimal billAmount,
                                  Long categoryId, String referenceType, Long referenceId,
                                  Long performedBy) {
        return earnPointsForProduct(customerId, tenantId, billAmount, categoryId, null,
                referenceType, referenceId, performedBy);
    }

    @Transactional
    public BigDecimal earnPointsForProduct(Long customerId, Long tenantId, BigDecimal billAmount,
                                            Long categoryId, Long productId, String referenceType,
                                            Long referenceId, Long performedBy) {
        // Priority: Product > Category > Default
        LoyaltyPointConfig config = null;

        // 1. Product-specific config (highest priority)
        if (productId != null) {
            config = configRepository.findByTenantIdAndProductIdAndIsActiveTrue(tenantId, productId)
                    .orElse(null);
        }

        // 2. Category-specific config
        if (config == null && categoryId != null) {
            config = configRepository.findByTenantIdAndCategoryIdAndProductIdIsNullAndIsActiveTrue(tenantId, categoryId)
                    .orElse(null);
        }

        // 3. Default config (fallback)
        if (config == null) {
            config = configRepository.findByTenantIdAndCategoryIdIsNullAndProductIdIsNullAndIsActiveTrue(tenantId)
                    .orElse(null);
        }

        if (config == null) {
            log.debug("No loyalty config found for tenant {} category {} product {}", tenantId, categoryId, productId);
            return BigDecimal.ZERO;
        }

        BigDecimal points = billAmount.multiply(config.getPointsPercentage())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        if (points.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        CustomerWallet wallet = getOrCreateWallet(customerId, tenantId);
        wallet.setBalance(wallet.getBalance().add(points));
        wallet.setTotalEarned(wallet.getTotalEarned().add(points));
        walletRepository.save(wallet);

        WalletTransaction txn = WalletTransaction.builder()
                .walletId(wallet.getId())
                .tenantId(tenantId)
                .transactionType("CREDIT")
                .amount(points)
                .balanceAfter(wallet.getBalance())
                .referenceType(referenceType)
                .referenceId(referenceId)
                .description("Points earned on purchase")
                .performedBy(performedBy)
                .build();
        transactionRepository.save(txn);

        log.info("Earned {} points for customer {} on bill {}", points, customerId, referenceId);
        return points;
    }

    @Transactional
    public BigDecimal redeemPoints(Long customerId, Long tenantId, BigDecimal amount,
                                    String referenceType, Long referenceId, Long performedBy) {
        CustomerWallet wallet = walletRepository.findByCustomerIdAndTenantId(customerId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "customerId", customerId));

        BigDecimal redeemAmount = amount.setScale(2, RoundingMode.HALF_UP);

        if (wallet.getBalance().compareTo(redeemAmount) < 0) {
            throw new BadRequestException("Insufficient wallet balance. Available: " + wallet.getBalance());
        }

        wallet.setBalance(wallet.getBalance().subtract(redeemAmount));
        wallet.setTotalRedeemed(wallet.getTotalRedeemed().add(redeemAmount));
        walletRepository.save(wallet);

        WalletTransaction txn = WalletTransaction.builder()
                .walletId(wallet.getId())
                .tenantId(tenantId)
                .transactionType("DEBIT")
                .amount(redeemAmount)
                .balanceAfter(wallet.getBalance())
                .referenceType(referenceType)
                .referenceId(referenceId)
                .description("Points redeemed")
                .performedBy(performedBy)
                .build();
        transactionRepository.save(txn);

        log.info("Redeemed {} points for customer {} on {}", redeemAmount, customerId, referenceId);
        return redeemAmount;
    }

    @Transactional
    public WalletResponse manualCredit(Long customerId, Long tenantId, BigDecimal amount,
                                        String description, Long performedBy) {
        Customer customer = customerRepository.findByIdAndTenantIdAndDeletedAtIsNull(customerId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", customerId));

        BigDecimal creditAmount = amount.setScale(2, RoundingMode.HALF_UP);
        if (creditAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Credit amount must be positive");
        }

        CustomerWallet wallet = getOrCreateWallet(customerId, tenantId);
        wallet.setBalance(wallet.getBalance().add(creditAmount));
        wallet.setTotalEarned(wallet.getTotalEarned().add(creditAmount));
        walletRepository.save(wallet);

        WalletTransaction txn = WalletTransaction.builder()
                .walletId(wallet.getId())
                .tenantId(tenantId)
                .transactionType("CREDIT")
                .amount(creditAmount)
                .balanceAfter(wallet.getBalance())
                .referenceType("MANUAL")
                .description(description != null ? description : "Manual credit")
                .performedBy(performedBy)
                .build();
        transactionRepository.save(txn);

        return WalletResponse.fromEntity(wallet, customer.getName());
    }

    @Transactional
    public WalletResponse manualDebit(Long customerId, Long tenantId, BigDecimal amount,
                                       String description, Long performedBy) {
        Customer customer = customerRepository.findByIdAndTenantIdAndDeletedAtIsNull(customerId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", customerId));

        BigDecimal debitAmount = amount.setScale(2, RoundingMode.HALF_UP);
        if (debitAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Debit amount must be positive");
        }

        CustomerWallet wallet = walletRepository.findByCustomerIdAndTenantId(customerId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "customerId", customerId));

        if (wallet.getBalance().compareTo(debitAmount) < 0) {
            throw new BadRequestException("Insufficient wallet balance. Available: " + wallet.getBalance());
        }

        wallet.setBalance(wallet.getBalance().subtract(debitAmount));
        wallet.setTotalRedeemed(wallet.getTotalRedeemed().add(debitAmount));
        walletRepository.save(wallet);

        WalletTransaction txn = WalletTransaction.builder()
                .walletId(wallet.getId())
                .tenantId(tenantId)
                .transactionType("DEBIT")
                .amount(debitAmount)
                .balanceAfter(wallet.getBalance())
                .referenceType("MANUAL")
                .description(description != null ? description : "Manual debit")
                .performedBy(performedBy)
                .build();
        transactionRepository.save(txn);

        return WalletResponse.fromEntity(wallet, customer.getName());
    }

    @Transactional(readOnly = true)
    public List<LoyaltyConfigResponse> getConfigs(Long tenantId) {
        return configRepository.findByTenantIdAndIsActiveTrueOrderByCategoryIdAsc(tenantId).stream()
                .map(LoyaltyConfigResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public LoyaltyConfigResponse saveConfig(LoyaltyConfigRequest request, Long tenantId) {
        BigDecimal percentage = request.getPointsPercentage().setScale(2, RoundingMode.HALF_UP);
        if (percentage.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Points percentage cannot be negative");
        }

        LoyaltyPointConfig config;

        if (request.getProductId() != null) {
            // Product-specific config (highest priority) - upsert
            config = configRepository.findByTenantIdAndProductId(tenantId, request.getProductId())
                    .orElseGet(() -> LoyaltyPointConfig.builder()
                            .tenantId(tenantId)
                            .productId(request.getProductId())
                            .build());
        } else if (request.getCategoryId() != null) {
            // Category-specific config - upsert
            config = configRepository.findByTenantIdAndCategoryId(tenantId, request.getCategoryId())
                    .orElseGet(() -> LoyaltyPointConfig.builder()
                            .tenantId(tenantId)
                            .categoryId(request.getCategoryId())
                            .build());
        } else {
            // Default config - upsert
            config = configRepository.findByTenantIdAndCategoryId(tenantId, null)
                    .orElseGet(() -> LoyaltyPointConfig.builder()
                            .tenantId(tenantId)
                            .build());
        }

        config.setPointsPercentage(percentage);
        config.setIsActive(true);
        configRepository.save(config);

        return LoyaltyConfigResponse.fromEntity(config);
    }

    @Transactional
    public void deleteConfig(Long id, Long tenantId) {
        LoyaltyPointConfig config = configRepository.findById(id)
                .filter(c -> c.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("LoyaltyConfig", "id", id));

        configRepository.delete(config);
    }
}
