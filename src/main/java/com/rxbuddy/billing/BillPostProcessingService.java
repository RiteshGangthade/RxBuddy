package com.rxbuddy.billing;

import com.rxbuddy.doctor.DoctorService;
import com.rxbuddy.loyalty.LoyaltyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillPostProcessingService {

    private final DoctorService doctorService;
    private final LoyaltyService loyaltyService;

    @Async("taskExecutor")
    public CompletableFuture<Void> processDoctorCommission(Long doctorId, Long billId,
                                                            BigDecimal totalAmount, Long tenantId) {
        try {
            doctorService.createCommission(doctorId, billId, totalAmount, tenantId);
            log.debug("Doctor commission processed for bill {} doctor {}", billId, doctorId);
        } catch (Exception e) {
            log.warn("Failed to create doctor commission for bill {}: {}", billId, e.getMessage());
        }
        return CompletableFuture.completedFuture(null);
    }

    @Async("taskExecutor")
    public CompletableFuture<Void> processLoyaltyEarning(Long customerId, Long tenantId,
                                                          BigDecimal totalAmount, Long billId, Long userId) {
        try {
            loyaltyService.earnPoints(customerId, tenantId, totalAmount, null, "BILL", billId, userId);
            log.debug("Loyalty points earned for bill {} customer {}", billId, customerId);
        } catch (Exception e) {
            log.warn("Failed to earn loyalty points for bill {}: {}", billId, e.getMessage());
        }
        return CompletableFuture.completedFuture(null);
    }

    @Async("taskExecutor")
    public CompletableFuture<Void> processWalletRedemption(Long customerId, Long tenantId,
                                                            BigDecimal walletAmount, Long billId, Long userId) {
        try {
            loyaltyService.redeemPoints(customerId, tenantId, walletAmount, "BILL", billId, userId);
            log.debug("Wallet redeemed for bill {} customer {}", billId, customerId);
        } catch (Exception e) {
            log.warn("Failed to redeem wallet for bill {}: {}", billId, e.getMessage());
        }
        return CompletableFuture.completedFuture(null);
    }
}
