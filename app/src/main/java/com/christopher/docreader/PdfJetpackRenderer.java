package com.christopher.docreader;

import android.content.Context;
import android.net.Uri;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.fragment.app.FragmentManager;

public class PdfJetpackRenderer implements DocumentRenderer {

    private static final int TOP_PADDING_DP = 56;

    private final Context context;
    private final Host host;
    private final Uri uri;
    private final FrameLayout root;

    private LoggingPdfViewerFragment fragment;
    private boolean released = false;

    public PdfJetpackRenderer(Context context, Host host, Uri uri) {
        this.context = context;
        this.host = host;
        this.uri = uri;

        float density = context.getResources().getDisplayMetrics().density;

        root = new FrameLayout(context);
        root.setPadding(0, Math.round(TOP_PADDING_DP * density), 0, 0);

        FrameLayout container = new FrameLayout(context);
        container.setId(R.id.pdf_viewer_container);

        root.addView(
                container,
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                )
        );
    }

    @Override
    public View getView() {
        return root;
    }

    @Override
    public void load(float initialProgress) {
        host.onLoading();

        Log.d("DocReader", "PDF Jetpack: " + uri);

        fragment = new LoggingPdfViewerFragment();
        fragment.setListener(error -> {
            if (!released) {
                host.onError(
                        context.getString(R.string.viewer_error_open),
                        true
                );
            }
        });

        try {
            host.getHostFragmentManager()
                    .beginTransaction()
                    .replace(R.id.pdf_viewer_container, fragment)
                    .commitNow();

            fragment.setDocumentUri(uri);
            host.onReady();
        } catch (RuntimeException e) {
            Log.e("DocReader", "Falha ao iniciar o leitor de PDF", e);
            host.onError(context.getString(R.string.viewer_error_open), true);
        }
    }

    @Override
    public void applyAppearance(ReadingAppearance appearance, ReaderPalette palette) {
        root.setBackgroundColor(palette.background);
    }

    @Override
    public void release() {
        released = true;

        if (fragment == null) {
            return;
        }

        FragmentManager manager = host.getHostFragmentManager();

        if (!manager.isDestroyed() && fragment.isAdded()) {
            manager.beginTransaction()
                    .remove(fragment)
                    .commitNowAllowingStateLoss();
        }

        fragment.setListener(null);
        fragment = null;
    }
}