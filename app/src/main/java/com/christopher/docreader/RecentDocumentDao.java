package com.christopher.docreader;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface RecentDocumentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(RecentDocument document);

    @Query(
            "SELECT * FROM recent_documents " +
                    "ORDER BY lastOpenedAt DESC"
    )
    List<RecentDocument> getAll();

    @Query("SELECT readingProgress FROM recent_documents WHERE uri = :uri LIMIT 1")
    Float getProgress(String uri);

    @Query("UPDATE recent_documents SET readingProgress = :progress WHERE uri = :uri")
    void updateProgress(String uri, float progress);

    @Query("UPDATE recent_documents SET lastOpenedAt = :openedAt WHERE uri = :uri")
    void touch(String uri, long openedAt);

    @Query("DELETE FROM recent_documents WHERE uri = :uri")
    void deleteByUri(String uri);

    @Query(
            "DELETE FROM recent_documents WHERE id NOT IN (" +
                    "SELECT id FROM recent_documents " +
                    "ORDER BY lastOpenedAt DESC LIMIT :limit)"
    )
    void trim(int limit);

    @Query("DELETE FROM recent_documents")
    void deleteAll();
}