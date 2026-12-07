package com.gitpushmobile.ui.commit;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.gitpushmobile.R;
import com.gitpushmobile.model.Commit;
import com.gitpushmobile.network.GitHubRepository;
import com.gitpushmobile.ui.adapters.ChangedFileAdapter;
import com.gitpushmobile.utils.DateFormatter;
import com.google.android.material.appbar.MaterialToolbar;

public class CommitDetailActivity extends AppCompatActivity {

    public static final String EXTRA_OWNER = "extra_owner";
    public static final String EXTRA_REPO_NAME = "extra_repo_name";
    public static final String EXTRA_SHA = "extra_sha";

    private ChangedFileAdapter adapter;
    private ProgressBar progressBar;
    private TextView tvMessage;
    private TextView tvAuthor;
    private TextView tvDate;
    private TextView tvSha;
    private TextView tvStats;
    private ImageView ivAvatar;
    private String htmlUrl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_commit_detail);

        String owner = getIntent().getStringExtra(EXTRA_OWNER);
        String repo = getIntent().getStringExtra(EXTRA_REPO_NAME);
        String sha = getIntent().getStringExtra(EXTRA_SHA);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_commit_detail);
        toolbar.setNavigationOnClickListener(v -> finish());

        progressBar = findViewById(R.id.progress_commit_detail);
        tvMessage = findViewById(R.id.tv_detail_commit_message);
        tvAuthor = findViewById(R.id.tv_detail_commit_author);
        tvDate = findViewById(R.id.tv_detail_commit_date);
        tvSha = findViewById(R.id.tv_detail_commit_sha);
        tvStats = findViewById(R.id.tv_detail_commit_stats);
        ivAvatar = findViewById(R.id.iv_detail_commit_avatar);

        RecyclerView rvChanged = findViewById(R.id.rv_changed_files);
        adapter = new ChangedFileAdapter();
        rvChanged.setLayoutManager(new LinearLayoutManager(this));
        rvChanged.setAdapter(adapter);

        findViewById(R.id.btn_copy_sha).setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && sha != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Commit SHA", sha));
                Toast.makeText(this, R.string.commit_sha_copied, Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_open_commit_github).setOnClickListener(v -> {
            if (htmlUrl != null && !htmlUrl.isEmpty()) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(htmlUrl)));
            }
        });

        GitHubRepository.getInstance(this).fetchCommitDetail(owner, repo, sha,
                new GitHubRepository.DataCallback<Commit>() {
                    @Override
                    public void onSuccess(Commit detail, boolean fromCache) {
                        progressBar.setVisibility(View.GONE);
                        bindDetail(detail);
                    }

                    @Override
                    public void onError(String message) {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(CommitDetailActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void bindDetail(Commit commit) {
        if (commit == null) return;
        htmlUrl = commit.getHtmlUrl();
        tvMessage.setText(commit.getMessage());
        tvAuthor.setText(commit.getAuthorName() + " (@" + commit.getAuthorLogin() + ")");
        tvDate.setText(DateFormatter.formatDateTime(this, commit.getCommitDate()));
        tvSha.setText(commit.getSha());

        if (commit.getAuthorAvatarUrl() != null && !commit.getAuthorAvatarUrl().isEmpty()) {
            Glide.with(this).load(commit.getAuthorAvatarUrl()).circleCrop()
                    .placeholder(R.drawable.ic_nav_profile).into(ivAvatar);
        }

        int fileCount = commit.getFiles() != null ? commit.getFiles().size() : 0;
        if (commit.getStats() != null) {
            tvStats.setText(getString(R.string.commit_stats_format,
                    commit.getStats().getAdditions(),
                    commit.getStats().getDeletions(),
                    fileCount));
        } else {
            tvStats.setVisibility(View.GONE);
        }

        adapter.submitList(commit.getFiles());
    }
}
