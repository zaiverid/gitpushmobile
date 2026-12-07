package com.gitpushmobile.ui.repo;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.facebook.shimmer.ShimmerFrameLayout;
import com.gitpushmobile.R;
import com.gitpushmobile.model.Repository;
import com.gitpushmobile.network.GitHubRepository;
import com.gitpushmobile.ui.adapters.RepoAdapter;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReposFragment extends Fragment {

    private GitHubRepository repository;
    private RepoAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private ShimmerFrameLayout shimmerLayout;
    private View emptyLayout;
    private RecyclerView rvRepos;
    private List<Repository> allRepos = new ArrayList<>();
    private String searchQuery = "";
    private int sortMode = 0; // 0: recent, 1: name, 2: stars

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_repos, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = GitHubRepository.getInstance(requireContext());

        swipeRefresh = view.findViewById(R.id.swipe_refresh_repos);
        shimmerLayout = view.findViewById(R.id.shimmer_repos);
        emptyLayout = view.findViewById(R.id.layout_repos_empty);
        rvRepos = view.findViewById(R.id.rv_repos);
        EditText etSearch = view.findViewById(R.id.et_search_repos);
        ChipGroup sortGroup = view.findViewById(R.id.chip_group_repo_sort);

        adapter = new RepoAdapter(repo -> {
            repository.markRepositoryAccessed(repo.getId());
            Intent intent = new Intent(requireContext(), RepoDetailActivity.class);
            intent.putExtra(RepoDetailActivity.EXTRA_OWNER, repo.getOwnerLogin());
            intent.putExtra(RepoDetailActivity.EXTRA_REPO_NAME, repo.getName());
            intent.putExtra(RepoDetailActivity.EXTRA_DEFAULT_BRANCH, repo.getDefaultBranch());
            intent.putExtra(RepoDetailActivity.EXTRA_DESCRIPTION, repo.getDescription());
            startActivity(intent);
        });
        rvRepos.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRepos.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                applyFilterAndSort();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        sortGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chip_sort_name)) {
                sortMode = 1;
            } else if (checkedIds.contains(R.id.chip_sort_stars)) {
                sortMode = 2;
            } else {
                sortMode = 0;
            }
            applyFilterAndSort();
        });

        swipeRefresh.setOnRefreshListener(this::refreshRepos);

        repository.observeAllRepos().observe(getViewLifecycleOwner(), repos -> {
            allRepos = repos != null ? repos : new ArrayList<>();
            shimmerLayout.stopShimmer();
            shimmerLayout.setVisibility(View.GONE);
            applyFilterAndSort();
        });
    }

    private void applyFilterAndSort() {
        List<Repository> filtered = new ArrayList<>();
        for (Repository r : allRepos) {
            String full = r.getFullName() != null ? r.getFullName().toLowerCase(Locale.ROOT) : "";
            String desc = r.getDescription() != null ? r.getDescription().toLowerCase(Locale.ROOT) : "";
            if (searchQuery.isEmpty() || full.contains(searchQuery) || desc.contains(searchQuery)) {
                filtered.add(r);
            }
        }

        if (sortMode == 1) {
            filtered.sort((a, b) -> {
                String n1 = a.getName() != null ? a.getName() : "";
                String n2 = b.getName() != null ? b.getName() : "";
                return n1.compareToIgnoreCase(n2);
            });
        } else if (sortMode == 2) {
            filtered.sort((a, b) -> Integer.compare(b.getStargazersCount(), a.getStargazersCount()));
        } else {
            filtered.sort((a, b) -> {
                String u1 = a.getUpdatedAt() != null ? a.getUpdatedAt() : "";
                String u2 = b.getUpdatedAt() != null ? b.getUpdatedAt() : "";
                return u2.compareTo(u1);
            });
        }

        adapter.submitList(filtered);
        boolean empty = filtered.isEmpty();
        emptyLayout.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvRepos.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void refreshRepos() {
        shimmerLayout.setVisibility(View.VISIBLE);
        shimmerLayout.startShimmer();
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
