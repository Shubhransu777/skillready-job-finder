package com.jobfinder.job;

import com.jobfinder.auth.User;
import com.jobfinder.common.Enums.ApplicationStatus;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "job_applications")
public class JobApplication {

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
    @Column(nullable = false, length = 30)
    private ApplicationStatus status = ApplicationStatus.APPLIED;

    @Column(name = "cover_note", columnDefinition = "TEXT")
    private String coverNote;

    @Column(name = "match_score_at_apply")
    private Integer matchScoreAtApply;

    @Column(name = "readiness_score_at_apply")
    private Integer readinessScoreAtApply;

    @Column(name = "interview_at")
    private Instant interviewAt;

    @Column(name = "interview_details", length = 255)
    private String interviewDetails;

    @Column(name = "applied_at", nullable = false, updatable = false)
    private Instant appliedAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public JobPosting getJob() { return job; }
    public void setJob(JobPosting job) { this.job = job; }
    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }
    public String getCoverNote() { return coverNote; }
    public void setCoverNote(String coverNote) { this.coverNote = coverNote; }
    public Integer getMatchScoreAtApply() { return matchScoreAtApply; }
    public void setMatchScoreAtApply(Integer matchScoreAtApply) { this.matchScoreAtApply = matchScoreAtApply; }
    public Integer getReadinessScoreAtApply() { return readinessScoreAtApply; }
    public void setReadinessScoreAtApply(Integer readinessScoreAtApply) { this.readinessScoreAtApply = readinessScoreAtApply; }
    public Instant getInterviewAt() { return interviewAt; }
    public void setInterviewAt(Instant interviewAt) { this.interviewAt = interviewAt; }
    public String getInterviewDetails() { return interviewDetails; }
    public void setInterviewDetails(String interviewDetails) { this.interviewDetails = interviewDetails; }
    public Instant getAppliedAt() { return appliedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
