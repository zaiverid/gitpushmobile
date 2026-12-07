package com.gitpushmobile.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.gitpushmobile.R;
import com.gitpushmobile.model.Repository;
import com.gitpushmobile.stats.LanguageMapper;
import com.gitpushmobile.utils.DateFormatter;

import java.util.ArrayList;
import java.util.List;

public class RepoAdapter extends RecyclerView.Adapter<RepoAdapter.RepoViewHolder> {

    public interface OnRepoClickListener {
        void onRepoClick(Repository repository);
    }

    private final List<Repository> items = new ArrayList<>();
    private final OnRepoClickListener listener;

    public RepoAdapter(OnRepoClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Repository> repos) {
        items.clear();
        if (repos != null) {
            items.addAll(repos);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RepoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_repo, parent, false);
        return new RepoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RepoViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class RepoViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivRepoIcon;
        private final TextView tvRepoName;
        private final TextView tvVisibility;
        private final TextView tvDescription;
        private final ImageView ivLangIcon;
        private final TextView tvLanguage;
        private final TextView tvStars;
        private final TextView tvUpdated;

        RepoViewHolder(@NonNull View itemView) {
            super(itemView);
            ivRepoIcon = itemView.findViewById(R.id.iv_repo_icon);
            tvRepoName = itemView.findViewById(R.id.tv_repo_name);
            tvVisibility = itemView.findViewById(R.id.tv_repo_visibility);
            tvDescription = itemView.findViewById(R.id.tv_repo_description);
            ivLangIcon = itemView.findViewById(R.id.iv_lang_icon);
            tvLanguage = itemView.findViewById(R.id.tv_repo_language);
            tvStars = itemView.findViewById(R.id.tv_repo_stars);
            tvUpdated = itemView.findViewById(R.id.tv_repo_updated);
        }

        void bind(Repository repo) {
            Context ctx = itemView.getContext();
            tvRepoName.setText(repo.getFullName() != null ? repo.getFullName() : repo.getName());
            ivRepoIcon.setImageResource(repo.isPrivate() ? R.drawable.ic_oct_lock : R.drawable.ic_oct_repo);
            tvVisibility.setText(repo.isPrivate() ? R.string.repo_private : R.string.repo_public);

            if (repo.getDescription() != null && !repo.getDescription().trim().isEmpty()) {
                tvDescription.setVisibility(View.VISIBLE);
                tvDescription.setText(repo.getDescription());
            } else {
                tvDescription.setVisibility(View.GONE);
            }

            String lang = repo.getLanguage();
            if (lang != null && !lang.isEmpty()) {
                ivLangIcon.setVisibility(View.VISIBLE);
                tvLanguage.setVisibility(View.VISIBLE);
                ivLangIcon.setImageResource(LanguageMapper.getIconRes(lang));
                tvLanguage.setText(lang);
            } else {
                ivLangIcon.setVisibility(View.GONE);
                tvLanguage.setVisibility(View.GONE);
            }

            tvStars.setText(DateFormatter.formatNumber(ctx, repo.getStargazersCount()));
            String rel = DateFormatter.formatRelative(ctx, repo.getUpdatedAt());
            tvUpdated.setText(ctx.getString(R.string.repo_updated_at, rel));

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onRepoClick(repo);
                }
            });
        }
    }
}
