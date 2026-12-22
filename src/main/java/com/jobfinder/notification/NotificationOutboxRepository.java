package com.jobfinder.notification;

import com.jobfinder.common.Enums.DigestType;
import com.jobfinder.common.Enums.NotificationStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutbox, Long> {
    boolean existsByUserIdAndJobIdAndDigestType(Long userId, Long jobId, DigestType digestType);
    List<NotificationOutbox> findByStatusAndAttemptsLessThanOrderByCreatedAtAsc(NotificationStatus status, int maxAttempts);

    @Query("SELECT n FROM NotificationOutbox n JOIN FETCH n.user LEFT JOIN FETCH n.job ORDER BY n.createdAt DESC")
    List<NotificationOutbox> findAllWithDetails();

    long countByStatus(NotificationStatus status);
}
