package com.boostkar.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

public final class GameFavoritesManager {
    private static final String PREF_NAME = "boostkar_game_favorites";
    private static final String KEY_FAVORITES = "favorite_packages";
    private final SharedPreferences prefs;

    public GameFavoritesManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public Set<String> getFavorites() {
        return new HashSet<>(prefs.getStringSet(KEY_FAVORITES, new HashSet<>()));
    }

    public boolean isFavorite(String packageName) {
        return getFavorites().contains(packageName);
    }

    public void addFavorite(String packageName) {
        Set<String> set = getFavorites();
        if (set.add(packageName)) {
            prefs.edit().putStringSet(KEY_FAVORITES, set).apply();
        }
    }

    public void removeFavorite(String packageName) {
        Set<String> set = getFavorites();
        if (set.remove(packageName)) {
            prefs.edit().putStringSet(KEY_FAVORITES, set).apply();
        }
    }

    public void toggleFavorite(String packageName) {
        if (isFavorite(packageName)) {
            removeFavorite(packageName);
        } else {
            addFavorite(packageName);
        }
    }
}
