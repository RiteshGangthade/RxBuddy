package com.rxbuddy.loyalty;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerWalletRepository extends JpaRepository<CustomerWallet, Long> {

    Optional<CustomerWallet> findByCustomerId(Long customerId);

    Optional<CustomerWallet> findByCustomerIdAndTenantId(Long customerId, Long tenantId);
}
