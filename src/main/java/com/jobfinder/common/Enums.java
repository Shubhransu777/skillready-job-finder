package com.jobfinder.common;

public final class Enums {

    private Enums() {}

    public enum Role {
        JOB_SEEKER,
        RECRUITER,
        ADMIN
    }

    public enum Sector {
        GOVERNMENT("Government"),
        PRIVATE("Private");

        private final String label;
        Sector(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum SectorPreference {
        BOTH("Both Govt & Private"),
        GOVERNMENT("Government Only"),
        PRIVATE("Private Only");

        private final String label;
        SectorPreference(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum EmploymentType {
        PERMANENT("Permanent"),
        CONTRACTUAL("Contractual");

        private final String label;
        EmploymentType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum EmploymentTypePreference {
        BOTH("Both Permanent & Contractual"),
        PERMANENT("Permanent Only"),
        CONTRACTUAL("Contractual Only");

        private final String label;
        EmploymentTypePreference(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum WorkMode {
        ONSITE("On-site"),
        HYBRID("Hybrid"),
        REMOTE("Remote");

        private final String label;
        WorkMode(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum WorkModePreference {
        ANY("Any"),
        ONSITE("On-site"),
        HYBRID("Hybrid"),
        REMOTE("Remote");

        private final String label;
        WorkModePreference(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum Proficiency {
        BEGINNER(0.60, "Beginner"),
        INTERMEDIATE(0.85, "Intermediate"),
        ADVANCED(1.00, "Advanced");

        private final double factor;
        private final String label;
        Proficiency(double factor, String label) {
            this.factor = factor;
            this.label = label;
        }
        public double getFactor() { return factor; }
        public String getLabel() { return label; }
    }

    public enum SkillCategory {
        TECH("Technology"),
        APTITUDE("Aptitude & Reasoning"),
        GOVT_GK("General Awareness / GK"),
        CORE_ENG("Core Engineering"),
        FINANCE("Finance & Accounting"),
        MANAGEMENT("Management"),
        LANGUAGE("Language & Communication");

        private final String label;
        SkillCategory(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum JobStatus {
        DRAFT,
        PUBLISHED,
        CLOSED,
        EXPIRED
    }

    public enum ApplicationStatus {
        APPLIED,
        SHORTLISTED,
        INTERVIEW,
        REJECTED,
        OFFERED
    }

    public enum TokenType {
        EMAIL_VERIFY,
        PASSWORD_RESET
    }

    public enum SectorScope {
        BOTH,
        GOVERNMENT,
        PRIVATE
    }

    public enum Difficulty {
        ENTRY,
        MID,
        SENIOR
    }

    public enum MockSessionStatus {
        IN_PROGRESS,
        SUBMITTED,
        EXPIRED
    }

    public enum ReadinessTier {
        JOB_READY("Job Ready", "emerald"),
        GOOD_FIT("Good Fit", "blue"),
        NEEDS_PREP("Needs Preparation", "amber"),
        NOT_READY("Not Ready Yet", "rose");

        private final String label;
        private final String color;
        ReadinessTier(String label, String color) {
            this.label = label;
            this.color = color;
        }
        public String getLabel() { return label; }
        public String getColor() { return color; }

        public static ReadinessTier fromScore(double score) {
            if (score >= 80.0) return JOB_READY;
            if (score >= 65.0) return GOOD_FIT;
            if (score >= 40.0) return NEEDS_PREP;
            return NOT_READY;
        }
    }

    public enum AlertFrequency {
        INSTANT("Instant Alerts"),
        DAILY_DIGEST("Daily Digest"),
        WEEKLY_DIGEST("Weekly Digest"),
        OFF("Off");

        private final String label;
        AlertFrequency(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum DigestType {
        INSTANT,
        DAILY_DIGEST,
        WEEKLY_DIGEST,
        APPLICATION_CONFIRMED,
        INTERVIEW_SCHEDULED,
        STATUS_UPDATED
    }

    public enum NotificationStatus {
        PENDING,
        SENT,
        FAILED
    }
}
