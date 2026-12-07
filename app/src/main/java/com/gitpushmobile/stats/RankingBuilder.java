package com.gitpushmobile.stats;

import android.content.Context;

import com.gitpushmobile.model.LanguageStat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Builds sorted language rankings with percentages, GitHub colors, and icon resources.
 */
public class RankingBuilder {

    public static List<LanguageStat> buildRanking(Context context, Map<String, Long> languageBytes) {
        List<LanguageStat> result = new ArrayList<>();
        if (languageBytes == null || languageBytes.isEmpty()) {
            return result;
        }

        long grandTotal = 0L;
        for (Long val : languageBytes.values()) {
            if (val != null && val > 0) {
                grandTotal += val;
            }
        }
        if (grandTotal <= 0L) {
            return result;
        }

        List<Map.Entry<String, Long>> sorted = new ArrayList<>(languageBytes.entrySet());
        sorted.sort((a, b) -> Long.compare(
                b.getValue() != null ? b.getValue() : 0L,
                a.getValue() != null ? a.getValue() : 0L
        ));

        int rank = 1;
        for (Map.Entry<String, Long> entry : sorted) {
            long bytes = entry.getValue() != null ? entry.getValue() : 0L;
            if (bytes <= 0) continue;
            double pct = (bytes * 100.0) / grandTotal;
            String lang = entry.getKey();
            result.add(new LanguageStat(
                    lang,
                    bytes,
                    pct,
                    rank++,
                    LanguageMapper.getColor(context, lang),
                    LanguageMapper.getIconRes(lang)
            ));
        }
        return result;
    }
}
