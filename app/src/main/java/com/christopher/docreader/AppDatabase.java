package com.christopher.docreader;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(
        entities = {RecentDocument.class, Bookmark.class},
        version = 2,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase INSTANCE;

    private static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `bookmarks` ("
                            + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                            + "`documentUri` TEXT NOT NULL, "
                            + "`position` REAL NOT NULL, "
                            + "`label` TEXT NOT NULL, "
                            + "`createdAt` INTEGER NOT NULL)"
            );
            database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_bookmarks_documentUri` "
                            + "ON `bookmarks` (`documentUri`)"
            );
        }
    };

    public abstract RecentDocumentDao recentDocumentDao();

    public abstract BookmarkDao bookmarkDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "docreader_database"
                    ).addMigrations(MIGRATION_1_2).build();
                }
            }
        }

        return INSTANCE;
    }
}