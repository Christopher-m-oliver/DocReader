package com.christopher.docreader;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import java.util.List;

public class RecentDocumentAdapter
        extends RecyclerView.Adapter<RecentDocumentAdapter.ViewHolder> {

    public interface OnDocumentClickListener {
        void onDocumentClick(RecentDocument document);
    }

    public interface OnDocumentLongClickListener {
        void onDocumentLongClick(RecentDocument document);
    }

    private static final int COMPLETED_THRESHOLD_PERCENT = 95;

    private final List<RecentDocument> documents;
    private final OnDocumentClickListener listener;
    private final OnDocumentLongClickListener longClickListener;

    public RecentDocumentAdapter(
            List<RecentDocument> documents,
            OnDocumentClickListener listener,
            OnDocumentLongClickListener longClickListener
    ) {
        this.documents = documents;
        this.listener = listener;
        this.longClickListener = longClickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(
                        R.layout.item_recent_document,
                        parent,
                        false
                );

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder,
            int position
    ) {
        RecentDocument document = documents.get(position);
        Context context = holder.itemView.getContext();

        DocumentTypeResolver.DocumentType type =
                DocumentTypeResolver.resolve(
                        document.getExtension(),
                        document.getMimeType()
                );

        holder.tvName.setText(document.getName());
        holder.spine.setBackgroundTintList(
                ColorStateList.valueOf(
                        ContextCompat.getColor(context, spineColor(type))
                )
        );
        holder.tvType.setText(buildSubtitle(context, document, type));

        bindProgress(context, holder, document, type);

        holder.itemView.setOnClickListener(v ->
                listener.onDocumentClick(document)
        );

        holder.itemView.setOnLongClickListener(v -> {
            longClickListener.onDocumentLongClick(document);
            return true;
        });
    }

    private void bindProgress(
            Context context,
            ViewHolder holder,
            RecentDocument document,
            DocumentTypeResolver.DocumentType type
    ) {
        boolean tracksProgress =
                type == DocumentTypeResolver.DocumentType.TEXT
                        || type == DocumentTypeResolver.DocumentType.MARKDOWN
                        || type == DocumentTypeResolver.DocumentType.XML;

        int percent = Math.round(document.getReadingProgress() * 100f);

        if (!tracksProgress || percent <= 0) {
            holder.tvPercent.setVisibility(View.GONE);
            return;
        }

        boolean completed = percent >= COMPLETED_THRESHOLD_PERCENT;

        holder.tvPercent.setVisibility(View.VISIBLE);
        holder.tvPercent.setText(
                completed
                        ? context.getString(R.string.recent_completed)
                        : context.getString(R.string.recent_progress_percent, percent)
        );
        holder.tvPercent.setTextColor(
                MaterialColors.getColor(
                        holder.tvPercent,
                        completed
                                ? androidx.appcompat.R.attr.colorPrimary
                                : com.google.android.material.R.attr.colorOnSurfaceVariant
                )
        );
        holder.tvPercent.setContentDescription(
                context.getString(R.string.recent_progress_percent, percent)
                        + " " + context.getString(R.string.recent_progress_label)
        );
    }

    private String buildSubtitle(
            Context context,
            RecentDocument document,
            DocumentTypeResolver.DocumentType type
    ) {
        CharSequence relativeTime =
                DateUtils.getRelativeTimeSpanString(
                        document.getLastOpenedAt(),
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS
                );

        return context.getString(
                R.string.recent_subtitle,
                typeName(context, type),
                relativeTime
        );
    }

    private String typeName(
            Context context,
            DocumentTypeResolver.DocumentType type
    ) {
        switch (type) {
            case TEXT:
                return context.getString(R.string.type_text);
            case MARKDOWN:
                return context.getString(R.string.type_markdown);
            case PDF:
                return context.getString(R.string.type_pdf);
            case XML:
                return context.getString(R.string.type_xml);
            case EPUB:
                return context.getString(R.string.type_epub);
            case ODT:
                return context.getString(R.string.type_odt);
            default:
                return context.getString(R.string.type_unknown);
        }
    }

    private int spineColor(DocumentTypeResolver.DocumentType type) {
        switch (type) {
            case TEXT:
                return R.color.spine_txt;
            case MARKDOWN:
                return R.color.spine_md;
            case PDF:
                return R.color.spine_pdf;
            case XML:
                return R.color.spine_xml;
            default:
                return R.color.spine_other;
        }
    }

    @Override
    public int getItemCount() {
        return documents.size();
    }

    static class ViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvName;
        TextView tvType;
        TextView tvPercent;
        View spine;

        public ViewHolder(
                @NonNull View itemView
        ) {
            super(itemView);

            tvName = itemView.findViewById(R.id.tvRecentName);
            tvType = itemView.findViewById(R.id.tvRecentType);
            spine = itemView.findViewById(R.id.recentSpine);
            tvPercent = itemView.findViewById(R.id.tvRecentPercent);
        }
    }
}