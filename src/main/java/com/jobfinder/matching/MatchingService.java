package com.jobfinder.matching;

import com.jobfinder.common.Enums.EmploymentTypePreference;
import com.jobfinder.common.Enums.Proficiency;
import com.jobfinder.common.Enums.Sector;
import com.jobfinder.common.Enums.SectorPreference;
import com.jobfinder.common.Enums.WorkModePreference;
import com.jobfinder.common.QualificationRank;
import com.jobfinder.job.JobPosting;
import com.jobfinder.job.JobSkill;
import com.jobfinder.profile.CandidateProfile;
import com.jobfinder.profile.UserSkill;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class MatchingService {

    private static final double REQUIRED_SKILLS_WEIGHT = 55.0;
    private static final double PREFERRED_SKILLS_WEIGHT = 15.0;
    private static final double ELIGIBILITY_WEIGHT = 15.0;
    private static final double PREFERENCE_WEIGHT = 15.0;

    public MatchResult calculateMatch(CandidateProfile profile, List<UserSkill> userSkills, JobPosting job, List<JobSkill> jobSkills) {
        Map<Long, Proficiency> candidateSkillMap = new HashMap<>();
        if (userSkills != null) {
            for (UserSkill us : userSkills) {
                if (us.getSkill() != null) {
                    candidateSkillMap.put(us.getSkill().getId(), us.getProficiency());
                }
            }
        }

        List<JobSkill> required = new ArrayList<>();
        List<JobSkill> preferred = new ArrayList<>();
        if (jobSkills != null) {
            for (JobSkill js : jobSkills) {
                if (js.isRequired()) required.add(js);
                else preferred.add(js);
            }
        }

        List<String> matchedReq = new ArrayList<>();
        List<String> missingReq = new ArrayList<>();
        List<String> matchedPref = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        // 1. Required skills (55%)
        double reqScore;
        if (required.isEmpty()) {
            reqScore = REQUIRED_SKILLS_WEIGHT * 0.70;
        } else {
            double totalWeight = 0;
            double earnedWeight = 0;
            for (JobSkill js : required) {
                int w = Math.max(1, js.getWeight());
                totalWeight += w;
                Proficiency prof = candidateSkillMap.get(js.getSkill().getId());
                if (prof != null) {
                    earnedWeight += w * prof.getFactor();
                    matchedReq.add(js.getSkill().getName() + " (" + prof.getLabel() + ")");
                } else {
                    missingReq.add(js.getSkill().getName());
                }
            }
            reqScore = (earnedWeight / totalWeight) * REQUIRED_SKILLS_WEIGHT;
        }

        // 2. Preferred skills (15%)
        double prefScore;
        if (preferred.isEmpty()) {
            prefScore = PREFERRED_SKILLS_WEIGHT * 0.75;
        } else {
            double totalWeight = 0;
            double earnedWeight = 0;
            for (JobSkill js : preferred) {
                int w = Math.max(1, js.getWeight());
                totalWeight += w;
                Proficiency prof = candidateSkillMap.get(js.getSkill().getId());
                if (prof != null) {
                    earnedWeight += w * prof.getFactor();
                    matchedPref.add(js.getSkill().getName());
                }
            }
            prefScore = (earnedWeight / totalWeight) * PREFERRED_SKILLS_WEIGHT;
        }

        // 3. Eligibility: Qualification, Experience, and Age Limit (for Govt jobs) (15%)
        boolean eligible = true;
        double eligScore = 0;

        String candQual = profile != null ? profile.getQualification() : null;
        if (QualificationRank.meetsMinimum(candQual, job.getQualificationMin())) {
            eligScore += 6.0;
        } else {
            eligible = false;
            warnings.add("Minimum qualification required: " + job.getQualificationMin());
        }

        BigDecimal candExp = profile != null && profile.getExperienceYears() != null ? profile.getExperienceYears() : BigDecimal.ZERO;
        BigDecimal minExp = job.getExperienceMin() != null ? job.getExperienceMin() : BigDecimal.ZERO;
        if (candExp.compareTo(minExp) >= 0) {
            if (job.getExperienceMax() == null || candExp.compareTo(job.getExperienceMax()) <= 0) {
                eligScore += 6.0;
            } else {
                eligScore += 3.0;
                warnings.add("Experience exceeds typical range (max " + job.getExperienceMax() + " yrs).");
            }
        } else {
            eligScore += 1.5;
            warnings.add("Requires at least " + minExp + " years experience.");
        }

        if (job.getSector() == Sector.GOVERNMENT && (job.getAgeLimitMin() != null || job.getAgeLimitMax() != null)) {
            Integer age = profile != null ? profile.getAge() : null;
            if (age == null) {
                eligScore += 1.5;
                warnings.add("Add your age in Profile to verify govt age-limit eligibility.");
            } else {
                boolean ageOk = (job.getAgeLimitMin() == null || age >= job.getAgeLimitMin())
                        && (job.getAgeLimitMax() == null || age <= job.getAgeLimitMax());
                if (ageOk) {
                    eligScore += 3.0;
                } else {
                    eligible = false;
                    warnings.add("Age limit: " + (job.getAgeLimitMin() != null ? job.getAgeLimitMin() : "any")
                            + "–" + (job.getAgeLimitMax() != null ? job.getAgeLimitMax() : "any") + " yrs.");
                }
            }
        } else {
            eligScore += 3.0;
        }

        // 4. Preferences alignment (15%)
        double prefAlign = 0;
        if (profile == null) {
            prefAlign = PREFERENCE_WEIGHT * 0.5;
        } else {
            SectorPreference sp = profile.getPreferredSector();
            if (sp == null || sp == SectorPreference.BOTH || sp.name().equals(job.getSector().name())) {
                prefAlign += 5.0;
            }
            EmploymentTypePreference ep = profile.getPreferredEmploymentType();
            if (ep == null || ep == EmploymentTypePreference.BOTH || ep.name().equals(job.getEmploymentType().name())) {
                prefAlign += 5.0;
            }
            WorkModePreference wp = profile.getPreferredWorkMode();
            boolean modeOk = wp == null || wp == WorkModePreference.ANY || wp.name().equals(job.getWorkMode().name());
            boolean locOk = matchesLocation(profile.getPreferredLocations(), job.getLocation(), job.getWorkMode().name());
            if (modeOk && locOk) prefAlign += 5.0;
            else if (modeOk || locOk) prefAlign += 2.5;
        }

        int finalScore = (int) Math.round(Math.max(0.0, Math.min(100.0, reqScore + prefScore + eligScore + prefAlign)));
        return new MatchResult(finalScore, matchedReq, missingReq, matchedPref, warnings, eligible);
    }

    private boolean matchesLocation(String preferredLocations, String jobLocation, String workMode) {
        if ("REMOTE".equalsIgnoreCase(workMode)) return true;
        if (preferredLocations == null || preferredLocations.isBlank()) return true;
        if (jobLocation == null || jobLocation.isBlank()) return true;
        String jobLocLower = jobLocation.toLowerCase();
        if (jobLocLower.contains("pan india") || jobLocLower.contains("all india") || jobLocLower.contains("remote")) {
            return true;
        }
        for (String loc : preferredLocations.split(",")) {
            String trimmed = loc.trim().toLowerCase();
            if (!trimmed.isEmpty() && jobLocLower.contains(trimmed)) {
                return true;
            }
        }
        return false;
    }
}
