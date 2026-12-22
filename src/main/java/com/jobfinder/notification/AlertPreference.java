package com.jobfinder.notification;

import com.jobfinder.auth.User;
import com.jobfinder.common.Enums.AlertFrequency;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "alert_preferences")
public class AlertPreference {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false)
    private boolean enabled = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertFrequency frequency = AlertFrequency.INSTANT;

    @Column(name = "min_match_score", nullable = false)
    private int minMatchScore = 60;

    @Column(name = "unsubscribe_token", nullable = false, unique = true, length = 128)
    private String unsubscribeToken;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }

    public Long getUserId() { return userId; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public AlertFrequency getFrequency() { return frequency; }
    public void setFrequency(AlertFrequency frequency) { this.frequency = frequency != null ? frequency : AlertFrequency.INSTANT; }
    public int getMinMatchScore() { return minMatchScore; }
    public void setMinMatchScore(int minMatchScore) { this.minMatchScore = Math.max(0, Math.min(100, minMatchScore)); }
    public String getUnsubscribeToken() { return unsubscribeToken; }
    public void setUnsubscribeToken(String unsubscribeToken) { this.unsubscribeToken = unsubscribeToken; }
    public Instant getUpdatedAt() { return updatedAt; }
}
