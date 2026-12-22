package com.jobfinder.job;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobSkillRepository extends JpaRepository<JobSkill, JobSkill.JobSkillId> {
    List<JobSkill> findByIdJobId(Long jobId);

    @Modifying
    @Query("DELETE FROM JobSkill js WHERE js.id.jobId = :jobId")
    void deleteAllByJobId(@Param("jobId") Long jobId);
}
