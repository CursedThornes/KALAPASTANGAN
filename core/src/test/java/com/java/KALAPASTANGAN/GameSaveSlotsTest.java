package com.java.KALAPASTANGAN;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class GameSaveSlotsTest {
    @Test
    public void formatsPlayTimeAsMinutesOrHours() {
        assertEquals("00:00", GameSaveSlots.formatPlayTime(0f));
        assertEquals("12:34", GameSaveSlots.formatPlayTime(754f));
        assertEquals("1:01:01", GameSaveSlots.formatPlayTime(3661f));
    }
}
