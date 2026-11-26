package com.java.KALAPASTANGAN.battle;

import com.badlogic.gdx.files.FileHandle;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class RhythmChart {
    public static final class Note {
        public final float time;
        public final int firstLane;
        public final int secondLane;
        public final float holdSeconds;

        private Note(float time, int firstLane, int secondLane, float holdSeconds) {
            this.time = time;
            this.firstLane = firstLane;
            this.secondLane = secondLane;
            this.holdSeconds = holdSeconds;
        }

        public int componentCount() {
            return secondLane < 0 ? 1 : 2;
        }
    }

    public static final class Section {
        public final float start;
        public final float end;
        public final String name;

        private Section(float start, float end, String name) {
            this.start = start;
            this.end = end;
            this.name = name;
        }
    }

    public final List<Note> notes = new ArrayList<Note>();
    public final List<Section> sections = new ArrayList<Section>();

    private RhythmChart() {
    }

    public static RhythmChart load(FileHandle file) {
        if (file == null || !file.exists()) {
            throw new IllegalStateException("Luna rhythm chart not found: " + (file == null ? "null" : file.path()));
        }
        return parse(file.readString("UTF-8"));
    }

    public static RhythmChart parse(String text) {
        if (text == null) throw new IllegalArgumentException("Chart text cannot be null.");

        RhythmChart chart = new RhythmChart();
        int previousTimeMs = -1;
        String[] lines = text.split("\\r?\\n");
        for (int lineNumber = 0; lineNumber < lines.length; lineNumber++) {
            String line = lines[lineNumber].trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("#")) {
                String directive = line.substring(1).trim();
                if (directive.toLowerCase(Locale.ROOT).startsWith("section,")) {
                    chart.addSection(directive.substring("section,".length()), lineNumber + 1);
                }
                continue;
            }

            String[] columns = line.split(",");
            if (columns.length != 3 && columns.length != 4) {
                throw invalidLine(lineNumber, "expected time_ms,lane,lane2[,hold_ms]");
            }
            int timeMs = parseInt(columns[0], lineNumber);
            int firstLane = parseInt(columns[1], lineNumber);
            int secondLane = parseInt(columns[2], lineNumber);
            int holdMs = columns.length == 4 ? parseInt(columns[3], lineNumber) : 0;
            if (timeMs < 0 || timeMs < previousTimeMs) {
                throw invalidLine(lineNumber, "note times must be nonnegative and sorted");
            }
            if (firstLane < 0 || firstLane > 3 || secondLane < -1 || secondLane > 3
                || secondLane == firstLane) {
                throw invalidLine(lineNumber, "lane must be 0..3, with lane2 -1 or a different lane");
            }
            if (holdMs < 0 || (holdMs > 0 && secondLane >= 0)) {
                throw invalidLine(lineNumber, "holds must be nonnegative and cannot be chords");
            }
            chart.notes.add(new Note(timeMs / 1000f, firstLane, secondLane, holdMs / 1000f));
            previousTimeMs = timeMs;
        }

        if (chart.notes.isEmpty()) throw new IllegalArgumentException("Luna rhythm chart contains no notes.");
        chart.validateSections();
        return chart;
    }

    private void addSection(String section, int lineNumber) {
        String[] columns = section.split(",", 3);
        if (columns.length != 3) {
            throw invalidLine(lineNumber - 1, "section must be section,start_ms,end_ms,name");
        }
        int startMs = parseInt(columns[0], lineNumber - 1);
        int endMs = parseInt(columns[1], lineNumber - 1);
        String name = columns[2].trim();
        if (startMs < 0 || endMs <= startMs || name.isEmpty()) {
            throw invalidLine(lineNumber - 1, "section needs a nonnegative range and a name");
        }
        sections.add(new Section(startMs / 1000f, endMs / 1000f, name));
    }

    private void validateSections() {
        if (sections.isEmpty()) {
            float end = notes.get(notes.size() - 1).time + 1.5f;
            sections.add(new Section(0f, end, "PHASE 1"));
            return;
        }

        float previousEnd = -1f;
        for (Section section : sections) {
            if (section.start < previousEnd) {
                throw new IllegalArgumentException("Luna chart sections must be sorted and non-overlapping.");
            }
            previousEnd = section.end;
        }
        for (Note note : notes) {
            boolean covered = false;
            for (Section section : sections) {
                if (note.time >= section.start && note.time < section.end
                    && note.time + note.holdSeconds <= section.end) {
                    covered = true;
                    break;
                }
            }
            if (!covered) {
                throw new IllegalArgumentException("Luna chart note at " + note.time
                    + " seconds is outside every section.");
            }
        }
    }

    private static int parseInt(String value, int zeroBasedLine) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid number on Luna chart row "
                + (zeroBasedLine + 1) + ".", ex);
        }
    }

    private static IllegalArgumentException invalidLine(int zeroBasedLine, String reason) {
        return new IllegalArgumentException("Invalid Luna chart row " + (zeroBasedLine + 1) + ": "
            + reason + ".");
    }
}
