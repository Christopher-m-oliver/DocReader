package com.christopher.docreader;

public final class TocEntry {

    public final String title;
    public final int level;
    public final int target;

    public TocEntry(String title, int level, int target) {
        this.title = title;
        this.level = level;
        this.target = target;
    }
}