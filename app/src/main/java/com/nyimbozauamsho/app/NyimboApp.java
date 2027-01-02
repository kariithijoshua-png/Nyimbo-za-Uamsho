package com.nyimbozauamsho.app;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

/** Applies the saved day/night choice before any screen is created. */
public class NyimboApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        applyNightMode(new Prefs(this).isNightMode());
    }

    public static void applyNightMode(boolean night) {
        AppCompatDelegate.setDefaultNightMode(
                night ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }
}
