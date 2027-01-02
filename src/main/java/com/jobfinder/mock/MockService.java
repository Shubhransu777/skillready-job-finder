package com.jobfinder.mock;

import com.jobfinder.auth.User;
import com.jobfinder.auth.UserRepository;
import com.jobfinder.common.Enums.MockSessionStatus;
import com.jobfinder.common.Enums.ReadinessTier;
import com.jobfinder.common.Enums.Sector;
import com.jobfinder.common.Enums.SectorScope;
import com.jobfinder.config.AppProperties;
import com.jobfinder.job.JobPosting;
import com.jobfinder.job.JobService;
import com.jobfinder.job.JobSkill;
import com.jobfinder.matching.MatchResult;
import com.jobfinder.matching.MatchingService;
import com.jobfinder.profile.CandidateProfile;
import com.jobfinder.profile.ProfileService;
import com.jobfinder.profile.UserSkill;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MockService {

    private final QuestionBankRepository questionRepository;
    private final MockSessionRepository sessionRepository;
    private final MockAnswerRepository answerRepository;
    private final JobService jobService;
    private final ProfileService profileService;
    private final MatchingService matchingService;
    private final UserRepository userRepository;
    private final AppProperties appProperties;

    public MockService(
            QuestionBankRepository questionRepository,
            MockSessionRepository sessionRepository,
            MockAnswerRepository answerRepository,
            JobService jobService,
            ProfileService profileService,
            MatchingService matchingService,
            UserRepository userRepository,
            AppProperties appProperties
    ) {
        this.questionRepository = questionRepository;
        this.sessionRepository = sessionRepository;
        this.answerRepository = answerRepository;
        this.jobService = jobService;
        this.profileService = profileService;
        this.matchingService = matchingService;
        this.userRepository = userRepository;
        this.appProperties = appProperties;
    }

    public record ReadinessReport(
            MockSession session,
            List<MockAnswer> answers,
            List<TopicBreakdown> topicBreakdowns,
            List<String> weakSkills,
            MatchResult currentMatch
    ) {}

    @Transactional
    public MockSession startSession(Long userId, Long jobId) {
        return startSession(userId, jobId, appProperties.readiness().defaultQuestionCount());
    }

    @Transactional
    public MockSession startSession(Long userId, Long jobId, int requestedQuestionCount) {
        int clampedCount = Math.max(5, Math.min(30, requestedQuestionCount));
        User user = userRepository.getReferenceById(userId);
        JobPosting job = jobService.getJobById(jobId);
        List<JobSkill> jobSkills = jobService.getJobSkills(jobId);
        CandidateProfile profile = profileService.getOrCreateProfile(userId);
        List<UserSkill> userSkills = profileService.getUserSkills(userId);
        MatchResult match = matchingService.calculateMatch(profile, userSkills, job, jobSkills);

        List<QuestionBank> selected = selectQuestionsForJob(job, jobSkills, clampedCount);
        if (selected.isEmpty()) {
            throw new IllegalArgumentException("No mock questions are available yet for this role. Please ask an admin to add questions.");
        }

        // Scale timer cleanly (~1.5 minutes per question, minimum 10 minutes)
        int durationMinutes = Math.max(10, (int) Math.ceil(selected.size() * 1.5));
        MockSession session = new MockSession();
        session.setUser(user);
        session.setJob(job);
        session.setStatus(MockSessionStatus.IN_PROGRESS);
        session.setTotalQuestions(selected.size());
        session.setDurationMinutes(durationMinutes);
        session.setSkillMatchScore(BigDecimal.valueOf(match.score()));
        session.setExpiresAt(Instant.now().plus(Duration.ofMinutes(durationMinutes)));
        session = sessionRepository.save(session);

        int order = 1;
        for (QuestionBank q : selected) {
            MockAnswer ans = new MockAnswer();
            ans.setSession(session);
            ans.setQuestion(q);
            ans.setQuestionOrder(order++);
            answerRepository.save(ans);
        }
        return session;
    }

    private List<QuestionBank> selectQuestionsForJob(JobPosting job, List<JobSkill> jobSkills, int targetCount) {
        Set<Long> skillIds = jobSkills.stream()
                .map(js -> js.getSkill().getId())
                .collect(Collectors.toSet());

        List<QuestionBank> matching = skillIds.isEmpty()
                ? new ArrayList<>()
                : new ArrayList<>(questionRepository.findBySkillIdInAndActiveTrue(skillIds));

        matching.removeIf(q -> !isSectorCompatible(q.getSectorScope(), job.getSector()));
        Collections.shuffle(matching);

        List<QuestionBank> picked = new ArrayList<>();
        Set<Long> usedIds = new HashSet<>();
        for (QuestionBank q : matching) {
            if (picked.size() >= targetCount) break;
            if (usedIds.add(q.getId())) picked.add(q);
        }

        if (picked.size() < targetCount) {
            List<QuestionBank> fallback = new ArrayList<>(questionRepository.findByActiveTrue());
            fallback.removeIf(q -> usedIds.contains(q.getId()) || !isSectorCompatible(q.getSectorScope(), job.getSector()));
            Collections.shuffle(fallback);
            for (QuestionBank q : fallback) {
                if (picked.size() >= targetCount) break;
                if (usedIds.add(q.getId())) picked.add(q);
            }
        }
        return picked;
    }

    private boolean isSectorCompatible(SectorScope scope, Sector jobSector) {
        if (scope == null || scope == SectorScope.BOTH) return true;
        return scope.name().equals(jobSector.name());
    }

    @Transactional(readOnly = true)
    public MockSession getOwnedSession(Long sessionId, Long userId) {
        MockSession session = sessionRepository.findByIdWithJobAndUser(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Mock session not found."));
        if (!session.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("You do not have access to this mock session.");
        }
        return session;
    }

    @Transactional(readOnly = true)
    public List<MockAnswer> getSessionAnswers(Long sessionId) {
        return answerRepository.findBySessionIdOrderByQuestionOrderAsc(sessionId);
    }

    @Transactional
    public void saveAnswer(Long sessionId, Long userId, Long questionId, String selectedOption) {
        MockSession session = getOwnedSession(sessionId, userId);
        if (session.getStatus() != MockSessionStatus.IN_PROGRESS) {
            return;
        }
        if (Instant.now().isAfter(session.getExpiresAt().plusSeconds(5))) {
            submitSession(sessionId, userId, Map.of());
            return;
        }
        answerRepository.findBySessionIdAndQuestionId(sessionId, questionId).ifPresent(ans -> {
            ans.setSelectedOption(selectedOption);
            answerRepository.save(ans);
        });
    }

    @Transactional
    public MockSession submitSession(Long sessionId, Long userId, Map<Long, String> submittedAnswers) {
        MockSession session = getOwnedSession(sessionId, userId);
        if (session.getStatus() == MockSessionStatus.SUBMITTED) {
            return session;
        }

        List<MockAnswer> answers = answerRepository.findBySessionIdOrderByQuestionOrderAsc(sessionId);
        int correctCount = 0;
        Map<String, int[]> bySkill = new LinkedHashMap<>();

        for (MockAnswer ans : answers) {
            if (submittedAnswers != null && submittedAnswers.containsKey(ans.getQuestion().getId())) {
                ans.setSelectedOption(submittedAnswers.get(ans.getQuestion().getId()));
            }
            boolean isCorrect = ans.getSelectedOption() != null
                    && ans.getSelectedOption().equalsIgnoreCase(ans.getQuestion().getCorrectOption());
            ans.setCorrect(isCorrect);
            if (isCorrect) correctCount++;
            answerRepository.save(ans);

            String skillName = ans.getQuestion().getSkill().getName();
            int[] stats = bySkill.computeIfAbsent(skillName, k -> new int[2]);
            stats[0]++;
            if (isCorrect) stats[1]++;
        }

        int total = Math.max(1, answers.size());
        double mockPct = (correctCount * 100.0) / total;
        double profilePct = session.getSkillMatchScore().doubleValue();
        double pw = appProperties.readiness().profileWeight();
        double mw = appProperties.readiness().mockWeight();
        double readinessPct = Math.max(0.0, Math.min(100.0, (pw * profilePct) + (mw * mockPct)));

        session.setCorrectCount(correctCount);
        session.setMockScore(BigDecimal.valueOf(mockPct).setScale(2, RoundingMode.HALF_UP));
        session.setReadinessScore(BigDecimal.valueOf(readinessPct).setScale(2, RoundingMode.HALF_UP));
        session.setReadinessTier(ReadinessTier.fromScore(readinessPct));
        session.setTopicBreakdownJson(buildBreakdownJson(bySkill));
        session.setStatus(MockSessionStatus.SUBMITTED);
        session.setSubmittedAt(Instant.now());
        return sessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public ReadinessReport buildReport(Long sessionId, Long userId) {
        MockSession session = getOwnedSession(sessionId, userId);
        List<MockAnswer> answers = answerRepository.findBySessionIdOrderByQuestionOrderAsc(sessionId);

        Map<String, int[]> bySkill = new LinkedHashMap<>();
        for (MockAnswer ans : answers) {
            String skillName = ans.getQuestion().getSkill().getName();
            int[] stats = bySkill.computeIfAbsent(skillName, k -> new int[2]);
            stats[0]++;
            if (Boolean.TRUE.equals(ans.getCorrect())) stats[1]++;
        }

        List<TopicBreakdown> breakdowns = new ArrayList<>();
        List<String> weakSkills = new ArrayList<>();
        for (Map.Entry<String, int[]> e : bySkill.entrySet()) {
            int total = e.getValue()[0];
            int correct = e.getValue()[1];
            int acc = (int) Math.round((correct * 100.0) / Math.max(1, total));
            breakdowns.add(new TopicBreakdown(e.getKey(), total, correct, acc));
            if (acc < 65) weakSkills.add(e.getKey());
        }

        CandidateProfile profile = profileService.getOrCreateProfile(userId);
        List<UserSkill> userSkills = profileService.getUserSkills(userId);
        List<JobSkill> jobSkills = jobService.getJobSkills(session.getJob().getId());
        MatchResult currentMatch = matchingService.calculateMatch(profile, userSkills, session.getJob(), jobSkills);

        return new ReadinessReport(session, answers, breakdowns, weakSkills, currentMatch);
    }

    private String buildBreakdownJson(Map<String, int[]> bySkill) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Map.Entry<String, int[]> e : bySkill.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            String escaped = e.getKey().replace("\\", "\\\\").replace("\"", "\\\"");
            int total = e.getValue()[0];
            int correct = e.getValue()[1];
            sb.append("{\"skill\":\"").append(escaped)
              .append("\",\"total\":").append(total)
              .append(",\"correct\":").append(correct).append("}");
        }
        sb.append("]");
        return sb.toString();
    }
}
