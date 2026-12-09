package com.christopher.docreader;

import android.content.Context;

public final class ReadingAppearance {

    public final float textSizeSp;
    public final String fontFamily;
    public final float lineSpacing;
    public final int marginDp;
    public final String theme;

    private ReadingAppearance(
            float textSizeSp,
            String fontFamily,
            float lineSpacing,
            int marginDp,
            String theme
    ) {
        this.textSizeSp = textSizeSp;
        this.fontFamily = fontFamily;
        this.lineSpacing = lineSpacing;
        this.marginDp = marginDp;
        this.theme = theme;
    }

    public static ReadingAppearance load(Context context) {
        return new ReadingAppearance(
                AppPreferences.getTextSize(context),
                AppPreferences.getFontFamily(context),
                AppPreferences.getLineSpacing(context),
                AppPreferences.getMarginDp(context),
                AppPreferences.getReadingTheme(context)
        );
    }
}