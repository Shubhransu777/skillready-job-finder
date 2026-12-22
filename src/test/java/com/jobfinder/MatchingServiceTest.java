package com.jobfinder;

import com.jobfinder.common.Enums.*;
import com.jobfinder.job.JobPosting;
import com.jobfinder.job.JobSkill;
import com.jobfinder.matching.MatchResult;
import com.jobfinder.matching.MatchingService;
import com.jobfinder.profile.CandidateProfile;
import com.jobfinder.profile.Skill;
import com.jobfinder.profile.UserSkill;
import com.jobfinder.auth.User;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MatchingServiceTest {

    private final MatchingService matchingService = new MatchingService();

    private Skill skillWithId(long id, String name) throws Exception {
        Skill s = new Skill(name, SkillCategory.TECH, "");
        Field f = Skill.class.getDeclaredField("id");
        f.setAccessible(true);
        f.set(s, id);
        return s;
    }

    @Test
    void fullSkillAndEligibilityMatchProducesHighScore() throws Exception {
        Skill java = skillWithId(1L, "Java");
        Skill sql = skillWithId(2L, "SQL");

        User u = new User();
        CandidateProfile profile = new CandidateProfile();
        profile.setQualification("B.TECH / B.E.");
        profile.setExperienceYears(BigDecimal.valueOf(2));
        profile.setAge(25);
        profile.setPreferredLocations("Bengaluru");
        profile.setPreferredSector(SectorPreference.BOTH);
        profile.setPreferredEmploymentType(EmploymentTypePreference.BOTH);
        profile.setPreferredWorkMode(WorkModePreference.ANY);

        JobPosting job = new JobPosting();
        job.setSector(Sector.GOVERNMENT);
        job.setEmploymentType(EmploymentType.PERMANENT);
        job.setWorkMode(WorkMode.ONSITE);
        job.setLocation("Bengaluru");
        job.setQualificationMin("B.TECH / B.E.");
        job.setExperienceMin(BigDecimal.valueOf(1));
        job.setExperienceMax(BigDecimal.valueOf(5));
        job.setAgeLimitMin(21);
        job.setAgeLimitMax(30);

        List<UserSkill> userSkills = List.of(
                new UserSkill(u, java, Proficiency.ADVANCED),
                new UserSkill(u, sql, Proficiency.ADVANCED)
        );
        List<JobSkill> jobSkills = List.of(
                new JobSkill(job, java, true, 15),
                new JobSkill(job, sql, true, 15)
        );

        MatchResult result = matchingService.calculateMatch(profile, userSkills, job, jobSkills);
        assertTrue(result.eligible());
        assertTrue(result.score() >= 90, "Expected >=90, got " + result.score());
        assertEquals(2, result.matchedSkills().size());
        assertTrue(result.missingSkills().isEmpty());
    }

    @Test
    void govtAgeLimitMismatchFlagsIneligible() throws Exception {
        Skill gk = skillWithId(10L, "General Knowledge");

        CandidateProfile profile = new CandidateProfile();
        profile.setQualification("GRADUATE");
        profile.setAge(36);

        JobPosting job = new JobPosting();
        job.setSector(Sector.GOVERNMENT);
        job.setEmploymentType(EmploymentType.PERMANENT);
        job.setLocation("New Delhi");
        job.setQualificationMin("GRADUATE");
        job.setAgeLimitMin(20);
        job.setAgeLimitMax(30);

        MatchResult result = matchingService.calculateMatch(profile, List.of(), job, List.of(new JobSkill(job, gk, true, 15)));
        assertFalse(result.eligible());
        assertTrue(result.warnings().stream().anyMatch(w -> w.toLowerCase().contains("age")));
        assertEquals(List.of("General Knowledge"), result.missingSkills());
    }
}
