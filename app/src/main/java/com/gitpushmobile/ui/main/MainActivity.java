package com.gitpushmobile.ui.main;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.gitpushmobile.R;
import com.gitpushmobile.auth.TokenManager;
import com.gitpushmobile.network.AuthInterceptor;
import com.gitpushmobile.network.GitHubRepository;
import com.gitpushmobile.ui.auth.LoginActivity;
import com.gitpushmobile.ui.file.FilesFragment;
import com.gitpushmobile.ui.home.HomeFragment;
import com.gitpushmobile.ui.profile.ProfileFragment;
import com.gitpushmobile.ui.repo.ReposFragment;
import com.gitpushmobile.ui.stats.StatsFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;
    private GitHubRepository repository;

    private final BroadcastReceiver tokenExpiredReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Toast.makeText(MainActivity.this, R.string.error_token_expired, Toast.LENGTH_LONG).show();
            Intent login = new Intent(MainActivity.this, LoginActivity.class);
            login.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(login);
            finish();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!TokenManager.getInstance(this).isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);

        repository = GitHubRepository.getInstance(this);
        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                switchFragment(new HomeFragment());
                return true;
            } else if (id == R.id.nav_repos) {
                switchFragment(new ReposFragment());
                return true;
            } else if (id == R.id.nav_files) {
                switchFragment(new FilesFragment());
                return true;
            } else if (id == R.id.nav_stats) {
                switchFragment(new StatsFragment());
                return true;
            } else if (id == R.id.nav_profile) {
                switchFragment(new ProfileFragment());
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
            refreshUserData();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(AuthInterceptor.ACTION_TOKEN_EXPIRED);
        ContextCompat.registerReceiver(this, tokenExpiredReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onStop() {
        super.onStop();
        try {
            unregisterReceiver(tokenExpiredReceiver);
        } catch (Exception ignored) {
        }
    }

    public void navigateToTab(int navItemId) {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(navItemId);
        }
    }

    private void switchFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void refreshUserData() {
        repository.fetchAuthenticatedUser(new GitHubRepository.DataCallback<>() {
            @Override
            public void onSuccess(com.gitpushmobile.model.User data, boolean fromCache) {
            }

            @Override
            public void onError(String message) {
            }
        });
        repository.syncRepositoriesAndStats(new GitHubRepository.DataCallback<>() {
            @Override
            public void onSuccess(java.util.List<com.gitpushmobile.model.Repository> data, boolean fromCache) {
            }

            @Override
            public void onError(String message) {
            }
        });
    }
}
