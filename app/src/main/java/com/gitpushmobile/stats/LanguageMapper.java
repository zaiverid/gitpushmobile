package com.gitpushmobile.stats;

import android.content.Context;
import android.graphics.Color;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;

import com.gitpushmobile.R;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

/**
 * Maps programming language names to official GitHub Linguist colors (loaded from
 * assets/language-colors.json) and bundled VectorDrawable icons (res/drawable/ic_lang_*).
 */
public class LanguageMapper {

    private static volatile Map<String, Integer> colorCache;

    @ColorInt
    public static int getColor(Context context, String language) {
        ensureColorsLoaded(context);
        if (language == null || language.trim().isEmpty()) {
            return Color.parseColor("#8B949E");
        }
        Integer exact = colorCache.get(language);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, Integer> entry : colorCache.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(language)) {
                return entry.getValue();
            }
        }
        return Color.parseColor("#8B949E");
    }

    @DrawableRes
    public static int getIconRes(String language) {
        if (language == null) {
            return R.drawable.ic_lang_default;
        }
        String norm = language.trim().toLowerCase(Locale.ROOT);
        switch (norm) {
            case "kotlin":
                return R.drawable.ic_lang_kotlin;
            case "java":
                return R.drawable.ic_lang_java;
            case "python":
                return R.drawable.ic_lang_python;
            case "javascript":
            case "js":
                return R.drawable.ic_lang_javascript;
            case "typescript":
            case "ts":
                return R.drawable.ic_lang_typescript;
            case "html":
                return R.drawable.ic_lang_html;
            case "css":
            case "scss":
                return R.drawable.ic_lang_css;
            case "php":
                return R.drawable.ic_lang_php;
            case "c++":
            case "cpp":
                return R.drawable.ic_lang_cpp;
            case "c#":
            case "csharp":
                return R.drawable.ic_lang_csharp;
            case "go":
            case "golang":
                return R.drawable.ic_lang_go;
            case "rust":
                return R.drawable.ic_lang_rust;
            case "swift":
                return R.drawable.ic_lang_swift;
            case "ruby":
                return R.drawable.ic_lang_ruby;
            case "shell":
            case "bash":
            case "sh":
                return R.drawable.ic_lang_shell;
            case "dart":
                return R.drawable.ic_lang_dart;
            case "vue":
                return R.drawable.ic_lang_vue;
            default:
                return R.drawable.ic_lang_default;
        }
    }

    private static void ensureColorsLoaded(Context context) {
        if (colorCache != null) return;
        synchronized (LanguageMapper.class) {
            if (colorCache != null) return;
            Map<String, Integer> map = new HashMap<>();
            // Guaranteed fallback defaults matching official GitHub Linguist palette
            map.put("Kotlin", Color.parseColor("#A97BFF"));
            map.put("Java", Color.parseColor("#B07219"));
            map.put("Python", Color.parseColor("#3572A5"));
            map.put("JavaScript", Color.parseColor("#F1E05A"));
            map.put("TypeScript", Color.parseColor("#3178C6"));
            map.put("HTML", Color.parseColor("#E34C26"));
            map.put("CSS", Color.parseColor("#563D7C"));
            map.put("PHP", Color.parseColor("#4F5D95"));
            map.put("C++", Color.parseColor("#F34B7D"));
            map.put("C#", Color.parseColor("#178600"));
            map.put("Go", Color.parseColor("#00ADD8"));
            map.put("Rust", Color.parseColor("#DEA584"));
            map.put("Swift", Color.parseColor("#F05138"));
            map.put("Ruby", Color.parseColor("#701516"));
            map.put("Shell", Color.parseColor("#89E051"));
            map.put("Dart", Color.parseColor("#00B4AB"));
            map.put("Vue", Color.parseColor("#41B883"));

            if (context != null) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(context.getAssets().open("language-colors.json"), StandardCharsets.UTF_8))) {
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    JSONObject json = new JSONObject(sb.toString());
                    Iterator<String> keys = json.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();
                        String hex = json.optString(key);
                        if (!hex.isEmpty()) {
                            map.put(key, Color.parseColor(hex));
                        }
                    }
                } catch (Exception ignored) {
                }
            }
            colorCache = map;
        }
    }
}
