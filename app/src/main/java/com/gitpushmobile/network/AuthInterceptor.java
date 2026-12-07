package com.gitpushmobile.network;

import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.gitpushmobile.auth.TokenManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Attaches the GitHub Bearer token and required API headers to every request,
 * and broadcasts a session-expired event when GitHub returns HTTP 401.
 */
public class AuthInterceptor implements Interceptor {

    public static final String ACTION_TOKEN_EXPIRED = "com.gitpushmobile.ACTION_TOKEN_EXPIRED";

    private final Context appContext;
    private final TokenManager tokenManager;

    public AuthInterceptor(Context context) {
        this.appContext = context.getApplicationContext();
        this.tokenManager = TokenManager.getInstance(appContext);
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        Request.Builder builder = original.newBuilder()
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "GitPush-Mobile/1.0-Beta");

        String token = tokenManager.getToken();
        if (token != null && !token.isEmpty()) {
            builder.header("Authorization", "Bearer " + token);
        }

        Response response = chain.proceed(builder.build());
        if (response.code() == 401 && token != null && !token.isEmpty()) {
            tokenManager.clearSession();
            Intent intent = new Intent(ACTION_TOKEN_EXPIRED);
            intent.setPackage(appContext.getPackageName());
            appContext.sendBroadcast(intent);
        }
        return response;
    }
}
