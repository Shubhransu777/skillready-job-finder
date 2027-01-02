package com.jobfinder.admin;

import com.jobfinder.auth.CustomUserDetails;
import com.jobfinder.common.Enums.ApplicationStatus;
import com.jobfinder.common.Enums.EmploymentType;
import com.jobfinder.common.Enums.Role;
import com.jobfinder.common.Enums.Sector;
import com.jobfinder.common.Enums.WorkMode;
import com.jobfinder.common.QualificationRank;
import com.jobfinder.job.JobApplication;
import com.jobfinder.job.JobApplicationRepository;
import com.jobfinder.job.JobPosting;
import com.jobfinder.job.JobPostingRepository;
import com.jobfinder.job.JobService;
import com.jobfinder.notification.AlertService;
import com.jobfinder.profile.CandidateProfile;
import com.jobfinder.profile.ProfileService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/recruiter/jobs")
public class RecruiterController {

    private final JobPostingRepository jobRepository;
    private final JobService jobService;
    private final ProfileService profileService;
    private final JobApplicationRepository applicationRepository;
    private final AlertService alertService;

    public RecruiterController(
            JobPostingRepository jobRepository,
            JobService jobService,
            ProfileService profileService,
            JobApplicationRepository applicationRepository,
            AlertService alertService
    ) {
        this.jobRepository = jobRepository;
        this.jobService = jobService;
        this.profileService = profileService;
        this.applicationRepository = applicationRepository;
        this.alertService = alertService;
    }

    @GetMapping
    public String myJobs(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        List<JobPosting> jobs = principal.getRole() == Role.ADMIN
                ? jobRepository.findAllByOrderByCreatedAtDesc()
                : jobRepository.findByPostedByIdOrderByCreatedAtDesc(principal.getId());
        model.addAttribute("jobs", jobs);
        return "recruiter/jobs";
    }

    @GetMapping("/new")
    public String newJobForm(Model model) {
        populateFormModel(model, new JobPosting(), Set.of(), Set.of());
        return "recruiter/job-form";
    }

    @GetMapping("/{id}/edit")
    public String editJobForm(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails principal, Model model) {
        JobPosting job = jobService.getJobById(id);
        ensureCanEdit(job, principal);
        var jobSkills = jobService.getJobSkills(id);
        Set<Long> reqIds = jobSkills.stream().filter(js -> js.isRequired()).map(js -> js.getSkill().getId()).collect(Collectors.toSet());
        Set<Long> prefIds = jobSkills.stream().filter(js -> !js.isRequired()).map(js -> js.getSkill().getId()).collect(Collectors.toSet());
        populateFormModel(model, job, reqIds, prefIds);
        return "recruiter/job-form";
    }

    @PostMapping("/save")
    public String saveJob(
            @RequestParam(required = false) Long id,
            @RequestParam String title,
            @RequestParam String organization,
            @RequestParam Sector sector,
            @RequestParam EmploymentType employmentType,
            @RequestParam(defaultValue = "ONSITE") WorkMode workMode,
            @RequestParam String location,
            @RequestParam(required = false) Integer contractDurationMonths,
            @RequestParam(required = false, defaultValue = "false") Boolean renewable,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String notificationNumber,
            @RequestParam(required = false) String examName,
            @RequestParam(required = false) Integer ageLimitMin,
            @RequestParam(required = false) Integer ageLimitMax,
            @RequestParam(required = false) String applicationFee,
            @RequestParam(required = false) String reservationNotes,
            @RequestParam(required = false) String qualificationMin,
            @RequestParam(required = false, defaultValue = "0") BigDecimal experienceMin,
            @RequestParam(required = false) BigDecimal experienceMax,
            @RequestParam(required = false) Integer salaryMin,
            @RequestParam(required = false) Integer salaryMax,
            @RequestParam(required = false) String salaryDisplay,
            @RequestParam(required = false) Integer vacancies,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deadline,
            @RequestParam(required = false) String applyUrl,
            @RequestParam String description,
            @RequestParam(required = false) String responsibilities,
            @RequestParam(required = false) List<Long> requiredSkillIds,
            @RequestParam(required = false) List<Long> preferredSkillIds,
            @RequestParam(required = false, defaultValue = "false") boolean publishNow,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes
    ) {
        if (id != null) {
            ensureCanEdit(jobService.getJobById(id), principal);
        }
        boolean canPublish = (principal.getRole() == Role.ADMIN);
        JobService.JobForm form = new JobService.JobForm(
                title, organization, sector, employmentType, workMode, location,
                contractDurationMonths, renewable, department, notificationNumber, examName,
                ageLimitMin, ageLimitMax, applicationFee, reservationNotes, qualificationMin,
                experienceMin, experienceMax, salaryMin, salaryMax, salaryDisplay, vacancies,
                deadline, applyUrl, description, responsibilities,
                requiredSkillIds, preferredSkillIds, publishNow
        );
        JobPosting saved = jobService.saveJob(id, form, principal.getId(), canPublish);
        if (!canPublish && publishNow) {
            redirectAttributes.addFlashAttribute("successMessage",
                    "Job saved as DRAFT and awaiting admin approval before publishing & alerting candidates.");
        } else {
            redirectAttributes.addFlashAttribute("successMessage",
                    "Job saved (" + saved.getStatus().name() + ").");
        }
        return "redirect:/recruiter/jobs";
    }

    @GetMapping("/{id}/applicants")
    public String applicants(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails principal, Model model) {
        JobPosting job = jobService.getJobById(id);
        ensureCanEdit(job, principal);
        List<JobApplication> apps = applicationRepository.findByJobIdWithUser(id);
        Set<Long> resumeUserIds = new HashSet<>();
        for (JobApplication app : apps) {
            CandidateProfile cp = profileService.getOrCreateProfile(app.getUser().getId());
            if (cp.hasResume()) {
                resumeUserIds.add(app.getUser().getId());
            }
        }
        model.addAttribute("job", job);
        model.addAttribute("applications", apps);
        model.addAttribute("resumeUserIds", resumeUserIds);
        model.addAttribute("statuses", ApplicationStatus.values());
        return "recruiter/applicants";
    }

    @GetMapping("/{jobId}/applicants/{appId}/resume")
    public ResponseEntity<byte[]> downloadApplicantResume(
            @PathVariable Long jobId,
            @PathVariable Long appId,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        ensureCanEdit(jobService.getJobById(jobId), principal);
        JobApplication app = applicationRepository.findById(appId).orElseThrow();
        if (!app.getJob().getId().equals(jobId)) {
            return ResponseEntity.notFound().build();
        }
        CandidateProfile profile = profileService.getProfileWithResume(app.getUser().getId());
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

    @PostMapping("/{jobId}/applicants/{appId}/status")
    public String updateApplicationStatus(
            @PathVariable Long jobId,
            @PathVariable Long appId,
            @RequestParam ApplicationStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime interviewDateTime,
            @RequestParam(required = false) String interviewDetails,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes
    ) {
        ensureCanEdit(jobService.getJobById(jobId), principal);
        JobApplication app = applicationRepository.findById(appId).orElseThrow();
        app.setStatus(status);
        if (interviewDateTime != null) {
            Instant instant = interviewDateTime.atZone(ZoneId.of("Asia/Kolkata")).toInstant();
            app.setInterviewAt(instant);
        }
        if (interviewDetails != null) {
            app.setInterviewDetails(interviewDetails.trim().isEmpty() ? null : interviewDetails.trim());
        }
        app = applicationRepository.save(app);
        boolean emailed = alertService.sendInterviewOrStatusEmail(app);
        String msg = emailed
                ? "Applicant updated to " + status.name() + " and notification email sent to " + app.getUser().getEmail() + "."
                : "Applicant updated to " + status.name() + " (email delivery logged in Admin Outbox).";
        redirectAttributes.addFlashAttribute("successMessage", msg);
        return "redirect:/recruiter/jobs/" + jobId + "/applicants";
    }

    private void ensureCanEdit(JobPosting job, CustomUserDetails principal) {
        if (principal.getRole() == Role.ADMIN) return;
        if (job.getPostedBy() == null || !job.getPostedBy().getId().equals(principal.getId())) {
            throw new IllegalArgumentException("You do not have permission to manage this job posting.");
        }
    }

    private void populateFormModel(Model model, JobPosting job, Set<Long> reqIds, Set<Long> prefIds) {
        model.addAttribute("job", job);
        model.addAttribute("allSkills", profileService.getAllSkills());
        model.addAttribute("reqIds", reqIds);
        model.addAttribute("prefIds", prefIds);
        model.addAttribute("sectors", Sector.values());
        model.addAttribute("employmentTypes", EmploymentType.values());
        model.addAttribute("workModes", WorkMode.values());
        model.addAttribute("qualifications", QualificationRank.OPTIONS);
    }
}
