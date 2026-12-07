package com.gitpushmobile.ui.push;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.gitpushmobile.GitPushApplication;
import com.gitpushmobile.R;
import com.gitpushmobile.auth.TokenManager;
import com.gitpushmobile.model.Branch;
import com.gitpushmobile.model.FileItem;
import com.gitpushmobile.model.PushRequest;
import com.gitpushmobile.model.Repository;
import com.gitpushmobile.network.GitHubRepository;
import com.gitpushmobile.push.ConflictResolver;
import com.gitpushmobile.push.PushManager;
import com.gitpushmobile.push.PushQueue;
import com.gitpushmobile.push.PushValidator;
import com.gitpushmobile.ui.adapters.PushQueueAdapter;
import com.gitpushmobile.ui.file.FilePickerActivity;
import com.gitpushmobile.utils.NetworkUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Orchestrates selecting target repo, branch, path, commit message,
 * conflict resolution (overwrite/rename/skip), and real GitHub API push execution.
 */
public class PushActivity extends AppCompatActivity implements ConflictResolver {

    public static final String EXTRA_FILES = "extra_files";
    public static final String EXTRA_REPO_FULL_NAME = "extra_repo_full_name";
    public static final String EXTRA_BRANCH = "extra_branch";
    public static final String EXTRA_TARGET_PATH = "extra_target_path";

    private GitHubRepository repository;
    private PushManager pushManager;
    private final PushQueue pushQueue = new PushQueue();
    private final List<FileItem> selectedFiles = new ArrayList<>();
    private final List<Repository> cachedRepos = new ArrayList<>();
    private final List<String> branchNames = new ArrayList<>();

    private AutoCompleteTextView dropdownRepo;
    private AutoCompleteTextView dropdownBranch;
    private TextInputEditText etTargetPath;
    private TextInputEditText etCommitMessage;
    private TextView tvFilesHeader;
    private TextView tvOverallStatus;
    private MaterialButton btnCommitPush;
    private PushQueueAdapter queueAdapter;

    private final ActivityResultLauncher<Intent> addFilesLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    ArrayList<FileItem> more = result.getData()
                            .getParcelableArrayListExtra(FilePickerActivity.EXTRA_SELECTED_FILES);
                    if (more != null && !more.isEmpty()) {
                        selectedFiles.addAll(more);
                        rebuildQueueAndUi();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_push);

        repository = GitHubRepository.getInstance(this);
        pushManager = new PushManager(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_push);
        toolbar.setNavigationOnClickListener(v -> finish());

        dropdownRepo = findViewById(R.id.dropdown_target_repo);
        dropdownBranch = findViewById(R.id.dropdown_target_branch);
        etTargetPath = findViewById(R.id.et_target_path);
        etCommitMessage = findViewById(R.id.et_commit_message);
        tvFilesHeader = findViewById(R.id.tv_push_files_header);
        tvOverallStatus = findViewById(R.id.tv_push_overall_status);
        btnCommitPush = findViewById(R.id.btn_commit_and_push);

        RecyclerView rvPushFiles = findViewById(R.id.rv_push_files);
        queueAdapter = new PushQueueAdapter();
        rvPushFiles.setLayoutManager(new LinearLayoutManager(this));
        rvPushFiles.setAdapter(queueAdapter);

        ArrayList<FileItem> initialFiles = getIntent().getParcelableArrayListExtra(EXTRA_FILES);
        if (initialFiles != null) {
            selectedFiles.addAll(initialFiles);
        }

        String prePath = getIntent().getStringExtra(EXTRA_TARGET_PATH);
        if (prePath != null) {
            etTargetPath.setText(prePath);
        }

        findViewById(R.id.btn_push_add_files).setOnClickListener(v -> {
            Intent picker = new Intent(this, FilePickerActivity.class);
            picker.putExtra(FilePickerActivity.EXTRA_RETURN_RESULT, true);
            addFilesLauncher.launch(picker);
        });

        btnCommitPush.setOnClickListener(v -> startPush());

        rebuildQueueAndUi();
        setupRepoDropdown();
    }

    private void rebuildQueueAndUi() {
        String dir = etTargetPath.getText() != null ? etTargetPath.getText().toString() : "";
        pushQueue.setFiles(selectedFiles, dir);
        queueAdapter.submitList(pushQueue.getRequests());
        tvFilesHeader.setText(getString(R.string.push_label_files_preview, selectedFiles.size()));

        if (etCommitMessage.getText() == null || etCommitMessage.getText().toString().trim().isEmpty()) {
            if (selectedFiles.size() == 1) {
                etCommitMessage.setText(getString(R.string.push_default_commit_single, selectedFiles.get(0).getName()));
            } else if (selectedFiles.size() > 1) {
                etCommitMessage.setText(getString(R.string.push_default_commit_multi, selectedFiles.size()));
            }
        }
    }

    private void setupRepoDropdown() {
        String preRepo = getIntent().getStringExtra(EXTRA_REPO_FULL_NAME);
        String preBranch = getIntent().getStringExtra(EXTRA_BRANCH);

        repository.observeAllRepos().observe(this, repos -> {
            cachedRepos.clear();
            if (repos != null) {
                cachedRepos.addAll(repos);
            }
            List<String> repoNames = new ArrayList<>();
            for (Repository r : cachedRepos) {
                repoNames.add(r.getFullName());
            }
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    this, android.R.layout.simple_dropdown_item_1line, repoNames);
            dropdownRepo.setAdapter(adapter);

            if (preRepo != null && repoNames.contains(preRepo)) {
                dropdownRepo.setText(preRepo, false);
                loadBranchesForRepo(preRepo, preBranch);
            } else if (!repoNames.isEmpty() && dropdownRepo.getText().toString().isEmpty()) {
                dropdownRepo.setText(repoNames.get(0), false);
                loadBranchesForRepo(repoNames.get(0), cachedRepos.get(0).getDefaultBranch());
            }
        });

        dropdownRepo.setOnItemClickListener((parent, view, position, id) -> {
            String selected = (String) parent.getItemAtPosition(position);
            String defaultBr = "main";
            for (Repository r : cachedRepos) {
                if (selected.equals(r.getFullName())) {
                    defaultBr = r.getDefaultBranch();
                    break;
                }
            }
            loadBranchesForRepo(selected, defaultBr);
        });
    }

    private void loadBranchesForRepo(String fullName, String preferredBranch) {
        if (fullName == null || !fullName.contains("/")) return;
        String[] parts = fullName.split("/", 2);
        String fallback = preferredBranch != null && !preferredBranch.isEmpty() ? preferredBranch : "main";
        dropdownBranch.setText(fallback, false);

        repository.fetchBranches(parts[0], parts[1], new GitHubRepository.DataCallback<List<Branch>>() {
            @Override
            public void onSuccess(List<Branch> data, boolean fromCache) {
                branchNames.clear();
                for (Branch b : data) {
                    branchNames.add(b.getName());
                }
                ArrayAdapter<String> brAdapter = new ArrayAdapter<>(
                        PushActivity.this, android.R.layout.simple_dropdown_item_1line, branchNames);
                dropdownBranch.setAdapter(brAdapter);
                if (branchNames.contains(fallback)) {
                    dropdownBranch.setText(fallback, false);
                } else if (!branchNames.isEmpty()) {
                    dropdownBranch.setText(branchNames.get(0), false);
                }
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void startPush() {
        if (!NetworkUtils.isOnline(this)) {
            Toast.makeText(this, R.string.error_offline_action, Toast.LENGTH_LONG).show();
            return;
        }
        String repoFull = dropdownRepo.getText() != null ? dropdownRepo.getText().toString().trim() : "";
        String branch = dropdownBranch.getText() != null ? dropdownBranch.getText().toString().trim() : "";
        String targetDir = etTargetPath.getText() != null ? etTargetPath.getText().toString().trim() : "";
        String commitMsg = etCommitMessage.getText() != null ? etCommitMessage.getText().toString().trim() : "";

        pushQueue.updateTargetDirectory(targetDir);
        queueAdapter.notifyDataSetChanged();

        PushValidator.ValidationResult validation =
                PushValidator.validate(repoFull, branch, commitMsg, selectedFiles);
        if (!validation.valid) {
            switch (validation.errorType) {
                case "NO_REPO":
                    Toast.makeText(this, R.string.error_select_repo, Toast.LENGTH_SHORT).show();
                    break;
                case "EMPTY_MESSAGE":
                    Toast.makeText(this, R.string.error_empty_commit_message, Toast.LENGTH_SHORT).show();
                    break;
                case "NO_FILES":
                    Toast.makeText(this, R.string.error_no_files_selected, Toast.LENGTH_SHORT).show();
                    break;
                case "FILE_TOO_LARGE":
                    Toast.makeText(this,
                            getString(R.string.error_file_too_large, validation.offendingFile),
                            Toast.LENGTH_LONG).show();
                    break;
            }
            return;
        }

        String[] parts = repoFull.split("/", 2);
        btnCommitPush.setEnabled(false);
        tvOverallStatus.setVisibility(View.VISIBLE);
        tvOverallStatus.setText(R.string.push_checking_conflict);

        pushManager.executeQueue(
                parts[0],
                parts[1],
                branch,
                commitMsg,
                pushQueue,
                this,
                new PushManager.PushListener() {
                    @Override
                    public void onItemStarted(int index, int total, PushRequest request) {
                        tvOverallStatus.setText(getString(
                                R.string.push_in_progress, index + 1, total, request.getTargetFileName()));
                        queueAdapter.notifyItemChanged(index);
                    }

                    @Override
                    public void onItemProgress(int index, int total, PushRequest request, int percent) {
                        queueAdapter.notifyItemChanged(index);
                    }

                    @Override
                    public void onItemFinished(int index, int total, PushRequest request) {
                        queueAdapter.notifyItemChanged(index);
                    }

                    @Override
                    public void onAllFinished(int successCount, int skippedCount, int failedCount, String lastCommitUrl) {
                        btnCommitPush.setEnabled(true);
                        if (failedCount == 0 && successCount > 0) {
                            String msg = getString(R.string.push_success_message, successCount, repoFull);
                            tvOverallStatus.setText(msg);
                            showSuccessSnackbar(msg, lastCommitUrl);
                            sendPushNotification(msg, lastCommitUrl);
                        } else if (failedCount > 0) {
                            String msg = getString(R.string.push_partial_message, successCount, skippedCount, failedCount);
                            tvOverallStatus.setText(msg);
                            Snackbar.make(findViewById(android.R.id.content), msg, Snackbar.LENGTH_LONG)
                                    .setAction(R.string.push_retry, v -> startPush())
                                    .show();
                        } else {
                            tvOverallStatus.setText(getString(
                                    R.string.push_partial_message, successCount, skippedCount, failedCount));
                        }
                    }
                }
        );
    }

    private void showSuccessSnackbar(String msg, String commitUrl) {
        Snackbar snackbar = Snackbar.make(findViewById(android.R.id.content), msg, Snackbar.LENGTH_LONG);
        if (commitUrl != null && !commitUrl.isEmpty()) {
            snackbar.setAction(R.string.push_view_commit, v -> {
                Intent browser = new Intent(Intent.ACTION_VIEW, Uri.parse(commitUrl));
                startActivity(browser);
            });
        }
        snackbar.show();
    }

    private void sendPushNotification(String message, String commitUrl) {
        if (!TokenManager.getInstance(this).isNotificationsEnabled()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Intent openIntent = commitUrl != null
                ? new Intent(Intent.ACTION_VIEW, Uri.parse(commitUrl))
                : new Intent(this, PushActivity.class);
        PendingIntent pi = PendingIntent.getActivity(
                this, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, GitPushApplication.CHANNEL_PUSH_STATUS)
                .setSmallIcon(R.drawable.ic_action_push)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(message)
                .setAutoCancel(true)
                .setContentIntent(pi);

        NotificationManagerCompat.from(this).notify((int) System.currentTimeMillis(), builder.build());
    }

    /**
     * Bridges background PushManager thread with Main-thread interactive conflict dialog
     * offering Overwrite, Rename, and Skip.
     */
    @Override
    public Resolution resolveConflict(PushRequest request, String branch) {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Resolution> result = new AtomicReference<>(
                new Resolution(Action.SKIP, null, false));

        runOnUiThread(() -> {
            int pad = (int) (20 * getResources().getDisplayMetrics().density);
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(pad, pad / 2, pad, 0);

            CheckBox cbApplyAll = new CheckBox(this);
            cbApplyAll.setText(R.string.conflict_apply_all);
            layout.addView(cbApplyAll);

            new AlertDialog.Builder(this)
                    .setTitle(R.string.conflict_title)
                    .setMessage(getString(R.string.conflict_message,
                            request.getTargetFileName(), request.getFullRepoPath(), branch))
                    .setView(layout)
                    .setCancelable(false)
                    .setPositiveButton(R.string.conflict_overwrite, (d, w) -> {
                        result.set(new Resolution(Action.OVERWRITE, null, cbApplyAll.isChecked()));
                        latch.countDown();
                    })
                    .setNeutralButton(R.string.conflict_rename, (d, w) ->
                            showRenameDialog(request.getTargetFileName(), result, latch))
                    .setNegativeButton(R.string.conflict_skip, (d, w) -> {
                        result.set(new Resolution(Action.SKIP, null, cbApplyAll.isChecked()));
                        latch.countDown();
                    })
                    .show();
        });

        try {
            latch.await();
        } catch (InterruptedException ignored) {
        }
        return result.get();
    }

    private void showRenameDialog(
            String originalName,
            AtomicReference<Resolution> result,
            CountDownLatch latch) {

        EditText etRename = new EditText(this);
        String suggested = suggestRenamedFile(originalName);
        etRename.setText(suggested);
        etRename.setSingleLine(true);

        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(etRename);

        new AlertDialog.Builder(this)
                .setTitle(R.string.conflict_rename_title)
                .setView(box)
                .setCancelable(false)
                .setPositiveButton(R.string.btn_continue, (d, w) -> {
                    String newName = etRename.getText().toString().trim();
                    if (newName.isEmpty()) newName = suggested;
                    result.set(new Resolution(Action.RENAME, newName, false));
                    latch.countDown();
                })
                .setNegativeButton(R.string.conflict_skip, (d, w) -> {
                    result.set(new Resolution(Action.SKIP, null, false));
                    latch.countDown();
                })
                .show();
    }

    private String suggestRenamedFile(String name) {
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            return name.substring(0, dot) + "_copy" + name.substring(dot);
        }
        return name + "_copy";
    }
}
