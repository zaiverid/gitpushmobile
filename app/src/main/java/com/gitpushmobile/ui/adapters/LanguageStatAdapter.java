package com.gitpushmobile.ui.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.gitpushmobile.R;
import com.gitpushmobile.file.FileSizeFormatter;
import com.gitpushmobile.model.LanguageStat;
import com.gitpushmobile.stats.LanguageMapper;
import com.gitpushmobile.utils.DateFormatter;
import com.gitpushmobile.utils.LocaleHelper;

import java.util.ArrayList;
import java.util.List;

public class LanguageStatAdapter extends RecyclerView.Adapter<LanguageStatAdapter.LangViewHolder> {

    private final List<LanguageStat> items = new ArrayList<>();

    public void submitList(List<LanguageStat> stats) {
        items.clear();
        if (stats != null) {
            items.addAll(stats);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LangViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_language_stat, parent, false);
        return new LangViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LangViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class LangViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvRank;
        private final ImageView ivIcon;
        private final TextView tvName;
        private final TextView tvPercent;
        private final ProgressBar progressBar;
        private final TextView tvBytes;

        LangViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tv_lang_rank);
            ivIcon = itemView.findViewById(R.id.iv_lang_icon);
            tvName = itemView.findViewById(R.id.tv_lang_name);
            tvPercent = itemView.findViewById(R.id.tv_lang_percent);
            progressBar = itemView.findViewById(R.id.progress_lang_bar);
            tvBytes = itemView.findViewById(R.id.tv_lang_bytes);
        }

        void bind(LanguageStat stat) {
            Context ctx = itemView.getContext();
            tvRank.setText(ctx.getString(R.string.stats_rank_format, stat.getRank()));
            ivIcon.setImageResource(LanguageMapper.getIconRes(stat.getLanguage()));
            tvName.setText(stat.getLanguage());

            String pctStr = DateFormatter.formatPercent(ctx, stat.getPercentage());
            tvPercent.setText(pctStr + "%");

            int color = stat.getColorInt() != 0
                    ? stat.getColorInt()
                    : LanguageMapper.getColor(ctx, stat.getLanguage());
            progressBar.setProgressTintList(ColorStateList.valueOf(color));
            progressBar.setProgress((int) Math.round(stat.getPercentage() * 10));

            String sizeStr = FileSizeFormatter.format(stat.getBytes(), LocaleHelper.getActiveLocale(ctx));
            tvBytes.setText(ctx.getString(R.string.stats_bytes_format, sizeStr, pctStr));
        }
    }
}
