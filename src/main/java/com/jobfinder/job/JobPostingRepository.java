package com.jobfinder.job;

import com.jobfinder.common.Enums.JobStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long>, JpaSpecificationExecutor<JobPosting> {

    List<JobPosting> findByStatusOrderByPublishedAtDesc(JobStatus status);

    List<JobPosting> findTop6ByStatusOrderByPublishedAtDesc(JobStatus status);

    List<JobPosting> findByPostedByIdOrderByCreatedAtDesc(Long userId);

    List<JobPosting> findAllByOrderByCreatedAtDesc();

    List<JobPosting> findByStatusAndPublishedAtAfterOrderByPublishedAtDesc(JobStatus status, Instant after);

    long countByStatus(JobStatus status);

    @Modifying
    @Query("UPDATE JobPosting j SET j.status = 'EXPIRED', j.updatedAt = :now WHERE j.status = 'PUBLISHED' AND j.deadline < :today")
    int expirePastDeadlineJobs(@Param("today") LocalDate today, @Param("now") Instant now);
}
