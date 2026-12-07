package com.gitpushmobile.ui.file;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.gitpushmobile.R;
import com.gitpushmobile.model.FileItem;
import com.gitpushmobile.ui.push.PushActivity;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;

/**
 * Multi-select file picker activity that can return selected files to PushActivity
 * or launch PushActivity directly with pre-selected repo/branch/path extras.
 */
public class FilePickerActivity extends AppCompatActivity implements FilesFragment.PickerCallback {

    public static final String EXTRA_RETURN_RESULT = "extra_return_result";
    public static final String EXTRA_SELECTED_FILES = "extra_selected_files";
    public static final String EXTRA_TARGET_REPO = "extra_target_repo";
    public static final String EXTRA_TARGET_BRANCH = "extra_target_branch";
    public static final String EXTRA_TARGET_PATH = "extra_target_path";

    private boolean returnResultOnly = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_file_picker);

        returnResultOnly = getIntent().getBooleanExtra(EXTRA_RETURN_RESULT, false);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_file_picker);
        toolbar.setNavigationOnClickListener(v -> finish());

        if (savedInstanceState == null) {
            FilesFragment fragment = FilesFragment.newPickerInstance();
            fragment.setPickerCallback(this);
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.file_picker_container, fragment)
                    .commit();
        } else {
            FilesFragment existing = (FilesFragment) getSupportFragmentManager()
                    .findFragmentById(R.id.file_picker_container);
            if (existing != null) {
                existing.setPickerCallback(this);
            }
        }
    }

    @Override
    public void onFilesPicked(ArrayList<FileItem> files) {
        if (returnResultOnly) {
            Intent res = new Intent();
            res.putParcelableArrayListExtra(EXTRA_SELECTED_FILES, files);
            setResult(RESULT_OK, res);
            finish();
        } else {
            Intent push = new Intent(this, PushActivity.class);
            push.putParcelableArrayListExtra(PushActivity.EXTRA_FILES, files);
            push.putExtra(PushActivity.EXTRA_REPO_FULL_NAME, getIntent().getStringExtra(EXTRA_TARGET_REPO));
            push.putExtra(PushActivity.EXTRA_BRANCH, getIntent().getStringExtra(EXTRA_TARGET_BRANCH));
            push.putExtra(PushActivity.EXTRA_TARGET_PATH, getIntent().getStringExtra(EXTRA_TARGET_PATH));
            startActivity(push);
            finish();
        }
    }
}
