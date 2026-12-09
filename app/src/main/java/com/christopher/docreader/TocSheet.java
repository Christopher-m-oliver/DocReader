package com.christopher.docreader;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.List;

public class TocSheet {

    public interface OnEntrySelected {
        void onSelected(TocEntry entry);
    }

    private static final int BASE_PADDING_DP = 24;
    private static final int LEVEL_INDENT_DP = 16;

    private final Activity activity;
    private final List<TocEntry> entries;
    private final OnEntrySelected listener;

    public TocSheet(
            Activity activity,
            List<TocEntry> entries,
            OnEntrySelected listener
    ) {
        this.activity = activity;
        this.entries = entries;
        this.listener = listener;
    }

    public void show() {
        View view = LayoutInflater.from(activity)
                .inflate(R.layout.sheet_toc, null);

        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        dialog.setContentView(view);

        RecyclerView recycler = view.findViewById(R.id.recyclerToc);
        recycler.setLayoutManager(new LinearLayoutManager(activity));
        recycler.setAdapter(new TocAdapter(dialog));

        dialog.show();

        BottomSheetBehavior<?> behavior = dialog.getBehavior();
        behavior.setSkipCollapsed(true);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private class TocAdapter extends RecyclerView.Adapter<TocAdapter.Holder> {

        private final BottomSheetDialog dialog;
        private final int baseLevel;

        TocAdapter(BottomSheetDialog dialog) {
            this.dialog = dialog;

            int min = Integer.MAX_VALUE;

            for (TocEntry entry : entries) {
                min = Math.min(min, entry.level);
            }

            this.baseLevel = min == Integer.MAX_VALUE ? 1 : min;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View item = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_toc, parent, false);

            return new Holder(item);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            TocEntry entry = entries.get(position);
            float density = activity.getResources().getDisplayMetrics().density;

            int start = Math.round(
                    (BASE_PADDING_DP + (entry.level - baseLevel) * LEVEL_INDENT_DP)
                            * density
            );

            holder.title.setPadding(
                    start,
                    holder.title.getPaddingTop(),
                    holder.title.getPaddingRight(),
                    holder.title.getPaddingBottom()
            );
            holder.title.setText(entry.title);

            holder.itemView.setOnClickListener(v -> {
                dialog.dismiss();
                listener.onSelected(entry);
            });
        }

        @Override
        public int getItemCount() {
            return entries.size();
        }

        class Holder extends RecyclerView.ViewHolder {

            final TextView title;

            Holder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.tvTocTitle);
            }
        }
    }
}