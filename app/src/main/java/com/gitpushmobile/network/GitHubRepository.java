package com.gitpushmobile.network;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.gitpushmobile.auth.TokenManager;
import com.gitpushmobile.data.AppDatabase;
import com.gitpushmobile.model.Branch;
import com.gitpushmobile.model.Commit;
import com.gitpushmobile.model.FileContent;
import com.gitpushmobile.model.LanguageStat;
import com.gitpushmobile.model.Repository;
import com.gitpushmobile.model.User;
import com.gitpushmobile.stats.RankingBuilder;
import com.gitpushmobile.stats.StatsCalculator;
import com.gitpushmobile.utils.NetworkUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

/**
 * Repository mediating between GitHub REST API v3 and local Room cache.
 */
public class GitHubRepository {

    public interface DataCallback<T> {
        void onSuccess(T data, boolean fromCache);
        void onError(String message);
    }

    private static volatile GitHubRepository INSTANCE;

    private final Context appContext;
    private final GitHubApiService apiService;
    private final AppDatabase database;
    private final TokenManager tokenManager;
    private final ExecutorService ioExecutor;
    private final Handler mainHandler;

    private GitHubRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.apiService = RetrofitClient.getApiService(appContext);
        this.database = AppDatabase.getInstance(appContext);
        this.tokenManager = TokenManager.getInstance(appContext);
        this.ioExecutor = Executors.newFixedThreadPool(4);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public static GitHubRepository getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (GitHubRepository.class) {
                if (INSTANCE == null) {
                    INSTANCE = new GitHubRepository(context);
                }
            }
        }
        return INSTANCE;
    }

    public LiveData<User> observeUser() {
        return database.userDao().observeCurrentUser();
    }

    public LiveData<List<Repository>> observeAllRepos() {
        return database.repoDao().observeAllRepos();
    }

    public LiveData<List<Repository>> observeRecentRepos() {
        return database.repoDao().observeRecentRepos();
    }

    public LiveData<Integer> observeCachedCommitCount() {
        return database.commitDao().observeTotalCommitCount();
    }

    public LiveData<List<LanguageStat>> observeTopThreeStats() {
        return database.statsDao().observeTopThreeStats();
    }

    public LiveData<List<LanguageStat>> observeAllStats() {
        return database.statsDao().observeAllStats();
    }

    public void fetchAuthenticatedUser(DataCallback<User> callback) {
        ioExecutor.execute(() -> {
            if (!NetworkUtils.isOnline(appContext)) {
                User cached = database.userDao().getCurrentUserSync();
                if (cached != null) {
                    postSuccess(callback, cached, true);
                } else {
                    postError(callback, "OFFLINE");
                }
                return;
            }
            try {
                Response<User> resp = apiService.getAuthenticatedUser().execute();
                if (resp.isSuccessful() && resp.body() != null) {
                    User user = resp.body();
                    tokenManager.saveUsername(user.getLogin());
                    database.userDao().upsertUser(user);
                    postSuccess(callback, user, false);
                } else if (resp.code() == 401) {
                    postError(callback, "TOKEN_EXPIRED");
                } else {
                    postError(callback, "HTTP " + resp.code());
                }
            } catch (Exception e) {
                User cached = database.userDao().getCurrentUserSync();
                if (cached != null) {
                    postSuccess(callback, cached, true);
                } else {
                    postError(callback, e.getMessage() != null ? e.getMessage() : "Error");
                }
            }
        });
    }

    public void syncRepositoriesAndStats(DataCallback<List<Repository>> callback) {
        ioExecutor.execute(() -> {
            if (!NetworkUtils.isOnline(appContext)) {
                List<Repository> cached = database.repoDao().getAllReposSync();
                postSuccess(callback, cached, true);
                return;
            }
            try {
                Response<List<Repository>> resp = apiService.getUserRepositories(
                        "updated",
                        "desc",
                        100,
                        1,
                        "owner,collaborator,organization_member"
                ).execute();
                if (resp.isSuccessful() && resp.body() != null) {
                    List<Repository> repos = resp.body();
                    // Preserve lastAccessedAt timestamps from local cache
                    List<Repository> existing = database.repoDao().getAllReposSync();
                    Map<Long, Long> accessMap = new HashMap<>();
                    for (Repository r : existing) {
                        accessMap.put(r.getId(), r.getLastAccessedAt());
                    }
                    for (Repository r : repos) {
                        Long prev = accessMap.get(r.getId());
                        if (prev != null) {
                            r.setLastAccessedAt(prev);
                        }
                    }
                    database.repoDao().upsertAll(repos);
                    postSuccess(callback, repos, false);

                    // Aggregate language statistics across top repositories
                    aggregateLanguageStats(repos);
                } else if (resp.code() == 401) {
                    postError(callback, "TOKEN_EXPIRED");
                } else {
                    postError(callback, "HTTP " + resp.code());
                }
            } catch (Exception e) {
                List<Repository> cached = database.repoDao().getAllReposSync();
                if (!cached.isEmpty()) {
                    postSuccess(callback, cached, true);
                } else {
                    postError(callback, e.getMessage() != null ? e.getMessage() : "Error");
                }
            }
        });
    }

    private void aggregateLanguageStats(List<Repository> repos) {
        StatsCalculator calculator = new StatsCalculator();
        int limit = Math.min(repos.size(), 30);
        for (int i = 0; i < limit; i++) {
            Repository repo = repos.get(i);
            try {
                Response<Map<String, Long>> langResp = apiService.getRepositoryLanguages(
                        repo.getOwnerLogin(), repo.getName()).execute();
                if (langResp.isSuccessful() && langResp.body() != null) {
                    calculator.addRepositoryLanguages(langResp.body());
                }
            } catch (Exception ignored) {
                // Continue aggregating remaining repos even if one fails
            }
        }
        List<LanguageStat> ranked = RankingBuilder.buildRanking(appContext, calculator.getTotals());
        if (!ranked.isEmpty()) {
            database.statsDao().replaceAll(ranked);
        }
    }

    public void markRepositoryAccessed(long repoId) {
        ioExecutor.execute(() -> database.repoDao().markAccessed(repoId, System.currentTimeMillis()));
    }

    public void fetchBranches(String owner, String repo, DataCallback<List<Branch>> callback) {
        ioExecutor.execute(() -> {
            try {
                Response<List<Branch>> resp = apiService.getBranches(owner, repo, 50).execute();
                if (resp.isSuccessful() && resp.body() != null) {
                    postSuccess(callback, resp.body(), false);
                } else {
                    postError(callback, "HTTP " + resp.code());
                }
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Error");
            }
        });
    }

    public void fetchDirectoryContents(
            String owner,
            String repo,
            String path,
            String ref,
            DataCallback<List<FileContent>> callback) {
        ioExecutor.execute(() -> {
            try {
                String cleanPath = path == null ? "" : path;
                Response<List<FileContent>> resp = apiService.getDirectoryContents(owner, repo, cleanPath, ref).execute();
                if (resp.isSuccessful() && resp.body() != null) {
                    List<FileContent> list = new ArrayList<>(resp.body());
                    list.sort((a, b) -> {
                        if (a.isDirectory() != b.isDirectory()) {
                            return a.isDirectory() ? -1 : 1;
                        }
                        return a.getName().compareToIgnoreCase(b.getName());
                    });
                    postSuccess(callback, list, false);
                } else {
                    postError(callback, "HTTP " + resp.code());
                }
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Error");
            }
        });
    }

    public void fetchReadme(String owner, String repo, String ref, DataCallback<FileContent> callback) {
        ioExecutor.execute(() -> {
            try {
                Response<FileContent> resp = apiService.getReadme(owner, repo, ref).execute();
                if (resp.isSuccessful() && resp.body() != null) {
                    postSuccess(callback, resp.body(), false);
                } else {
                    postError(callback, "HTTP " + resp.code());
                }
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Error");
            }
        });
    }

    public void fetchRepoLanguages(String owner, String repo, DataCallback<List<LanguageStat>> callback) {
        ioExecutor.execute(() -> {
            try {
                Response<Map<String, Long>> resp = apiService.getRepositoryLanguages(owner, repo).execute();
                if (resp.isSuccessful() && resp.body() != null) {
                    List<LanguageStat> stats = RankingBuilder.buildRanking(appContext, resp.body());
                    postSuccess(callback, stats, false);
                } else {
                    postError(callback, "HTTP " + resp.code());
                }
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Error");
            }
        });
    }

    public void fetchCommits(
            String owner,
            String repo,
            String branch,
            String authorFilter,
            int page,
            DataCallback<List<Commit>> callback) {
        String fullName = owner + "/" + repo;
        ioExecutor.execute(() -> {
            if (!NetworkUtils.isOnline(appContext)) {
                List<Commit> cached = database.commitDao().getCommitsForRepoSync(fullName, branch);
                postSuccess(callback, cached, true);
                return;
            }
            try {
                String authorParam = (authorFilter != null && !authorFilter.trim().isEmpty())
                        ? authorFilter.trim() : null;
                Response<List<Commit>> resp = apiService.getCommits(owner, repo, branch, authorParam, 25, page).execute();
                if (resp.isSuccessful() && resp.body() != null) {
                    List<Commit> commits = resp.body();
                    for (Commit c : commits) {
                        c.flattenForCache(fullName, branch);
                    }
                    if (page == 1 && authorParam == null) {
                        database.commitDao().upsertAll(commits);
                    }
                    postSuccess(callback, commits, false);
                } else {
                    List<Commit> cached = database.commitDao().getCommitsForRepoSync(fullName, branch);
                    if (!cached.isEmpty() && page == 1) {
                        postSuccess(callback, cached, true);
                    } else {
                        postError(callback, "HTTP " + resp.code());
                    }
                }
            } catch (Exception e) {
                List<Commit> cached = database.commitDao().getCommitsForRepoSync(fullName, branch);
                if (!cached.isEmpty() && page == 1) {
                    postSuccess(callback, cached, true);
                } else {
                    postError(callback, e.getMessage() != null ? e.getMessage() : "Error");
                }
            }
        });
    }

    public void fetchCommitDetail(String owner, String repo, String sha, DataCallback<Commit> callback) {
        ioExecutor.execute(() -> {
            try {
                Response<Commit> resp = apiService.getCommitDetail(owner, repo, sha).execute();
                if (resp.isSuccessful() && resp.body() != null) {
                    Commit detail = resp.body();
                    detail.flattenForCache(owner + "/" + repo, "");
                    postSuccess(callback, detail, false);
                } else {
                    postError(callback, "HTTP " + resp.code());
                }
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Error");
            }
        });
    }

    public void clearLocalCache(Runnable onDone) {
        ioExecutor.execute(() -> {
            database.repoDao().clear();
            database.commitDao().clear();
            database.statsDao().clear();
            if (onDone != null) {
                mainHandler.post(onDone);
            }
        });
    }

    public void logout(Runnable onDone) {
        ioExecutor.execute(() -> {
            tokenManager.clearSession();
            database.userDao().clear();
            database.repoDao().clear();
            database.commitDao().clear();
            database.statsDao().clear();
            if (onDone != null) {
                mainHandler.post(onDone);
            }
        });
    }

    private <T> void postSuccess(DataCallback<T> callback, T data, boolean fromCache) {
        mainHandler.post(() -> callback.onSuccess(data, fromCache));
    }

    private <T> void postError(DataCallback<T> callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }
}
