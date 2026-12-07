package com.gitpushmobile.utils;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.gitpushmobile.auth.TokenManager;

import java.util.Locale;

/**
 * Manages in-app language switching (English / Indonesian) via AppCompatDelegate.
 */
public class LocaleHelper {

    public static final String LANG_EN = "en";
    public static final String LANG_IN = "in";

    public static void applyLanguage(Context context, String langCode) {
        String normalized = LANG_IN.equals(langCode) || "id".equals(langCode) ? LANG_IN : LANG_EN;
        TokenManager.getInstance(context).setLanguageCode(normalized);
        // BCP-47 tag "id" maps to Android's res/values-in/ resources automatically
        String bcpTag = LANG_IN.equals(normalized) ? "id" : "en";
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(bcpTag));
    }

    public static void applySavedLanguage(Context context) {
        String saved = TokenManager.getInstance(context).getLanguageCode();
        String bcpTag = LANG_IN.equals(saved) || "id".equals(saved) ? "id" : "en";
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(bcpTag));
    }

    public static Locale getActiveLocale(Context context) {
        String code = TokenManager.getInstance(context).getLanguageCode();
        if (LANG_IN.equals(code) || "id".equals(code)) {
            return new Locale("id", "ID");
        }
        return Locale.ENGLISH;
    }
}
