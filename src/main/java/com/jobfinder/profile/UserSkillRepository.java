package com.jobfinder.profile;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserSkillRepository extends JpaRepository<UserSkill, UserSkill.UserSkillId> {
    List<UserSkill> findByIdUserId(Long userId);

    @Modifying
    @Query("DELETE FROM UserSkill us WHERE us.id.userId = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);
}
