package com.nyimbozauamsho.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Prefs {
    public static final String TRANSITION_FLIP = "flip";
    public static final String TRANSITION_SLIDE = "slide";
    public static final String TRANSITION_FADE = "fade";

    private static final String FILE = "nyimbo_prefs";
    private static final String KEY_FONT = "lyrics_font_sp";
    private static final String KEY_TRANSITION = "page_transition";
    private static final String KEY_FAVORITES = "favorite_songs";
    private static final String KEY_NIGHT_MODE = "night_mode";
    public static final int FONT_MIN = 12;
    public static final int FONT_MAX = 28;
    public static final int FONT_DEFAULT = 14;

    private final SharedPreferences prefs;

    public Prefs(Context context) {
        prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public int getFontSp() {
        return prefs.getInt(KEY_FONT, FONT_DEFAULT);
    }

    public void setFontSp(int size) {
        int clamped = Math.max(FONT_MIN, Math.min(FONT_MAX, size));
        prefs.edit().putInt(KEY_FONT, clamped).apply();
    }

    public String getTransition() {
        return prefs.getString(KEY_TRANSITION, TRANSITION_SLIDE);
    }

    public void setTransition(String value) {
        prefs.edit().putString(KEY_TRANSITION, value).apply();
    }

    public boolean isNightMode() {
        return prefs.getBoolean(KEY_NIGHT_MODE, false);
    }

    public void setNightMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_NIGHT_MODE, enabled).apply();
    }

    /** Song numbers the user marked as favourite, in ascending order. */
    public List<Integer> getFavoriteNumbers() {
        List<Integer> numbers = new ArrayList<>();
        for (String value : favoriteSet()) {
            try {
                numbers.add(Integer.parseInt(value));
            } catch (NumberFormatException ignored) {
            }
        }
        Collections.sort(numbers);
        return numbers;
    }

    public boolean isFavorite(int songNumber) {
        return favoriteSet().contains(String.valueOf(songNumber));
    }

    /** Adds the song if it is not a favourite yet, otherwise removes it. Returns the new state. */
    public boolean toggleFavorite(int songNumber) {
        Set<String> favorites = favoriteSet();
        String key = String.valueOf(songNumber);
        boolean nowFavorite = !favorites.remove(key);
        if (nowFavorite) {
            favorites.add(key);
        }
        prefs.edit().putStringSet(KEY_FAVORITES, favorites).apply();
        return nowFavorite;
    }

    // SharedPreferences must never be handed back its own set, so always work on a copy.
    private Set<String> favoriteSet() {
        return new HashSet<>(prefs.getStringSet(KEY_FAVORITES, new HashSet<>()));
    }
}
