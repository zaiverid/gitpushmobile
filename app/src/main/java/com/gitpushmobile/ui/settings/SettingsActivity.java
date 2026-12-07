package com.gitpushmobile.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.gitpushmobile.R;
import com.gitpushmobile.auth.TokenManager;
import com.gitpushmobile.network.GitHubRepository;
import com.gitpushmobile.ui.auth.LoginActivity;
import com.gitpushmobile.utils.LocaleHelper;
import com.gitpushmobile.utils.ThemeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class SettingsActivity extends AppCompatActivity {

    private TokenManager tokenManager;
    private TextView tvLangValue;
    private TextView tvThemeValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        tokenManager = TokenManager.getInstance(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_settings);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvLangValue = findViewById(R.id.tv_setting_language_value);
        tvThemeValue = findViewById(R.id.tv_setting_theme_value);
        SwitchMaterial switchNotifications = findViewById(R.id.switch_notifications);

        switchNotifications.setChecked(tokenManager.isNotificationsEnabled());
        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) ->
                tokenManager.setNotificationsEnabled(isChecked));

        findViewById(R.id.row_setting_language).setOnClickListener(v ->
                startActivity(new Intent(this, LanguageActivity.class)));

        findViewById(R.id.row_setting_theme).setOnClickListener(v -> showThemeDialog());

        findViewById(R.id.row_setting_token).setOnClickListener(v -> showTokenDialog());

        findViewById(R.id.row_setting_clear_cache).setOnClickListener(v ->
                GitHubRepository.getInstance(this).clearLocalCache(() ->
                        Toast.makeText(this, R.string.cache_cleared_toast, Toast.LENGTH_SHORT).show()));

        findViewById(R.id.row_setting_about).setOnClickListener(v ->
                startActivity(new Intent(this, AboutActivity.class)));

        refreshLabels();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshLabels();
    }

    private void refreshLabels() {
        String lang = tokenManager.getLanguageCode();
        tvLangValue.setText(LocaleHelper.LANG_IN.equals(lang)
                ? R.string.settings_language_current_in
                : R.string.settings_language_current_en);

        int mode = tokenManager.getThemeMode();
        if (mode == AppCompatDelegate.MODE_NIGHT_NO) {
            tvThemeValue.setText(R.string.theme_light);
        } else if (mode == AppCompatDelegate.MODE_NIGHT_YES) {
            tvThemeValue.setText(R.string.theme_dark);
        } else {
            tvThemeValue.setText(R.string.theme_system);
        }
    }

    private void showThemeDialog() {
        String[] options = {
                getString(R.string.theme_system),
                getString(R.string.theme_light),
                getString(R.string.theme_dark)
        };
        int current = tokenManager.getThemeMode();
        int checked = current == AppCompatDelegate.MODE_NIGHT_NO ? 1
                : (current == AppCompatDelegate.MODE_NIGHT_YES ? 2 : 0);

        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_theme)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    int mode = which == 1 ? AppCompatDelegate.MODE_NIGHT_NO
                            : (which == 2 ? AppCompatDelegate.MODE_NIGHT_YES
                            : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                    ThemeHelper.setThemeMode(this, mode);
                    refreshLabels();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void showTokenDialog() {
        String msg = getString(R.string.token_masked_label) + ":\n"
                + tokenManager.getMaskedToken()
                + "\n\n" + getString(R.string.scopes_label);

        new AlertDialog.Builder(this)
                .setTitle(R.string.token_dialog_title)
                .setMessage(msg)
                .setPositiveButton(R.string.btn_continue, null)
                .setNeutralButton(R.string.btn_regenerate_token, (d, w) ->
                        GitHubRepository.getInstance(this).logout(() -> {
                            Intent login = new Intent(this, LoginActivity.class);
                            login.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(login);
                            finish();
                        }))
                .show();
    }
}
