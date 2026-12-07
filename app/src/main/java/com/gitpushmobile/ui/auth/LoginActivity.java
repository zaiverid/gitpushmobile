package com.gitpushmobile.ui.auth;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.gitpushmobile.R;
import com.gitpushmobile.auth.OAuthHelper;
import com.gitpushmobile.auth.TokenManager;
import com.gitpushmobile.model.User;
import com.gitpushmobile.network.GitHubRepository;
import com.gitpushmobile.ui.main.MainActivity;
import com.gitpushmobile.utils.NetworkUtils;
import com.google.android.material.button.MaterialButton;

/**
 * Handles one-tap GitHub OAuth 2.0 login (WebView) as well as direct
 * Personal Access Token (PAT) sign-in and OAuth Client configuration.
 */
public class LoginActivity extends AppCompatActivity {

    private TokenManager tokenManager;
    private GitHubRepository repository;
    private ProgressBar progressLogin;
    private MaterialButton btnGithubOAuth;
    private MaterialButton btnSignInPat;
    private String pendingOAuthState;
    private Dialog webViewDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        tokenManager = TokenManager.getInstance(this);
        repository = GitHubRepository.getInstance(this);

        if (tokenManager.isLoggedIn()) {
            navigateToMain();
            return;
        }

        progressLogin = findViewById(R.id.progress_login);
        btnGithubOAuth = findViewById(R.id.btn_github_oauth);
        btnSignInPat = findViewById(R.id.btn_sign_in_pat);
        MaterialButton btnConfigureOAuth = findViewById(R.id.btn_configure_oauth);
        TextView tvVersion = findViewById(R.id.tv_login_version);
        tvVersion.setText(getString(R.string.app_version_format, getString(R.string.version_beta)));

        btnGithubOAuth.setOnClickListener(v -> startOAuthFlow());
        btnSignInPat.setOnClickListener(v -> showPatDialog());
        btnConfigureOAuth.setOnClickListener(v -> showConfigureOAuthDialog());

        handleIncomingRedirect(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingRedirect(intent);
    }

    private void startOAuthFlow() {
        if (!NetworkUtils.isOnline(this)) {
            Toast.makeText(this, R.string.error_offline_action, Toast.LENGTH_LONG).show();
            return;
        }
        if (!tokenManager.hasOAuthCredentials()) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.oauth_not_configured_title)
                    .setMessage(R.string.oauth_not_configured_desc)
                    .setPositiveButton(R.string.btn_sign_in_pat, (d, w) -> showPatDialog())
                    .setNeutralButton(R.string.btn_configure_oauth, (d, w) -> showConfigureOAuthDialog())
                    .setNegativeButton(R.string.btn_cancel, null)
                    .show();
            return;
        }
        openOAuthWebView();
    }

    /**
     * Opens an embedded WebView for GitHub OAuth 2.0 authorization and intercepts
     * the custom redirect scheme (gitpushmobile://oauth?code=...).
     */
    @SuppressLint("SetJavaScriptEnabled")
    private void openOAuthWebView() {
        pendingOAuthState = OAuthHelper.generateState();
        String authUrl = OAuthHelper.buildAuthorizationUrl(tokenManager.getOAuthClientId(), pendingOAuthState);

        webViewDialog = new Dialog(this, android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        webViewDialog.setContentView(R.layout.dialog_oauth_webview);
        if (webViewDialog.getWindow() != null) {
            webViewDialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
        }

        ProgressBar progressBar = webViewDialog.findViewById(R.id.progress_oauth_webview);
        WebView webView = webViewDialog.findViewById(R.id.webview_oauth);
        webViewDialog.findViewById(R.id.btn_close_webview).setOnClickListener(v -> webViewDialog.dismiss());

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setProgress(newProgress);
                progressBar.setVisibility(newProgress < 100 ? View.VISIBLE : View.GONE);
            }
        });
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri != null && "gitpushmobile".equalsIgnoreCase(uri.getScheme())) {
                    webViewDialog.dismiss();
                    processOAuthCallbackUri(uri);
                    return true;
                }
                return false;
            }
        });

        webView.loadUrl(authUrl);
        webViewDialog.show();
    }

    private void handleIncomingRedirect(Intent intent) {
        if (intent == null || intent.getData() == null) return;
        Uri uri = intent.getData();
        if ("gitpushmobile".equalsIgnoreCase(uri.getScheme())) {
            processOAuthCallbackUri(uri);
        }
    }

    private void processOAuthCallbackUri(Uri uri) {
        String error = uri.getQueryParameter("error");
        if (error != null) {
            Toast.makeText(this, getString(R.string.error_login_failed, error), Toast.LENGTH_LONG).show();
            return;
        }
        String code = uri.getQueryParameter("code");
        String state = uri.getQueryParameter("state");
        if (code == null || code.isEmpty()) {
            Toast.makeText(this, getString(R.string.error_login_failed, "Missing code"), Toast.LENGTH_LONG).show();
            return;
        }
        if (pendingOAuthState != null && !pendingOAuthState.equals(state)) {
            Toast.makeText(this, getString(R.string.error_login_failed, "State mismatch"), Toast.LENGTH_LONG).show();
            return;
        }

        setLoading(true);
        OAuthHelper.exchangeCodeForToken(
                tokenManager.getOAuthClientId(),
                tokenManager.getOAuthClientSecret(),
                code,
                new OAuthHelper.TokenExchangeCallback() {
                    @Override
                    public void onSuccess(String accessToken) {
                        verifyAndPersistToken(accessToken);
                    }

                    @Override
                    public void onError(String message) {
                        setLoading(false);
                        Toast.makeText(LoginActivity.this,
                                getString(R.string.error_login_failed, message), Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void showPatDialog() {
        EditText input = new EditText(this);
        input.setHint(R.string.hint_pat_token);
        input.setSingleLine(true);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(input);

        new AlertDialog.Builder(this)
                .setTitle(R.string.pat_dialog_title)
                .setMessage(R.string.pat_dialog_desc)
                .setView(container)
                .setPositiveButton(R.string.btn_continue, (d, w) -> {
                    String token = input.getText().toString().trim();
                    if (token.isEmpty()) {
                        Toast.makeText(this, R.string.error_empty_token, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!NetworkUtils.isOnline(this)) {
                        Toast.makeText(this, R.string.error_offline_action, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    setLoading(true);
                    verifyAndPersistToken(token);
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void showConfigureOAuthDialog() {
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);

        EditText etClientId = new EditText(this);
        etClientId.setHint(R.string.hint_oauth_client_id);
        etClientId.setText(tokenManager.getOAuthClientId());
        etClientId.setSingleLine(true);

        EditText etClientSecret = new EditText(this);
        etClientSecret.setHint(R.string.hint_oauth_client_secret);
        etClientSecret.setText(tokenManager.getOAuthClientSecret());
        etClientSecret.setSingleLine(true);

        container.addView(etClientId);
        container.addView(etClientSecret);

        new AlertDialog.Builder(this)
                .setTitle(R.string.oauth_not_configured_title)
                .setView(container)
                .setPositiveButton(R.string.btn_continue, (d, w) -> {
                    tokenManager.saveCustomOAuthCredentials(
                            etClientId.getText().toString(),
                            etClientSecret.getText().toString()
                    );
                    if (tokenManager.hasOAuthCredentials()) {
                        openOAuthWebView();
                    }
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void verifyAndPersistToken(String token) {
        tokenManager.saveToken(token);
        repository.fetchAuthenticatedUser(new GitHubRepository.DataCallback<User>() {
            @Override
            public void onSuccess(User data, boolean fromCache) {
                setLoading(false);
                Toast.makeText(LoginActivity.this,
                        getString(R.string.status_signed_in_as, data.getLogin()), Toast.LENGTH_SHORT).show();
                navigateToMain();
            }

            @Override
            public void onError(String message) {
                tokenManager.clearSession();
                setLoading(false);
                Toast.makeText(LoginActivity.this,
                        getString(R.string.error_login_failed, message), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        progressLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnGithubOAuth.setEnabled(!loading);
        btnSignInPat.setEnabled(!loading);
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
