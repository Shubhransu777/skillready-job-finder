package com.jobfinder.job;

import com.jobfinder.profile.Skill;
import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "job_skills")
public class JobSkill {

    @EmbeddedId
    private JobSkillId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("jobId")
    @JoinColumn(name = "job_id")
    private JobPosting job;

    @ManyToOne(fetch = FetchType.EAGER)
    @MapsId("skillId")
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Column(name = "is_required", nullable = false)
    private boolean required = true;

    @Column(nullable = false)
    private int weight = 10;

    public JobSkill() {}

    public JobSkill(JobPosting job, Skill skill, boolean required, int weight) {
        this.id = new JobSkillId(job.getId(), skill.getId());
        this.job = job;
        this.skill = skill;
        this.required = required;
        this.weight = weight;
    }

    public JobSkillId getId() { return id; }
    public JobPosting getJob() { return job; }
    public Skill getSkill() { return skill; }
    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }
    public int getWeight() { return weight; }
    public void setWeight(int weight) { this.weight = weight; }

    @Embeddable
    public static class JobSkillId implements Serializable {
        @Column(name = "job_id")
        private Long jobId;

        @Column(name = "skill_id")
        private Long skillId;

        public JobSkillId() {}

        public JobSkillId(Long jobId, Long skillId) {
            this.jobId = jobId;
            this.skillId = skillId;
        }

        public Long getJobId() { return jobId; }
        public Long getSkillId() { return skillId; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof JobSkillId that)) return false;
            return Objects.equals(jobId, that.jobId) && Objects.equals(skillId, that.skillId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(jobId, skillId);
        }
    }
}
