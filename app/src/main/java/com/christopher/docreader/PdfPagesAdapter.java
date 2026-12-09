package com.christopher.docreader;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PdfPagesAdapter
        extends RecyclerView.Adapter<PdfPagesAdapter.PageHolder> {

    private static final float DEFAULT_PAGE_RATIO = 1.414f;

    private final ParcelFileDescriptor descriptor;
    private final PdfRenderer renderer;
    private final int pageCount;
    private final int targetWidth;
    private final ExecutorService renderExecutor =
            Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final LruCache<Integer, Bitmap> cache;
    private volatile boolean closed = false;

    public PdfPagesAdapter(
            ParcelFileDescriptor descriptor,
            PdfRenderer renderer,
            int targetWidth
    ) {
        this.descriptor = descriptor;
        this.renderer = renderer;
        this.pageCount = renderer.getPageCount();
        this.targetWidth = targetWidth;

        int cacheBytes = (int) Math.min(
                Integer.MAX_VALUE,
                Runtime.getRuntime().maxMemory() / 8
        );

        this.cache = new LruCache<Integer, Bitmap>(cacheBytes) {
            @Override
            protected int sizeOf(Integer key, Bitmap value) {
                return value.getByteCount();
            }
        };
    }

    @NonNull
    @Override
    public PageHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pdf_page, parent, false);

        return new PageHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PageHolder holder, int position) {
        Bitmap cached = cache.get(position);

        if (cached != null) {
            applyBitmap(holder, cached);
            return;
        }

        holder.image.setImageDrawable(null);
        holder.image.getLayoutParams().height =
                Math.round(targetWidth * DEFAULT_PAGE_RATIO);
        holder.image.requestLayout();

        renderExecutor.execute(() -> {
            Bitmap bitmap = renderPage(position);

            if (bitmap == null) {
                return;
            }

            cache.put(position, bitmap);

            mainHandler.post(() -> {
                if (!closed && holder.getBindingAdapterPosition() == position) {
                    applyBitmap(holder, bitmap);
                }
            });
        });
    }

    private void applyBitmap(PageHolder holder, Bitmap bitmap) {
        holder.image.getLayoutParams().height = bitmap.getHeight();
        holder.image.setImageBitmap(bitmap);
        holder.image.requestLayout();
    }

    private Bitmap renderPage(int position) {
        synchronized (renderer) {
            if (closed) {
                return null;
            }

            PdfRenderer.Page page = null;

            try {
                page = renderer.openPage(position);

                float scale = (float) targetWidth / page.getWidth();
                int height = Math.max(1, Math.round(page.getHeight() * scale));

                Bitmap bitmap = Bitmap.createBitmap(
                        targetWidth,
                        height,
                        Bitmap.Config.ARGB_8888
                );
                bitmap.eraseColor(Color.WHITE);

                page.render(
                        bitmap,
                        null,
                        null,
                        PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                );

                return bitmap;

            } catch (RuntimeException | OutOfMemoryError e) {
                return null;
            } finally {
                if (page != null) {
                    page.close();
                }
            }
        }
    }

    @Override
    public int getItemCount() {
        return pageCount;
    }

    public void close() {
        closed = true;
        renderExecutor.shutdownNow();

        synchronized (renderer) {
            renderer.close();
        }

        try {
            descriptor.close();
        } catch (IOException ignored) {
        }

        cache.evictAll();
    }

    static class PageHolder extends RecyclerView.ViewHolder {

        final ImageView image;

        PageHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.ivPdfPage);
        }
    }
}