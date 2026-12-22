package com.jobfinder.notification;

import com.jobfinder.common.Enums.AlertFrequency;
import com.jobfinder.common.TokenUtil;
import com.jobfinder.config.AppProperties;
import com.jobfinder.job.JobService;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints triggered by Vercel Schedules (vercel.json) since serverless container
 * functions scale to zero between requests. Authenticated strictly via CRON_SECRET.
 */
@RestController
@RequestMapping("/internal/schedules")
public class ScheduleController {

    private static final Logger log = LoggerFactory.getLogger(ScheduleController.class);

    private final AlertService alertService;
    private final JobService jobService;
    private final AppProperties appProperties;

    public ScheduleController(AlertService alertService, JobService jobService, AppProperties appProperties) {
        this.alertService = alertService;
        this.jobService = jobService;
        this.appProperties = appProperties;
    }

    @PostMapping("/daily-digest")
    public ResponseEntity<Map<String, Object>> runDailyDigest(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        if (!isAuthorized(authHeader)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        int retried = alertService.retryPendingOutbox();
        int sent = alertService.processDigest(AlertFrequency.DAILY_DIGEST);
        log.info("Daily digest schedule complete: digestsSent={}, pendingRetried={}", sent, retried);
        return ResponseEntity.ok(Map.of("digestsSent", sent, "pendingRetried", retried));
    }

    @PostMapping("/weekly-digest")
    public ResponseEntity<Map<String, Object>> runWeeklyDigest(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        if (!isAuthorized(authHeader)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        int sent = alertService.processDigest(AlertFrequency.WEEKLY_DIGEST);
        log.info("Weekly digest schedule complete: digestsSent={}", sent);
        return ResponseEntity.ok(Map.of("digestsSent", sent));
    }

    @PostMapping("/expire-deadlines")
    public ResponseEntity<Map<String, Object>> expireDeadlines(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        if (!isAuthorized(authHeader)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }
        int expired = jobService.expirePastDeadlineJobs();
        log.info("Expire deadlines schedule complete: expiredJobs={}", expired);
        return ResponseEntity.ok(Map.of("expiredJobs", expired));
    }

    private boolean isAuthorized(String authHeader) {
        String secret = appProperties.cronSecret();
        if (secret == null || secret.isBlank()) return false;
        String expected = "Bearer " + secret;
        return TokenUtil.constantTimeEquals(expected, authHeader);
    }
}
