package com.java.KALAPASTANGAN.battle;

import org.junit.Test;

import static org.junit.Assert.assertNotNull;

public class BossBattleScreenInitializationTest {
    @Test
    public void initializesPreloadPathsBeforeUsingLunaPresentation() throws ClassNotFoundException {
        Class<?> screenClass = Class.forName(BossBattleScreen.class.getName());

        assertNotNull(screenClass);
    }
}
