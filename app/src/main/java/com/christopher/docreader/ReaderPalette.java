package com.christopher.docreader;

import android.content.Context;

import com.google.android.material.color.MaterialColors;

public final class ReaderPalette {

    public final int background;
    public final int text;
    public final int secondaryText;
    public final int bar;
    public final int accent;
    public final int highlight;
    public final int currentHighlight;
    public final int currentText;

    private ReaderPalette(
            int background,
            int text,
            int secondaryText,
            int bar,
            int accent,
            int highlight,
            int currentHighlight,
            int currentText
    ) {
        this.background = background;
        this.text = text;
        this.secondaryText = secondaryText;
        this.bar = bar;
        this.accent = accent;
        this.highlight = highlight;
        this.currentHighlight = currentHighlight;
        this.currentText = currentText;
    }

    public static ReaderPalette resolve(Context context, String theme) {
        switch (theme) {
            case AppPreferences.READING_LIGHT:
                return new ReaderPalette(
                        0xFFFFFFFF, 0xFF1B1B1F, 0xFF5F6068, 0xFFFFFFFF,
                        0xFF4F46E5, 0x66FFD54F, 0xFFFFB300, 0xFF1B1B1F
                );

            case AppPreferences.READING_SEPIA:
                return new ReaderPalette(
                        0xFFF4ECD8, 0xFF433422, 0xFF7A6A52, 0xFFEBE0C6,
                        0xFF8B5E34, 0x66E0A030, 0xFFE09A1F, 0xFF2B1D0E
                );

            case AppPreferences.READING_DARK:
                return new ReaderPalette(
                        0xFF121214, 0xFFD8D8DC, 0xFF9A9AA2, 0xFF1C1C20,
                        0xFFA5B4FC, 0x66FFD54F, 0xFFFFB300, 0xFF1B1B1F
                );

            default:
                return new ReaderPalette(
                        MaterialColors.getColor(
                                context,
                                android.R.attr.colorBackground,
                                0xFFF6F6FA
                        ),
                        MaterialColors.getColor(
                                context,
                                com.google.android.material.R.attr.colorOnSurface,
                                0xFF1B1B1F
                        ),
                        MaterialColors.getColor(
                                context,
                                com.google.android.material.R.attr.colorOnSurfaceVariant,
                                0xFF5F6068
                        ),
                        MaterialColors.getColor(
                                context,
                                com.google.android.material.R.attr.colorSurface,
                                0xFFFFFFFF
                        ),
                        MaterialColors.getColor(
                                context,
                                androidx.appcompat.R.attr.colorPrimary,
                                0xFF4F46E5
                        ),
                        0x66FFD54F, 0xFFFFB300, 0xFF1B1B1F
                );
        }
    }
}