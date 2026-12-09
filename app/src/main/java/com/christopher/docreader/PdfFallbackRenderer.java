package com.christopher.docreader;

import android.content.Context;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PdfFallbackRenderer implements DocumentRenderer {

    private static final int TOP_PADDING_DP = 64;
    private static final int BOTTOM_PADDING_DP = 16;
    private static final int SIDE_MARGIN_DP = 8;
    private static final int MIN_PAGES_LARGE = 3;

    private final Context context;
    private final Host host;
    private final Uri uri;
    private final float density;
    private final RecyclerView recycler;
    private final LinearLayoutManager layoutManager;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private PdfPagesAdapter adapter;
    private boolean released = false;

    public PdfFallbackRenderer(Context context, Host host, Uri uri) {
        this.context = context;
        this.host = host;
        this.uri = uri;
        this.density = context.getResources().getDisplayMetrics().density;

        layoutManager = new LinearLayoutManager(context);

        recycler = new RecyclerView(context);
        recycler.setLayoutManager(layoutManager);
        recycler.setClipToPadding(false);
        recycler.setPadding(0, dp(TOP_PADDING_DP), 0, dp(BOTTOM_PADDING_DP));
        recycler.setVisibility(View.INVISIBLE);

        recycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                host.onPositionChanged();
                host.onScrolled(recyclerView.computeVerticalScrollOffset(), dy);
            }
        });
    }

    private int dp(int value) {
        return Math.round(value * density);
    }

    @Override
    public View getView() {
        return recycler;
    }

    @Override
    public void load(float initialProgress) {
        host.onLoading();

        Log.d("DocReader", "PDF alternativo: " + uri);

        executor.execute(() -> {
            ParcelFileDescriptor descriptor = null;

            try {
                descriptor = context.getContentResolver().openFileDescriptor(uri, "r");

                if (descriptor == null) {
                    throw new IOException("Arquivo indisponível");
                }

                final PdfRenderer renderer = new PdfRenderer(descriptor);
                final ParcelFileDescriptor opened = descriptor;

                mainHandler.post(() -> {
                    if (released) {
                        renderer.close();
                        closeQuietly(opened);
                        return;
                    }
                    show(opened, renderer, initialProgress);
                });

            } catch (IOException | RuntimeException e) {
                Log.e("DocReader", "Falha no PDF alternativo", e);
                closeQuietly(descriptor);

                mainHandler.post(() -> {
                    if (!released) {
                        host.onError(
                                context.getString(R.string.viewer_error_open),
                                false
                        );
                    }
                });
            }
        });
    }

    private void closeQuietly(ParcelFileDescriptor descriptor) {
        if (descriptor == null) {
            return;
        }

        try {
            descriptor.close();
        } catch (IOException ignored) {
        }
    }

    private void show(
            ParcelFileDescriptor descriptor,
            PdfRenderer renderer,
            float initialProgress
    ) {
        int width = context.getResources().getDisplayMetrics().widthPixels
                - dp(SIDE_MARGIN_DP * 2);

        adapter = new PdfPagesAdapter(descriptor, renderer, width);
        recycler.setAdapter(adapter);
        recycler.setVisibility(View.VISIBLE);

        Log.d("DocReader", "PDF alternativo aberto: " + adapter.getItemCount() + " páginas");

        host.onReady();

        int count = adapter.getItemCount();

        if (initialProgress > 0f && count > 1) {
            layoutManager.scrollToPositionWithOffset(
                    Math.round(initialProgress * (count - 1)),
                    0
            );
        }
    }

    @Override
    public void applyAppearance(ReadingAppearance appearance, ReaderPalette palette) {
        recycler.setBackgroundColor(palette.background);
    }

    @Override
    public boolean supportsBookmarks() {
        return true;
    }

    @Override
    public boolean tracksProgress() {
        return true;
    }

    @Override
    public boolean isLarge() {
        return adapter != null && adapter.getItemCount() >= MIN_PAGES_LARGE;
    }

    @Override
    public float getProgress() {
        if (adapter == null) {
            return -1f;
        }

        int count = adapter.getItemCount();

        if (count <= 1) {
            return -1f;
        }

        if (layoutManager.findLastCompletelyVisibleItemPosition() == count - 1) {
            return 1f;
        }

        int first = layoutManager.findFirstVisibleItemPosition();

        if (first < 0) {
            return 0f;
        }

        return Math.max(0f, Math.min(1f, (float) first / (count - 1)));
    }

    @Override
    public void goToProgress(float progress) {
        if (adapter == null || adapter.getItemCount() <= 1) {
            return;
        }

        layoutManager.scrollToPositionWithOffset(
                Math.round(progress * (adapter.getItemCount() - 1)),
                0
        );
    }

    @Override
    public String getPositionLabel() {
        int first = Math.max(0, layoutManager.findFirstVisibleItemPosition());

        return context.getString(R.string.bookmark_page, first + 1);
    }

    @Override
    public void release() {
        released = true;
        executor.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);

        if (adapter != null) {
            recycler.setAdapter(null);
            adapter.close();
            adapter = null;
        }
    }
}