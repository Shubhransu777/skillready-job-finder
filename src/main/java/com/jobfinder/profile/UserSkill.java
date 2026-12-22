package com.jobfinder.profile;

import com.jobfinder.auth.User;
import com.jobfinder.common.Enums.Proficiency;
import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "user_skills")
public class UserSkill {

    @EmbeddedId
    private UserSkillId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("userId")
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.EAGER)
    @MapsId("skillId")
    @JoinColumn(name = "skill_id")
    private Skill skill;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Proficiency proficiency = Proficiency.INTERMEDIATE;

    public UserSkill() {}

    public UserSkill(User user, Skill skill, Proficiency proficiency) {
        this.id = new UserSkillId(user.getId(), skill.getId());
        this.user = user;
        this.skill = skill;
        this.proficiency = proficiency;
    }

    public UserSkillId getId() { return id; }
    public User getUser() { return user; }
    public Skill getSkill() { return skill; }
    public Proficiency getProficiency() { return proficiency; }
    public void setProficiency(Proficiency proficiency) { this.proficiency = proficiency; }

    @Embeddable
    public static class UserSkillId implements Serializable {
        @Column(name = "user_id")
        private Long userId;

        @Column(name = "skill_id")
        private Long skillId;

        public UserSkillId() {}

        public UserSkillId(Long userId, Long skillId) {
            this.userId = userId;
            this.skillId = skillId;
        }

        public Long getUserId() { return userId; }
        public Long getSkillId() { return skillId; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof UserSkillId that)) return false;
            return Objects.equals(userId, that.userId) && Objects.equals(skillId, that.skillId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, skillId);
        }
    }
}
