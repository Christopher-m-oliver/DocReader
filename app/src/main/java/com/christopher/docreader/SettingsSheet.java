package com.christopher.docreader;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;

public class SettingsSheet {

    private final Activity activity;

    public SettingsSheet(Activity activity) {
        this.activity = activity;
    }

    public void show() {
        View view = LayoutInflater.from(activity)
                .inflate(R.layout.sheet_settings, null);

        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        dialog.setContentView(view);

        bindTheme(view, dialog);
        bindTextSize(view);
        bindKeepScreenOn(view);
        bindVersion(view);

        dialog.show();
    }

    private void bindTheme(View view, BottomSheetDialog dialog) {
        MaterialButtonToggleGroup group = view.findViewById(R.id.themeToggleGroup);

        switch (AppPreferences.getThemeMode(activity)) {
            case AppPreferences.THEME_LIGHT:
                group.check(R.id.btnThemeLight);
                break;
            case AppPreferences.THEME_DARK:
                group.check(R.id.btnThemeDark);
                break;
            default:
                group.check(R.id.btnThemeSystem);
                break;
        }

        group.addOnButtonCheckedListener((toggleGroup, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }

            String mode = AppPreferences.THEME_SYSTEM;

            if (checkedId == R.id.btnThemeLight) {
                mode = AppPreferences.THEME_LIGHT;
            } else if (checkedId == R.id.btnThemeDark) {
                mode = AppPreferences.THEME_DARK;
            }

            if (mode.equals(AppPreferences.getThemeMode(activity))) {
                return;
            }

            dialog.dismiss();
            AppPreferences.setThemeMode(activity, mode);
        });
    }

    private void bindTextSize(View view) {
        Slider slider = view.findViewById(R.id.sliderTextSize);
        TextView tvValue = view.findViewById(R.id.tvTextSizeValue);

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
                        Math.round(slider.getValue())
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
            }
        });
    }

    private void bindKeepScreenOn(View view) {
        MaterialSwitch toggle = view.findViewById(R.id.switchKeepScreenOn);

        toggle.setChecked(AppPreferences.isKeepScreenOn(activity));

        toggle.setOnCheckedChangeListener((button, isChecked) ->
                AppPreferences.setKeepScreenOn(activity, isChecked)
        );
    }

    private void bindVersion(View view) {
        TextView tvVersion = view.findViewById(R.id.tvVersion);

        String version = "";

        try {
            version = activity.getPackageManager()
                    .getPackageInfo(activity.getPackageName(), 0)
                    .versionName;
        } catch (PackageManager.NameNotFoundException e) {
            version = "";
        }

        tvVersion.setText(
                activity.getString(R.string.settings_version, version)
        );
    }
}