package com.jobfinder.job;

import com.jobfinder.auth.User;
import com.jobfinder.auth.UserRepository;
import com.jobfinder.common.Enums.ApplicationStatus;
import com.jobfinder.common.Enums.EmploymentType;
import com.jobfinder.common.Enums.JobStatus;
import com.jobfinder.common.Enums.MockSessionStatus;
import com.jobfinder.common.Enums.Sector;
import com.jobfinder.common.Enums.WorkMode;
import com.jobfinder.matching.MatchResult;
import com.jobfinder.matching.MatchingService;
import com.jobfinder.mock.MockSession;
import com.jobfinder.mock.MockSessionRepository;
import com.jobfinder.notification.AlertService;
import com.jobfinder.profile.CandidateProfile;
import com.jobfinder.profile.ProfileService;
import com.jobfinder.profile.SkillRepository;
import com.jobfinder.profile.UserSkill;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobService {

    private final JobPostingRepository jobRepository;
    private final JobSkillRepository jobSkillRepository;
    private final SavedJobRepository savedJobRepository;
    private final JobApplicationRepository applicationRepository;
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;
    private final ProfileService profileService;
    private final MatchingService matchingService;
    private final MockSessionRepository mockSessionRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AlertService alertService;

    public JobService(
            JobPostingRepository jobRepository,
            JobSkillRepository jobSkillRepository,
            SavedJobRepository savedJobRepository,
            JobApplicationRepository applicationRepository,
            SkillRepository skillRepository,
            UserRepository userRepository,
            ProfileService profileService,
            MatchingService matchingService,
            MockSessionRepository mockSessionRepository,
            ApplicationEventPublisher eventPublisher,
            AlertService alertService
    ) {
        this.jobRepository = jobRepository;
        this.jobSkillRepository = jobSkillRepository;
        this.savedJobRepository = savedJobRepository;
        this.applicationRepository = applicationRepository;
        this.skillRepository = skillRepository;
        this.userRepository = userRepository;
        this.profileService = profileService;
        this.matchingService = matchingService;
        this.mockSessionRepository = mockSessionRepository;
        this.eventPublisher = eventPublisher;
        this.alertService = alertService;
    }

    public record JobCard(JobPosting job, List<JobSkill> skills, MatchResult match) {}

    public record JobForm(
            String title,
            String organization,
            Sector sector,
            EmploymentType employmentType,
            WorkMode workMode,
            String location,
            Integer contractDurationMonths,
            Boolean renewable,
            String department,
            String notificationNumber,
            String examName,
            Integer ageLimitMin,
            Integer ageLimitMax,
            String applicationFee,
            String reservationNotes,
            String qualificationMin,
            BigDecimal experienceMin,
            BigDecimal experienceMax,
            Integer salaryMin,
            Integer salaryMax,
            String salaryDisplay,
            Integer vacancies,
            LocalDate deadline,
            String applyUrl,
            String description,
            String responsibilities,
            List<Long> requiredSkillIds,
            List<Long> preferredSkillIds,
            boolean publishNow
    ) {}

    @Transactional(readOnly = true)
    public List<JobCard> searchJobs(
            String keyword,
            Sector sector,
            EmploymentType employmentType,
            WorkMode workMode,
            String location,
            Long skillId,
            String sortBy,
            Long viewerUserId
    ) {
        List<JobPosting> jobs = jobRepository.findAll(
                JobSpecifications.filterPublished(keyword, sector, employmentType, workMode, location, skillId)
        );

        CandidateProfile profile = viewerUserId != null ? profileService.getOrCreateProfile(viewerUserId) : null;
        List<UserSkill> userSkills = viewerUserId != null ? profileService.getUserSkills(viewerUserId) : List.of();

        List<JobCard> cards = new ArrayList<>();
        for (JobPosting job : jobs) {
            List<JobSkill> jobSkills = jobSkillRepository.findByIdJobId(job.getId());
            MatchResult match = viewerUserId != null ? matchingService.calculateMatch(profile, userSkills, job, jobSkills) : null;
            cards.add(new JobCard(job, jobSkills, match));
        }

        if ("deadline".equalsIgnoreCase(sortBy)) {
            cards.sort(Comparator.comparing(c -> c.job().getDeadline(), Comparator.nullsLast(Comparator.naturalOrder())));
        } else if ("match".equalsIgnoreCase(sortBy) && viewerUserId != null) {
            cards.sort(Comparator.comparingInt((JobCard c) -> c.match() != null ? c.match().score() : 0).reversed());
        } else {
            cards.sort(Comparator.comparing((JobCard c) -> c.job().getPublishedAt(), Comparator.nullsLast(Comparator.reverseOrder())));
        }
        return cards;
    }

    @Transactional(readOnly = true)
    public List<JobPosting> getFeaturedJobs() {
        return jobRepository.findTop6ByStatusOrderByPublishedAtDesc(JobStatus.PUBLISHED);
    }

    @Transactional(readOnly = true)
    public JobPosting getJobById(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Job opening not found."));
    }

    @Transactional(readOnly = true)
    public List<JobSkill> getJobSkills(Long jobId) {
        return jobSkillRepository.findByIdJobId(jobId);
    }

    @Transactional
    public JobPosting saveJob(Long existingId, JobForm form, Long actorUserId, boolean canPublishDirectly) {
        User actor = userRepository.findById(actorUserId).orElseThrow();
        JobPosting job = existingId != null
                ? jobRepository.findById(existingId).orElseThrow()
                : new JobPosting();

        boolean wasPublished = job.getStatus() == JobStatus.PUBLISHED;
        if (existingId == null) {
            job.setPostedBy(actor);
        }

        job.setTitle(form.title());
        job.setOrganization(form.organization());
        job.setSector(form.sector());
        job.setEmploymentType(form.employmentType());
        job.setWorkMode(form.workMode());
        job.setLocation(form.location());
        job.setContractDurationMonths(form.employmentType() == EmploymentType.CONTRACTUAL ? form.contractDurationMonths() : null);
        job.setRenewable(form.employmentType() == EmploymentType.CONTRACTUAL && Boolean.TRUE.equals(form.renewable()));
        job.setDepartment(form.department());
        job.setNotificationNumber(form.notificationNumber());
        job.setExamName(form.examName());
        job.setAgeLimitMin(form.ageLimitMin());
        job.setAgeLimitMax(form.ageLimitMax());
        job.setApplicationFee(form.applicationFee());
        job.setReservationNotes(form.reservationNotes());
        job.setQualificationMin(form.qualificationMin());
        job.setExperienceMin(form.experienceMin());
        job.setExperienceMax(form.experienceMax());
        job.setSalaryMin(form.salaryMin());
        job.setSalaryMax(form.salaryMax());
        job.setSalaryDisplay(form.salaryDisplay());
        job.setVacancies(form.vacancies());
        job.setDeadline(form.deadline());
        job.setApplyUrl(form.applyUrl());
        job.setDescription(form.description());
        job.setResponsibilities(form.responsibilities());

        if (form.publishNow() && canPublishDirectly) {
            job.setStatus(JobStatus.PUBLISHED);
            if (job.getPublishedAt() == null) job.setPublishedAt(Instant.now());
        } else if (existingId == null) {
            job.setStatus(JobStatus.DRAFT);
        }

        job = jobRepository.save(job);

        jobSkillRepository.deleteAllByJobId(job.getId());
        jobSkillRepository.flush();
        Set<Long> added = new HashSet<>();
        if (form.requiredSkillIds() != null) {
            for (Long sid : form.requiredSkillIds()) {
                if (added.add(sid)) {
                    JobPosting finalJob = job;
                    skillRepository.findById(sid).ifPresent(skill ->
                            jobSkillRepository.save(new JobSkill(finalJob, skill, true, 15)));
                }
            }
        }
        if (form.preferredSkillIds() != null) {
            for (Long sid : form.preferredSkillIds()) {
                if (added.add(sid)) {
                    JobPosting finalJob = job;
                    skillRepository.findById(sid).ifPresent(skill ->
                            jobSkillRepository.save(new JobSkill(finalJob, skill, false, 8)));
                }
            }
        }

        if (!wasPublished && job.getStatus() == JobStatus.PUBLISHED) {
            eventPublisher.publishEvent(new JobPublishedEvent(job.getId()));
        }
        return job;
    }

    @Transactional
    public void publishJob(Long jobId) {
        JobPosting job = getJobById(jobId);
        if (job.getStatus() != JobStatus.PUBLISHED) {
            job.setStatus(JobStatus.PUBLISHED);
            job.setPublishedAt(Instant.now());
            jobRepository.save(job);
            eventPublisher.publishEvent(new JobPublishedEvent(job.getId()));
        }
    }

    @Transactional
    public void closeJob(Long jobId) {
        JobPosting job = getJobById(jobId);
        job.setStatus(JobStatus.CLOSED);
        jobRepository.save(job);
    }

    @Transactional
    public int expirePastDeadlineJobs() {
        return jobRepository.expirePastDeadlineJobs(LocalDate.now(), Instant.now());
    }

    @Transactional
    public boolean toggleSaveJob(Long userId, Long jobId) {
        SavedJob.SavedJobId id = new SavedJob.SavedJobId(userId, jobId);
        if (savedJobRepository.existsById(id)) {
            savedJobRepository.deleteById(id);
            return false;
        }
        User user = userRepository.getReferenceById(userId);
        JobPosting job = jobRepository.getReferenceById(jobId);
        savedJobRepository.save(new SavedJob(user, job));
        return true;
    }

    @Transactional
    public JobApplication applyToJob(Long userId, Long jobId, String coverNote) {
        Optional<JobApplication> existing = applicationRepository.findByUserIdAndJobId(userId, jobId);
        if (existing.isPresent()) {
            return existing.get();
        }
        User user = userRepository.getReferenceById(userId);
        JobPosting job = getJobById(jobId);
        List<JobSkill> jobSkills = jobSkillRepository.findByIdJobId(jobId);
        CandidateProfile profile = profileService.getOrCreateProfile(userId);
        List<UserSkill> userSkills = profileService.getUserSkills(userId);
        MatchResult match = matchingService.calculateMatch(profile, userSkills, job, jobSkills);

        Optional<MockSession> latestMock = mockSessionRepository
                .findTopByUserIdAndJobIdAndStatusOrderBySubmittedAtDesc(userId, jobId, MockSessionStatus.SUBMITTED);

        JobApplication app = new JobApplication();
        app.setUser(user);
        app.setJob(job);
        app.setStatus(ApplicationStatus.APPLIED);
        app.setCoverNote(coverNote);
        app.setMatchScoreAtApply(match.score());
        latestMock.ifPresent(ms -> app.setReadinessScoreAtApply(ms.getReadinessScore().intValue()));
        JobApplication saved = applicationRepository.save(app);
        alertService.sendApplicationConfirmationEmail(saved);
        return saved;
    }
}
