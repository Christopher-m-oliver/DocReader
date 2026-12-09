package com.christopher.docreader;

import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ext.SdkExtensions;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.slider.Slider;
import com.google.android.material.snackbar.Snackbar;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ViewerActivity extends AppCompatActivity {

    private static final int TOP_BAR_HEIGHT_DP = 56;
    private static final int TOP_BAR_ANIMATION_MS = 180;
    private static final int SCROLL_TRIGGER_DP = 24;
    private static final int SEARCH_DEBOUNCE_MS = 250;

    private FrameLayout viewerRoot;
    private FrameLayout readerContainer;
    private View loadingIndicator;
    private View errorContainer;
    private View topBar;
    private View searchBar;
    private View btnRetry;
    private TextView tvFileName;
    private TextView tvError;
    private TextView btnTypography;
    private TextView searchCount;
    private EditText searchInput;
    private ImageButton btnBack;
    private ImageButton btnSearch;
    private ImageButton btnToc;
    private ImageButton btnMore;
    private ImageButton searchPrevious;
    private ImageButton searchNext;
    private ImageButton searchClose;
    private LinearProgressIndicator readingProgressBar;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private GestureDetector gestureDetector;
    private DocumentRenderer renderer;
    private ReadingAppearance appearance;
    private ReaderPalette palette;

    private String uriString;
    private String documentType;
    private float density;
    private int scrollAccumulator = 0;
    private boolean topBarVisible = true;
    private boolean searchActive = false;
    private boolean ready = false;

    private final Runnable searchRunnable = this::runSearch;

    private final DocumentRenderer.Host host = new DocumentRenderer.Host() {
        @Override
        public void onLoading() {
            ready = false;
            errorContainer.setVisibility(View.GONE);
            loadingIndicator.setVisibility(View.VISIBLE);
        }

        @Override
        public void onReady() {
            ready = true;
            loadingIndicator.setVisibility(View.GONE);
            errorContainer.setVisibility(View.GONE);

            updateTools();

            boolean tracks = renderer != null && renderer.tracksProgress();
            readingProgressBar.setVisibility(tracks ? View.VISIBLE : View.INVISIBLE);

            updateProgressBar();
        }

        @Override
        public void onError(String message, boolean canRetry) {
            ready = false;
            loadingIndicator.setVisibility(View.GONE);

            if (renderer != null) {
                renderer.getView().setVisibility(View.INVISIBLE);
            }

            hideTools();
            readingProgressBar.setVisibility(View.INVISIBLE);
            setTopBarVisible(true, false);

            tvError.setText(message);
            btnRetry.setVisibility(canRetry ? View.VISIBLE : View.GONE);
            errorContainer.setVisibility(View.VISIBLE);
        }

        @Override
        public void onScrolled(int scrollY, int delta) {
            handleScrollForTopBar(scrollY, delta);
        }

        @Override
        public void onPositionChanged() {
            updateProgressBar();
        }

        @Override
        public FragmentManager getHostFragmentManager() {
            return getSupportFragmentManager();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_viewer);

        density = getResources().getDisplayMetrics().density;

        initializeViews();
        configureSystemBars();

        if (AppPreferences.isKeepScreenOn(this)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }

        uriString = getIntent().getStringExtra("document_uri");
        String fileName = getIntent().getStringExtra("document_name");
        documentType = getIntent().getStringExtra("document_type");

        tvFileName.setText(fileName);

        applyAppearance();
        bindListeners();

        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (searchActive) {
                            closeSearch();
                        } else {
                            setEnabled(false);
                            getOnBackPressedDispatcher().onBackPressed();
                        }
                    }
                }
        );

        if (uriString == null) {
            host.onError(getString(R.string.viewer_error_access), false);
            return;
        }

        loadDocument();
    }

    private void initializeViews() {
        viewerRoot = findViewById(R.id.viewerRoot);
        readerContainer = findViewById(R.id.readerContainer);
        loadingIndicator = findViewById(R.id.loadingIndicator);
        errorContainer = findViewById(R.id.errorContainer);
        topBar = findViewById(R.id.topBar);
        searchBar = findViewById(R.id.searchBar);
        btnRetry = findViewById(R.id.btnRetry);
        tvFileName = findViewById(R.id.tvFileName);
        tvError = findViewById(R.id.tvError);
        btnTypography = findViewById(R.id.btnTypography);
        searchCount = findViewById(R.id.searchCount);
        searchInput = findViewById(R.id.searchInput);
        btnBack = findViewById(R.id.btnBack);
        btnSearch = findViewById(R.id.btnSearch);
        btnToc = findViewById(R.id.btnToc);
        btnMore = findViewById(R.id.btnMore);
        searchPrevious = findViewById(R.id.searchPrevious);
        searchNext = findViewById(R.id.searchNext);
        searchClose = findViewById(R.id.searchClose);
        readingProgressBar = findViewById(R.id.readingProgressBar);
    }

    private void bindListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnRetry.setOnClickListener(v -> loadDocument());
        btnSearch.setOnClickListener(v -> openSearch());
        btnToc.setOnClickListener(v -> showToc());
        btnMore.setOnClickListener(v -> showMoreMenu());

        btnTypography.setOnClickListener(v ->
                new ReadingSheet(
                        this,
                        !"XML".equals(documentType),
                        this::applyAppearance
                ).show()
        );

        searchClose.setOnClickListener(v -> closeSearch());
        searchNext.setOnClickListener(v -> goToNextMatch());
        searchPrevious.setOnClickListener(v -> goToPreviousMatch());

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                handler.removeCallbacks(searchRunnable);
                handler.postDelayed(searchRunnable, SEARCH_DEBOUNCE_MS);
            }
        });

        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                goToNextMatch();
                return true;
            }
            return false;
        });

        gestureDetector = new GestureDetector(
                this,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onSingleTapUp(MotionEvent event) {
                        handleTap(event);
                        return false;
                    }
                }
        );
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        gestureDetector.onTouchEvent(event);
        return super.dispatchTouchEvent(event);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);

        if (hasFocus) {
            hideSystemBars();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveReadingProgress();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        releaseRenderer();
        executor.shutdown();
    }

    private void configureSystemBars() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(
                        getWindow(),
                        getWindow().getDecorView()
                );

        controller.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        );

        controller.hide(WindowInsetsCompat.Type.systemBars());
    }

    private void hideSystemBars() {
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).hide(WindowInsetsCompat.Type.systemBars());
    }

    private int dp(int value) {
        return Math.round(value * density);
    }

    private void applyAppearance() {
        appearance = ReadingAppearance.load(this);
        palette = ReaderPalette.resolve(this, appearance.theme);

        viewerRoot.setBackgroundColor(palette.background);
        topBar.setBackgroundColor(palette.bar);
        searchBar.setBackgroundColor(palette.bar);

        tvFileName.setTextColor(palette.text);
        btnTypography.setTextColor(palette.text);
        searchInput.setTextColor(palette.text);
        searchInput.setHintTextColor(palette.secondaryText);
        searchCount.setTextColor(palette.secondaryText);
        tvError.setTextColor(palette.secondaryText);

        ColorStateList tint = ColorStateList.valueOf(palette.text);

        ImageButton[] icons = {
                btnBack, btnSearch, btnToc, btnMore,
                searchPrevious, searchNext, searchClose
        };

        for (ImageButton icon : icons) {
            ImageViewCompat.setImageTintList(icon, tint);
        }

        readingProgressBar.setIndicatorColor(palette.accent);
        readingProgressBar.setTrackColor(
                ColorUtils.setAlphaComponent(palette.text, 30)
        );

        if (renderer != null) {
            renderer.applyAppearance(appearance, palette);
        }
    }

    private boolean isJetpackPdfSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && SdkExtensions.getExtensionVersion(Build.VERSION_CODES.S) >= 13;
    }

    private DocumentRenderer createRenderer() {
        if (documentType == null) {
            return null;
        }

        Uri uri = Uri.parse(uriString);

        if ("PDF".equals(documentType)) {
            return isJetpackPdfSupported()
                    ? new PdfJetpackRenderer(this, host, uri)
                    : new PdfFallbackRenderer(this, host, uri);
        }

        if ("TEXT".equals(documentType)
                || "MARKDOWN".equals(documentType)
                || "XML".equals(documentType)) {
            return new TextRenderer(
                    this,
                    host,
                    DocumentTypeResolver.DocumentType.valueOf(documentType),
                    uri
            );
        }

        return null;
    }

    private void loadDocument() {
        releaseRenderer();
        hideTools();
        readingProgressBar.setVisibility(View.INVISIBLE);
        setTopBarVisible(true, false);
        host.onLoading();

        executor.execute(() -> {
            Float saved =
                    AppDatabase.getInstance(getApplicationContext())
                            .recentDocumentDao()
                            .getProgress(uriString);

            float progress = saved == null ? 0f : saved;

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                startRenderer(progress);
            });
        });
    }

    private void startRenderer(float progress) {
        DocumentRenderer created = createRenderer();

        if (created == null) {
            host.onError(getString(R.string.viewer_error_format), false);
            return;
        }

        renderer = created;

        readerContainer.addView(
                created.getView(),
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                )
        );

        created.applyAppearance(appearance, palette);
        created.load(progress);
    }

    private void releaseRenderer() {
        if (searchActive) {
            closeSearch();
        }

        if (renderer != null) {
            readerContainer.removeView(renderer.getView());
            renderer.release();
            renderer = null;
        }

        ready = false;
    }

    private void hideTools() {
        btnSearch.setVisibility(View.GONE);
        btnToc.setVisibility(View.GONE);
        btnTypography.setVisibility(View.GONE);
        btnMore.setVisibility(View.GONE);
    }

    private void updateTools() {
        boolean has = renderer != null;

        btnSearch.setVisibility(has && renderer.supportsSearch() ? View.VISIBLE : View.GONE);
        btnToc.setVisibility(has && !renderer.getToc().isEmpty() ? View.VISIBLE : View.GONE);
        btnTypography.setVisibility(has && renderer.supportsTypography() ? View.VISIBLE : View.GONE);
        btnMore.setVisibility(has && renderer.supportsBookmarks() ? View.VISIBLE : View.GONE);
    }

    private void updateProgressBar() {
        if (renderer == null || !ready || !renderer.tracksProgress()) {
            return;
        }

        readingProgressBar.setProgressCompat(
                Math.round(Math.max(0f, renderer.getProgress()) * 100f),
                true
        );
    }

    private void setTopBarVisible(boolean visible, boolean animate) {
        if (topBarVisible == visible) {
            return;
        }

        topBarVisible = visible;
        scrollAccumulator = 0;

        float target = visible ? 0f : -(dp(TOP_BAR_HEIGHT_DP) + dp(8));

        topBar.animate().cancel();

        if (animate) {
            topBar.animate()
                    .translationY(target)
                    .setDuration(TOP_BAR_ANIMATION_MS)
                    .start();
        } else {
            topBar.setTranslationY(target);
        }
    }

    private void handleScrollForTopBar(int scrollY, int delta) {
        if (renderer == null || !ready || searchActive || !renderer.isLarge()) {
            return;
        }

        if (scrollY <= dp(TOP_BAR_HEIGHT_DP)) {
            setTopBarVisible(true, true);
            return;
        }

        if (delta * scrollAccumulator < 0) {
            scrollAccumulator = 0;
        }

        scrollAccumulator += delta;

        if (scrollAccumulator > dp(SCROLL_TRIGGER_DP)) {
            setTopBarVisible(false, true);
        } else if (scrollAccumulator < -dp(SCROLL_TRIGGER_DP)) {
            setTopBarVisible(true, true);
        }
    }

    private void handleTap(MotionEvent event) {
        if (renderer == null || !ready || searchActive || !renderer.tracksProgress()) {
            return;
        }

        if (topBarVisible) {
            int[] location = new int[2];
            topBar.getLocationOnScreen(location);

            if (event.getRawY() <= location[1] + topBar.getHeight()) {
                return;
            }
        }

        setTopBarVisible(!topBarVisible, true);
    }

    private void openSearch() {
        if (renderer == null || !renderer.supportsSearch()) {
            return;
        }

        searchActive = true;
        setTopBarVisible(false, true);
        searchBar.setVisibility(View.VISIBLE);
        searchInput.requestFocus();

        handler.postDelayed(() -> {
            InputMethodManager imm = getSystemService(InputMethodManager.class);

            if (imm != null) {
                imm.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 100);
    }

    private void closeSearch() {
        handler.removeCallbacks(searchRunnable);
        searchActive = false;

        InputMethodManager imm = getSystemService(InputMethodManager.class);

        if (imm != null) {
            imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
        }

        searchInput.setText("");
        searchCount.setText("");
        searchBar.setVisibility(View.GONE);

        if (renderer != null) {
            renderer.clearSearch();
        }

        setTopBarVisible(true, false);
    }

    private void runSearch() {
        if (renderer == null) {
            return;
        }

        renderer.search(searchInput.getText().toString());
        updateSearchCounter();
    }

    private void goToNextMatch() {
        if (renderer == null) {
            return;
        }

        renderer.searchNext();
        updateSearchCounter();
    }

    private void goToPreviousMatch() {
        if (renderer == null) {
            return;
        }

        renderer.searchPrevious();
        updateSearchCounter();
    }

    private void updateSearchCounter() {
        if (renderer == null || searchInput.getText().length() == 0) {
            searchCount.setText("");
            return;
        }

        int total = renderer.getSearchCount();

        if (total == 0) {
            searchCount.setText(R.string.search_none);
        } else {
            searchCount.setText(
                    getString(
                            R.string.search_counter,
                            renderer.getSearchIndex(),
                            total
                    )
            );
        }
    }

    private void showToc() {
        if (renderer == null || renderer.getToc().isEmpty()) {
            return;
        }

        new TocSheet(
                this,
                renderer.getToc(),
                entry -> renderer.goToToc(entry)
        ).show();
    }

    private void showMoreMenu() {
        PopupMenu popup = new PopupMenu(this, btnMore);
        popup.getMenuInflater().inflate(R.menu.viewer_menu, popup.getMenu());

        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();

            if (id == R.id.menu_add_bookmark) {
                addBookmark();
                return true;
            }

            if (id == R.id.menu_bookmarks) {
                new BookmarksSheet(
                        this,
                        uriString,
                        bookmark -> {
                            if (renderer != null) {
                                renderer.goToProgress(bookmark.position);
                            }
                        }
                ).show();
                return true;
            }

            if (id == R.id.menu_go_to) {
                showGoToDialog();
                return true;
            }

            return false;
        });

        popup.show();
    }

    private void addBookmark() {
        if (renderer == null) {
            return;
        }

        float position = Math.max(0f, renderer.getProgress());
        String label = renderer.getPositionLabel();

        Bookmark bookmark = new Bookmark();
        bookmark.documentUri = uriString;
        bookmark.position = position;
        bookmark.label = label.isEmpty()
                ? getString(R.string.bookmark_position_label, Math.round(position * 100f))
                : label;
        bookmark.createdAt = System.currentTimeMillis();

        executor.execute(() -> {
            AppDatabase.getInstance(getApplicationContext())
                    .bookmarkDao()
                    .insert(bookmark);

            runOnUiThread(() ->
                    Snackbar.make(
                            findViewById(android.R.id.content),
                            R.string.bookmark_added,
                            Snackbar.LENGTH_SHORT
                    ).show()
            );
        });
    }

    private void showGoToDialog() {
        if (renderer == null) {
            return;
        }

        View view = getLayoutInflater().inflate(R.layout.dialog_goto, null);
        Slider slider = view.findViewById(R.id.sliderGoTo);
        TextView tvValue = view.findViewById(R.id.tvGoToValue);

        int current = Math.round(Math.max(0f, renderer.getProgress()) * 100f);

        slider.setValue(current);
        tvValue.setText(getString(R.string.recent_progress_percent, current));

        slider.addOnChangeListener((s, value, fromUser) ->
                tvValue.setText(
                        getString(R.string.recent_progress_percent, Math.round(value))
                )
        );

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.goto_title)
                .setView(view)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.goto_confirm, (dialog, which) -> {
                    if (renderer != null) {
                        renderer.goToProgress(slider.getValue() / 100f);
                    }
                })
                .show();
    }

    private void saveReadingProgress() {
        if (renderer == null || !ready || !renderer.tracksProgress() || uriString == null) {
            return;
        }

        float progress = renderer.getProgress();

        if (progress < 0f) {
            return;
        }

        String uriValue = uriString;

        executor.execute(() ->
                AppDatabase.getInstance(getApplicationContext())
                        .recentDocumentDao()
                        .updateProgress(uriValue, progress)
        );
    }
}