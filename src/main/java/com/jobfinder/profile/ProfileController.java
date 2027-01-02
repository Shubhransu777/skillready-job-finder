package com.jobfinder.profile;

import com.jobfinder.auth.AuthService;
import com.jobfinder.auth.CustomUserDetails;
import com.jobfinder.auth.UserRepository;
import com.jobfinder.notification.AlertService;
import com.jobfinder.common.Enums.AlertFrequency;
import com.jobfinder.common.Enums.EmploymentTypePreference;
import com.jobfinder.common.Enums.Proficiency;
import com.jobfinder.common.Enums.SectorPreference;
import com.jobfinder.common.Enums.WorkModePreference;
import com.jobfinder.common.QualificationRank;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final ProfileService profileService;
    private final UserRepository userRepository;
    private final AuthService authService;
    private final AlertService alertService;

    public ProfileController(
            ProfileService profileService,
            UserRepository userRepository,
            AuthService authService,
            AlertService alertService
    ) {
        this.profileService = profileService;
        this.userRepository = userRepository;
        this.authService = authService;
        this.alertService = alertService;
    }

    @GetMapping
    public String profilePage(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        Long userId = principal.getId();
        var user = userRepository.findById(userId).orElseThrow();
        List<UserSkill> userSkills = profileService.getUserSkills(userId);
        Map<Long, String> skillProfMap = new HashMap<>();
        for (UserSkill us : userSkills) {
            skillProfMap.put(us.getSkill().getId(), us.getProficiency().name());
        }

        model.addAttribute("account", user);
        model.addAttribute("profile", profileService.getOrCreateProfile(userId));
        model.addAttribute("alertPref", profileService.getOrCreateAlertPreference(userId));
        model.addAttribute("allSkills", profileService.getAllSkills());
        model.addAttribute("skillProfMap", skillProfMap);
        model.addAttribute("qualifications", QualificationRank.OPTIONS);
        model.addAttribute("sectorPrefs", SectorPreference.values());
        model.addAttribute("employmentPrefs", EmploymentTypePreference.values());
        model.addAttribute("workModePrefs", WorkModePreference.values());
        model.addAttribute("proficiencies", Proficiency.values());
        model.addAttribute("alertFrequencies", AlertFrequency.values());
        return "profile/edit";
    }

    @PostMapping
    public String updateProfile(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) String fullName,
            @RequestParam(required = false) String headline,
            @RequestParam(required = false) String summary,
            @RequestParam(required = false) String qualification,
            @RequestParam(required = false) String specialization,
            @RequestParam(required = false, defaultValue = "0") BigDecimal experienceYears,
            @RequestParam(required = false) Integer age,
            @RequestParam(required = false) String currentLocation,
            @RequestParam(required = false) String preferredLocations,
            @RequestParam(required = false) SectorPreference preferredSector,
            @RequestParam(required = false) EmploymentTypePreference preferredEmploymentType,
            @RequestParam(required = false) WorkModePreference preferredWorkMode,
            @RequestParam(required = false) Integer minExpectedSalary,
            @RequestParam(required = false, defaultValue = "false") boolean alertEnabled,
            @RequestParam(required = false) AlertFrequency alertFrequency,
            @RequestParam(required = false, defaultValue = "60") int minMatchScore,
            @RequestParam(required = false) MultipartFile resumeFile,
            @RequestParam MultiValueMap<String, String> allParams,
            RedirectAttributes redirectAttributes
    ) {
        Map<Long, Proficiency> selectedSkills = new HashMap<>();
        List<String> checkedIds = allParams.getOrDefault("skillIds", List.of());
        for (String idStr : checkedIds) {
            try {
                Long skillId = Long.parseLong(idStr);
                String profStr = allParams.getFirst("proficiency_" + skillId);
                Proficiency prof = (profStr != null) ? Proficiency.valueOf(profStr) : Proficiency.INTERMEDIATE;
                selectedSkills.put(skillId, prof);
            } catch (IllegalArgumentException ignored) {
            }
        }

        profileService.updateProfile(
                principal.getId(), fullName, headline, summary, qualification, specialization,
                experienceYears, age, currentLocation, preferredLocations,
                preferredSector, preferredEmploymentType, preferredWorkMode, minExpectedSalary,
                selectedSkills, alertEnabled, alertFrequency, minMatchScore
        );
        if (resumeFile != null && !resumeFile.isEmpty()) {
            try {
                profileService.saveResume(principal.getId(), resumeFile);
            } catch (IllegalArgumentException ex) {
                redirectAttributes.addFlashAttribute("errorMessage", "Profile saved, but resume was rejected: " + ex.getMessage());
                return "redirect:/profile";
            }
        }

        redirectAttributes.addFlashAttribute("successMessage", "Profile, skills, and alert preferences saved.");
        return "redirect:/profile";
    }

    @GetMapping("/resume")
    public ResponseEntity<byte[]> downloadOwnResume(@AuthenticationPrincipal CustomUserDetails principal) {
        CandidateProfile profile = profileService.getProfileWithResume(principal.getId());
        if (profile.getResumeData() == null || !profile.hasResume()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + profile.getResumeFilename() + "\"")
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(
                        profile.getResumeContentType() != null ? profile.getResumeContentType() : "application/octet-stream"))
                .body(profile.getResumeData());
    }

    @PostMapping("/resume/delete")
    public String deleteOwnResume(@AuthenticationPrincipal CustomUserDetails principal, RedirectAttributes redirectAttributes) {
        profileService.deleteResume(principal.getId());
        redirectAttributes.addFlashAttribute("successMessage", "Resume removed from your profile.");
        return "redirect:/profile";
    }

    @PostMapping("/resend-verification")
    public String resendVerification(
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            authService.resendVerificationEmail(principal.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Verification email sent! Please check your inbox (and Spam/Promotions folder).");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Could not send verification email right now: " + ex.getMessage());
        }
        return "redirect:/profile";
    }

    @PostMapping("/email-matches")
    public String emailMatchesNow(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false, defaultValue = "/dashboard") String returnTo,
            RedirectAttributes redirectAttributes
    ) {
        try {
            int count = alertService.sendCurrentMatchesEmail(principal.getId());
            if (count > 0) {
                redirectAttributes.addFlashAttribute("successMessage",
                        "Sent your top " + count + " matching jobs to your email inbox! Check Spam/Promotions if not in Primary.");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "No published jobs are available right now.");
            }
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Could not send matching jobs email: " + ex.getMessage());
        }
        return "redirect:" + ("/profile".equals(returnTo) ? "/profile" : "/dashboard");
    }
}
