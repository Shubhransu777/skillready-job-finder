package com.jobfinder.profile;

import com.jobfinder.common.Enums.SkillCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByNameIgnoreCase(String name);
    List<Skill> findAllByOrderByCategoryAscNameAsc();
    List<Skill> findByCategoryOrderByNameAsc(SkillCategory category);
}
