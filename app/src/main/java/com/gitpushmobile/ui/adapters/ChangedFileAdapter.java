package com.gitpushmobile.ui.adapters;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.gitpushmobile.R;
import com.gitpushmobile.model.Commit;

import java.util.ArrayList;
import java.util.List;

public class ChangedFileAdapter extends RecyclerView.Adapter<ChangedFileAdapter.ViewHolder> {

    private final List<Commit.ChangedFile> items = new ArrayList<>();

    public void submitList(List<Commit.ChangedFile> files) {
        items.clear();
        if (files != null) {
            items.addAll(files);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_changed_file, parent, false);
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
        private final TextView tvFilename;
        private final TextView tvStats;
        private final TextView tvPatch;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFilename = itemView.findViewById(R.id.tv_changed_filename);
            tvStats = itemView.findViewById(R.id.tv_changed_stats);
            tvPatch = itemView.findViewById(R.id.tv_changed_patch);
        }

        void bind(Commit.ChangedFile file) {
            Context ctx = itemView.getContext();
            tvFilename.setText(file.getFilename());
            tvStats.setText("+" + file.getAdditions() + " / -" + file.getDeletions());

            String patch = file.getPatch();
            if (patch == null || patch.isEmpty()) {
                tvPatch.setVisibility(View.GONE);
                return;
            }
            tvPatch.setVisibility(View.VISIBLE);
            SpannableStringBuilder ssb = new SpannableStringBuilder();
            String[] lines = patch.split("\n");
            int addBg = ContextCompat.getColor(ctx, R.color.gh_diff_add_bg);
            int addFg = ContextCompat.getColor(ctx, R.color.gh_diff_add_text);
            int delBg = ContextCompat.getColor(ctx, R.color.gh_diff_del_bg);
            int delFg = ContextCompat.getColor(ctx, R.color.gh_diff_del_text);

            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];
                int start = ssb.length();
                ssb.append(line);
                int end = ssb.length();
                if (line.startsWith("+") && !line.startsWith("+++")) {
                    ssb.setSpan(new BackgroundColorSpan(addBg), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    ssb.setSpan(new ForegroundColorSpan(addFg), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                } else if (line.startsWith("-") && !line.startsWith("---")) {
                    ssb.setSpan(new BackgroundColorSpan(delBg), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    ssb.setSpan(new ForegroundColorSpan(delFg), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                if (i < lines.length - 1) {
                    ssb.append('\n');
                }
            }
            tvPatch.setText(ssb);
        }
    }
}
