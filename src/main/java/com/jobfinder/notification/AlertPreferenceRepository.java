package com.jobfinder.notification;

import com.jobfinder.common.Enums.AlertFrequency;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertPreferenceRepository extends JpaRepository<AlertPreference, Long> {
    Optional<AlertPreference> findByUserId(Long userId);
    Optional<AlertPreference> findByUnsubscribeToken(String unsubscribeToken);
    List<AlertPreference> findByEnabledTrueAndFrequency(AlertFrequency frequency);
}
