package com.jobfinder.job;

import com.jobfinder.auth.CustomUserDetails;
import com.jobfinder.common.Enums.EmploymentType;
import com.jobfinder.common.Enums.MockSessionStatus;
import com.jobfinder.common.Enums.Sector;
import com.jobfinder.common.Enums.WorkMode;
import com.jobfinder.matching.MatchResult;
import com.jobfinder.matching.MatchingService;
import com.jobfinder.mock.MockSessionRepository;
import com.jobfinder.profile.ProfileService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/jobs")
public class JobController {

    private final JobService jobService;
    private final ProfileService profileService;
    private final MatchingService matchingService;
    private final SavedJobRepository savedJobRepository;
    private final JobApplicationRepository applicationRepository;
    private final MockSessionRepository mockSessionRepository;

    public JobController(
            JobService jobService,
            ProfileService profileService,
            MatchingService matchingService,
            SavedJobRepository savedJobRepository,
            JobApplicationRepository applicationRepository,
            MockSessionRepository mockSessionRepository
    ) {
        this.jobService = jobService;
        this.profileService = profileService;
        this.matchingService = matchingService;
        this.savedJobRepository = savedJobRepository;
        this.applicationRepository = applicationRepository;
        this.mockSessionRepository = mockSessionRepository;
    }

    @GetMapping
    public String listJobs(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Sector sector,
            @RequestParam(required = false) EmploymentType employmentType,
            @RequestParam(required = false) WorkMode workMode,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Long skillId,
            @RequestParam(required = false, defaultValue = "match") String sort,
            @RequestHeader(value = "HX-Request", required = false) String hxRequest,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model
    ) {
        Long viewerId = principal != null ? principal.getId() : null;
        String effectiveSort = (viewerId == null && "match".equalsIgnoreCase(sort)) ? "newest" : sort;
        List<JobService.JobCard> cards = jobService.searchJobs(
                q, sector, employmentType, workMode, location, skillId, effectiveSort, viewerId);

        model.addAttribute("cards", cards);
        model.addAttribute("q", q);
        model.addAttribute("sector", sector);
        model.addAttribute("employmentType", employmentType);
        model.addAttribute("workMode", workMode);
        model.addAttribute("location", location);
        model.addAttribute("skillId", skillId);
        model.addAttribute("sort", effectiveSort);
        model.addAttribute("sectors", Sector.values());
        model.addAttribute("employmentTypes", EmploymentType.values());
        model.addAttribute("workModes", WorkMode.values());
        model.addAttribute("allSkills", profileService.getAllSkills());
        model.addAttribute("isAuthenticated", principal != null);

        if ("true".equalsIgnoreCase(hxRequest)) {
            return "jobs/fragments :: jobList";
        }
        return "jobs/list";
    }

    @GetMapping("/{id}")
    public String jobDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model
    ) {
        JobPosting job = jobService.getJobById(id);
        List<JobSkill> jobSkills = jobService.getJobSkills(id);
        model.addAttribute("job", job);
        model.addAttribute("jobSkills", jobSkills);

        if (principal != null) {
            Long userId = principal.getId();
            MatchResult match = matchingService.calculateMatch(
                    profileService.getOrCreateProfile(userId),
                    profileService.getUserSkills(userId),
                    job,
                    jobSkills
            );
            model.addAttribute("match", match);
            model.addAttribute("saved", savedJobRepository.existsByIdUserIdAndIdJobId(userId, id));
            model.addAttribute("application", applicationRepository.findByUserIdAndJobId(userId, id).orElse(null));
            model.addAttribute("latestMock", mockSessionRepository
                    .findTopByUserIdAndJobIdAndStatusOrderBySubmittedAtDesc(userId, id, MockSessionStatus.SUBMITTED)
                    .orElse(null));
            model.addAttribute("mockHistory", mockSessionRepository.findByUserIdAndJobIdOrderByStartedAtDesc(userId, id));
        }
        return "jobs/detail";
    }

    @PostMapping("/{id}/save")
    public String toggleSave(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes
    ) {
        boolean saved = jobService.toggleSaveJob(principal.getId(), id);
        redirectAttributes.addFlashAttribute("successMessage", saved ? "Job saved to your bookmarks." : "Removed from bookmarks.");
        return "redirect:/jobs/" + id;
    }

    @PostMapping("/{id}/apply")
    public String apply(
            @PathVariable Long id,
            @RequestParam(required = false) String coverNote,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes
    ) {
        jobService.applyToJob(principal.getId(), id, coverNote);
        redirectAttributes.addFlashAttribute("successMessage",
                "Application submitted! We emailed confirmation details (and a mock prep link) to your inbox.");
        return "redirect:/jobs/" + id;
    }
}
