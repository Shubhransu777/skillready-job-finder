package com.jobfinder.common;

import com.jobfinder.auth.CustomUserDetails;
import com.jobfinder.auth.UserRepository;
import com.jobfinder.common.Enums.JobStatus;
import com.jobfinder.common.Enums.Role;
import com.jobfinder.job.JobApplicationRepository;
import com.jobfinder.job.JobPostingRepository;
import com.jobfinder.job.JobService;
import com.jobfinder.job.SavedJobRepository;
import com.jobfinder.mock.MockSessionRepository;
import com.jobfinder.profile.ProfileService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class HomeController {

    private final JobService jobService;
    private final JobPostingRepository jobRepository;
    private final SavedJobRepository savedJobRepository;
    private final JobApplicationRepository applicationRepository;
    private final MockSessionRepository mockSessionRepository;
    private final ProfileService profileService;
    private final UserRepository userRepository;

    public HomeController(
            JobService jobService,
            JobPostingRepository jobRepository,
            SavedJobRepository savedJobRepository,
            JobApplicationRepository applicationRepository,
            MockSessionRepository mockSessionRepository,
            ProfileService profileService,
            UserRepository userRepository
    ) {
        this.jobService = jobService;
        this.jobRepository = jobRepository;
        this.savedJobRepository = savedJobRepository;
        this.applicationRepository = applicationRepository;
        this.mockSessionRepository = mockSessionRepository;
        this.profileService = profileService;
        this.userRepository = userRepository;
    }

    @GetMapping("/ping")
    @ResponseBody
    public String ping() {
        return "ok";
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("featuredJobs", jobService.getFeaturedJobs());
        model.addAttribute("publishedCount", jobRepository.countByStatus(JobStatus.PUBLISHED));
        return "home";
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (principal.getRole() == Role.ADMIN) {
            return "redirect:/admin";
        }
        if (principal.getRole() == Role.RECRUITER) {
            return "redirect:/recruiter/jobs";
        }
        Long userId = principal.getId();
        List<JobService.JobCard> topMatches = jobService.searchJobs(
                null, null, null, null, null, null, "match", userId);
        if (topMatches.size() > 6) {
            topMatches = topMatches.subList(0, 6);
        }
        model.addAttribute("user", principal);
        model.addAttribute("account", userRepository.findById(userId).orElseThrow());
        model.addAttribute("profile", profileService.getOrCreateProfile(userId));
        model.addAttribute("userSkills", profileService.getUserSkills(userId));
        model.addAttribute("alertPref", profileService.getOrCreateAlertPreference(userId));
        model.addAttribute("topMatches", topMatches);
        model.addAttribute("savedJobs", savedJobRepository.findByUserIdWithJob(userId));
        model.addAttribute("applications", applicationRepository.findByUserIdWithJob(userId));
        model.addAttribute("mockSessions", mockSessionRepository.findByUserIdWithJob(userId));
        return "dashboard";
    }
}
