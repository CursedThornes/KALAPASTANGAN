package com.java.KALAPASTANGAN.battle;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class RhythmBattleTest {
    @Test
    public void defendKeepsLateGoodHitInsideWidenedWindow() {
        RhythmChart chart = RhythmChart.parse("# section,0,2000,TEST\n1000,0,-1\n");
        RhythmBattle battle = new RhythmBattle();
        battle.load(chart);
        battle.beginSection(chart, 0, 1.6f, 0.5f, false);

        battle.update(0f, 0f);
        battle.update(1.18f, 1.18f);
        battle.press(0);

        assertEquals(1, battle.count(RhythmBattle.GOOD));
        assertEquals(1, battle.combo());
        assertEquals(100, battle.hp());
        assertEquals(0.5f, battle.accuracy(), 0.001f);
    }

    @Test
    public void reasonAssistDropsOneNoteInFour() {
        RhythmChart chart = RhythmChart.parse("# section,0,5000,TEST\n"
            + "1000,0,-1\n2000,1,-1\n3000,2,-1\n4000,3,-1\n");
        RhythmBattle battle = new RhythmBattle();
        battle.load(chart);
        battle.beginSection(chart, 0, 1.2f, 0.8f, true);

        assertEquals(3, battle.sectionTotal());
    }

    @Test
    public void fullSongKeepsNotesAcrossSectionsAndDoesNotStopAtSectionEnd() {
        RhythmChart chart = RhythmChart.parse("# section,0,1000,ONE\n"
            + "# section,2000,3000,TWO\n500,0,-1\n2500,1,-1\n");
        RhythmBattle battle = new RhythmBattle();
        battle.load(chart);
        battle.beginFullSong(chart, 1f, 1f);

        battle.update(0f, 0f);
        battle.update(2.5f, 2.5f);
        battle.press(1);

        assertEquals(2, battle.sectionTotal());
        assertEquals(1, battle.count(RhythmBattle.MISS));
        assertEquals(1, battle.count(RhythmBattle.PERFECT));
        assertEquals(RhythmBattle.Result.RUNNING, battle.update(0.5f, 3f));
    }
}
