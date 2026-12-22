package com.jobfinder.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String name,
        String baseUrl,
        String hmacSecret,
        String cronSecret,
        Mail mail,
        Readiness readiness,
        Security security,
        Seed seed
) {
    public record Mail(String mode, String from, String previewDir) {}

    public record Readiness(
            double profileWeight,
            double mockWeight,
            int defaultQuestionCount,
            int defaultDurationMinutes
    ) {}

    public record Security(
            int maxFailedAttempts,
            int lockDurationMinutes,
            int verificationTokenHours,
            int resetTokenMinutes
    ) {}

    public record Seed(boolean enabled) {}
}
