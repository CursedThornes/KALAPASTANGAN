package com.java.KALAPASTANGAN.battle;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RhythmChartTest {
    @Test
    public void loadsExistingChartWithThreeQuietGapSections() throws IOException {
        String text = new String(Files.readAllBytes(
            Paths.get("..", "assets", "Charts", "luna_phase1.csv")), StandardCharsets.UTF_8);
        RhythmChart chart = RhythmChart.parse(text);

        assertEquals(116, chart.notes.size());
        assertEquals(3, chart.sections.size());
        assertEquals("OPENING", chart.sections.get(0).name);
        assertEquals("THE POOL", chart.sections.get(1).name);
        assertEquals("QUIET STRETCH", chart.sections.get(2).name);
        assertTrue(chart.sections.get(1).start > chart.sections.get(0).end);
        assertTrue(chart.sections.get(2).start > chart.sections.get(1).end);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNotesOutsideDefinedSections() {
        RhythmChart.parse("# section,0,1000,ONLY\n1500,0,-1\n");
    }
}
