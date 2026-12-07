package com.gitpushmobile.ui.stats;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.github.mikephil.charting.charts.HorizontalBarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.gitpushmobile.R;
import com.gitpushmobile.model.LanguageStat;
import com.gitpushmobile.model.Repository;
import com.gitpushmobile.network.GitHubRepository;
import com.gitpushmobile.stats.LanguageMapper;
import com.gitpushmobile.ui.adapters.LanguageStatAdapter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StatsFragment extends Fragment {

    private GitHubRepository repository;
    private SwipeRefreshLayout swipeRefresh;
    private HorizontalBarChart barChart;
    private View cardChart;
    private View emptyLayout;
    private TextView tvSubtitle;
    private LanguageStatAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = GitHubRepository.getInstance(requireContext());

        swipeRefresh = view.findViewById(R.id.swipe_refresh_stats);
        barChart = view.findViewById(R.id.chart_languages);
        cardChart = view.findViewById(R.id.card_stats_chart);
        emptyLayout = view.findViewById(R.id.layout_stats_empty);
        tvSubtitle = view.findViewById(R.id.tv_stats_subtitle);
        RecyclerView rvRanking = view.findViewById(R.id.rv_stats_ranking);

        adapter = new LanguageStatAdapter();
        rvRanking.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRanking.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(() -> repository.syncRepositoriesAndStats(new GitHubRepository.DataCallback<List<Repository>>() {
            @Override
            public void onSuccess(List<Repository> data, boolean fromCache) {
                swipeRefresh.setRefreshing(false);
                if (fromCache) {
                    Toast.makeText(requireContext(), R.string.error_offline, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(String message) {
                swipeRefresh.setRefreshing(false);
            }
        }));

        repository.observeAllRepos().observe(getViewLifecycleOwner(), repos -> {
            if (repos != null && !repos.isEmpty()) {
                tvSubtitle.setText(getString(R.string.stats_repos_analyzed, Math.min(repos.size(), 30)));
            }
        });

        repository.observeAllStats().observe(getViewLifecycleOwner(), stats -> {
            boolean empty = stats == null || stats.isEmpty();
            cardChart.setVisibility(empty ? View.GONE : View.VISIBLE);
            emptyLayout.setVisibility(empty ? View.VISIBLE : View.GONE);
            adapter.submitList(stats);
            if (!empty) {
                renderChart(stats);
            }
        });
    }

    private void renderChart(List<LanguageStat> stats) {
        int limit = Math.min(stats.size(), 7);
        List<LanguageStat> top = new ArrayList<>(stats.subList(0, limit));
        Collections.reverse(top); // Top #1 at top of horizontal bar chart

        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();

        for (int i = 0; i < top.size(); i++) {
            LanguageStat s = top.get(i);
            entries.add(new BarEntry(i, (float) s.getPercentage()));
            labels.add(s.getLanguage());
            int c = s.getColorInt() != 0 ? s.getColorInt() : LanguageMapper.getColor(requireContext(), s.getLanguage());
            colors.add(c);
        }

        BarDataSet dataSet = new BarDataSet(entries, "");
        dataSet.setColors(colors);
        int textColor = ContextCompat.getColor(requireContext(), R.color.gh_text_primary);
        dataSet.setValueTextColor(textColor);
        dataSet.setValueTextSize(11f);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.55f);

        barChart.setData(data);
        barChart.getDescription().setEnabled(false);
        barChart.getLegend().setEnabled(false);
        barChart.setFitBars(true);
        barChart.setTouchEnabled(false);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(textColor);

        barChart.getAxisLeft().setAxisMinimum(0f);
        barChart.getAxisLeft().setTextColor(ContextCompat.getColor(requireContext(), R.color.gh_text_secondary));
        barChart.getAxisRight().setEnabled(false);
        barChart.animateY(250);
        barChart.invalidate();
    }
}
