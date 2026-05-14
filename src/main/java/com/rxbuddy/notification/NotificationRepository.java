package com.rxbuddy.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);

    long countByTenantIdAndIsReadFalse(Long tenantId);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true, n.readAt = :readAt WHERE n.tenantId = :tenantId AND n.isRead = false")
    int markAllAsRead(@Param("tenantId") Long tenantId, @Param("readAt") LocalDateTime readAt);

    @Query("SELECT COUNT(n) > 0 FROM Notification n WHERE n.tenantId = :tenantId " +
            "AND n.notificationType = :type AND n.referenceType = :refType AND n.referenceId = :refId " +
            "AND n.createdAt >= :since")
    boolean existsDuplicate(@Param("tenantId") Long tenantId,
                            @Param("type") String type,
                            @Param("refType") String refType,
                            @Param("refId") Long refId,
                            @Param("since") LocalDateTime since);
}
