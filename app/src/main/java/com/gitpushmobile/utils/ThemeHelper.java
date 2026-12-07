package com.gitpushmobile.utils;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

import com.gitpushmobile.auth.TokenManager;

public class ThemeHelper {

    public static void applySavedTheme(Context context) {
        int mode = TokenManager.getInstance(context).getThemeMode();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static void setThemeMode(Context context, int mode) {
        TokenManager.getInstance(context).setThemeMode(mode);
        AppCompatDelegate.setDefaultNightMode(mode);
    }
}
