package com.christopher.docreader;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public final class AppPreferences {

    public static final String THEME_SYSTEM = "system";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    public static final String FONT_SANS = "sans";
    public static final String FONT_SERIF = "serif";
    public static final String FONT_MONO = "mono";

    public static final String READING_AUTO = "auto";
    public static final String READING_LIGHT = "light";
    public static final String READING_SEPIA = "sepia";
    public static final String READING_DARK = "dark";

    public static final float DEFAULT_TEXT_SIZE = 16f;
    public static final float MIN_TEXT_SIZE = 12f;
    public static final float MAX_TEXT_SIZE = 30f;
    public static final float TEXT_SIZE_STEP = 2f;

    public static final float LINE_SPACING_COMPACT = 1.0f;
    public static final float LINE_SPACING_NORMAL = 1.25f;
    public static final float LINE_SPACING_WIDE = 1.5f;

    public static final int MARGIN_NARROW_DP = 12;
    public static final int MARGIN_MEDIUM_DP = 20;
    public static final int MARGIN_WIDE_DP = 32;

    private static final String PREFS_NAME = "docreader_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_TEXT_SIZE = "text_size_sp";
    private static final String KEY_KEEP_SCREEN_ON = "keep_screen_on";
    private static final String KEY_FONT_FAMILY = "font_family";
    private static final String KEY_LINE_SPACING = "line_spacing";
    private static final String KEY_MARGIN_DP = "margin_dp";
    private static final String KEY_READING_THEME = "reading_theme";

    private AppPreferences() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String getThemeMode(Context context) {
        return prefs(context).getString(KEY_THEME_MODE, THEME_SYSTEM);
    }

    public static void setThemeMode(Context context, String mode) {
        prefs(context).edit().putString(KEY_THEME_MODE, mode).apply();
        applyTheme(context);
    }

    public static void applyTheme(Context context) {
        switch (getThemeMode(context)) {
            case THEME_LIGHT:
                AppCompatDelegate.setDefaultNightMode(
                        AppCompatDelegate.MODE_NIGHT_NO
                );
                break;

            case THEME_DARK:
                AppCompatDelegate.setDefaultNightMode(
                        AppCompatDelegate.MODE_NIGHT_YES
                );
                break;

            default:
                AppCompatDelegate.setDefaultNightMode(
                        AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                );
                break;
        }
    }

    public static float getTextSize(Context context) {
        float size = prefs(context).getFloat(KEY_TEXT_SIZE, DEFAULT_TEXT_SIZE);
        return Math.max(MIN_TEXT_SIZE, Math.min(MAX_TEXT_SIZE, size));
    }

    public static void setTextSize(Context context, float size) {
        float clamped = Math.max(MIN_TEXT_SIZE, Math.min(MAX_TEXT_SIZE, size));
        prefs(context).edit().putFloat(KEY_TEXT_SIZE, clamped).apply();
    }

    public static boolean isKeepScreenOn(Context context) {
        return prefs(context).getBoolean(KEY_KEEP_SCREEN_ON, false);
    }

    public static void setKeepScreenOn(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply();
    }

    public static String getFontFamily(Context context) {
        return prefs(context).getString(KEY_FONT_FAMILY, FONT_SANS);
    }

    public static void setFontFamily(Context context, String family) {
        prefs(context).edit().putString(KEY_FONT_FAMILY, family).apply();
    }

    public static float getLineSpacing(Context context) {
        return prefs(context).getFloat(KEY_LINE_SPACING, LINE_SPACING_NORMAL);
    }

    public static void setLineSpacing(Context context, float spacing) {
        prefs(context).edit().putFloat(KEY_LINE_SPACING, spacing).apply();
    }

    public static int getMarginDp(Context context) {
        return prefs(context).getInt(KEY_MARGIN_DP, MARGIN_MEDIUM_DP);
    }

    public static void setMarginDp(Context context, int marginDp) {
        prefs(context).edit().putInt(KEY_MARGIN_DP, marginDp).apply();
    }

    public static String getReadingTheme(Context context) {
        return prefs(context).getString(KEY_READING_THEME, READING_AUTO);
    }

    public static void setReadingTheme(Context context, String theme) {
        prefs(context).edit().putString(KEY_READING_THEME, theme).apply();
    }
}