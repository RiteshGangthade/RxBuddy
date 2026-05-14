package com.rxbuddy.iam.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByPhoneAndIsActiveTrue(String phone);

    Optional<User> findByPhone(String phone);

    boolean existsByPhone(String phone);

    boolean existsByEmail(String email);

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.userTenants ut LEFT JOIN FETCH ut.role r LEFT JOIN FETCH r.permissions WHERE u.phone = :phone AND u.isActive = true AND u.deletedAt IS NULL")
    Optional<User> findByPhoneWithTenants(String phone);
}
