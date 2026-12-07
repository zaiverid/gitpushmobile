package com.gitpushmobile.ui.commit;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.gitpushmobile.R;
import com.gitpushmobile.model.Branch;
import com.gitpushmobile.model.Commit;
import com.gitpushmobile.network.GitHubRepository;
import com.gitpushmobile.ui.adapters.CommitAdapter;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class CommitHistoryActivity extends AppCompatActivity {

    public static final String EXTRA_OWNER = "extra_owner";
    public static final String EXTRA_REPO_NAME = "extra_repo_name";
    public static final String EXTRA_BRANCH = "extra_branch";

    private GitHubRepository repository;
    private String owner;
    private String repoName;
    private String currentBranch;
    private String authorFilter = "";
    private int currentPage = 1;

    private CommitAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private MaterialButton btnBranch;
    private MaterialButton btnLoadMore;
    private View emptyLayout;
    private final List<Branch> branches = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_commit_history);

        repository = GitHubRepository.getInstance(this);
        owner = getIntent().getStringExtra(EXTRA_OWNER);
        repoName = getIntent().getStringExtra(EXTRA_REPO_NAME);
        currentBranch = getIntent().getStringExtra(EXTRA_BRANCH);
        if (currentBranch == null || currentBranch.isEmpty()) currentBranch = "main";

        MaterialToolbar toolbar = findViewById(R.id.toolbar_commits);
        toolbar.setTitle(repoName + " • " + getString(R.string.commits_title));
        toolbar.setNavigationOnClickListener(v -> finish());

        btnBranch = findViewById(R.id.btn_commit_branch_filter);
        btnBranch.setText(currentBranch);
        btnLoadMore = findViewById(R.id.btn_load_more_commits);
        swipeRefresh = findViewById(R.id.swipe_refresh_commits);
        emptyLayout = findViewById(R.id.layout_commits_empty);
        EditText etAuthor = findViewById(R.id.et_filter_author);

        RecyclerView rvCommits = findViewById(R.id.rv_commits);
        adapter = new CommitAdapter(commit -> {
            Intent intent = new Intent(this, CommitDetailActivity.class);
            intent.putExtra(CommitDetailActivity.EXTRA_OWNER, owner);
            intent.putExtra(CommitDetailActivity.EXTRA_REPO_NAME, repoName);
            intent.putExtra(CommitDetailActivity.EXTRA_SHA, commit.getSha());
            startActivity(intent);
        });
        rvCommits.setLayoutManager(new LinearLayoutManager(this));
        rvCommits.setAdapter(adapter);

        btnBranch.setOnClickListener(v -> showBranchDialog());

        etAuthor.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                authorFilter = etAuthor.getText() != null ? etAuthor.getText().toString().trim() : "";
                loadCommits(false);
                return true;
            }
            return false;
        });

        swipeRefresh.setOnRefreshListener(() -> {
            authorFilter = etAuthor.getText() != null ? etAuthor.getText().toString().trim() : "";
            loadCommits(false);
        });

        btnLoadMore.setOnClickListener(v -> loadCommits(true));

        loadBranches();
        loadCommits(false);
    }

    private void loadBranches() {
        repository.fetchBranches(owner, repoName, new GitHubRepository.DataCallback<List<Branch>>() {
            @Override
            public void onSuccess(List<Branch> data, boolean fromCache) {
                branches.clear();
                branches.addAll(data);
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void showBranchDialog() {
        if (branches.isEmpty()) return;
        String[] names = new String[branches.size()];
        for (int i = 0; i < branches.size(); i++) {
            names[i] = branches.get(i).getName();
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.repo_select_branch)
                .setItems(names, (d, which) -> {
                    currentBranch = names[which];
                    btnBranch.setText(currentBranch);
                    loadCommits(false);
                })
                .show();
    }

    private void loadCommits(boolean append) {
        if (!append) {
            currentPage = 1;
            swipeRefresh.setRefreshing(true);
        } else {
            currentPage++;
        }

        repository.fetchCommits(owner, repoName, currentBranch, authorFilter, currentPage,
                new GitHubRepository.DataCallback<List<Commit>>() {
                    @Override
                    public void onSuccess(List<Commit> data, boolean fromCache) {
                        swipeRefresh.setRefreshing(false);
                        adapter.submitList(data, append);
                        boolean empty = adapter.getItemCount() == 0;
                        emptyLayout.setVisibility(empty ? View.VISIBLE : View.GONE);
                        btnLoadMore.setVisibility(data != null && data.size() >= 25 ? View.VISIBLE : View.GONE);
                        if (fromCache) {
                            Toast.makeText(CommitHistoryActivity.this, R.string.error_offline, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onError(String message) {
                        swipeRefresh.setRefreshing(false);
                        emptyLayout.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
                        btnLoadMore.setVisibility(View.GONE);
                    }
                });
    }
}
