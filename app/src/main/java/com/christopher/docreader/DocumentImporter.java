package com.christopher.docreader;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class DocumentImporter {

    private static final String IMPORT_DIR = "imports";
    private static final String AUTHORITY_SUFFIX = ".fileprovider";

    private DocumentImporter() {
    }

    public static boolean takePersistablePermission(Context context, Uri uri) {
        try {
            context.getContentResolver().takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    public static Uri importCopy(
            Context context,
            Uri source,
            String displayName
    ) throws IOException {
        File directory = new File(context.getFilesDir(), IMPORT_DIR);

        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Não foi possível criar a pasta de importação");
        }

        File target = new File(
                directory,
                System.currentTimeMillis() + "_" + sanitize(displayName)
        );

        try (InputStream input = context.getContentResolver().openInputStream(source);
             OutputStream output = new FileOutputStream(target)) {

            if (input == null) {
                throw new IOException("Arquivo indisponível");
            }

            byte[] buffer = new byte[16384];
            int read;

            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }

        } catch (IOException | SecurityException e) {
            target.delete();
            throw new IOException("Falha ao importar o arquivo", e);
        }

        return FileProvider.getUriForFile(
                context,
                context.getPackageName() + AUTHORITY_SUFFIX,
                target
        );
    }

    public static void cleanOrphans(
            Context context,
            List<RecentDocument> documents
    ) {
        File directory = new File(context.getFilesDir(), IMPORT_DIR);
        File[] files = directory.listFiles();

        if (files == null) {
            return;
        }

        String authority = context.getPackageName() + AUTHORITY_SUFFIX;
        Set<String> used = new HashSet<>();

        for (RecentDocument document : documents) {
            Uri uri = Uri.parse(document.getUri());

            if (authority.equals(uri.getAuthority())
                    && uri.getLastPathSegment() != null) {
                used.add(uri.getLastPathSegment());
            }
        }

        for (File file : files) {
            if (!used.contains(file.getName())) {
                file.delete();
            }
        }
    }

    private static String sanitize(String name) {
        if (name == null || name.isEmpty()) {
            return "documento";
        }

        return name.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}