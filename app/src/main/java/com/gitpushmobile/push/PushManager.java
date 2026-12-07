package com.gitpushmobile.push;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import androidx.annotation.NonNull;

import com.gitpushmobile.file.FileManager;
import com.gitpushmobile.model.FileContent;
import com.gitpushmobile.model.PushRequest;
import com.gitpushmobile.network.GitHubApiService;
import com.gitpushmobile.network.RetrofitClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okio.BufferedSink;
import retrofit2.Response;

/**
 * Executes real commits and pushes against GitHub REST API v3.
 * - Checks remote file existence for conflict resolution (overwrite / rename / skip)
 * - Encodes both text and binary files as Base64
 * - Uses Contents API PUT for files <= 1 MB
 * - Uses Git Data API (chunked streaming blob + tree + commit + ref update) for files > 1 MB (up to 25 MB)
 */
public class PushManager {

    public interface PushListener {
        void onItemStarted(int index, int total, PushRequest request);
        void onItemProgress(int index, int total, PushRequest request, int percent);
        void onItemFinished(int index, int total, PushRequest request);
        void onAllFinished(int successCount, int skippedCount, int failedCount, String lastCommitUrl);
    }

    private final Context appContext;
    private final GitHubApiService apiService;
    private final ExecutorService executor;
    private final Handler mainHandler;

    public PushManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = RetrofitClient.getApiService(appContext);
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void executeQueue(
            String owner,
            String repo,
            String branch,
            String commitMessage,
            PushQueue queue,
            ConflictResolver conflictResolver,
            PushListener listener) {

        executor.execute(() -> {
            int total = queue.size();
            int successCount = 0;
            int skippedCount = 0;
            int failedCount = 0;
            String lastCommitUrl = null;
            ConflictResolver.Action stickyAction = null;

            for (int i = 0; i < total; i++) {
                final int index = i;
                PushRequest request = queue.getMutableRequests().get(i);
                if (request.getStatus() == PushRequest.Status.SUCCESS) {
                    successCount++;
                    continue;
                }

                request.setStatus(PushRequest.Status.UPLOADING);
                request.setProgressPercent(5);
                request.setErrorMessage(null);
                mainHandler.post(() -> listener.onItemStarted(index, total, request));

                try {
                    // 1. Check whether target file already exists on GitHub
                    String existingSha = fetchExistingFileSha(owner, repo, request.getFullRepoPath(), branch);
                    if (existingSha != null) {
                        ConflictResolver.Action action = stickyAction;
                        if (action == null && conflictResolver != null) {
                            ConflictResolver.Resolution resolution = conflictResolver.resolveConflict(request, branch);
                            action = resolution.action;
                            if (resolution.applyToRemaining && action != ConflictResolver.Action.RENAME) {
                                stickyAction = action;
                            }
                            if (action == ConflictResolver.Action.RENAME && resolution.newFileName != null) {
                                request.setTargetFileName(resolution.newFileName);
                                existingSha = fetchExistingFileSha(owner, repo, request.getFullRepoPath(), branch);
                            }
                        } else if (action == ConflictResolver.Action.SKIP) {
                            request.setStatus(PushRequest.Status.SKIPPED);
                            skippedCount++;
                            mainHandler.post(() -> listener.onItemFinished(index, total, request));
                            continue;
                        }

                        if (action == ConflictResolver.Action.SKIP) {
                            request.setStatus(PushRequest.Status.SKIPPED);
                            skippedCount++;
                            mainHandler.post(() -> listener.onItemFinished(index, total, request));
                            continue;
                        }
                    }

                    // 2. Read bytes from device storage or SAF URI & Base64-encode
                    byte[] rawBytes = FileManager.readBytes(appContext, request.getFileItem());
                    if (rawBytes.length > PushValidator.MAX_FILE_SIZE_BYTES) {
                        throw new IOException("File exceeds 25 MB limit");
                    }
                    String base64Content = Base64.encodeToString(rawBytes, Base64.NO_WRAP);

                    request.setProgressPercent(25);
                    mainHandler.post(() -> listener.onItemProgress(index, total, request, 25));

                    // 3. Upload via chunked Git Data API (> 1 MB) or Contents API PUT (<= 1 MB)
                    if (rawBytes.length > PushValidator.CHUNKED_THRESHOLD_BYTES) {
                        pushLargeFileChunked(owner, repo, branch, commitMessage, request, base64Content,
                                percent -> {
                                    request.setProgressPercent(percent);
                                    mainHandler.post(() -> listener.onItemProgress(index, total, request, percent));
                                });
                    } else {
                        pushViaContentsApi(owner, repo, branch, commitMessage, request, base64Content, existingSha);
                    }

                    request.setProgressPercent(100);
                    request.setStatus(PushRequest.Status.SUCCESS);
                    if (request.getCommitHtmlUrl() != null) {
                        lastCommitUrl = request.getCommitHtmlUrl();
                    }
                    successCount++;
                } catch (Exception e) {
                    request.setStatus(PushRequest.Status.FAILED);
                    request.setErrorMessage(e.getMessage() != null ? e.getMessage() : "Upload failed");
                    failedCount++;
                }

                mainHandler.post(() -> listener.onItemFinished(index, total, request));
            }

            final int s = successCount;
            final int sk = skippedCount;
            final int f = failedCount;
            final String url = lastCommitUrl;
            mainHandler.post(() -> listener.onAllFinished(s, sk, f, url));
        });
    }

    private String fetchExistingFileSha(String owner, String repo, String path, String branch) throws IOException {
        Response<FileContent> resp = apiService.getFileMetadata(owner, repo, path, branch).execute();
        if (resp.isSuccessful() && resp.body() != null) {
            return resp.body().getSha();
        }
        if (resp.code() == 404) {
            return null;
        }
        // 409/404 can occur on empty repos; treat as non-existent
        return null;
    }

    private void pushViaContentsApi(
            String owner,
            String repo,
            String branch,
            String commitMessage,
            PushRequest request,
            String base64Content,
            String existingSha) throws IOException {

        FileContent.PutContentRequest body = new FileContent.PutContentRequest(
                commitMessage,
                base64Content,
                branch,
                existingSha
        );

        Response<FileContent.PutContentResponse> resp = apiService
                .putFileContent(owner, repo, request.getFullRepoPath(), body)
                .execute();

        if (!resp.isSuccessful() || resp.body() == null) {
            String err = resp.errorBody() != null ? resp.errorBody().string() : ("HTTP " + resp.code());
            throw new IOException("GitHub API error (" + resp.code() + "): " + err);
        }

        if (resp.body().getCommit() != null) {
            request.setCommitSha(resp.body().getCommit().getSha());
            request.setCommitHtmlUrl(resp.body().getCommit().getHtmlUrl());
        }
    }

    private interface ProgressCallback {
        void onProgress(int percent);
    }

    /**
     * Streams >1MB Base64 payload in 32 KB chunks as a Git Blob, then builds
     * a new Tree, Commit, and updates the branch Ref atomically.
     */
    private void pushLargeFileChunked(
            String owner,
            String repo,
            String branch,
            String commitMessage,
            PushRequest request,
            String base64Content,
            ProgressCallback progressCallback) throws IOException {

        // Step A: Stream Git Blob in 32 KB chunks with live progress
        RequestBody chunkedBody = new ChunkedBlobRequestBody(base64Content, pct -> {
            // Map blob upload to 25% -> 80%
            int mapped = 25 + (int) (pct * 0.55f);
            progressCallback.onProgress(mapped);
        });

        Response<PushRequest.GitBlobResponse> blobResp = apiService
                .createBlob(owner, repo, chunkedBody)
                .execute();

        if (!blobResp.isSuccessful() || blobResp.body() == null) {
            // Fallback to Contents API if repository is empty (Git Data API requires existing commit)
            if (blobResp.code() == 409) {
                pushViaContentsApi(owner, repo, branch, commitMessage, request, base64Content, null);
                return;
            }
            throw new IOException("Blob upload failed: HTTP " + blobResp.code());
        }
        String blobSha = blobResp.body().sha;

        // Step B: Get current branch ref & base tree
        Response<PushRequest.GitRefResponse> refResp = apiService.getBranchRef(owner, repo, branch).execute();
        if (!refResp.isSuccessful() || refResp.body() == null || refResp.body().object == null) {
            pushViaContentsApi(owner, repo, branch, commitMessage, request, base64Content, null);
            return;
        }
        String latestCommitSha = refResp.body().object.sha;

        Response<PushRequest.GitCommitResponse> commitResp = apiService
                .getGitCommit(owner, repo, latestCommitSha)
                .execute();
        if (!commitResp.isSuccessful() || commitResp.body() == null || commitResp.body().tree == null) {
            throw new IOException("Failed to fetch base tree: HTTP " + commitResp.code());
        }
        String baseTreeSha = commitResp.body().tree.sha;
        progressCallback.onProgress(85);

        // Step C: Create new tree with the uploaded blob
        PushRequest.GitTreeRequest.TreeEntry entry =
                new PushRequest.GitTreeRequest.TreeEntry(request.getFullRepoPath(), blobSha);
        Response<PushRequest.GitTreeResponse> treeResp = apiService.createTree(
                owner, repo, new PushRequest.GitTreeRequest(baseTreeSha, Collections.singletonList(entry))
        ).execute();
        if (!treeResp.isSuccessful() || treeResp.body() == null) {
            throw new IOException("Create tree failed: HTTP " + treeResp.code());
        }
        progressCallback.onProgress(90);

        // Step D: Create commit
        Response<PushRequest.GitCommitResponse> newCommitResp = apiService.createGitCommit(
                owner, repo,
                new PushRequest.GitCommitRequest(commitMessage, treeResp.body().sha, Collections.singletonList(latestCommitSha))
        ).execute();
        if (!newCommitResp.isSuccessful() || newCommitResp.body() == null) {
            throw new IOException("Create commit failed: HTTP " + newCommitResp.code());
        }
        String newCommitSha = newCommitResp.body().sha;
        progressCallback.onProgress(95);

        // Step E: Fast-forward branch ref
        Response<PushRequest.GitRefResponse> updateResp = apiService.updateBranchRef(
                owner, repo, branch, new PushRequest.GitRefUpdateRequest(newCommitSha)
        ).execute();
        if (!updateResp.isSuccessful()) {
            throw new IOException("Branch ref update failed: HTTP " + updateResp.code());
        }

        request.setCommitSha(newCommitSha);
        request.setCommitHtmlUrl("https://github.com/" + owner + "/" + repo + "/commit/" + newCommitSha);
    }

    /**
     * Custom OkHttp RequestBody writing JSON {"encoding":"base64","content":"..."} in 32 KB chunks.
     */
    private static class ChunkedBlobRequestBody extends RequestBody {

        private static final int CHUNK_SIZE = 32 * 1024;
        private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

        private final byte[] prefix = "{\"encoding\":\"base64\",\"content\":\"".getBytes(StandardCharsets.UTF_8);
        private final byte[] contentBytes;
        private final byte[] suffix = "\"}".getBytes(StandardCharsets.UTF_8);
        private final ProgressCallback callback;

        ChunkedBlobRequestBody(String base64Content, ProgressCallback callback) {
            this.contentBytes = base64Content.getBytes(StandardCharsets.US_ASCII);
            this.callback = callback;
        }

        @Override
        public MediaType contentType() {
            return JSON;
        }

        @Override
        public long contentLength() {
            return (long) prefix.length + contentBytes.length + suffix.length;
        }

        @Override
        public void writeTo(@NonNull BufferedSink sink) throws IOException {
            sink.write(prefix);
            int offset = 0;
            int total = contentBytes.length;
            while (offset < total) {
                int len = Math.min(CHUNK_SIZE, total - offset);
                sink.write(contentBytes, offset, len);
                offset += len;
                if (callback != null && total > 0) {
                    int pct = (int) ((offset * 100L) / total);
                    callback.onProgress(pct);
                }
            }
            sink.write(suffix);
        }
    }
}
