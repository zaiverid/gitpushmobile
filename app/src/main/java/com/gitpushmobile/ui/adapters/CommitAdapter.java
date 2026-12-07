package com.gitpushmobile.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.gitpushmobile.R;
import com.gitpushmobile.model.Commit;
import com.gitpushmobile.utils.DateFormatter;

import java.util.ArrayList;
import java.util.List;

public class CommitAdapter extends RecyclerView.Adapter<CommitAdapter.CommitViewHolder> {

    public interface OnCommitClickListener {
        void onCommitClick(Commit commit);
    }

    private final List<Commit> items = new ArrayList<>();
    private final OnCommitClickListener listener;

    public CommitAdapter(OnCommitClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Commit> commits, boolean append) {
        if (!append) {
            items.clear();
        }
        if (commits != null) {
            items.addAll(commits);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CommitViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_commit, parent, false);
        return new CommitViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CommitViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class CommitViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvMessage;
        private final TextView tvSha;
        private final ImageView ivAvatar;
        private final TextView tvAuthor;
        private final TextView tvDate;

        CommitViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tv_commit_message);
            tvSha = itemView.findViewById(R.id.tv_commit_sha);
            ivAvatar = itemView.findViewById(R.id.iv_commit_avatar);
            tvAuthor = itemView.findViewById(R.id.tv_commit_author);
            tvDate = itemView.findViewById(R.id.tv_commit_date);
        }

        void bind(Commit commit) {
            Context ctx = itemView.getContext();
            tvMessage.setText(commit.getTitleLine());
            tvSha.setText(commit.getShortSha());
            tvAuthor.setText(commit.getAuthorLogin() != null && !commit.getAuthorLogin().isEmpty()
                    ? commit.getAuthorLogin()
                    : commit.getAuthorName());
            tvDate.setText(DateFormatter.formatRelative(ctx, commit.getCommitDate()));

            String avatar = commit.getAuthorAvatarUrl();
            if (avatar != null && !avatar.isEmpty()) {
                Glide.with(ctx).load(avatar).circleCrop()
                        .placeholder(R.drawable.ic_nav_profile).into(ivAvatar);
            } else {
                ivAvatar.setImageResource(R.drawable.ic_nav_profile);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onCommitClick(commit);
            });
        }
    }
}
