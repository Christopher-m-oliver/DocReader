package com.christopher.docreader;

import android.app.Application;
import android.os.Process;

public class DocReaderApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        if (Process.isIsolated()) {
            return;
        }

        AppPreferences.applyTheme(this);
    }
}