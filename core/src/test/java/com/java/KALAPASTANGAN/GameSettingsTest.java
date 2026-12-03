package com.java.KALAPASTANGAN;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class GameSettingsTest {
    @Test
    public void audioSlidersUseNormalizedCurvedGains() {
        float oldMusic = GameSettings.music;
        float oldSfx = GameSettings.sfx;
        float oldVoice = GameSettings.voice;
        try {
            GameSettings.music = 0f;
            GameSettings.sfx = 0f;
            GameSettings.voice = 0f;
            assertEquals(0f, GameSettings.musicVolume(), 0f);
            assertEquals(0f, GameSettings.sfxVolume(), 0f);
            assertEquals(0f, GameSettings.voiceVolume(), 0f);

            GameSettings.music = 0.5f;
            GameSettings.sfx = 0.5f;
            GameSettings.voice = 0.5f;
            assertEquals(0.18f, GameSettings.musicVolume(), 0.0001f);
            assertEquals(0.205f, GameSettings.sfxVolume(), 0.0001f);
            assertEquals(0.205f, GameSettings.voiceVolume(), 0.0001f);

            GameSettings.music = 1f;
            GameSettings.sfx = 1f;
            GameSettings.voice = 1f;
            assertEquals(0.72f, GameSettings.musicVolume(), 0.0001f);
            assertEquals(0.82f, GameSettings.sfxVolume(), 0.0001f);
            assertEquals(0.82f, GameSettings.voiceVolume(), 0.0001f);
        } finally {
            GameSettings.music = oldMusic;
            GameSettings.sfx = oldSfx;
            GameSettings.voice = oldVoice;
        }
    }
}
