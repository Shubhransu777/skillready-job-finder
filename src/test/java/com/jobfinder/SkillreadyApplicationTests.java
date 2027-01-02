package com.jobfinder;

import com.jobfinder.auth.AuthService;
import com.jobfinder.auth.CustomUserDetails;
import com.jobfinder.auth.User;
import com.jobfinder.auth.UserRepository;
import com.jobfinder.common.Enums.ApplicationStatus;
import com.jobfinder.common.Enums.DigestType;
import com.jobfinder.common.Enums.MockSessionStatus;
import com.jobfinder.common.Enums.Role;
import com.jobfinder.job.JobApplication;
import com.jobfinder.job.JobPosting;
import com.jobfinder.job.JobPostingRepository;
import com.jobfinder.job.JobService;
import com.jobfinder.mock.MockAnswer;
import com.jobfinder.mock.MockService;
import com.jobfinder.mock.MockSession;
import com.jobfinder.notification.AlertPreference;
import com.jobfinder.notification.AlertPreferenceRepository;
import com.jobfinder.notification.AlertService;
import com.jobfinder.notification.NotificationOutboxRepository;
import com.jobfinder.profile.CandidateProfile;
import com.jobfinder.profile.ProfileService;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SkillreadyApplicationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private JobPostingRepository jobRepository;
    @Autowired private JobService jobService;
    @Autowired private MockService mockService;
    @Autowired private AlertService alertService;
    @Autowired private NotificationOutboxRepository outboxRepository;
    @Autowired private AlertPreferenceRepository alertPreferenceRepository;
    @Autowired private AuthService authService;
    @Autowired private ProfileService profileService;

    @Test
    void publicPagesAndFiltersLoadCleanly() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("SkillReady")));

        mockMvc.perform(get("/jobs").param("sector", "GOVERNMENT").param("employmentType", "PERMANENT"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("National Informatics Centre")));

        mockMvc.perform(get("/jobs").param("sector", "PRIVATE").param("employmentType", "CONTRACTUAL"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vertex Cloud Systems")));
    }

    @Test
    void scheduleEndpointsRequireValidCronSecret() throws Exception {
        mockMvc.perform(post("/internal/schedules/expire-deadlines"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/internal/schedules/expire-deadlines")
                        .header("Authorization", "Bearer wrong-secret"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/internal/schedules/expire-deadlines")
                        .header("Authorization", "Bearer test-cron-secret-value"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiredJobs").exists());
    }

    @Test
    @Transactional
    void mockSessionProducesAccurateReadinessScore() {
        User seeker = userRepository.findByEmailIgnoreCase("seeker@skillready.local").orElseThrow();
        JobPosting job = jobRepository.findAll().stream()
                .filter(j -> j.getTitle().contains("Backend Engineer"))
                .findFirst().orElseThrow();

        MockSession session = mockService.startSession(seeker.getId(), job.getId());
        assertEquals(MockSessionStatus.IN_PROGRESS, session.getStatus());

        List<MockAnswer> answers = mockService.getSessionAnswers(session.getId());
        assertFalse(answers.isEmpty());

        Map<Long, String> allCorrect = new HashMap<>();
        for (MockAnswer a : answers) {
            allCorrect.put(a.getQuestion().getId(), a.getQuestion().getCorrectOption());
        }

        MockSession submitted = mockService.submitSession(session.getId(), seeker.getId(), allCorrect);
        assertEquals(MockSessionStatus.SUBMITTED, submitted.getStatus());
        assertEquals(answers.size(), submitted.getCorrectCount());
        assertEquals(100.0, submitted.getMockScore().doubleValue(), 0.01);
        assertTrue(submitted.getReadinessScore().doubleValue() >= 60.0);
        assertNotNull(submitted.getReadinessTier());
    }

    @Test
    @Transactional
    void instantAlertsDeduplicateAndUnsubscribeWorks() {
        User seeker = userRepository.findByEmailIgnoreCase("seeker@skillready.local").orElseThrow();
        JobPosting job = jobRepository.findAll().stream()
                .filter(j -> j.getTitle().contains("Backend Engineer"))
                .findFirst().orElseThrow();

        AlertPreference prefs = alertPreferenceRepository.findByUserId(seeker.getId()).orElseThrow();
        prefs.setMinMatchScore(40);
        alertPreferenceRepository.save(prefs);

        int firstRun = alertService.queueAndSendInstantAlerts(job.getId());
        assertTrue(firstRun >= 1);
        assertTrue(outboxRepository.existsByUserIdAndJobIdAndDigestType(seeker.getId(), job.getId(), DigestType.INSTANT));

        int secondRun = alertService.queueAndSendInstantAlerts(job.getId());
        assertEquals(0, secondRun, "Duplicate alert must not be sent twice");

        assertTrue(alertService.unsubscribeByToken(prefs.getUnsubscribeToken()));
        assertFalse(alertPreferenceRepository.findByUserId(seeker.getId()).orElseThrow().isEnabled());
    }

    @Test
    @Transactional
    void mockSessionPagesRenderWithoutTemplateErrors() throws Exception {
        User seeker = userRepository.findByEmailIgnoreCase("seeker@skillready.local").orElseThrow();
        JobPosting job = jobRepository.findAll().stream()
                .filter(j -> j.getTitle().contains("Backend Engineer"))
                .findFirst().orElseThrow();

        MockSession session = mockService.startSession(seeker.getId(), job.getId());
        CustomUserDetails principal = new CustomUserDetails(seeker);

        mockMvc.perform(get("/mock/" + session.getId()).with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mock Readiness Assessment")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(job.getTitle())));

        List<MockAnswer> answers = mockService.getSessionAnswers(session.getId());
        Map<Long, String> submitted = new HashMap<>();
        for (MockAnswer a : answers) {
            submitted.put(a.getQuestion().getId(), a.getQuestion().getCorrectOption());
        }
        mockService.submitSession(session.getId(), seeker.getId(), submitted);

        mockMvc.perform(get("/mock/" + session.getId() + "/report").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Job Readiness Report")));
    }

    @Test
    @Transactional
    void applyAndInterviewSchedulingSendEmails() {
        User seeker = userRepository.findByEmailIgnoreCase("seeker@skillready.local").orElseThrow();
        JobPosting job = jobRepository.findAll().stream()
                .filter(j -> j.getTitle().contains("Backend Engineer"))
                .findFirst().orElseThrow();

        JobApplication app = jobService.applyToJob(seeker.getId(), job.getId(), "Excited to contribute!");
        assertNotNull(app.getId());
        assertTrue(outboxRepository.existsByUserIdAndJobIdAndDigestType(
                seeker.getId(), job.getId(), DigestType.APPLICATION_CONFIRMED));

        app.setStatus(ApplicationStatus.INTERVIEW);
        app.setInterviewAt(java.time.Instant.now().plus(java.time.Duration.ofDays(3)));
        app.setInterviewDetails("Google Meet: https://meet.google.com/abc-defg-hij");
        assertTrue(alertService.sendInterviewOrStatusEmail(app));
    }

    @Test
    @Transactional
    void mockQuestionCountAndResumeUploadWork() {
        User seeker = userRepository.findByEmailIgnoreCase("seeker@skillready.local").orElseThrow();
        JobPosting job = jobRepository.findAll().stream()
                .filter(j -> j.getTitle().contains("Backend Engineer"))
                .findFirst().orElseThrow();

        MockSession fiveQ = mockService.startSession(seeker.getId(), job.getId(), 5);
        assertEquals(5, fiveQ.getTotalQuestions());

        MockSession twentyQ = mockService.startSession(seeker.getId(), job.getId(), 20);
        assertEquals(20, twentyQ.getTotalQuestions());

        MockMultipartFile pdf = new MockMultipartFile(
                "resumeFile", "Aarav_Resume.pdf", "application/pdf",
                "%PDF-1.4 test resume content".getBytes(StandardCharsets.UTF_8));
        profileService.saveResume(seeker.getId(), pdf);

        CandidateProfile loaded = profileService.getProfileWithResume(seeker.getId());
        assertTrue(loaded.hasResume());
        assertEquals("Aarav_Resume.pdf", loaded.getResumeFilename());
        assertTrue(loaded.getResumeData().length > 0);

        profileService.deleteResume(seeker.getId());
        assertFalse(profileService.getOrCreateProfile(seeker.getId()).hasResume());
    }

    @Test
    @Transactional
    void registerCreatesUnverifiedUserWithProfileAndAlertPrefs() {
        User u = authService.register(new AuthService.RegisterRequest(
                "New Candidate", "new.candidate@example.com", "StrongPass@123", Role.JOB_SEEKER));
        assertNotNull(u.getId());
        assertFalse(u.isEmailVerified());
        assertTrue(alertPreferenceRepository.findByUserId(u.getId()).isPresent());
    }
}
