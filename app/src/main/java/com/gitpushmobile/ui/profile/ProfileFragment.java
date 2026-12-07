package com.gitpushmobile.ui.profile;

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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.gitpushmobile.R;
import com.gitpushmobile.model.LanguageStat;
import com.gitpushmobile.network.GitHubRepository;
import com.gitpushmobile.stats.LanguageMapper;
import com.gitpushmobile.ui.auth.LoginActivity;
import com.gitpushmobile.ui.settings.SettingsActivity;
import com.gitpushmobile.utils.DateFormatter;

import java.util.List;

public class ProfileFragment extends Fragment {

    private GitHubRepository repository;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = GitHubRepository.getInstance(requireContext());

        ImageView ivAvatar = view.findViewById(R.id.iv_profile_avatar);
        TextView tvName = view.findViewById(R.id.tv_profile_name);
        TextView tvLogin = view.findViewById(R.id.tv_profile_login);
        TextView tvEmail = view.findViewById(R.id.tv_profile_email);
        TextView tvBio = view.findViewById(R.id.tv_profile_bio);
        TextView tvPublicRepos = view.findViewById(R.id.tv_profile_public_repos);
        TextView tvPrivateRepos = view.findViewById(R.id.tv_profile_private_repos);
        TextView tvFollowers = view.findViewById(R.id.tv_profile_followers);
        TextView tvFollowing = view.findViewById(R.id.tv_profile_following);
        LinearLayout topLangsContainer = view.findViewById(R.id.layout_profile_top_langs);

        repository.observeUser().observe(getViewLifecycleOwner(), user -> {
            if (user == null) return;
            tvName.setText(user.getDisplayName());
            tvLogin.setText("@" + user.getLogin());
            if (user.getEmail() != null && !user.getEmail().isEmpty()) {
                tvEmail.setVisibility(View.VISIBLE);
                tvEmail.setText(user.getEmail());
            } else {
                tvEmail.setVisibility(View.GONE);
            }
            if (user.getBio() != null && !user.getBio().isEmpty()) {
                tvBio.setVisibility(View.VISIBLE);
                tvBio.setText(user.getBio());
            } else {
                tvBio.setVisibility(View.GONE);
            }
            tvPublicRepos.setText(getString(R.string.profile_public_repos,
                    DateFormatter.formatNumber(requireContext(), user.getPublicRepos())));
            tvPrivateRepos.setText(getString(R.string.profile_private_repos,
                    DateFormatter.formatNumber(requireContext(), user.getTotalPrivateRepos())));
            tvFollowers.setText(getString(R.string.profile_followers,
                    DateFormatter.formatNumber(requireContext(), user.getFollowers())));
            tvFollowing.setText(getString(R.string.profile_following,
                    DateFormatter.formatNumber(requireContext(), user.getFollowing())));

            if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                Glide.with(this).load(user.getAvatarUrl()).circleCrop()
                        .placeholder(R.drawable.ic_nav_profile).into(ivAvatar);
            }
        });

        repository.observeTopThreeStats().observe(getViewLifecycleOwner(), stats -> {
            topLangsContainer.removeAllViews();
            if (stats == null) return;
            LayoutInflater inflater = LayoutInflater.from(requireContext());
            for (LanguageStat stat : stats) {
                View row = inflater.inflate(R.layout.item_language_stat, topLangsContainer, false);
                TextView tvRank = row.findViewById(R.id.tv_lang_rank);
                ImageView ivIcon = row.findViewById(R.id.iv_lang_icon);
                TextView tvLangName = row.findViewById(R.id.tv_lang_name);
                TextView tvPct = row.findViewById(R.id.tv_lang_percent);
                ProgressBar bar = row.findViewById(R.id.progress_lang_bar);
                row.findViewById(R.id.tv_lang_bytes).setVisibility(View.GONE);

                tvRank.setText(getString(R.string.stats_rank_format, stat.getRank()));
                ivIcon.setImageResource(LanguageMapper.getIconRes(stat.getLanguage()));
                tvLangName.setText(stat.getLanguage());
                tvPct.setText(DateFormatter.formatPercent(requireContext(), stat.getPercentage()) + "%");
                int color = stat.getColorInt() != 0 ? stat.getColorInt()
                        : LanguageMapper.getColor(requireContext(), stat.getLanguage());
                bar.setProgressTintList(ColorStateList.valueOf(color));
                bar.setProgress((int) Math.round(stat.getPercentage() * 10));
                topLangsContainer.addView(row);
            }
        });

        view.findViewById(R.id.btn_profile_settings).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));

        view.findViewById(R.id.btn_profile_logout).setOnClickListener(v ->
                new AlertDialog.Builder(requireContext())
                        .setTitle(R.string.logout_confirm_title)
                        .setMessage(R.string.logout_confirm_message)
                        .setPositiveButton(R.string.btn_logout, (d, w) ->
                                repository.logout(() -> {
                                    Intent intent = new Intent(requireContext(), LoginActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                    requireActivity().finish();
                                }))
                        .setNegativeButton(R.string.btn_cancel, null)
                        .show());
    }
}
