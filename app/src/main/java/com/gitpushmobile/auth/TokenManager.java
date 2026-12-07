package com.gitpushmobile.auth;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.gitpushmobile.BuildConfig;

/**
 * Manages GitHub OAuth / PAT tokens using AES-256 EncryptedSharedPreferences,
 * along with user-configured settings (theme, language, notifications, OAuth overrides).
 */
public class TokenManager {

    private static final String SECURE_PREFS_NAME = "gitpush_secure_prefs";
    private static final String SETTINGS_PREFS_NAME = "gitpush_settings_prefs";

    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_OAUTH_CLIENT_ID = "oauth_client_id";
    private static final String KEY_OAUTH_CLIENT_SECRET = "oauth_client_secret";

    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_LANGUAGE_CODE = "language_code";
    private static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";

    private static volatile TokenManager INSTANCE;
    private final SharedPreferences securePrefs;
    private final SharedPreferences settingsPrefs;

    private TokenManager(Context context) {
        Context appContext = context.getApplicationContext();
        this.settingsPrefs = appContext.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences encrypted;
        try {
            MasterKey masterKey = new MasterKey.Builder(appContext)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            encrypted = EncryptedSharedPreferences.create(
                    appContext,
                    SECURE_PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            // Fallback to private SharedPreferences only if KeyStore fails on broken OEM devices
            encrypted = appContext.getSharedPreferences(SECURE_PREFS_NAME + "_fallback", Context.MODE_PRIVATE);
        }
        this.securePrefs = encrypted;
    }

    public static TokenManager getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (TokenManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new TokenManager(context);
                }
            }
        }
        return INSTANCE;
    }

    public void saveToken(String token) {
        securePrefs.edit().putString(KEY_ACCESS_TOKEN, token != null ? token.trim() : null).apply();
    }

    public String getToken() {
        return securePrefs.getString(KEY_ACCESS_TOKEN, null);
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }

    public String getMaskedToken() {
        String token = getToken();
        if (token == null || token.length() < 10) {
            return "••••••••";
        }
        return token.substring(0, 6) + "••••••••••••" + token.substring(token.length() - 4);
    }

    public void saveUsername(String username) {
        securePrefs.edit().putString(KEY_USERNAME, username).apply();
    }

    public String getUsername() {
        return securePrefs.getString(KEY_USERNAME, "");
    }

    public void clearSession() {
        securePrefs.edit()
                .remove(KEY_ACCESS_TOKEN)
                .remove(KEY_USERNAME)
                .apply();
    }

    public void saveCustomOAuthCredentials(String clientId, String clientSecret) {
        securePrefs.edit()
                .putString(KEY_OAUTH_CLIENT_ID, clientId != null ? clientId.trim() : "")
                .putString(KEY_OAUTH_CLIENT_SECRET, clientSecret != null ? clientSecret.trim() : "")
                .apply();
    }

    public String getOAuthClientId() {
        String custom = securePrefs.getString(KEY_OAUTH_CLIENT_ID, "");
        if (custom != null && !custom.isEmpty()) {
            return custom;
        }
        String fromBuild = BuildConfig.GITHUB_CLIENT_ID;
        if (fromBuild != null && !fromBuild.equals("YOUR_GITHUB_CLIENT_ID")) {
            return fromBuild;
        }
        return "";
    }

    public String getOAuthClientSecret() {
        String custom = securePrefs.getString(KEY_OAUTH_CLIENT_SECRET, "");
        if (custom != null && !custom.isEmpty()) {
            return custom;
        }
        String fromBuild = BuildConfig.GITHUB_CLIENT_SECRET;
        if (fromBuild != null && !fromBuild.equals("YOUR_GITHUB_CLIENT_SECRET")) {
            return fromBuild;
        }
        return "";
    }

    public boolean hasOAuthCredentials() {
        return !getOAuthClientId().isEmpty() && !getOAuthClientSecret().isEmpty();
    }

    public int getThemeMode() {
        return settingsPrefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public void setThemeMode(int mode) {
        settingsPrefs.edit().putInt(KEY_THEME_MODE, mode).apply();
    }

    public String getLanguageCode() {
        return settingsPrefs.getString(KEY_LANGUAGE_CODE, "en");
    }

    public void setLanguageCode(String code) {
        settingsPrefs.edit().putString(KEY_LANGUAGE_CODE, code).apply();
    }

    public boolean isNotificationsEnabled() {
        return settingsPrefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        settingsPrefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply();
    }
}
