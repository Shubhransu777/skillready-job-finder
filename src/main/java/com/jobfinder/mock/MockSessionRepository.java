package com.jobfinder.mock;

import com.jobfinder.common.Enums.MockSessionStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MockSessionRepository extends JpaRepository<MockSession, Long> {
    @Query("SELECT ms FROM MockSession ms JOIN FETCH ms.job WHERE ms.user.id = :userId ORDER BY ms.startedAt DESC")
    List<MockSession> findByUserIdWithJob(@Param("userId") Long userId);

    @Query("SELECT ms FROM MockSession ms JOIN FETCH ms.job JOIN FETCH ms.user WHERE ms.id = :sessionId")
    Optional<MockSession> findByIdWithJobAndUser(@Param("sessionId") Long sessionId);

    Optional<MockSession> findTopByUserIdAndJobIdAndStatusOrderBySubmittedAtDesc(Long userId, Long jobId, MockSessionStatus status);

    List<MockSession> findByUserIdAndJobIdOrderByStartedAtDesc(Long userId, Long jobId);
}
