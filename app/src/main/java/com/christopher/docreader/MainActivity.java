package com.christopher.docreader;

import android.content.Intent;
import android.content.res.Configuration;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final int MAX_RECENTS = 30;

    private ActivityResultLauncher<String[]> openDocumentLauncher;

    private RecyclerView recyclerRecent;
    private TextView tvNoRecent;
    private View btnClearRecent;
    private ImageButton btnTheme;

    private final ExecutorService databaseExecutor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button btnOpenDocument = findViewById(R.id.btnOpenDocument);

        recyclerRecent = findViewById(R.id.recyclerRecent);
        tvNoRecent = findViewById(R.id.tvNoRecent);
        btnClearRecent = findViewById(R.id.btnClearRecent);
        btnTheme = findViewById(R.id.btnTheme);
        ImageButton btnSettings = findViewById(R.id.btnSettings);

        recyclerRecent.setLayoutManager(new LinearLayoutManager(this));

        openDocumentLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.OpenDocument(),
                        uri -> {
                            if (uri != null) {
                                openDocument(uri);
                            }
                        }
                );

        btnOpenDocument.setOnClickListener(v ->
                openDocumentLauncher.launch(new String[]{"*/*"})
        );

        btnClearRecent.setOnClickListener(v -> confirmClearRecent());

        updateThemeButton();

        btnTheme.setOnClickListener(v -> AppPreferences.setThemeMode(
                this,
                isNightMode()
                        ? AppPreferences.THEME_LIGHT
                        : AppPreferences.THEME_DARK
        ));

        btnSettings.setOnClickListener(v -> new SettingsSheet(this).show());

        cleanImportedCopies();

        if (savedInstanceState == null) {
            handleViewIntent(getIntent());
        }

        loadRecentDocuments();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (recyclerRecent != null) {
            loadRecentDocuments();
        }
    }

    private void handleViewIntent(Intent intent) {
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())) {
            return;
        }

        Uri uri = intent.getData();

        if (uri == null) {
            return;
        }

        intent.setData(null);
        openDocument(uri);
    }

    private void cleanImportedCopies() {
        databaseExecutor.execute(() -> {
            List<RecentDocument> documents =
                    AppDatabase.getInstance(getApplicationContext())
                            .recentDocumentDao()
                            .getAll();

            DocumentImporter.cleanOrphans(getApplicationContext(), documents);

            AppDatabase.getInstance(getApplicationContext())
                    .bookmarkDao()
                    .deleteOrphans();
        });
    }

    private boolean isNightMode() {
        int mask = getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mask == Configuration.UI_MODE_NIGHT_YES;
    }

    private void updateThemeButton() {
        boolean night = isNightMode();

        btnTheme.setImageResource(
                night ? R.drawable.ic_light_mode : R.drawable.ic_dark_mode
        );
        btnTheme.setContentDescription(
                getString(
                        night
                                ? R.string.cd_use_light_theme
                                : R.string.cd_use_dark_theme
                )
        );
    }

    private void loadRecentDocuments() {
        databaseExecutor.execute(() -> {
            List<RecentDocument> documents =
                    AppDatabase.getInstance(getApplicationContext())
                            .recentDocumentDao()
                            .getAll();

            runOnUiThread(() -> {
                if (documents.isEmpty()) {
                    tvNoRecent.setVisibility(View.VISIBLE);
                    btnClearRecent.setVisibility(View.GONE);
                    recyclerRecent.setVisibility(View.GONE);
                } else {
                    tvNoRecent.setVisibility(View.GONE);
                    btnClearRecent.setVisibility(View.VISIBLE);
                    recyclerRecent.setVisibility(View.VISIBLE);

                    recyclerRecent.setAdapter(
                            new RecentDocumentAdapter(
                                    documents,
                                    this::openRecentDocument,
                                    this::removeRecentDocument
                            )
                    );
                }
            });
        });
    }

    private void confirmClearRecent() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.recent_clear_title)
                .setMessage(R.string.recent_clear_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.recent_clear, (dialog, which) ->
                        databaseExecutor.execute(() -> {
                            AppDatabase.getInstance(getApplicationContext())
                                    .recentDocumentDao()
                                    .deleteAll();

                            runOnUiThread(this::loadRecentDocuments);
                        })
                )
                .show();
    }

    private void removeRecentDocument(RecentDocument document) {
        databaseExecutor.execute(() -> {
            AppDatabase.getInstance(getApplicationContext())
                    .recentDocumentDao()
                    .deleteByUri(document.getUri());

            runOnUiThread(() -> {
                loadRecentDocuments();

                Snackbar.make(
                                findViewById(android.R.id.content),
                                R.string.recent_removed,
                                Snackbar.LENGTH_LONG
                        )
                        .setAction(R.string.action_undo, v -> restoreRecentDocument(document))
                        .show();
            });
        });
    }

    private void restoreRecentDocument(RecentDocument document) {
        databaseExecutor.execute(() -> {
            AppDatabase.getInstance(getApplicationContext())
                    .recentDocumentDao()
                    .insert(document);

            runOnUiThread(this::loadRecentDocuments);
        });
    }

    private void openRecentDocument(RecentDocument document) {
        DocumentTypeResolver.DocumentType type =
                DocumentTypeResolver.resolve(
                        document.getExtension(),
                        document.getMimeType()
                );

        databaseExecutor.execute(() -> {
            RecentDocumentDao dao =
                    AppDatabase.getInstance(getApplicationContext())
                            .recentDocumentDao();

            boolean accessible = isUriAccessible(document.getUri());

            if (accessible) {
                dao.touch(document.getUri(), System.currentTimeMillis());
            } else {
                dao.deleteByUri(document.getUri());
            }

            runOnUiThread(() -> {
                if (accessible) {
                    startViewer(
                            document.getUri(),
                            document.getName(),
                            type
                    );
                } else {
                    loadRecentDocuments();
                    showMessage(getString(R.string.file_unavailable));
                }
            });
        });
    }

    private void openDocument(Uri uri) {
        String fileName = getFileName(uri);
        String mimeType = getContentResolver().getType(uri);
        String extension = getFileExtension(fileName);

        DocumentTypeResolver.DocumentType type =
                DocumentTypeResolver.resolve(extension, mimeType);

        Log.d(
                "DocReader",
                "Nome: " + fileName
                        + " | MIME: " + mimeType
                        + " | Extensão: " + extension
                        + " | Tipo: " + type
        );

        if (!isViewable(type)) {
            showMessage(
                    getString(
                            R.string.unsupported_format,
                            extension.isEmpty()
                                    ? getString(R.string.unsupported_unknown)
                                    : "." + extension
                    )
            );
            return;
        }

        boolean persistable =
                DocumentImporter.takePersistablePermission(this, uri);

        databaseExecutor.execute(() -> {
            Uri storedUri = uri;

            if (!persistable) {
                try {
                    storedUri = DocumentImporter.importCopy(
                            getApplicationContext(),
                            uri,
                            fileName
                    );
                } catch (IOException e) {
                    runOnUiThread(() ->
                            showMessage(getString(R.string.import_failed))
                    );
                    return;
                }
            }

            String uriString = storedUri.toString();

            RecentDocumentDao dao =
                    AppDatabase.getInstance(getApplicationContext())
                            .recentDocumentDao();

            Float savedProgress = dao.getProgress(uriString);

            dao.insert(
                    new RecentDocument(
                            fileName,
                            uriString,
                            mimeType,
                            extension,
                            System.currentTimeMillis(),
                            savedProgress == null ? 0f : savedProgress
                    )
            );

            dao.trim(MAX_RECENTS);

            runOnUiThread(() -> startViewer(uriString, fileName, type));
        });
    }

    private boolean isViewable(DocumentTypeResolver.DocumentType type) {
        return type == DocumentTypeResolver.DocumentType.TEXT
                || type == DocumentTypeResolver.DocumentType.MARKDOWN
                || type == DocumentTypeResolver.DocumentType.PDF
                || type == DocumentTypeResolver.DocumentType.XML;
    }

    private boolean isUriAccessible(String uriString) {
        try (InputStream inputStream =
                     getContentResolver().openInputStream(Uri.parse(uriString))) {
            return inputStream != null;
        } catch (IOException | SecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    private void showMessage(String message) {
        Snackbar.make(
                findViewById(android.R.id.content),
                message,
                Snackbar.LENGTH_LONG
        ).show();
    }

    private void startViewer(
            String uri,
            String name,
            DocumentTypeResolver.DocumentType type
    ) {
        Intent intent = new Intent(this, ViewerActivity.class);
        intent.putExtra("document_uri", uri);
        intent.putExtra("document_name", name);
        intent.putExtra("document_type", type.name());
        startActivity(intent);
    }

    private String getFileName(Uri uri) {
        String fileName = null;

        if ("content".equals(uri.getScheme())) {
            try (Cursor cursor =
                         getContentResolver().query(uri, null, null, null, null)) {

                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex =
                            cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);

                    if (nameIndex >= 0) {
                        fileName = cursor.getString(nameIndex);
                    }
                }
            } catch (RuntimeException e) {
                fileName = null;
            }
        }

        if (fileName == null) {
            fileName = uri.getLastPathSegment();
        }

        return fileName;
    }

    private String getFileExtension(String fileName) {
        if (fileName == null) {
            return "";
        }

        int dotIndex = fileName.lastIndexOf('.');

        if (dotIndex == -1 || dotIndex == fileName.length() - 1) {
            return "";
        }

        return fileName.substring(dotIndex + 1).toLowerCase();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        databaseExecutor.shutdown();
    }
}