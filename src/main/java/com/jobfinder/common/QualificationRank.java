package com.jobfinder.common;

import java.util.Map;

public final class QualificationRank {

    private static final Map<String, Integer> RANKS = Map.ofEntries(
            Map.entry("10TH", 1),
            Map.entry("12TH", 2),
            Map.entry("DIPLOMA", 3),
            Map.entry("ITI", 3),
            Map.entry("GRADUATE", 4),
            Map.entry("B.TECH / B.E.", 5),
            Map.entry("B.SC", 4),
            Map.entry("B.COM", 4),
            Map.entry("B.A.", 4),
            Map.entry("BCA", 4),
            Map.entry("POST_GRADUATE", 6),
            Map.entry("M.TECH / M.E.", 6),
            Map.entry("M.SC", 6),
            Map.entry("MBA", 6),
            Map.entry("MCA", 6),
            Map.entry("PHD", 7)
    );

    public static final String[] OPTIONS = {
            "10TH", "12TH", "ITI", "DIPLOMA", "GRADUATE",
            "B.SC", "B.COM", "B.A.", "BCA", "B.TECH / B.E.",
            "POST_GRADUATE", "M.SC", "MBA", "MCA", "M.TECH / M.E.", "PHD"
    };

    private QualificationRank() {}

    public static int rank(String qualification) {
        if (qualification == null || qualification.isBlank()) return 0;
        return RANKS.getOrDefault(qualification.trim().toUpperCase(), 4);
    }

    public static boolean meetsMinimum(String candidateQualification, String requiredQualification) {
        if (requiredQualification == null || requiredQualification.isBlank()) return true;
        if (candidateQualification == null || candidateQualification.isBlank()) return false;
        return rank(candidateQualification) >= rank(requiredQualification);
    }
}
