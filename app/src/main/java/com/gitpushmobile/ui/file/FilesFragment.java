package com.gitpushmobile.ui.file;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.gitpushmobile.R;
import com.gitpushmobile.file.FileManager;
import com.gitpushmobile.file.FileSizeFormatter;
import com.gitpushmobile.file.PermissionHelper;
import com.gitpushmobile.model.FileItem;
import com.gitpushmobile.ui.adapters.FileItemAdapter;
import com.gitpushmobile.ui.push.PushActivity;
import com.gitpushmobile.utils.DateFormatter;
import com.gitpushmobile.utils.LocaleHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Full-featured File Manager Fragment supporting internal/external browsing,
 * SAF System Picker, sorting, type filtering, file preview, and multi-select push.
 */
public class FilesFragment extends Fragment implements FileItemAdapter.FileInteractionListener {

    public static final String ARG_PICKER_MODE = "picker_mode";
    public static final String ARG_TARGET_OWNER = "target_owner";
    public static final String ARG_TARGET_REPO = "target_repo";
    public static final String ARG_TARGET_BRANCH = "target_branch";
    public static final String ARG_TARGET_PATH = "target_path";

    public interface PickerCallback {
        void onFilesPicked(ArrayList<FileItem> files);
    }

    private boolean pickerMode = false;
    private PickerCallback pickerCallback;

    private RecyclerView rvFiles;
    private View emptyLayout;
    private View cardPermission;
    private View cardSelectionBar;
    private TextView tvCurrentPath;
    private TextView tvSelectedCount;
    private MaterialButton btnPushSelected;
    private MaterialButton btnSwitchStorage;
    private ImageButton btnViewToggle;

    private FileItemAdapter adapter;
    private List<File> storageRoots = new ArrayList<>();
    private int currentRootIndex = 0;
    private File currentDirectory;
    private FileManager.SortOrder sortOrder = FileManager.SortOrder.NAME;
    private FileItem.Category categoryFilter = FileItem.Category.ALL;
    private String searchQuery = "";
    private boolean gridMode = false;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                refreshPermissionAndLoad();
            });

    private final ActivityResultLauncher<String[]> safPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), uris -> {
                if (uris == null || uris.isEmpty()) return;
                ArrayList<FileItem> picked = new ArrayList<>();
                for (Uri uri : uris) {
                    try {
                        requireContext().getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Exception ignored) {
                    }
                    picked.add(FileManager.fromContentUri(requireContext(), uri));
                }
                proceedWithFiles(picked);
            });

    public static FilesFragment newPickerInstance() {
        FilesFragment fragment = new FilesFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_PICKER_MODE, true);
        fragment.setArguments(args);
        return fragment;
    }

    public void setPickerCallback(PickerCallback callback) {
        this.pickerCallback = callback;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            pickerMode = getArguments().getBoolean(ARG_PICKER_MODE, false);
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_files, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvFiles = view.findViewById(R.id.rv_files);
        emptyLayout = view.findViewById(R.id.layout_files_empty);
        cardPermission = view.findViewById(R.id.card_storage_permission);
        cardSelectionBar = view.findViewById(R.id.card_selection_bar);
        tvCurrentPath = view.findViewById(R.id.tv_current_path);
        tvSelectedCount = view.findViewById(R.id.tv_selected_count);
        btnPushSelected = view.findViewById(R.id.btn_push_selected_files);
        btnSwitchStorage = view.findViewById(R.id.btn_switch_storage);
        btnViewToggle = view.findViewById(R.id.btn_files_view_toggle);

        adapter = new FileItemAdapter(this);
        rvFiles.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvFiles.setAdapter(adapter);

        storageRoots = FileManager.getStorageRoots(requireContext());
        if (!storageRoots.isEmpty()) {
            currentDirectory = storageRoots.get(0);
        } else {
            currentDirectory = FileManager.getInternalRoot();
        }
        updateStorageSwitcherLabel();

        view.findViewById(R.id.btn_system_picker).setOnClickListener(v ->
                safPickerLauncher.launch(new String[]{"*/*"}));

        view.findViewById(R.id.btn_grant_storage_permission).setOnClickListener(v ->
                permissionLauncher.launch(PermissionHelper.getRequiredStoragePermissions()));

        view.findViewById(R.id.btn_folder_up).setOnClickListener(v -> navigateUp());

        btnSwitchStorage.setOnClickListener(v -> {
            if (storageRoots.size() > 1) {
                currentRootIndex = (currentRootIndex + 1) % storageRoots.size();
                currentDirectory = storageRoots.get(currentRootIndex);
                updateStorageSwitcherLabel();
                loadCurrentDirectory();
            }
        });

        view.findViewById(R.id.btn_files_sort).setOnClickListener(this::showSortMenu);

        btnViewToggle.setOnClickListener(v -> {
            gridMode = !gridMode;
            adapter.setGridMode(gridMode);
            rvFiles.setLayoutManager(gridMode
                    ? new GridLayoutManager(requireContext(), 2)
                    : new LinearLayoutManager(requireContext()));
            btnViewToggle.setImageResource(gridMode ? R.drawable.ic_list : R.drawable.ic_grid);
        });

        EditText etSearch = view.findViewById(R.id.et_search_files);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString() : "";
                loadCurrentDirectory();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        ChipGroup filterGroup = view.findViewById(R.id.chip_group_file_filter);
        filterGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chip_filter_code)) {
                categoryFilter = FileItem.Category.CODE;
            } else if (checkedIds.contains(R.id.chip_filter_text)) {
                categoryFilter = FileItem.Category.TEXT;
            } else if (checkedIds.contains(R.id.chip_filter_image)) {
                categoryFilter = FileItem.Category.IMAGE;
            } else if (checkedIds.contains(R.id.chip_filter_other)) {
                categoryFilter = FileItem.Category.OTHER;
            } else {
                categoryFilter = FileItem.Category.ALL;
            }
            loadCurrentDirectory();
        });

        view.findViewById(R.id.btn_clear_file_selection).setOnClickListener(v -> adapter.clearSelection());

        btnPushSelected.setOnClickListener(v -> {
            ArrayList<FileItem> selected = adapter.getSelectedFiles();
            if (selected.isEmpty()) {
                Toast.makeText(requireContext(), R.string.error_no_files_selected, Toast.LENGTH_SHORT).show();
                return;
            }
            proceedWithFiles(selected);
        });

        refreshPermissionAndLoad();
    }

    private void proceedWithFiles(ArrayList<FileItem> files) {
        if (pickerMode && pickerCallback != null) {
            pickerCallback.onFilesPicked(files);
            return;
        }
        Intent intent = new Intent(requireContext(), PushActivity.class);
        intent.putParcelableArrayListExtra(PushActivity.EXTRA_FILES, files);
        if (getArguments() != null) {
            intent.putExtra(PushActivity.EXTRA_REPO_FULL_NAME, getArguments().getString(ARG_TARGET_REPO));
            intent.putExtra(PushActivity.EXTRA_BRANCH, getArguments().getString(ARG_TARGET_BRANCH));
            intent.putExtra(PushActivity.EXTRA_TARGET_PATH, getArguments().getString(ARG_TARGET_PATH));
        }
        startActivity(intent);
    }

    private void refreshPermissionAndLoad() {
        boolean granted = PermissionHelper.hasStoragePermissions(requireContext());
        cardPermission.setVisibility(granted ? View.GONE : View.VISIBLE);
        loadCurrentDirectory();
    }

    private void updateStorageSwitcherLabel() {
        btnSwitchStorage.setVisibility(storageRoots.size() > 1 ? View.VISIBLE : View.GONE);
        btnSwitchStorage.setText(currentRootIndex == 0
                ? R.string.storage_internal
                : R.string.storage_external);
    }

    private void loadCurrentDirectory() {
        if (currentDirectory == null) return;
        tvCurrentPath.setText(currentDirectory.getAbsolutePath());
        List<FileItem> items = FileManager.listDirectory(
                currentDirectory, sortOrder, categoryFilter, searchQuery);
        adapter.submitList(items);
        boolean empty = items.isEmpty();
        emptyLayout.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvFiles.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void navigateUp() {
        if (currentDirectory == null) return;
        File parent = currentDirectory.getParentFile();
        File root = !storageRoots.isEmpty() ? storageRoots.get(currentRootIndex) : FileManager.getInternalRoot();
        if (parent != null && parent.canRead() && currentDirectory.getAbsolutePath().length() > root.getAbsolutePath().length()) {
            currentDirectory = parent;
            loadCurrentDirectory();
        }
    }

    private void showSortMenu(View anchor) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenu().add(0, 0, 0, R.string.sort_by_name);
        menu.getMenu().add(0, 1, 1, R.string.sort_by_date);
        menu.getMenu().add(0, 2, 2, R.string.sort_by_size);
        menu.getMenu().add(0, 3, 3, R.string.sort_by_type);
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    sortOrder = FileManager.SortOrder.DATE;
                    break;
                case 2:
                    sortOrder = FileManager.SortOrder.SIZE;
                    break;
                case 3:
                    sortOrder = FileManager.SortOrder.TYPE;
                    break;
                case 0:
                default:
                    sortOrder = FileManager.SortOrder.NAME;
                    break;
            }
            loadCurrentDirectory();
            return true;
        });
        menu.show();
    }

    @Override
    public void onFolderClicked(FileItem folder) {
        File next = new File(folder.getPath());
        if (next.exists() && next.canRead()) {
            currentDirectory = next;
            loadCurrentDirectory();
        } else {
            Toast.makeText(requireContext(),
                    getString(R.string.error_file_unreadable, folder.getName()), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onFilePreviewClicked(FileItem file) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_file_preview, null);
        ImageView ivImage = dialogView.findViewById(R.id.iv_preview_image);
        View scrollText = dialogView.findViewById(R.id.scroll_preview_text);
        TextView tvText = dialogView.findViewById(R.id.tv_preview_text);
        TextView tvNotice = dialogView.findViewById(R.id.tv_preview_notice);

        if (file.getCategory() == FileItem.Category.IMAGE) {
            ivImage.setVisibility(View.VISIBLE);
            Object source = file.getUri() != null ? file.getUri() : new File(file.getPath());
            Glide.with(this).load(source).into(ivImage);
        } else if (file.isBinary()) {
            tvNotice.setVisibility(View.VISIBLE);
            tvNotice.setText(R.string.file_preview_binary);
        } else if (file.getSize() > 512 * 1024) {
            tvNotice.setVisibility(View.VISIBLE);
            tvNotice.setText(R.string.file_preview_too_large);
        } else {
            try {
                String content = FileManager.readTextPreview(requireContext(), file, 65536);
                scrollText.setVisibility(View.VISIBLE);
                tvText.setText(content);
            } catch (Exception e) {
                tvNotice.setVisibility(View.VISIBLE);
                tvNotice.setText(getString(R.string.error_file_unreadable, file.getName()));
            }
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(file.getName())
                .setView(dialogView)
                .setPositiveButton(R.string.btn_continue, null)
                .show();
    }

    @Override
    public void onFileInfoClicked(FileItem file) {
        String sizeStr = FileSizeFormatter.format(file.getSize(), LocaleHelper.getActiveLocale(requireContext()));
        String modStr = DateFormatter.formatDateTime(requireContext(), file.getLastModified());
        String msg = getString(R.string.file_info_name) + ": " + file.getName() + "\n\n"
                + getString(R.string.file_info_path) + ": " + file.getPath() + "\n\n"
                + getString(R.string.file_info_size) + ": " + sizeStr + "\n\n"
                + getString(R.string.file_info_modified) + ": " + modStr + "\n\n"
                + getString(R.string.file_info_type) + ": " + file.getCategory().name();

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.file_info_title)
                .setMessage(msg)
                .setPositiveButton(R.string.btn_continue, null)
                .show();
    }

    @Override
    public void onSelectionChanged(int selectedCount) {
        cardSelectionBar.setVisibility(selectedCount > 0 ? View.VISIBLE : View.GONE);
        tvSelectedCount.setText(getString(R.string.files_selected_count, selectedCount));
        if (pickerMode) {
            btnPushSelected.setText(getString(R.string.btn_confirm_selection, selectedCount));
        } else {
            btnPushSelected.setText(getString(R.string.btn_push_selected, selectedCount));
        }
    }
}
