package com.gitpushmobile.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.gitpushmobile.R;
import com.gitpushmobile.file.FileSizeFormatter;
import com.gitpushmobile.file.FileTypeDetector;
import com.gitpushmobile.model.FileItem;
import com.gitpushmobile.utils.DateFormatter;
import com.gitpushmobile.utils.LocaleHelper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FileItemAdapter extends RecyclerView.Adapter<FileItemAdapter.FileViewHolder> {

    public interface FileInteractionListener {
        void onFolderClicked(FileItem folder);
        void onFilePreviewClicked(FileItem file);
        void onFileInfoClicked(FileItem file);
        void onSelectionChanged(int selectedCount);
    }

    private final List<FileItem> items = new ArrayList<>();
    private final Set<String> selectedKeys = new HashSet<>();
    private final List<FileItem> selectedOrdered = new ArrayList<>();
    private final FileInteractionListener listener;
    private boolean gridMode = false;

    public FileItemAdapter(FileInteractionListener listener) {
        this.listener = listener;
    }

    public void setGridMode(boolean gridMode) {
        this.gridMode = gridMode;
        notifyDataSetChanged();
    }

    public boolean isGridMode() {
        return gridMode;
    }

    public void submitList(List<FileItem> files) {
        items.clear();
        if (files != null) {
            for (FileItem item : files) {
                item.setSelected(selectedKeys.contains(item.getUniqueKey()));
                items.add(item);
            }
        }
        notifyDataSetChanged();
    }

    public void clearSelection() {
        selectedKeys.clear();
        selectedOrdered.clear();
        for (FileItem item : items) {
            item.setSelected(false);
        }
        notifyDataSetChanged();
        if (listener != null) {
            listener.onSelectionChanged(0);
        }
    }

    public ArrayList<FileItem> getSelectedFiles() {
        return new ArrayList<>(selectedOrdered);
    }

    public int getSelectedCount() {
        return selectedOrdered.size();
    }

    private void toggleSelection(FileItem item) {
        if (item.isDirectory()) return;
        String key = item.getUniqueKey();
        if (selectedKeys.contains(key)) {
            selectedKeys.remove(key);
            item.setSelected(false);
            for (int i = selectedOrdered.size() - 1; i >= 0; i--) {
                if (selectedOrdered.get(i).getUniqueKey().equals(key)) {
                    selectedOrdered.remove(i);
                }
            }
        } else {
            selectedKeys.add(key);
            item.setSelected(true);
            selectedOrdered.add(item);
        }
        if (listener != null) {
            listener.onSelectionChanged(selectedOrdered.size());
        }
    }

    @Override
    public int getItemViewType(int position) {
        return gridMode ? 1 : 0;
    }

    @NonNull
    @Override
    public FileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == 1 ? R.layout.item_file_grid : R.layout.item_file_item;
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new FileViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FileViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class FileViewHolder extends RecyclerView.ViewHolder {
        private final CheckBox checkBox;
        private final ImageView ivIcon;
        private final TextView tvName;
        private final TextView tvMeta;
        private final ImageButton btnInfo;

        FileViewHolder(@NonNull View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.cb_file_select);
            ivIcon = itemView.findViewById(R.id.iv_file_icon);
            tvName = itemView.findViewById(R.id.tv_file_name);
            tvMeta = itemView.findViewById(R.id.tv_file_meta);
            btnInfo = itemView.findViewById(R.id.btn_file_info);
        }

        void bind(FileItem item) {
            Context ctx = itemView.getContext();
            tvName.setText(item.getName());
            ivIcon.setImageResource(FileTypeDetector.getFileIconRes(item));

            if (item.isDirectory()) {
                checkBox.setVisibility(View.INVISIBLE);
                tvMeta.setText(DateFormatter.formatDateTime(ctx, item.getLastModified()));
                if (btnInfo != null) btnInfo.setVisibility(View.GONE);
            } else {
                checkBox.setVisibility(View.VISIBLE);
                checkBox.setOnCheckedChangeListener(null);
                checkBox.setChecked(selectedKeys.contains(item.getUniqueKey()));
                checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> toggleSelection(item));

                String sizeStr = FileSizeFormatter.format(item.getSize(), LocaleHelper.getActiveLocale(ctx));
                tvMeta.setText(sizeStr + " • " + DateFormatter.formatDateTime(ctx, item.getLastModified()));
                if (btnInfo != null) {
                    btnInfo.setVisibility(View.VISIBLE);
                    btnInfo.setOnClickListener(v -> {
                        if (listener != null) listener.onFileInfoClicked(item);
                    });
                }
            }

            itemView.setOnClickListener(v -> {
                if (item.isDirectory()) {
                    if (listener != null) listener.onFolderClicked(item);
                } else {
                    if (listener != null) listener.onFilePreviewClicked(item);
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (!item.isDirectory()) {
                    toggleSelection(item);
                    notifyItemChanged(getBindingAdapterPosition());
                    return true;
                }
                return false;
            });
        }
    }
}
