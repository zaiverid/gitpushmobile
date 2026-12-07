package com.gitpushmobile.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.gitpushmobile.R;
import com.gitpushmobile.file.FileSizeFormatter;
import com.gitpushmobile.file.FileTypeDetector;
import com.gitpushmobile.model.PushRequest;
import com.gitpushmobile.push.PushValidator;
import com.gitpushmobile.utils.LocaleHelper;

import java.util.ArrayList;
import java.util.List;

public class PushQueueAdapter extends RecyclerView.Adapter<PushQueueAdapter.ViewHolder> {

    private final List<PushRequest> items = new ArrayList<>();

    public void submitList(List<PushRequest> requests) {
        items.clear();
        if (requests != null) {
            items.addAll(requests);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_push_file, parent, false);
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

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivIcon;
        private final TextView tvName;
        private final TextView tvTargetPath;
        private final TextView tvModeBadge;
        private final ProgressBar progressBar;
        private final TextView tvStatus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_push_file_icon);
            tvName = itemView.findViewById(R.id.tv_push_file_name);
            tvTargetPath = itemView.findViewById(R.id.tv_push_target_path);
            tvModeBadge = itemView.findViewById(R.id.tv_push_mode_badge);
            progressBar = itemView.findViewById(R.id.progress_push_file);
            tvStatus = itemView.findViewById(R.id.tv_push_status);
        }

        void bind(PushRequest req) {
            Context ctx = itemView.getContext();
            ivIcon.setImageResource(FileTypeDetector.getFileIconRes(req.getFileItem()));
            tvName.setText(req.getTargetFileName());
            String sizeStr = FileSizeFormatter.format(req.getFileItem().getSize(), LocaleHelper.getActiveLocale(ctx));
            tvTargetPath.setText(req.getFullRepoPath() + " • " + sizeStr);

            if (PushValidator.requiresChunkedUpload(req.getFileItem())) {
                tvModeBadge.setText(R.string.push_chunked_badge);
            } else if (req.getFileItem().isBinary()) {
                tvModeBadge.setText(R.string.push_binary_badge);
            } else {
                tvModeBadge.setText(R.string.push_text_badge);
            }

            progressBar.setProgress(req.getProgressPercent());
            switch (req.getStatus()) {
                case SUCCESS:
                    tvStatus.setText("✓ " + (req.getCommitSha() != null
                            ? req.getCommitSha().substring(0, Math.min(7, req.getCommitSha().length()))
                            : "Committed"));
                    tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.gh_success));
                    break;
                case UPLOADING:
                    tvStatus.setText(req.getProgressPercent() + "%");
                    tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.gh_primary));
                    break;
                case SKIPPED:
                    tvStatus.setText(R.string.conflict_skip);
                    tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.gh_warning));
                    break;
                case FAILED:
                    tvStatus.setText(req.getErrorMessage() != null ? req.getErrorMessage() : "Error");
                    tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.gh_danger));
                    break;
                case PENDING:
                default:
                    tvStatus.setText(sizeStr);
                    tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.gh_text_secondary));
                    break;
            }
        }
    }
}
