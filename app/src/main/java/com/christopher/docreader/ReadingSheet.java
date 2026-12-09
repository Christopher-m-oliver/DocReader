package com.christopher.docreader;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.slider.Slider;

public class ReadingSheet {

    private interface IndexListener {
        void onSelected(int index);
    }

    private static final String[] FAMILIES = {
            AppPreferences.FONT_SANS,
            AppPreferences.FONT_SERIF,
            AppPreferences.FONT_MONO
    };

    private static final float[] SPACINGS = {
            AppPreferences.LINE_SPACING_COMPACT,
            AppPreferences.LINE_SPACING_NORMAL,
            AppPreferences.LINE_SPACING_WIDE
    };

    private static final int[] MARGINS = {
            AppPreferences.MARGIN_NARROW_DP,
            AppPreferences.MARGIN_MEDIUM_DP,
            AppPreferences.MARGIN_WIDE_DP
    };

    private static final String[] THEMES = {
            AppPreferences.READING_AUTO,
            AppPreferences.READING_LIGHT,
            AppPreferences.READING_SEPIA,
            AppPreferences.READING_DARK
    };

    private final Activity activity;
    private final boolean showFontFamily;
    private final Runnable onChanged;

    public ReadingSheet(Activity activity, boolean showFontFamily, Runnable onChanged) {
        this.activity = activity;
        this.showFontFamily = showFontFamily;
        this.onChanged = onChanged;
    }

    public void show() {
        View view = LayoutInflater.from(activity)
                .inflate(R.layout.sheet_reading, null);

        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        dialog.setContentView(view);

        bindTextSize(view);
        bindFontFamily(view);
        bindLineSpacing(view);
        bindMargins(view);
        bindTheme(view);

        dialog.show();
    }

    private void bindTextSize(View view) {
        Slider slider = view.findViewById(R.id.sliderReadingTextSize);
        TextView tvValue = view.findViewById(R.id.tvReadingTextSizeValue);

        float current = AppPreferences.getTextSize(activity);
        float aligned =
                AppPreferences.MIN_TEXT_SIZE
                        + Math.round(
                        (current - AppPreferences.MIN_TEXT_SIZE)
                                / AppPreferences.TEXT_SIZE_STEP
                ) * AppPreferences.TEXT_SIZE_STEP;

        slider.setValue(
                Math.max(
                        AppPreferences.MIN_TEXT_SIZE,
                        Math.min(AppPreferences.MAX_TEXT_SIZE, aligned)
                )
        );

        tvValue.setText(
                activity.getString(
                        R.string.settings_text_size_value,
                        Math.round(aligned)
                )
        );

        slider.addOnChangeListener((s, value, fromUser) -> {
            tvValue.setText(
                    activity.getString(
                            R.string.settings_text_size_value,
                            Math.round(value)
                    )
            );

            if (fromUser) {
                AppPreferences.setTextSize(activity, value);
                onChanged.run();
            }
        });
    }

    private void bindFontFamily(View view) {
        View row = view.findViewById(R.id.rowFontFamily);
        row.setVisibility(showFontFamily ? View.VISIBLE : View.GONE);

        String current = AppPreferences.getFontFamily(activity);
        int selected = 0;

        for (int i = 0; i < FAMILIES.length; i++) {
            if (FAMILIES[i].equals(current)) {
                selected = i;
            }
        }

        bindGroup(
                view.findViewById(R.id.groupFontFamily),
                new int[]{
                        R.id.btnFamilySans,
                        R.id.btnFamilySerif,
                        R.id.btnFamilyMono
                },
                selected,
                index -> AppPreferences.setFontFamily(activity, FAMILIES[index])
        );
    }

    private void bindLineSpacing(View view) {
        float current = AppPreferences.getLineSpacing(activity);
        int selected = 0;

        for (int i = 1; i < SPACINGS.length; i++) {
            if (Math.abs(SPACINGS[i] - current)
                    < Math.abs(SPACINGS[selected] - current)) {
                selected = i;
            }
        }

        bindGroup(
                view.findViewById(R.id.groupLineSpacing),
                new int[]{
                        R.id.btnSpacingCompact,
                        R.id.btnSpacingNormal,
                        R.id.btnSpacingWide
                },
                selected,
                index -> AppPreferences.setLineSpacing(activity, SPACINGS[index])
        );
    }

    private void bindMargins(View view) {
        int current = AppPreferences.getMarginDp(activity);
        int selected = 0;

        for (int i = 1; i < MARGINS.length; i++) {
            if (Math.abs(MARGINS[i] - current)
                    < Math.abs(MARGINS[selected] - current)) {
                selected = i;
            }
        }

        bindGroup(
                view.findViewById(R.id.groupMargins),
                new int[]{
                        R.id.btnMarginNarrow,
                        R.id.btnMarginMedium,
                        R.id.btnMarginWide
                },
                selected,
                index -> AppPreferences.setMarginDp(activity, MARGINS[index])
        );
    }

    private void bindTheme(View view) {
        String current = AppPreferences.getReadingTheme(activity);
        int selected = 0;

        for (int i = 0; i < THEMES.length; i++) {
            if (THEMES[i].equals(current)) {
                selected = i;
            }
        }

        bindGroup(
                view.findViewById(R.id.groupReadingTheme),
                new int[]{
                        R.id.btnReadingThemeAuto,
                        R.id.btnReadingThemeLight,
                        R.id.btnReadingThemeSepia,
                        R.id.btnReadingThemeDark
                },
                selected,
                index -> AppPreferences.setReadingTheme(activity, THEMES[index])
        );
    }

    private void bindGroup(
            MaterialButtonToggleGroup group,
            int[] ids,
            int selectedIndex,
            IndexListener listener
    ) {
        group.check(ids[selectedIndex]);

        group.addOnButtonCheckedListener((toggleGroup, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }

            for (int i = 0; i < ids.length; i++) {
                if (ids[i] == checkedId) {
                    listener.onSelected(i);
                    onChanged.run();
                    return;
                }
            }
        });
    }
}