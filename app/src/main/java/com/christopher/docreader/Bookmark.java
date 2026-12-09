package com.christopher.docreader;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "bookmarks",
        indices = {
                @Index(value = {"documentUri"})
        }
)
public class Bookmark {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String documentUri = "";

    public float position;

    @NonNull
    public String label = "";

    public long createdAt;
}