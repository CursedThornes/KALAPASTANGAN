package com.java.KALAPASTANGAN;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.math.MathUtils;

public final class GameSettings {
    private static final String PREFERENCES_NAME = "kalapastangan-settings";

    public static float music = 1f;
    public static float sfx = 1f;
    public static float voice = 1f;
    public static float textSpeed = 1f;
    // Select keyboard navigation (false) or mouse navigation (true) in battle.
    public static boolean battleMouse;
    // Debug menu uses U; F5-F8 start battle phases. Enabled by default.
    // Set -Dkalapastangan.debug=false on the game JVM to disable debug controls.
    public static final boolean DEBUG = !"false".equalsIgnoreCase(System.getProperty("kalapastangan.debug"));

    private GameSettings() {
    }

    public static void load() {
        Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
        music = MathUtils.clamp(preferences.getFloat("music", 1f), 0f, 1f);
        sfx = MathUtils.clamp(preferences.getFloat("sfx", 1f), 0f, 1f);
        voice = MathUtils.clamp(preferences.getFloat("voice", 1f), 0f, 1f);
        textSpeed = MathUtils.clamp(preferences.getFloat("textSpeed", 1f), 0.5f, 2f);
        battleMouse = preferences.getBoolean("battleMouse", false);
    }

    public static void save() {
        Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
        preferences.putFloat("music", MathUtils.clamp(music, 0f, 1f));
        preferences.putFloat("sfx", MathUtils.clamp(sfx, 0f, 1f));
        preferences.putFloat("voice", MathUtils.clamp(voice, 0f, 1f));
        preferences.putFloat("textSpeed", MathUtils.clamp(textSpeed, 0.5f, 2f));
        preferences.putBoolean("battleMouse", battleMouse);
        preferences.flush();
    }

    public static float musicVolume() {
        return music * music * 0.72f;
    }

    public static float sfxVolume() {
        return sfx * sfx * 0.82f;
    }

    public static float voiceVolume() {
        return voice * voice * 0.82f;
    }
}
