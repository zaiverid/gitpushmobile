package com.gitpushmobile.ui.repo;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.gitpushmobile.R;
import com.gitpushmobile.model.Branch;
import com.gitpushmobile.model.FileContent;
import com.gitpushmobile.model.LanguageStat;
import com.gitpushmobile.network.GitHubRepository;
import com.gitpushmobile.stats.LanguageMapper;
import com.gitpushmobile.ui.adapters.RepoFileAdapter;
import com.gitpushmobile.ui.commit.CommitHistoryActivity;
import com.gitpushmobile.ui.file.FilePickerActivity;
import com.gitpushmobile.utils.DateFormatter;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import io.noties.markwon.Markwon;

public class RepoDetailActivity extends AppCompatActivity {

    public static final String EXTRA_OWNER = "extra_owner";
    public static final String EXTRA_REPO_NAME = "extra_repo_name";
    public static final String EXTRA_DEFAULT_BRANCH = "extra_default_branch";
    public static final String EXTRA_DESCRIPTION = "extra_description";

    private GitHubRepository repository;
    private String owner;
    private String repoName;
    private String currentBranch;
    private String currentPath = "";

    private MaterialButton btnBranchSelector;
    private TextView tvTreePath;
    private TextView tvTreeUp;
    private TextView tvReadme;
    private LinearLayout langsContainer;
    private View cardLanguages;
    private RepoFileAdapter fileAdapter;
    private Markwon markwon;

    private final List<Branch> branches = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_repo_detail);

        repository = GitHubRepository.getInstance(this);
        markwon = Markwon.create(this);

        owner = getIntent().getStringExtra(EXTRA_OWNER);
        repoName = getIntent().getStringExtra(EXTRA_REPO_NAME);
        currentBranch = getIntent().getStringExtra(EXTRA_DEFAULT_BRANCH);
        if (currentBranch == null || currentBranch.isEmpty()) {
            currentBranch = "main";
        }
        String description = getIntent().getStringExtra(EXTRA_DESCRIPTION);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_repo_detail);
        toolbar.setTitle(owner + "/" + repoName);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView tvDesc = findViewById(R.id.tv_repo_detail_desc);
        if (description != null && !description.trim().isEmpty()) {
            tvDesc.setText(description);
        } else {
            tvDesc.setVisibility(View.GONE);
        }

        btnBranchSelector = findViewById(R.id.btn_branch_selector);
        btnBranchSelector.setText(currentBranch);
        tvTreePath = findViewById(R.id.tv_repo_tree_path);
        tvTreeUp = findViewById(R.id.tv_repo_tree_up);
        tvReadme = findViewById(R.id.tv_repo_readme);
        langsContainer = findViewById(R.id.layout_repo_langs_container);
        cardLanguages = findViewById(R.id.card_repo_languages);

        RecyclerView rvFiles = findViewById(R.id.rv_repo_files);
        fileAdapter = new RepoFileAdapter(content -> {
            if (content.isDirectory()) {
                currentPath = content.getPath();
                loadDirectoryContents();
            } else {
                Toast.makeText(this, content.getPath(), Toast.LENGTH_SHORT).show();
            }
        });
        rvFiles.setLayoutManager(new LinearLayoutManager(this));
        rvFiles.setAdapter(fileAdapter);

        tvTreeUp.setOnClickListener(v -> {
            if (currentPath.contains("/")) {
                currentPath = currentPath.substring(0, currentPath.lastIndexOf('/'));
            } else {
                currentPath = "";
            }
            loadDirectoryContents();
        });

        btnBranchSelector.setOnClickListener(v -> showBranchSelector());

        findViewById(R.id.btn_commit_history).setOnClickListener(v -> {
            Intent intent = new Intent(this, CommitHistoryActivity.class);
            intent.putExtra(CommitHistoryActivity.EXTRA_OWNER, owner);
            intent.putExtra(CommitHistoryActivity.EXTRA_REPO_NAME, repoName);
            intent.putExtra(CommitHistoryActivity.EXTRA_BRANCH, currentBranch);
            startActivity(intent);
        });

        findViewById(R.id.btn_push_files_here).setOnClickListener(v -> {
            Intent picker = new Intent(this, FilePickerActivity.class);
            picker.putExtra(FilePickerActivity.EXTRA_TARGET_REPO, owner + "/" + repoName);
            picker.putExtra(FilePickerActivity.EXTRA_TARGET_BRANCH, currentBranch);
            picker.putExtra(FilePickerActivity.EXTRA_TARGET_PATH, currentPath);
            startActivity(picker);
        });

        loadBranches();
        loadLanguages();
        loadDirectoryContents();
        loadReadme();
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

    private void showBranchSelector() {
        if (branches.isEmpty()) {
            Toast.makeText(this, currentBranch, Toast.LENGTH_SHORT).show();
            return;
        }
        String[] names = new String[branches.size()];
        for (int i = 0; i < branches.size(); i++) {
            names[i] = branches.get(i).getName();
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.repo_select_branch)
                .setItems(names, (dialog, which) -> {
                    currentBranch = names[which];
                    btnBranchSelector.setText(currentBranch);
                    currentPath = "";
                    loadDirectoryContents();
                    loadReadme();
                })
                .show();
    }

    private void loadDirectoryContents() {
        tvTreePath.setText(currentPath.isEmpty() ? "/" : "/" + currentPath);
        tvTreeUp.setVisibility(currentPath.isEmpty() ? View.GONE : View.VISIBLE);
        repository.fetchDirectoryContents(owner, repoName, currentPath, currentBranch,
                new GitHubRepository.DataCallback<List<FileContent>>() {
                    @Override
                    public void onSuccess(List<FileContent> data, boolean fromCache) {
                        fileAdapter.submitList(data);
                    }

                    @Override
                    public void onError(String message) {
                        fileAdapter.submitList(new ArrayList<>());
                    }
                });
    }

    private void loadReadme() {
        repository.fetchReadme(owner, repoName, currentBranch, new GitHubRepository.DataCallback<FileContent>() {
            @Override
            public void onSuccess(FileContent data, boolean fromCache) {
                if (data != null && data.getContent() != null) {
                    try {
                        String cleanB64 = data.getContent().replace("\n", "").replace("\r", "");
                        byte[] decoded = Base64.decode(cleanB64, Base64.DEFAULT);
                        String md = new String(decoded, StandardCharsets.UTF_8);
                        markwon.setMarkdown(tvReadme, md);
                    } catch (Exception e) {
                        tvReadme.setText(R.string.repo_empty_readme);
                    }
                } else {
                    tvReadme.setText(R.string.repo_empty_readme);
                }
            }

            @Override
            public void onError(String message) {
                tvReadme.setText(R.string.repo_empty_readme);
            }
        });
    }

    private void loadLanguages() {
        repository.fetchRepoLanguages(owner, repoName, new GitHubRepository.DataCallback<List<LanguageStat>>() {
            @Override
            public void onSuccess(List<LanguageStat> data, boolean fromCache) {
                langsContainer.removeAllViews();
                if (data == null || data.isEmpty()) {
                    cardLanguages.setVisibility(View.GONE);
                    return;
                }
                cardLanguages.setVisibility(View.VISIBLE);
                LayoutInflater inflater = LayoutInflater.from(RepoDetailActivity.this);
                for (LanguageStat stat : data) {
                    View row = inflater.inflate(R.layout.item_language_stat, langsContainer, false);
                    TextView tvRank = row.findViewById(R.id.tv_lang_rank);
                    ImageView ivIcon = row.findViewById(R.id.iv_lang_icon);
                    TextView tvName = row.findViewById(R.id.tv_lang_name);
                    TextView tvPct = row.findViewById(R.id.tv_lang_percent);
                    ProgressBar bar = row.findViewById(R.id.progress_lang_bar);
                    row.findViewById(R.id.tv_lang_bytes).setVisibility(View.GONE);

                    tvRank.setText(getString(R.string.stats_rank_format, stat.getRank()));
                    ivIcon.setImageResource(LanguageMapper.getIconRes(stat.getLanguage()));
                    tvName.setText(stat.getLanguage());
                    tvPct.setText(DateFormatter.formatPercent(RepoDetailActivity.this, stat.getPercentage()) + "%");
                    int color = stat.getColorInt() != 0 ? stat.getColorInt()
                            : LanguageMapper.getColor(RepoDetailActivity.this, stat.getLanguage());
                    bar.setProgressTintList(ColorStateList.valueOf(color));
                    bar.setProgress((int) Math.round(stat.getPercentage() * 10));
                    langsContainer.addView(row);
                }
            }

            @Override
            public void onError(String message) {
                cardLanguages.setVisibility(View.GONE);
            }
        });
    }
}
