package com.jobfinder.profile;

import com.jobfinder.auth.User;
import com.jobfinder.auth.UserRepository;
import com.jobfinder.common.Enums.AlertFrequency;
import com.jobfinder.common.Enums.EmploymentTypePreference;
import com.jobfinder.common.Enums.Proficiency;
import com.jobfinder.common.Enums.SectorPreference;
import com.jobfinder.common.Enums.WorkModePreference;
import com.jobfinder.common.TokenUtil;
import com.jobfinder.config.AppProperties;
import com.jobfinder.notification.AlertPreference;
import com.jobfinder.notification.AlertPreferenceRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final CandidateProfileRepository profileRepository;
    private final SkillRepository skillRepository;
    private final UserSkillRepository userSkillRepository;
    private final AlertPreferenceRepository alertPreferenceRepository;
    private final AppProperties appProperties;

    public ProfileService(
            UserRepository userRepository,
            CandidateProfileRepository profileRepository,
            SkillRepository skillRepository,
            UserSkillRepository userSkillRepository,
            AlertPreferenceRepository alertPreferenceRepository,
            AppProperties appProperties
    ) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.skillRepository = skillRepository;
        this.userSkillRepository = userSkillRepository;
        this.alertPreferenceRepository = alertPreferenceRepository;
        this.appProperties = appProperties;
    }

    @Transactional
    public CandidateProfile getOrCreateProfile(Long userId) {
        return profileRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.getReferenceById(userId);
            CandidateProfile p = new CandidateProfile();
            p.setUser(user);
            return profileRepository.save(p);
        });
    }

    @Transactional
    public AlertPreference getOrCreateAlertPreference(Long userId) {
        return alertPreferenceRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId).orElseThrow();
            AlertPreference ap = new AlertPreference();
            ap.setUser(user);
            ap.setEnabled(true);
            ap.setFrequency(AlertFrequency.INSTANT);
            ap.setMinMatchScore(60);
            ap.setUnsubscribeToken(TokenUtil.hmacSha256(appProperties.hmacSecret(), "unsub:" + user.getId() + ":" + user.getEmail()));
            return alertPreferenceRepository.save(ap);
        });
    }

    public List<UserSkill> getUserSkills(Long userId) {
        return userSkillRepository.findByIdUserId(userId);
    }

    public List<Skill> getAllSkills() {
        return skillRepository.findAllByOrderByCategoryAscNameAsc();
    }

    @Transactional
    public void updateProfile(
            Long userId,
            String fullName,
            String headline,
            String summary,
            String qualification,
            String specialization,
            BigDecimal experienceYears,
            Integer age,
            String currentLocation,
            String preferredLocations,
            SectorPreference preferredSector,
            EmploymentTypePreference preferredEmploymentType,
            WorkModePreference preferredWorkMode,
            Integer minExpectedSalary,
            Map<Long, Proficiency> selectedSkills,
            boolean alertEnabled,
            AlertFrequency alertFrequency,
            int minMatchScore
    ) {
        User user = userRepository.findById(userId).orElseThrow();
        if (fullName != null && !fullName.isBlank()) {
            user.setFullName(fullName);
            userRepository.save(user);
        }

        CandidateProfile profile = getOrCreateProfile(userId);
        profile.setHeadline(headline);
        profile.setSummary(summary);
        profile.setQualification(qualification);
        profile.setSpecialization(specialization);
        profile.setExperienceYears(experienceYears);
        profile.setAge(age);
        profile.setCurrentLocation(currentLocation);
        profile.setPreferredLocations(preferredLocations);
        profile.setPreferredSector(preferredSector);
        profile.setPreferredEmploymentType(preferredEmploymentType);
        profile.setPreferredWorkMode(preferredWorkMode);
        profile.setMinExpectedSalary(minExpectedSalary);
        profileRepository.save(profile);

        userSkillRepository.deleteAllByUserId(userId);
        userSkillRepository.flush();
        if (selectedSkills != null) {
            for (Map.Entry<Long, Proficiency> entry : selectedSkills.entrySet()) {
                skillRepository.findById(entry.getKey()).ifPresent(skill ->
                        userSkillRepository.save(new UserSkill(user, skill, entry.getValue())));
            }
        }

        AlertPreference prefs = getOrCreateAlertPreference(userId);
        prefs.setEnabled(alertEnabled && alertFrequency != AlertFrequency.OFF);
        prefs.setFrequency(alertFrequency != null ? alertFrequency : AlertFrequency.INSTANT);
        prefs.setMinMatchScore(minMatchScore);
        alertPreferenceRepository.save(prefs);
    }
}
