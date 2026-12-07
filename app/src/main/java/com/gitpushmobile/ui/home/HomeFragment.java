package com.gitpushmobile.ui.home;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bumptech.glide.Glide;
import com.facebook.shimmer.ShimmerFrameLayout;
import com.gitpushmobile.R;
import com.gitpushmobile.model.LanguageStat;
import com.gitpushmobile.model.Repository;
import com.gitpushmobile.network.GitHubRepository;
import com.gitpushmobile.stats.LanguageMapper;
import com.gitpushmobile.ui.adapters.RepoAdapter;
import com.gitpushmobile.ui.file.FilePickerActivity;
import com.gitpushmobile.ui.main.MainActivity;
import com.gitpushmobile.ui.repo.RepoDetailActivity;
import com.gitpushmobile.ui.settings.SettingsActivity;
import com.gitpushmobile.utils.DateFormatter;

import java.util.List;

public class HomeFragment extends Fragment {

    private GitHubRepository repository;
    private RepoAdapter recentRepoAdapter;
    private SwipeRefreshLayout swipeRefresh;
    private ShimmerFrameLayout shimmerLayout;
    private View emptyLayout;
    private RecyclerView rvRecentRepos;
    private ImageView ivAvatar;
    private TextView tvGreeting;
    private TextView tvUsername;
    private TextView tvSnapshotRepos;
    private TextView tvSnapshotCommits;
    private LinearLayout topLanguagesContainer;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = GitHubRepository.getInstance(requireContext());

        swipeRefresh = view.findViewById(R.id.swipe_refresh_home);
        shimmerLayout = view.findViewById(R.id.shimmer_home_repos);
        emptyLayout = view.findViewById(R.id.layout_home_empty);
        rvRecentRepos = view.findViewById(R.id.rv_recent_repos);
        ivAvatar = view.findViewById(R.id.iv_home_avatar);
        tvGreeting = view.findViewById(R.id.tv_home_greeting);
        tvUsername = view.findViewById(R.id.tv_home_username);
        tvSnapshotRepos = view.findViewById(R.id.tv_snapshot_repos);
        tvSnapshotCommits = view.findViewById(R.id.tv_snapshot_commits);
        topLanguagesContainer = view.findViewById(R.id.layout_top_languages_container);

        recentRepoAdapter = new RepoAdapter(repo -> {
            repository.markRepositoryAccessed(repo.getId());
            Intent intent = new Intent(requireContext(), RepoDetailActivity.class);
            intent.putExtra(RepoDetailActivity.EXTRA_OWNER, repo.getOwnerLogin());
            intent.putExtra(RepoDetailActivity.EXTRA_REPO_NAME, repo.getName());
            intent.putExtra(RepoDetailActivity.EXTRA_DEFAULT_BRANCH, repo.getDefaultBranch());
            intent.putExtra(RepoDetailActivity.EXTRA_DESCRIPTION, repo.getDescription());
            startActivity(intent);
        });
        rvRecentRepos.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRecentRepos.setAdapter(recentRepoAdapter);

        view.findViewById(R.id.btn_home_settings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));

        view.findViewById(R.id.card_action_browse).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_files);
            }
        });

        view.findViewById(R.id.card_action_push).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), FilePickerActivity.class)));

        view.findViewById(R.id.card_action_stats).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToTab(R.id.nav_stats);
            }
        });

        swipeRefresh.setOnRefreshListener(this::refreshAll);
        observeData();
    }

    private void observeData() {
        repository.observeUser().observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                tvGreeting.setText(getString(R.string.home_greeting, user.getDisplayName()));
                tvUsername.setText("@" + user.getLogin());
                if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                    Glide.with(this).load(user.getAvatarUrl()).circleCrop()
                            .placeholder(R.drawable.ic_nav_profile).into(ivAvatar);
                }
            }
        });

        repository.observeAllRepos().observe(getViewLifecycleOwner(), repos -> {
            int count = repos != null ? repos.size() : 0;
            tvSnapshotRepos.setText(DateFormatter.formatNumber(requireContext(), count));
        });

        repository.observeCachedCommitCount().observe(getViewLifecycleOwner(), count -> {
            int val = count != null ? count : 0;
            tvSnapshotCommits.setText(DateFormatter.formatNumber(requireContext(), val));
        });

        repository.observeRecentRepos().observe(getViewLifecycleOwner(), recent -> {
            shimmerLayout.stopShimmer();
            shimmerLayout.setVisibility(View.GONE);
            recentRepoAdapter.submitList(recent);
            boolean empty = recent == null || recent.isEmpty();
            emptyLayout.setVisibility(empty ? View.VISIBLE : View.GONE);
            rvRecentRepos.setVisibility(empty ? View.GONE : View.VISIBLE);
        });

        repository.observeTopThreeStats().observe(getViewLifecycleOwner(), this::renderTopLanguages);
    }

    private void renderTopLanguages(List<LanguageStat> stats) {
        topLanguagesContainer.removeAllViews();
        if (stats == null || stats.isEmpty()) {
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (LanguageStat stat : stats) {
            View row = inflater.inflate(R.layout.item_language_stat, topLanguagesContainer, false);
            TextView tvRank = row.findViewById(R.id.tv_lang_rank);
            ImageView ivIcon = row.findViewById(R.id.iv_lang_icon);
            TextView tvName = row.findViewById(R.id.tv_lang_name);
            TextView tvPct = row.findViewById(R.id.tv_lang_percent);
            ProgressBar bar = row.findViewById(R.id.progress_lang_bar);
            TextView tvBytes = row.findViewById(R.id.tv_lang_bytes);

            tvRank.setText(getString(R.string.stats_rank_format, stat.getRank()));
            ivIcon.setImageResource(LanguageMapper.getIconRes(stat.getLanguage()));
            tvName.setText(stat.getLanguage());
            String pct = DateFormatter.formatPercent(requireContext(), stat.getPercentage());
            tvPct.setText(pct + "%");
            int color = stat.getColorInt() != 0 ? stat.getColorInt() : LanguageMapper.getColor(requireContext(), stat.getLanguage());
            bar.setProgressTintList(ColorStateList.valueOf(color));
            bar.setProgress((int) Math.round(stat.getPercentage() * 10));
            tvBytes.setVisibility(View.GONE);
            topLanguagesContainer.addView(row);
        }
    }

    private void refreshAll() {
        shimmerLayout.setVisibility(View.VISIBLE);
        shimmerLayout.startShimmer();
        repository.fetchAuthenticatedUser(new GitHubRepository.DataCallback<>() {
            @Override
            public void onSuccess(com.gitpushmobile.model.User data, boolean fromCache) {
            }

            @Override
            public void onError(String message) {
            }
        });
        repository.syncRepositoriesAndStats(new GitHubRepository.DataCallback<List<Repository>>() {
            @Override
            public void onSuccess(List<Repository> data, boolean fromCache) {
                swipeRefresh.setRefreshing(false);
                shimmerLayout.stopShimmer();
                shimmerLayout.setVisibility(View.GONE);
                if (fromCache) {
                    Toast.makeText(requireContext(), R.string.error_offline, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(String message) {
                swipeRefresh.setRefreshing(false);
                shimmerLayout.stopShimmer();
                shimmerLayout.setVisibility(View.GONE);
                Toast.makeText(requireContext(), R.string.error_load_repos, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
