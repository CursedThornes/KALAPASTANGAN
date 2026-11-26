package com.java.KALAPASTANGAN;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

import java.util.Locale;

public final class GameSaveSlots {
    public static final int SLOT_COUNT = 3;

    public static final class Slot {
        public final boolean exists;
        public final String chapter;
        public final String chapterTitle;
        public final float playSeconds;

        private Slot(boolean exists, String chapter, String chapterTitle, float playSeconds) {
            this.exists = exists;
            this.chapter = chapter;
            this.chapterTitle = chapterTitle;
            this.playSeconds = playSeconds;
        }
    }

    private static final String PREFERENCES_NAME = "kalapastangan-saves";

    private GameSaveSlots() {
    }

    public static Slot load(int index) {
        validateIndex(index);
        Preferences preferences = preferences();
        String prefix = prefix(index);
        if (!preferences.getBoolean(prefix + "exists", false)) {
            return new Slot(false, "", "", 0f);
        }

        String chapter = preferences.getString(prefix + "chapter", "");
        String title = preferences.getString(prefix + "title", "");
        float playSeconds = preferences.getFloat(prefix + "playSeconds", -1f);
        if (chapter.isEmpty() || title.isEmpty() || playSeconds < 0f
            || Float.isNaN(playSeconds) || Float.isInfinite(playSeconds)) {
            throw new IllegalStateException("Save slot " + (index + 1) + " contains invalid data.");
        }
        return new Slot(true, chapter, title, playSeconds);
    }

    public static boolean hasAny() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (load(i).exists) return true;
        }
        return false;
    }

    public static void createNew(int index) {
        validateIndex(index);
        write(index, "FOOL", "The Hallway", 0f);
    }

    public static void updateProgress(int index, String chapter, String title, float playSeconds) {
        validateIndex(index);
        if (chapter == null || chapter.trim().isEmpty()) {
            throw new IllegalArgumentException("chapter cannot be empty");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("chapter title cannot be empty");
        }
        if (playSeconds < 0f || Float.isNaN(playSeconds) || Float.isInfinite(playSeconds)) {
            throw new IllegalArgumentException("play time must be finite and nonnegative");
        }
        if (!load(index).exists) {
            throw new IllegalStateException("Cannot update an empty save slot: " + (index + 1));
        }
        write(index, chapter.trim(), title.trim(), playSeconds);
    }

    public static void delete(int index) {
        validateIndex(index);
        Preferences preferences = preferences();
        String prefix = prefix(index);
        preferences.putBoolean(prefix + "exists", false);
        preferences.remove(prefix + "chapter");
        preferences.remove(prefix + "title");
        preferences.remove(prefix + "playSeconds");
        preferences.flush();
    }

    public static String formatPlayTime(float seconds) {
        int total = Math.max(0, (int) seconds);
        int hours = total / 3600;
        int minutes = (total % 3600) / 60;
        int remainder = total % 60;
        return hours > 0
            ? String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, remainder)
            : String.format(Locale.ROOT, "%02d:%02d", minutes, remainder);
    }

    private static void write(int index, String chapter, String title, float playSeconds) {
        Preferences preferences = preferences();
        String prefix = prefix(index);
        preferences.putBoolean(prefix + "exists", true);
        preferences.putString(prefix + "chapter", chapter);
        preferences.putString(prefix + "title", title);
        preferences.putFloat(prefix + "playSeconds", playSeconds);
        preferences.flush();
    }

    private static Preferences preferences() {
        return Gdx.app.getPreferences(PREFERENCES_NAME);
    }

    private static String prefix(int index) {
        return "slot." + index + ".";
    }

    private static void validateIndex(int index) {
        if (index < 0 || index >= SLOT_COUNT) {
            throw new IllegalArgumentException("Save slot index out of range: " + index);
        }
    }
}
