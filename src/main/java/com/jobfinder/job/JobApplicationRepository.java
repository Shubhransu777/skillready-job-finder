package com.jobfinder.job;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    @Query("SELECT ja FROM JobApplication ja JOIN FETCH ja.job WHERE ja.user.id = :userId ORDER BY ja.appliedAt DESC")
    List<JobApplication> findByUserIdWithJob(@Param("userId") Long userId);

    @Query("SELECT ja FROM JobApplication ja JOIN FETCH ja.user WHERE ja.job.id = :jobId ORDER BY ja.appliedAt DESC")
    List<JobApplication> findByJobIdWithUser(@Param("jobId") Long jobId);

    Optional<JobApplication> findByUserIdAndJobId(Long userId, Long jobId);
    boolean existsByUserIdAndJobId(Long userId, Long jobId);
}
