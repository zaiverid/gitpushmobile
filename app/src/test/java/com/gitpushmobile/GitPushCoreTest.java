package com.gitpushmobile;

import android.content.Context;
import android.graphics.Color;

import androidx.test.core.app.ApplicationProvider;

import com.gitpushmobile.file.FileTypeDetector;
import com.gitpushmobile.model.FileItem;
import com.gitpushmobile.model.LanguageStat;
import com.gitpushmobile.push.PushValidator;
import com.gitpushmobile.stats.LanguageMapper;
import com.gitpushmobile.stats.RankingBuilder;
import com.gitpushmobile.stats.StatsCalculator;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class GitPushCoreTest {

    @Test
    public void statsCalculatorAndRanking_sortsAndComputesPercentages() {
        Context context = ApplicationProvider.getApplicationContext();
        StatsCalculator calc = new StatsCalculator();
        Map<String, Long> repo1 = new HashMap<>();
        repo1.put("Java", 600L);
        repo1.put("Kotlin", 200L);
        calc.addRepositoryLanguages(repo1);

        Map<String, Long> repo2 = new HashMap<>();
        repo2.put("Java", 200L);
        calc.addRepositoryLanguages(repo2);

        List<LanguageStat> ranking = RankingBuilder.buildRanking(context, calc.getTotals());
        assertEquals(2, ranking.size());
        assertEquals("Java", ranking.get(0).getLanguage());
        assertEquals(1, ranking.get(0).getRank());
        assertEquals(80.0, ranking.get(0).getPercentage(), 0.01);
        assertEquals(Color.parseColor("#B07219"), LanguageMapper.getColor(context, "Java"));
        assertEquals("Kotlin", ranking.get(1).getLanguage());
        assertEquals(2, ranking.get(1).getRank());
        assertEquals(20.0, ranking.get(1).getPercentage(), 0.01);
        assertEquals(Color.parseColor("#A97BFF"), LanguageMapper.getColor(context, "Kotlin"));
    }

    @Test
    public void pushValidator_enforces25MbLimitAndChunkThreshold() {
        FileItem normal = new FileItem("Main.java", "/tmp/Main.java", null,
                1024, 0L, false, "java", FileItem.Category.CODE, false);
        assertFalse(PushValidator.requiresChunkedUpload(normal));
        assertTrue(PushValidator.validate("octocat/hello", "main", "Add Main.java",
                Collections.singletonList(normal)).valid);

        FileItem large = new FileItem("bundle.zip", "/tmp/bundle.zip", null,
                2 * 1024 * 1024L, 0L, false, "zip", FileItem.Category.OTHER, true);
        assertTrue(PushValidator.requiresChunkedUpload(large));

        FileItem tooLarge = new FileItem("video.mp4", "/tmp/video.mp4", null,
                26L * 1024L * 1024L, 0L, false, "mp4", FileItem.Category.OTHER, true);
        PushValidator.ValidationResult invalid = PushValidator.validate(
                "octocat/hello", "main", "Too big", Collections.singletonList(tooLarge));
        assertFalse(invalid.valid);
        assertEquals("FILE_TOO_LARGE", invalid.errorType);
    }

    @Test
    public void fileTypeDetector_detectsCodeAndBinaryCorrectly() {
        assertEquals(FileItem.Category.CODE, FileTypeDetector.detectCategory("App.java"));
        assertFalse(FileTypeDetector.isBinaryFile("App.java"));
        assertEquals(FileItem.Category.IMAGE, FileTypeDetector.detectCategory("logo.png"));
        assertTrue(FileTypeDetector.isBinaryFile("logo.png"));
    }
}
