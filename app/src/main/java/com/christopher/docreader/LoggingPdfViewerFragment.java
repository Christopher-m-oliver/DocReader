package com.christopher.docreader;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.pdf.viewer.fragment.PdfViewerFragment;

public class LoggingPdfViewerFragment extends PdfViewerFragment {

    public interface Listener {
        void onFailed(Throwable error);
    }

    private Listener listener;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override
    public void onLoadDocumentError(@NonNull Throwable error) {
        super.onLoadDocumentError(error);
        Log.e("DocReader", "Falha ao carregar PDF", error);

        if (listener != null) {
            listener.onFailed(error);
        }
    }
}