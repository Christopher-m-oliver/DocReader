package com.christopher.docreader;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface BookmarkDao {

    @Insert
    long insert(Bookmark bookmark);

    @Query(
            "SELECT * FROM bookmarks WHERE documentUri = :uri " +
                    "ORDER BY position ASC, createdAt ASC"
    )
    List<Bookmark> getByDocument(String uri);

    @Query("DELETE FROM bookmarks WHERE id = :id")
    void deleteById(long id);

    @Query(
            "DELETE FROM bookmarks WHERE documentUri NOT IN " +
                    "(SELECT uri FROM recent_documents)"
    )
    void deleteOrphans();
}