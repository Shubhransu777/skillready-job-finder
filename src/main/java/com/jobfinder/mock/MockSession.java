package com.jobfinder.mock;

import com.jobfinder.auth.User;
import com.jobfinder.common.Enums.MockSessionStatus;
import com.jobfinder.common.Enums.ReadinessTier;
import com.jobfinder.job.JobPosting;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "mock_sessions")
public class MockSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private JobPosting job;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MockSessionStatus status = MockSessionStatus.IN_PROGRESS;

    @Column(name = "total_questions", nullable = false)
    private int totalQuestions;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "correct_count", nullable = false)
    private int correctCount = 0;

    @Column(name = "skill_match_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal skillMatchScore = BigDecimal.ZERO;

    @Column(name = "mock_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal mockScore = BigDecimal.ZERO;

    @Column(name = "readiness_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal readinessScore = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "readiness_tier", length = 30)
    private ReadinessTier readinessTier;

    @Column(name = "topic_breakdown_json", columnDefinition = "TEXT")
    private String topicBreakdownJson;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public JobPosting getJob() { return job; }
    public void setJob(JobPosting job) { this.job = job; }
    public MockSessionStatus getStatus() { return status; }
    public void setStatus(MockSessionStatus status) { this.status = status; }
    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public int getCorrectCount() { return correctCount; }
    public void setCorrectCount(int correctCount) { this.correctCount = correctCount; }
    public BigDecimal getSkillMatchScore() { return skillMatchScore; }
    public void setSkillMatchScore(BigDecimal skillMatchScore) { this.skillMatchScore = skillMatchScore; }
    public BigDecimal getMockScore() { return mockScore; }
    public void setMockScore(BigDecimal mockScore) { this.mockScore = mockScore; }
    public BigDecimal getReadinessScore() { return readinessScore; }
    public void setReadinessScore(BigDecimal readinessScore) { this.readinessScore = readinessScore; }
    public ReadinessTier getReadinessTier() { return readinessTier; }
    public void setReadinessTier(ReadinessTier readinessTier) { this.readinessTier = readinessTier; }
    public String getTopicBreakdownJson() { return topicBreakdownJson; }
    public void setTopicBreakdownJson(String topicBreakdownJson) { this.topicBreakdownJson = topicBreakdownJson; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
}
