package com.jobfinder.mock;

public record TopicBreakdown(
        String skillName,
        int total,
        int correct,
        int accuracyPercent
) {
    public String barColorClass() {
        if (accuracyPercent >= 80) return "bg-emerald-500";
        if (accuracyPercent >= 60) return "bg-blue-500";
        if (accuracyPercent >= 40) return "bg-amber-500";
        return "bg-rose-500";
    }
}
