package com.gitpushmobile.stats;

import java.util.HashMap;
import java.util.Map;

/**
 * Aggregates raw byte counts per programming language across multiple repositories.
 */
public class StatsCalculator {

    private final Map<String, Long> totals = new HashMap<>();

    public void addRepositoryLanguages(Map<String, Long> repoLanguages) {
        if (repoLanguages == null) return;
        for (Map.Entry<String, Long> entry : repoLanguages.entrySet()) {
            String lang = entry.getKey();
            long bytes = entry.getValue() != null ? entry.getValue() : 0L;
            if (bytes <= 0) continue;
            Long current = totals.get(lang);
            totals.put(lang, (current != null ? current : 0L) + bytes);
        }
    }

    public Map<String, Long> getTotals() {
        return totals;
    }
}
