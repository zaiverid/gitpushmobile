package com.gitpushmobile.ui.settings;

import android.os.Bundle;
import android.widget.RadioButton;

import androidx.appcompat.app.AppCompatActivity;

import com.gitpushmobile.R;
import com.gitpushmobile.auth.TokenManager;
import com.gitpushmobile.utils.LocaleHelper;
import com.google.android.material.appbar.MaterialToolbar;

public class LanguageActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_language);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_language);
        toolbar.setNavigationOnClickListener(v -> finish());

        RadioButton rbEn = findViewById(R.id.rb_lang_en);
        RadioButton rbIn = findViewById(R.id.rb_lang_in);

        String current = TokenManager.getInstance(this).getLanguageCode();
        if (LocaleHelper.LANG_IN.equals(current)) {
            rbIn.setChecked(true);
        } else {
            rbEn.setChecked(true);
        }

        rbEn.setOnClickListener(v -> {
            LocaleHelper.applyLanguage(this, LocaleHelper.LANG_EN);
            finish();
        });

        rbIn.setOnClickListener(v -> {
            LocaleHelper.applyLanguage(this, LocaleHelper.LANG_IN);
            finish();
        });
    }
}
