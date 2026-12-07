package com.gitpushmobile.auth;

import android.net.Uri;

import com.gitpushmobile.model.OAuthTokenResponse;
import com.gitpushmobile.network.GitHubOAuthService;
import com.gitpushmobile.network.RetrofitClient;

import java.util.UUID;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Handles GitHub OAuth 2.0 WebView authorization URL generation and
 * authorization-code-to-access-token exchange.
 */
public class OAuthHelper {

    public static final String REDIRECT_URI = "gitpushmobile://oauth";
    public static final String SCOPES = "repo read:user user:email";

    public interface TokenExchangeCallback {
        void onSuccess(String accessToken);
        void onError(String message);
    }

    /**
     * Builds the GitHub OAuth 2.0 authorization URL with CSRF state parameter.
     */
    public static String buildAuthorizationUrl(String clientId, String state) {
        return Uri.parse("https://github.com/login/oauth/authorize")
                .buildUpon()
                .appendQueryParameter("client_id", clientId)
                .appendQueryParameter("redirect_uri", REDIRECT_URI)
                .appendQueryParameter("scope", SCOPES)
                .appendQueryParameter("state", state)
                .build()
                .toString();
    }

    public static String generateState() {
        return UUID.randomUUID().toString();
    }

    /**
     * Exchanges the temporary GitHub OAuth authorization code for a Bearer access token.
     */
    public static void exchangeCodeForToken(
            String clientId,
            String clientSecret,
            String code,
            TokenExchangeCallback callback) {

        GitHubOAuthService service = RetrofitClient.getOAuthService();
        service.exchangeCode(clientId, clientSecret, code, REDIRECT_URI)
                .enqueue(new Callback<OAuthTokenResponse>() {
                    @Override
                    public void onResponse(
                            Call<OAuthTokenResponse> call,
                            Response<OAuthTokenResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            OAuthTokenResponse body = response.body();
                            if (body.getAccessToken() != null && !body.getAccessToken().isEmpty()) {
                                callback.onSuccess(body.getAccessToken());
                            } else {
                                String err = body.getErrorDescription() != null
                                        ? body.getErrorDescription()
                                        : (body.getError() != null ? body.getError() : "Empty OAuth token");
                                callback.onError(err);
                            }
                        } else {
                            callback.onError("HTTP " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<OAuthTokenResponse> call, Throwable t) {
                        callback.onError(t.getMessage() != null ? t.getMessage() : "Network error");
                    }
                });
    }
}
