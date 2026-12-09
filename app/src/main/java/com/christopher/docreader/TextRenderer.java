package com.christopher.docreader;

import android.content.Context;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.Layout;
import android.text.Spannable;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ScrollView;
import android.widget.TextView;

import io.noties.markwon.Markwon;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextRenderer implements DocumentRenderer {

    private static final int MAX_CHARS = 2_000_000;
    private static final int MAX_MATCHES = 3000;
    private static final int TOP_PADDING_DP = 76;
    private static final int BOTTOM_PADDING_DP = 32;
    private static final int LARGE_DOCUMENT_DP = 168;
    private static final int LABEL_LENGTH = 80;

    private final Context context;
    private final Host host;
    private final DocumentTypeResolver.DocumentType type;
    private final Uri uri;
    private final float density;
    private final Markwon markwon;
    private final ScrollView scrollView;
    private final TextView textView;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final List<TocEntry> toc = new ArrayList<>();
    private final List<int[]> matches = new ArrayList<>();
    private final List<BackgroundColorSpan> matchSpans = new ArrayList<>();

    private ReadingAppearance appearance;
    private ReaderPalette palette;
    private BackgroundColorSpan currentBackground;
    private ForegroundColorSpan currentForeground;
    private String lastQuery = "";
    private int searchIndex = -1;
    private boolean loaded = false;
    private boolean released = false;

    public TextRenderer(
            Context context,
            Host host,
            DocumentTypeResolver.DocumentType type,
            Uri uri
    ) {
        this.context = context;
        this.host = host;
        this.type = type;
        this.uri = uri;
        this.density = context.getResources().getDisplayMetrics().density;
        this.markwon = Markwon.create(context);
        this.appearance = ReadingAppearance.load(context);
        this.palette = ReaderPalette.resolve(context, appearance.theme);

        scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.setVisibility(View.INVISIBLE);

        textView = new TextView(context);
        scrollView.addView(
                textView,
                new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        scrollView.setOnScrollChangeListener(
                (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                    host.onPositionChanged();
                    host.onScrolled(scrollY, scrollY - oldScrollY);
                }
        );

        applyToViews();
    }

    @Override
    public View getView() {
        return scrollView;
    }

    @Override
    public void load(float initialProgress) {
        host.onLoading();

        executor.execute(() -> {
            try {
                String raw = readText();

                CharSequence content = raw;
                List<TocEntry> entries = new ArrayList<>();

                if (type == DocumentTypeResolver.DocumentType.MARKDOWN) {
                    Spanned spanned = markwon.toMarkdown(raw);
                    content = spanned;
                    entries = MarkdownToc.parse(raw, spanned.toString());
                }

                final CharSequence finalContent = content;
                final List<TocEntry> finalEntries = entries;

                mainHandler.post(() -> {
                    if (!released) {
                        show(finalContent, finalEntries, initialProgress);
                    }
                });

            } catch (IOException | RuntimeException e) {
                mainHandler.post(() -> {
                    if (!released) {
                        host.onError(
                                context.getString(R.string.viewer_error_open),
                                true
                        );
                    }
                });
            }
        });
    }

    private void show(
            CharSequence content,
            List<TocEntry> entries,
            float initialProgress
    ) {
        toc.clear();
        toc.addAll(entries);

        if (type == DocumentTypeResolver.DocumentType.MARKDOWN
                && content instanceof Spanned) {
            markwon.setParsedMarkdown(textView, (Spanned) content);
        } else {
            textView.setText(content, TextView.BufferType.SPANNABLE);
        }

        loaded = true;
        scrollView.setVisibility(View.VISIBLE);
        applyToViews();
        host.onReady();
        restoreProgress(initialProgress);
    }

    private String readText() throws IOException {
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {

            if (inputStream == null) {
                throw new IOException("Arquivo indisponível");
            }

            InputStreamReader reader =
                    new InputStreamReader(inputStream, StandardCharsets.UTF_8);

            StringBuilder builder = new StringBuilder();
            char[] buffer = new char[8192];
            boolean truncated = false;
            int read;

            while ((read = reader.read(buffer)) != -1) {
                if (builder.length() + read > MAX_CHARS) {
                    builder.append(buffer, 0, MAX_CHARS - builder.length());
                    truncated = true;
                    break;
                }
                builder.append(buffer, 0, read);
            }

            if (builder.length() > 0 && builder.charAt(0) == '\uFEFF') {
                builder.deleteCharAt(0);
            }

            if (truncated) {
                builder.append("\n\n").append(context.getString(R.string.viewer_truncated));
            }

            return builder.toString();
        }
    }

    @Override
    public void applyAppearance(ReadingAppearance appearance, ReaderPalette palette) {
        this.appearance = appearance;
        this.palette = palette;

        applyToViews();

        if (!lastQuery.isEmpty()) {
            search(lastQuery);
        }
    }

    private void applyToViews() {
        float before = loaded ? getProgress() : -1f;

        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, appearance.textSizeSp);
        textView.setTypeface(typefaceFor());
        textView.setLineSpacing(0f, appearance.lineSpacing);

        int side = dp(appearance.marginDp);
        textView.setPadding(side, dp(TOP_PADDING_DP), side, dp(BOTTOM_PADDING_DP));

        textView.setTextColor(palette.text);
        textView.setLinkTextColor(palette.accent);
        scrollView.setBackgroundColor(palette.background);

        if (loaded && before > 0f) {
            restoreProgress(before);
        }
    }

    private Typeface typefaceFor() {
        if (type == DocumentTypeResolver.DocumentType.XML) {
            return Typeface.MONOSPACE;
        }

        if (AppPreferences.FONT_SERIF.equals(appearance.fontFamily)) {
            return Typeface.SERIF;
        }

        if (AppPreferences.FONT_MONO.equals(appearance.fontFamily)) {
            return Typeface.MONOSPACE;
        }

        return Typeface.DEFAULT;
    }

    private int dp(int value) {
        return Math.round(value * density);
    }

    @Override
    public boolean supportsSearch() {
        return true;
    }

    @Override
    public boolean supportsTypography() {
        return true;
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
        return loaded && scrollRange() > dp(LARGE_DOCUMENT_DP);
    }

    private int scrollRange() {
        return textView.getHeight() - scrollView.getHeight();
    }

    @Override
    public float getProgress() {
        int range = scrollRange();

        if (!loaded || range <= 0) {
            return -1f;
        }

        float progress = (float) scrollView.getScrollY() / range;

        return Math.max(0f, Math.min(1f, progress));
    }

    @Override
    public void goToProgress(float progress) {
        int range = scrollRange();

        if (!loaded || range <= 0) {
            return;
        }

        scrollView.smoothScrollTo(0, Math.round(range * progress));
    }

    private void restoreProgress(final float progress) {
        if (progress <= 0f) {
            return;
        }

        scrollView.getViewTreeObserver().addOnGlobalLayoutListener(
                new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        if (textView.getHeight() == 0) {
                            return;
                        }

                        ViewTreeObserver current = scrollView.getViewTreeObserver();

                        if (current.isAlive()) {
                            current.removeOnGlobalLayoutListener(this);
                        }

                        int range = scrollRange();

                        if (range > 0) {
                            scrollView.scrollTo(0, Math.round(range * progress));
                        }

                        host.onPositionChanged();
                    }
                }
        );
    }

    @Override
    public String getPositionLabel() {
        Layout layout = textView.getLayout();
        CharSequence text = textView.getText();

        if (layout == null || text.length() == 0) {
            return "";
        }

        int y = Math.max(0, scrollView.getScrollY() - textView.getTotalPaddingTop());
        int line = layout.getLineForVertical(y);
        int start = layout.getLineStart(line);
        int end = Math.min(text.length(), start + LABEL_LENGTH);

        return text.subSequence(start, end)
                .toString()
                .replaceAll("\\s+", " ")
                .trim();
    }

    @Override
    public List<TocEntry> getToc() {
        return new ArrayList<>(toc);
    }

    @Override
    public void goToToc(TocEntry entry) {
        scrollToOffset(entry.target);
    }

    private void scrollToOffset(int offset) {
        Layout layout = textView.getLayout();

        if (layout == null) {
            return;
        }

        int line = layout.getLineForOffset(Math.min(offset, textView.length()));
        int y = layout.getLineTop(line)
                + textView.getTotalPaddingTop()
                - scrollView.getHeight() / 3;

        scrollView.smoothScrollTo(0, Math.max(0, y));
    }

    private Spannable spannable() {
        CharSequence text = textView.getText();
        return text instanceof Spannable ? (Spannable) text : null;
    }

    @Override
    public int search(String query) {
        clearHighlights();
        lastQuery = query == null ? "" : query;

        Spannable spannable = spannable();

        if (!loaded || lastQuery.isEmpty() || spannable == null) {
            return 0;
        }

        Matcher matcher = Pattern
                .compile(
                        Pattern.quote(lastQuery),
                        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
                )
                .matcher(spannable);

        while (matcher.find() && matches.size() < MAX_MATCHES) {
            int[] range = {matcher.start(), matcher.end()};
            BackgroundColorSpan span = new BackgroundColorSpan(palette.highlight);

            matches.add(range);
            matchSpans.add(span);
            spannable.setSpan(span, range[0], range[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        if (matches.isEmpty()) {
            return 0;
        }

        selectMatch(firstMatchAfterViewportTop());

        return matches.size();
    }

    private int firstMatchAfterViewportTop() {
        Layout layout = textView.getLayout();

        if (layout == null) {
            return 0;
        }

        int y = Math.max(0, scrollView.getScrollY() - textView.getTotalPaddingTop());
        int offset = layout.getLineStart(layout.getLineForVertical(y));

        for (int i = 0; i < matches.size(); i++) {
            if (matches.get(i)[0] >= offset) {
                return i;
            }
        }

        return 0;
    }

    private void selectMatch(int index) {
        Spannable spannable = spannable();

        if (spannable == null || matches.isEmpty()) {
            return;
        }

        if (searchIndex >= 0 && searchIndex < matches.size()) {
            releaseCurrentMatch(spannable);
        }

        searchIndex = index;

        int[] range = matches.get(index);

        spannable.removeSpan(matchSpans.get(index));

        currentBackground = new BackgroundColorSpan(palette.currentHighlight);
        currentForeground = new ForegroundColorSpan(palette.currentText);

        spannable.setSpan(
                currentBackground,
                range[0],
                range[1],
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        spannable.setSpan(
                currentForeground,
                range[0],
                range[1],
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );

        scrollToOffset(range[0]);
    }

    private void releaseCurrentMatch(Spannable spannable) {
        if (currentBackground != null) {
            spannable.removeSpan(currentBackground);
            currentBackground = null;
        }

        if (currentForeground != null) {
            spannable.removeSpan(currentForeground);
            currentForeground = null;
        }

        int[] range = matches.get(searchIndex);

        spannable.setSpan(
                matchSpans.get(searchIndex),
                range[0],
                range[1],
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        );
    }

    @Override
    public int searchNext() {
        if (matches.isEmpty()) {
            return 0;
        }

        selectMatch((searchIndex + 1) % matches.size());

        return searchIndex + 1;
    }

    @Override
    public int searchPrevious() {
        if (matches.isEmpty()) {
            return 0;
        }

        selectMatch((searchIndex - 1 + matches.size()) % matches.size());

        return searchIndex + 1;
    }

    @Override
    public void clearSearch() {
        lastQuery = "";
        clearHighlights();
    }

    private void clearHighlights() {
        Spannable spannable = spannable();

        if (spannable != null) {
            for (BackgroundColorSpan span : matchSpans) {
                spannable.removeSpan(span);
            }

            if (currentBackground != null) {
                spannable.removeSpan(currentBackground);
            }

            if (currentForeground != null) {
                spannable.removeSpan(currentForeground);
            }
        }

        matchSpans.clear();
        matches.clear();
        currentBackground = null;
        currentForeground = null;
        searchIndex = -1;
    }

    @Override
    public int getSearchCount() {
        return matches.size();
    }

    @Override
    public int getSearchIndex() {
        return searchIndex + 1;
    }

    @Override
    public void release() {
        released = true;
        executor.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);
    }
}