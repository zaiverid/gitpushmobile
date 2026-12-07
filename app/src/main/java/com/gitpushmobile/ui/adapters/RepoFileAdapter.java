package com.gitpushmobile.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.gitpushmobile.R;
import com.gitpushmobile.file.FileSizeFormatter;
import com.gitpushmobile.file.FileTypeDetector;
import com.gitpushmobile.model.FileContent;
import com.gitpushmobile.model.FileItem;
import com.gitpushmobile.utils.LocaleHelper;

import java.util.ArrayList;
import java.util.List;

public class RepoFileAdapter extends RecyclerView.Adapter<RepoFileAdapter.ViewHolder> {

    public interface OnRepoFileClickListener {
        void onRepoFileClick(FileContent content);
    }

    private final List<FileContent> items = new ArrayList<>();
    private final OnRepoFileClickListener listener;

    public RepoFileAdapter(OnRepoFileClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<FileContent> contents) {
        items.clear();
        if (contents != null) {
            items.addAll(contents);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_repo_file, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivIcon;
        private final TextView tvName;
        private final TextView tvSize;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_repo_file_icon);
            tvName = itemView.findViewById(R.id.tv_repo_file_name);
            tvSize = itemView.findViewById(R.id.tv_repo_file_size);
        }

        void bind(FileContent content) {
            tvName.setText(content.getName());
            if (content.isDirectory()) {
                ivIcon.setImageResource(R.drawable.ic_file_folder);
                tvSize.setText("");
            } else {
                String ext = FileTypeDetector.getExtension(content.getName());
                FileItem.Category cat = FileTypeDetector.detectCategory(content.getName());
                FileItem dummy = new FileItem(content.getName(), content.getPath(), null,
                        content.getSize(), 0L, false, ext, cat, true);
                ivIcon.setImageResource(FileTypeDetector.getFileIconRes(dummy));
                tvSize.setText(FileSizeFormatter.format(content.getSize(),
                        LocaleHelper.getActiveLocale(itemView.getContext())));
            }
            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onRepoFileClick(content);
            });
        }
    }
}
