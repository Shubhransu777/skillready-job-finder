package com.jobfinder.matching;

import java.util.List;

public record MatchResult(
        int score,
        List<String> matchedSkills,
        List<String> missingSkills,
        List<String> matchedPreferredSkills,
        List<String> warnings,
        boolean eligible
) {
    public String scoreBadgeClass() {
        if (score >= 80) return "bg-emerald-100 text-emerald-800 border-emerald-200";
        if (score >= 65) return "bg-blue-100 text-blue-800 border-blue-200";
        if (score >= 40) return "bg-amber-100 text-amber-800 border-amber-200";
        return "bg-rose-100 text-rose-800 border-rose-200";
    }
}
