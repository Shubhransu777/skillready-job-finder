package com.jobfinder.job;

import com.jobfinder.common.Enums.EmploymentType;
import com.jobfinder.common.Enums.JobStatus;
import com.jobfinder.common.Enums.Sector;
import com.jobfinder.common.Enums.WorkMode;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class JobSpecifications {

    private JobSpecifications() {}

    public static Specification<JobPosting> filterPublished(
            String keyword,
            Sector sector,
            EmploymentType employmentType,
            WorkMode workMode,
            String location,
            Long skillId
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), JobStatus.PUBLISHED));

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("organization")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("examName"), "")), pattern)
                ));
            }
            if (sector != null) {
                predicates.add(cb.equal(root.get("sector"), sector));
            }
            if (employmentType != null) {
                predicates.add(cb.equal(root.get("employmentType"), employmentType));
            }
            if (workMode != null) {
                predicates.add(cb.equal(root.get("workMode"), workMode));
            }
            if (location != null && !location.isBlank()) {
                String pattern = "%" + location.trim().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("location")), pattern));
            }
            if (skillId != null) {
                Join<JobPosting, JobSkill> join = root.join("skills");
                predicates.add(cb.equal(join.get("skill").get("id"), skillId));
                query.distinct(true);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
