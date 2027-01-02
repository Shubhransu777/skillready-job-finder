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
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProfileService {

    private static final long MAX_RESUME_BYTES = 2L * 1024L * 1024L;
    private static final Set<String> ALLOWED_RESUME_EXTENSIONS = Set.of(".pdf", ".doc", ".docx");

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

    @Transactional
    public void saveResume(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return;
        }
        if (file.getSize() > MAX_RESUME_BYTES) {
            throw new IllegalArgumentException("Resume file must be 2 MB or smaller.");
        }
        String original = file.getOriginalFilename() != null ? file.getOriginalFilename().trim() : "resume.pdf";
        String lower = original.toLowerCase();
        boolean allowed = ALLOWED_RESUME_EXTENSIONS.stream().anyMatch(lower::endsWith);
        if (!allowed) {
            throw new IllegalArgumentException("Only PDF, DOC, or DOCX resume files are allowed.");
        }
        String safeName = original.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (safeName.length() > 120) safeName = safeName.substring(safeName.length() - 120);
        String contentType = lower.endsWith(".pdf") ? "application/pdf"
                : lower.endsWith(".docx")
                ? "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                : "application/msword";
        try {
            CandidateProfile profile = getOrCreateProfile(userId);
            profile.setResumeFilename(safeName);
            profile.setResumeContentType(contentType);
            profile.setResumeData(file.getBytes());
            profile.setResumeUploadedAt(Instant.now());
            profileRepository.save(profile);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read uploaded resume file.", e);
        }
    }

    @Transactional
    public void deleteResume(Long userId) {
        CandidateProfile profile = getOrCreateProfile(userId);
        profile.setResumeFilename(null);
        profile.setResumeContentType(null);
        profile.setResumeData(null);
        profile.setResumeUploadedAt(null);
        profileRepository.save(profile);
    }

    @Transactional(readOnly = true)
    public CandidateProfile getProfileWithResume(Long userId) {
        CandidateProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Profile not found."));
        if (profile.getResumeData() != null) {
            int ignored = profile.getResumeData().length;
        }
        return profile;
    }
}
