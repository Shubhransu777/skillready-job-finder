package com.jobfinder.job;

import com.jobfinder.auth.User;
import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "saved_jobs")
public class SavedJob {

    @EmbeddedId
    private SavedJobId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("userId")
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("jobId")
    @JoinColumn(name = "job_id")
    private JobPosting job;

    @Column(name = "saved_at", nullable = false, updatable = false)
    private Instant savedAt = Instant.now();

    public SavedJob() {}

    public SavedJob(User user, JobPosting job) {
        this.id = new SavedJobId(user.getId(), job.getId());
        this.user = user;
        this.job = job;
    }

    public SavedJobId getId() { return id; }
    public User getUser() { return user; }
    public JobPosting getJob() { return job; }
    public Instant getSavedAt() { return savedAt; }

    @Embeddable
    public static class SavedJobId implements Serializable {
        @Column(name = "user_id")
        private Long userId;
        @Column(name = "job_id")
        private Long jobId;

        public SavedJobId() {}
        public SavedJobId(Long userId, Long jobId) {
            this.userId = userId;
            this.jobId = jobId;
        }
        public Long getUserId() { return userId; }
        public Long getJobId() { return jobId; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof SavedJobId that)) return false;
            return Objects.equals(userId, that.userId) && Objects.equals(jobId, that.jobId);
        }
        @Override
        public int hashCode() { return Objects.hash(userId, jobId); }
    }
}
