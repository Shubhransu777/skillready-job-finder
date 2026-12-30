package com.jobfinder.notification;

import com.jobfinder.auth.User;
import com.jobfinder.auth.UserRepository;
import com.jobfinder.common.Enums.AlertFrequency;
import com.jobfinder.common.Enums.DigestType;
import com.jobfinder.common.Enums.JobStatus;
import com.jobfinder.common.Enums.NotificationStatus;
import com.jobfinder.common.Enums.Role;
import com.jobfinder.config.AppProperties;
import com.jobfinder.job.JobPosting;
import com.jobfinder.job.JobPostingRepository;
import com.jobfinder.job.JobPublishedEvent;
import com.jobfinder.job.JobSkill;
import com.jobfinder.job.JobSkillRepository;
import com.jobfinder.matching.MatchResult;
import com.jobfinder.matching.MatchingService;
import com.jobfinder.profile.CandidateProfile;
import com.jobfinder.profile.ProfileService;
import com.jobfinder.profile.UserSkill;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);
    private static final int MAX_ATTEMPTS = 3;

    private final UserRepository userRepository;
    private final JobPostingRepository jobRepository;
    private final JobSkillRepository jobSkillRepository;
    private final AlertPreferenceRepository alertPreferenceRepository;
    private final NotificationOutboxRepository outboxRepository;
    private final ProfileService profileService;
    private final MatchingService matchingService;
    private final EmailDeliveryService emailDeliveryService;
    private final AppProperties appProperties;

    public AlertService(
            UserRepository userRepository,
            JobPostingRepository jobRepository,
            JobSkillRepository jobSkillRepository,
            AlertPreferenceRepository alertPreferenceRepository,
            NotificationOutboxRepository outboxRepository,
            ProfileService profileService,
            MatchingService matchingService,
            EmailDeliveryService emailDeliveryService,
            AppProperties appProperties
    ) {
        this.userRepository = userRepository;
        this.jobRepository = jobRepository;
        this.jobSkillRepository = jobSkillRepository;
        this.alertPreferenceRepository = alertPreferenceRepository;
        this.outboxRepository = outboxRepository;
        this.profileService = profileService;
        this.matchingService = matchingService;
        this.emailDeliveryService = emailDeliveryService;
        this.appProperties = appProperties;
    }

    public record DigestItem(JobPosting job, MatchResult match, String jobUrl, String mockUrl) {}

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onJobPublished(JobPublishedEvent event) {
        try {
            queueAndSendInstantAlerts(event.jobId());
        } catch (Exception e) {
            log.error("Failed to dispatch instant alerts for job {}: {}", event.jobId(), e.getMessage());
        }
    }

    @Transactional
    public int queueAndSendInstantAlerts(Long jobId) {
        JobPosting job = jobRepository.findById(jobId).orElse(null);
        if (job == null || job.getStatus() != JobStatus.PUBLISHED) return 0;

        List<JobSkill> jobSkills = jobSkillRepository.findByIdJobId(jobId);
        List<User> verifiedSeekers = userRepository.findByRoleAndEmailVerifiedTrueAndEnabledTrue(Role.JOB_SEEKER);
        int sent = 0;

        for (User user : verifiedSeekers) {
            AlertPreference prefs = alertPreferenceRepository.findByUserId(user.getId()).orElse(null);
            if (prefs == null || !prefs.isEnabled() || prefs.getFrequency() != AlertFrequency.INSTANT) {
                continue;
            }
            if (outboxRepository.existsByUserIdAndJobIdAndDigestType(user.getId(), jobId, DigestType.INSTANT)) {
                continue;
            }

            CandidateProfile profile = profileService.getOrCreateProfile(user.getId());
            List<UserSkill> userSkills = profileService.getUserSkills(user.getId());
            MatchResult match = matchingService.calculateMatch(profile, userSkills, job, jobSkills);
            if (match.score() < prefs.getMinMatchScore()) {
                continue;
            }

            NotificationOutbox entry = new NotificationOutbox();
            entry.setUser(user);
            entry.setJob(job);
            entry.setDigestType(DigestType.INSTANT);
            entry.setRecipientEmail(user.getEmail());
            entry.setMatchScore(match.score());
            entry.setSubject(String.format("[%d%% Match] %s at %s (%s / %s)",
                    match.score(), job.getTitle(), job.getOrganization(),
                    job.getSector().getLabel(), job.getEmploymentType().getLabel()));
            entry = outboxRepository.save(entry);

            if (sendSingleJobAlert(entry, user, job, match, prefs)) {
                sent++;
            }
        }
        return sent;
    }

    @Transactional
    public int processDigest(AlertFrequency frequency) {
        DigestType digestType = (frequency == AlertFrequency.WEEKLY_DIGEST) ? DigestType.WEEKLY_DIGEST : DigestType.DAILY_DIGEST;
        Instant since = (frequency == AlertFrequency.WEEKLY_DIGEST)
                ? Instant.now().minus(7, ChronoUnit.DAYS)
                : Instant.now().minus(1, ChronoUnit.DAYS);

        List<JobPosting> recentJobs = jobRepository.findByStatusAndPublishedAtAfterOrderByPublishedAtDesc(JobStatus.PUBLISHED, since);
        if (recentJobs.isEmpty()) return 0;

        List<AlertPreference> subscribers = alertPreferenceRepository.findByEnabledTrueAndFrequency(frequency);
        int sent = 0;

        for (AlertPreference prefs : subscribers) {
            User user = prefs.getUser();
            if (!user.isEmailVerified() || !user.isEnabled()) continue;

            CandidateProfile profile = profileService.getOrCreateProfile(user.getId());
            List<UserSkill> userSkills = profileService.getUserSkills(user.getId());

            List<DigestItem> items = new ArrayList<>();
            for (JobPosting job : recentJobs) {
                List<JobSkill> jobSkills = jobSkillRepository.findByIdJobId(job.getId());
                MatchResult match = matchingService.calculateMatch(profile, userSkills, job, jobSkills);
                if (match.score() >= prefs.getMinMatchScore()) {
                    items.add(new DigestItem(
                            job,
                            match,
                            appProperties.baseUrl() + "/jobs/" + job.getId(),
                            appProperties.baseUrl() + "/jobs/" + job.getId() + "#readiness"
                    ));
                }
            }
            if (items.isEmpty()) continue;
            items.sort(Comparator.comparingInt((DigestItem i) -> i.match().score()).reversed());

            String subject = String.format("[%s] %d new job matches for you",
                    appProperties.name(), items.size());

            NotificationOutbox entry = new NotificationOutbox();
            entry.setUser(user);
            entry.setJob(items.get(0).job());
            entry.setDigestType(digestType);
            entry.setRecipientEmail(user.getEmail());
            entry.setMatchScore(items.get(0).match().score());
            entry.setSubject(subject);
            entry = outboxRepository.save(entry);

            try {
                Map<String, Object> vars = new HashMap<>();
                vars.put("fullName", user.getFullName());
                vars.put("items", items);
                vars.put("digestTitle", frequency == AlertFrequency.WEEKLY_DIGEST ? "Your Weekly Job Matches" : "Your Daily Job Matches");
                vars.put("profileUrl", appProperties.baseUrl() + "/profile");
                vars.put("unsubscribeUrl", appProperties.baseUrl() + "/alerts/unsubscribe?token=" + prefs.getUnsubscribeToken());
                emailDeliveryService.sendHtmlTemplate(user.getEmail(), subject, "email/job-digest", vars);
                entry.setStatus(NotificationStatus.SENT);
                entry.setSentAt(Instant.now());
                entry.setAttempts(entry.getAttempts() + 1);
                sent++;
            } catch (Exception e) {
                entry.setStatus(NotificationStatus.FAILED);
                entry.setAttempts(entry.getAttempts() + 1);
                entry.setLastError(e.getMessage());
            }
            outboxRepository.save(entry);
        }
        return sent;
    }

    @Transactional
    public int sendCurrentMatchesEmail(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        AlertPreference prefs = alertPreferenceRepository.findByUserId(userId).orElse(null);
        List<JobPosting> allPublished = jobRepository.findByStatusOrderByPublishedAtDesc(JobStatus.PUBLISHED);
        if (allPublished.isEmpty()) return 0;

        CandidateProfile profile = profileService.getOrCreateProfile(userId);
        List<UserSkill> userSkills = profileService.getUserSkills(userId);

        List<DigestItem> items = new ArrayList<>();
        for (JobPosting job : allPublished) {
            List<JobSkill> jobSkills = jobSkillRepository.findByIdJobId(job.getId());
            MatchResult match = matchingService.calculateMatch(profile, userSkills, job, jobSkills);
            items.add(new DigestItem(
                    job,
                    match,
                    appProperties.baseUrl() + "/jobs/" + job.getId(),
                    appProperties.baseUrl() + "/jobs/" + job.getId() + "#readiness"
            ));
        }
        items.sort(Comparator.comparingInt((DigestItem i) -> i.match().score()).reversed());
        int threshold = prefs != null ? prefs.getMinMatchScore() : 0;
        List<DigestItem> filtered = items.stream()
                .filter(i -> i.match().score() >= threshold)
                .limit(6)
                .toList();
        if (filtered.isEmpty()) {
            filtered = items.stream().limit(5).toList();
        }

        String subject = String.format("[%s] Your top %d matching jobs right now",
                appProperties.name(), filtered.size());

        NotificationOutbox entry = new NotificationOutbox();
        entry.setUser(user);
        entry.setJob(null); // nullable summary row avoids duplicate constraint on repeated on-demand requests
        entry.setDigestType(DigestType.DAILY_DIGEST);
        entry.setRecipientEmail(user.getEmail());
        entry.setMatchScore(filtered.get(0).match().score());
        entry.setSubject(subject);
        entry = outboxRepository.save(entry);

        try {
            Map<String, Object> vars = new HashMap<>();
            vars.put("fullName", user.getFullName());
            vars.put("items", filtered);
            vars.put("digestTitle", "Your Top Matching Job Openings");
            vars.put("profileUrl", appProperties.baseUrl() + "/profile");
            vars.put("unsubscribeUrl", appProperties.baseUrl() + "/alerts/unsubscribe?token="
                    + (prefs != null ? prefs.getUnsubscribeToken() : ""));
            emailDeliveryService.sendHtmlTemplate(user.getEmail(), subject, "email/job-digest", vars);
            entry.setStatus(NotificationStatus.SENT);
            entry.setSentAt(Instant.now());
            entry.setAttempts(entry.getAttempts() + 1);
            outboxRepository.save(entry);
            return filtered.size();
        } catch (Exception e) {
            entry.setStatus(NotificationStatus.FAILED);
            entry.setAttempts(entry.getAttempts() + 1);
            entry.setLastError(e.getMessage());
            outboxRepository.save(entry);
            throw new IllegalStateException("Failed to send matching jobs email: " + e.getMessage(), e);
        }
    }

    @Transactional
    public int retryPendingOutbox() {
        List<NotificationOutbox> pending = outboxRepository.findByStatusAndAttemptsLessThanOrderByCreatedAtAsc(
                NotificationStatus.PENDING, MAX_ATTEMPTS);
        int sent = 0;
        for (NotificationOutbox entry : pending) {
            if (entry.getJob() == null) continue;
            User user = entry.getUser();
            AlertPreference prefs = alertPreferenceRepository.findByUserId(user.getId()).orElse(null);
            if (prefs == null || !prefs.isEnabled()) continue;
            JobPosting job = entry.getJob();
            CandidateProfile profile = profileService.getOrCreateProfile(user.getId());
            List<UserSkill> userSkills = profileService.getUserSkills(user.getId());
            List<JobSkill> jobSkills = jobSkillRepository.findByIdJobId(job.getId());
            MatchResult match = matchingService.calculateMatch(profile, userSkills, job, jobSkills);
            if (sendSingleJobAlert(entry, user, job, match, prefs)) sent++;
        }
        return sent;
    }

    @Transactional
    public boolean retryOutboxItem(Long outboxId) {
        NotificationOutbox entry = outboxRepository.findById(outboxId).orElse(null);
        if (entry == null || entry.getJob() == null) return false;
        User user = entry.getUser();
        AlertPreference prefs = alertPreferenceRepository.findByUserId(user.getId()).orElse(null);
        if (prefs == null) return false;
        JobPosting job = entry.getJob();
        CandidateProfile profile = profileService.getOrCreateProfile(user.getId());
        List<UserSkill> userSkills = profileService.getUserSkills(user.getId());
        List<JobSkill> jobSkills = jobSkillRepository.findByIdJobId(job.getId());
        MatchResult match = matchingService.calculateMatch(profile, userSkills, job, jobSkills);
        return sendSingleJobAlert(entry, user, job, match, prefs);
    }

    @Transactional
    public boolean unsubscribeByToken(String token) {
        Optional<AlertPreference> opt = alertPreferenceRepository.findByUnsubscribeToken(token);
        if (opt.isEmpty()) return false;
        AlertPreference prefs = opt.get();
        prefs.setEnabled(false);
        prefs.setFrequency(AlertFrequency.OFF);
        alertPreferenceRepository.save(prefs);
        return true;
    }

    private boolean sendSingleJobAlert(NotificationOutbox entry, User user, JobPosting job, MatchResult match, AlertPreference prefs) {
        try {
            Map<String, Object> vars = new HashMap<>();
            vars.put("fullName", user.getFullName());
            vars.put("job", job);
            vars.put("match", match);
            vars.put("jobUrl", appProperties.baseUrl() + "/jobs/" + job.getId());
            vars.put("mockUrl", appProperties.baseUrl() + "/jobs/" + job.getId() + "#readiness");
            vars.put("profileUrl", appProperties.baseUrl() + "/profile");
            vars.put("unsubscribeUrl", appProperties.baseUrl() + "/alerts/unsubscribe?token=" + prefs.getUnsubscribeToken());
            emailDeliveryService.sendHtmlTemplate(user.getEmail(), entry.getSubject(), "email/job-alert", vars);
            entry.setStatus(NotificationStatus.SENT);
            entry.setSentAt(Instant.now());
            entry.setLastError(null);
            entry.setAttempts(entry.getAttempts() + 1);
            outboxRepository.save(entry);
            return true;
        } catch (Exception e) {
            entry.setStatus(NotificationStatus.FAILED);
            entry.setAttempts(entry.getAttempts() + 1);
            entry.setLastError(e.getMessage());
            outboxRepository.save(entry);
            log.warn("Alert delivery failed for outbox {}: {}", entry.getId(), e.getMessage());
            return false;
        }
    }
}
