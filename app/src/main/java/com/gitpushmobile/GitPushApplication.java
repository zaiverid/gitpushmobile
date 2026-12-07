package com.gitpushmobile;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import com.gitpushmobile.utils.LocaleHelper;
import com.gitpushmobile.utils.ThemeHelper;

public class GitPushApplication extends Application {

    public static final String CHANNEL_PUSH_STATUS = "gitpush_upload_status";

    @Override
    public void onCreate() {
        super.onCreate();
        ThemeHelper.applySavedTheme(this);
        LocaleHelper.applySavedLanguage(this);
        createNotificationChannel();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_PUSH_STATUS,
                    getString(R.string.settings_notifications),
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}
