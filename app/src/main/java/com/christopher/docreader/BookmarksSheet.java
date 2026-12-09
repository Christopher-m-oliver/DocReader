package com.christopher.docreader;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BookmarksSheet {

    public interface OnBookmarkSelected {
        void onSelected(Bookmark bookmark);
    }

    private final Activity activity;
    private final String documentUri;
    private final OnBookmarkSelected listener;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final List<Bookmark> bookmarks = new ArrayList<>();

    private BottomSheetDialog dialog;
    private RecyclerView recycler;
    private TextView tvEmpty;
    private BookmarkAdapter adapter;

    public BookmarksSheet(
            Activity activity,
            String documentUri,
            OnBookmarkSelected listener
    ) {
        this.activity = activity;
        this.documentUri = documentUri;
        this.listener = listener;
    }

    public void show() {
        View view = LayoutInflater.from(activity)
                .inflate(R.layout.sheet_bookmarks, null);

        dialog = new BottomSheetDialog(activity);
        dialog.setContentView(view);
        dialog.setOnDismissListener(d -> executor.shutdown());

        recycler = view.findViewById(R.id.recyclerBookmarks);
        tvEmpty = view.findViewById(R.id.tvBookmarksEmpty);

        adapter = new BookmarkAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(activity));
        recycler.setAdapter(adapter);

        dialog.show();

        BottomSheetBehavior<?> behavior = dialog.getBehavior();
        behavior.setSkipCollapsed(true);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);

        loadBookmarks();
    }

    private void loadBookmarks() {
        executor.execute(() -> {
            List<Bookmark> loaded =
                    AppDatabase.getInstance(activity.getApplicationContext())
                            .bookmarkDao()
                            .getByDocument(documentUri);

            activity.runOnUiThread(() -> {
                bookmarks.clear();
                bookmarks.addAll(loaded);
                refresh();
            });
        });
    }

    private void refresh() {
        tvEmpty.setVisibility(bookmarks.isEmpty() ? View.VISIBLE : View.GONE);
        recycler.setVisibility(bookmarks.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.notifyDataSetChanged();
    }

    private void deleteBookmark(Bookmark bookmark) {
        bookmarks.remove(bookmark);
        refresh();

        executor.execute(() ->
                AppDatabase.getInstance(activity.getApplicationContext())
                        .bookmarkDao()
                        .deleteById(bookmark.id)
        );
    }

    private class BookmarkAdapter
            extends RecyclerView.Adapter<BookmarkAdapter.Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View item = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_bookmark, parent, false);

            return new Holder(item);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            Bookmark bookmark = bookmarks.get(position);

            holder.label.setText(bookmark.label);
            holder.position.setText(
                    activity.getString(
                            R.string.recent_progress_percent,
                            Math.round(bookmark.position * 100f)
                    )
            );

            holder.itemView.setOnClickListener(v -> {
                dialog.dismiss();
                listener.onSelected(bookmark);
            });

            holder.delete.setOnClickListener(v -> deleteBookmark(bookmark));
        }

        @Override
        public int getItemCount() {
            return bookmarks.size();
        }

        class Holder extends RecyclerView.ViewHolder {

            final TextView label;
            final TextView position;
            final ImageButton delete;

            Holder(@NonNull View itemView) {
                super(itemView);
                label = itemView.findViewById(R.id.tvBookmarkLabel);
                position = itemView.findViewById(R.id.tvBookmarkPosition);
                delete = itemView.findViewById(R.id.btnBookmarkDelete);
            }
        }
    }
}