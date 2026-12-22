package com.jobfinder.job;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SavedJobRepository extends JpaRepository<SavedJob, SavedJob.SavedJobId> {
    @Query("SELECT sj FROM SavedJob sj JOIN FETCH sj.job WHERE sj.id.userId = :userId ORDER BY sj.savedAt DESC")
    List<SavedJob> findByUserIdWithJob(@Param("userId") Long userId);

    boolean existsByIdUserIdAndIdJobId(Long userId, Long jobId);
}
