package com.christopher.docreader;

import android.view.View;

import androidx.fragment.app.FragmentManager;

import java.util.Collections;
import java.util.List;

public interface DocumentRenderer {

    interface Host {
        void onLoading();

        void onReady();

        void onError(String message, boolean canRetry);

        void onScrolled(int scrollY, int delta);

        void onPositionChanged();

        FragmentManager getHostFragmentManager();
    }

    View getView();

    void load(float initialProgress);

    void release();

    default void applyAppearance(ReadingAppearance appearance, ReaderPalette palette) {
    }

    default boolean supportsSearch() {
        return false;
    }

    default boolean supportsTypography() {
        return false;
    }

    default boolean supportsBookmarks() {
        return false;
    }

    default boolean tracksProgress() {
        return false;
    }

    default boolean isLarge() {
        return false;
    }

    default float getProgress() {
        return -1f;
    }

    default void goToProgress(float progress) {
    }

    default String getPositionLabel() {
        return "";
    }

    default List<TocEntry> getToc() {
        return Collections.emptyList();
    }

    default void goToToc(TocEntry entry) {
    }

    default int search(String query) {
        return 0;
    }

    default int searchNext() {
        return 0;
    }

    default int searchPrevious() {
        return 0;
    }

    default void clearSearch() {
    }

    default int getSearchCount() {
        return 0;
    }

    default int getSearchIndex() {
        return 0;
    }
}