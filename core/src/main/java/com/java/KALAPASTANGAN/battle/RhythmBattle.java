package com.java.KALAPASTANGAN.battle;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class RhythmBattle {
    public enum Result { RUNNING, DONE, DEAD }

    public static final int LANES = 4;
    public static final int MAX_HP = 100;
    public static final int PERFECT = 0, GREAT = 1, GOOD = 2, MISS = 3;
    public static final String[] JUDGE_NAMES = { "PERFECT", "GREAT", "GOOD", "MISS" };
    public static final String[] KEY_LABELS = { "D", "F", "J", "K" };

    private static final int[] KEYS = {
        Input.Keys.D, Input.Keys.F, Input.Keys.J, Input.Keys.K
    };
    private static final float[] WINDOWS = { 0.045f, 0.090f, 0.135f };
    private static final float MISS_AFTER = 0.150f;
    private static final float HOLD_FORGIVE = 0.12f;
    private static final float APPROACH_TIME = 1.25f;
    private static final float[] HP_DELTA = { 0.6f, 0f, -1f, -7f };
    private static final float[] ACCURACY_VALUE = { 1f, 0.8f, 0.5f, 0f };
    private static final float[] LANE_R = { 0.67f, 0.77f, 0.68f, 0.83f };
    private static final float[] LANE_G = { 0.82f, 0.88f, 0.78f, 0.84f };
    private static final float[] LANE_B = { 1f, 1f, 1f, 1f };

    private static final class Note {
        final float time;
        final float end;
        final int lane;
        final int group;
        final boolean hold;
        int state;

        Note(float time, int lane, int group, float holdSeconds) {
            this.time = time;
            this.end = time + holdSeconds;
            this.lane = lane;
            this.group = group;
            this.hold = holdSeconds > 0.001f;
        }
    }

    private final List<Note> allNotes = new ArrayList<Note>();
    private final List<List<Note>> lanes = new ArrayList<List<Note>>();
    private final int[] head = new int[LANES];
    private final Note[] holding = new Note[LANES];
    private final boolean[] down = new boolean[LANES];
    private final float[] glow = new float[LANES];
    private final int[] sectionCounts = new int[4];
    private final int[] overallCounts = new int[4];

    // dagat at hangin: bawat nota na dumaan sa judge line ay isang bugso
    private static final int WIND_COUNT = 18;
    private static final int RIPPLE_COUNT = 8;
    private static final float RIPPLE_LIFE = 0.55f;
    // perspective highway: makitid at maliit sa horizon, malapad at malaki sa judge line
    private static final float PERSP = 1.8f;
    private static final float FAR = 1f / (1f + PERSP);
    private static final float KEY_PAD_FLARE = 1.08f;
    private final float[] qv = new float[30];
    private float beatSec = 0f;
    private final float[] windX = new float[WIND_COUNT];
    private final float[] windY = new float[WIND_COUNT];
    private final float[] windLen = new float[WIND_COUNT];
    private final float[] windSpd = new float[WIND_COUNT];
    private final float[] windAlpha = new float[WIND_COUNT];
    private final float[] rippleT = new float[RIPPLE_COUNT];
    private final float[] rippleX = new float[RIPPLE_COUNT];
    private final float[] rippleY = new float[RIPPLE_COUNT];
    private final boolean[] rippleMiss = new boolean[RIPPLE_COUNT];
    private int rippleNext, pulseCursor;
    private boolean windReady;
    private float waveT, swell;

    private float ax, ay, aw = 400f, ah = 600f;
    private float now, endTime, hp = MAX_HP, judgeTime, lastOffset, pulse, windowScale = 1f, hpMul = 1f;
    private int combo, maxCombo, sectionTotal, overallTotal, sectionIndex = -1, lastJudge = -1;
    private boolean started, hitPending, missPending, autoPlay;

    public RhythmBattle() {
        for (int i = 0; i < LANES; i++) lanes.add(new ArrayList<Note>());
    }

    public static int laneForKey(int keycode) {
        for (int lane = 0; lane < LANES; lane++) {
            if (KEYS[lane] == keycode) return lane;
        }
        return -1;
    }

    public void load(RhythmChart chart) {
        if (chart == null) throw new IllegalArgumentException("chart cannot be null");
        allNotes.clear();
        for (List<Note> lane : lanes) lane.clear();
        int group = 0;
        for (RhythmChart.Note chartNote : chart.notes) {
            addNote(chartNote.time, chartNote.firstLane, group, chartNote.holdSeconds);
            if (chartNote.secondLane >= 0) addNote(chartNote.time, chartNote.secondLane, group, 0f);
            group++;
        }
        reset();
    }

    private void addNote(float time, int lane, int group, float holdSeconds) {
        Note note = new Note(time, lane, group, holdSeconds);
        allNotes.add(note);
        lanes.get(lane).add(note);
    }

    public void reset() {
        for (Note note : allNotes) note.state = 0;
        Arrays.fill(head, 0);
        Arrays.fill(holding, null);
        Arrays.fill(down, false);
        Arrays.fill(glow, 0f);
        Arrays.fill(sectionCounts, 0);
        Arrays.fill(overallCounts, 0);
        hp = MAX_HP;
        combo = maxCombo = sectionTotal = overallTotal = 0;
        judgeTime = lastOffset = pulse = 0f;
        lastJudge = -1;
        sectionIndex = -1;
        started = hitPending = missPending = false;
        windowScale = hpMul = 1f;
        waveT = swell = 0f;
        pulseCursor = 0;
        rippleNext = 0;
        windReady = false;
        Arrays.fill(rippleT, 0f);
    }

    // auto play: lahat ng nota ay perpektong tinatamaan ng laro mismo
    public void setAutoPlay(boolean on) {
        autoPlay = on;
        if (!on) Arrays.fill(down, false);
    }

    public boolean autoPlay() { return autoPlay; }

    public void setArea(float x, float y, float width, float height) {
        if (width <= 0f || height <= 0f) throw new IllegalArgumentException("Rhythm area must be positive.");
        ax = x;
        ay = y;
        aw = width;
        ah = height;
    }

    // beat lines sa highway: 0 = patayin
    public void setBpm(float bpm) {
        beatSec = bpm > 0f ? 60f / bpm : 0f;
    }

    private float hw() { return aw; }

    private static float scaleAt(float z) { return 1f / (1f + Math.max(z, -0.05f) * PERSP); }

    private float yAt(float s, float judgeY, float top) {
        return judgeY + (top - judgeY) * (1f - s) / (1f - FAR);
    }

    private float xAt(float s, float u) { return ax + aw * 0.5f + u * hw() * s; }

    // gitna ng lane sa judge line, para doon nakasandal ang key labels
    public float laneCenterX(int lane) {
        return xAt(1f, -0.5f + (lane + 0.5f) / LANES);
    }

    // quad na may vertical alpha gradient: BL(x1,y1) TL(x2,y2) TR(x3,y3) BR(x4,y4).
    // GL_TRIANGLES ang raw vertex array ng SpriteBatch, kaya anim na vertex (2 tatsulok)
    private void quad(SpriteBatch b, Texture px,
                      float x1, float y1, float x2, float y2,
                      float x3, float y3, float x4, float y4,
                      float r, float g, float bl, float aBottom, float aTop) {
        float cb = Color.toFloatBits(r, g, bl, aBottom);
        float ct = Color.toFloatBits(r, g, bl, aTop);
        vert(0, x1, y1, cb);
        vert(1, x2, y2, ct);
        vert(2, x3, y3, ct);
        vert(3, x1, y1, cb);
        vert(4, x3, y3, ct);
        vert(5, x4, y4, cb);
        b.draw(px, qv, 0, 30);
    }

    private void vert(int index, float x, float y, float color) {
        int i = index * 5;
        qv[i] = x;
        qv[i + 1] = y;
        qv[i + 2] = color;
        qv[i + 3] = 0f;
        qv[i + 4] = 0f;
    }

    public void beginSection(RhythmChart chart, int index, float windowScale, float hpMul, boolean sparse) {
        if (chart == null || index < 0 || index >= chart.sections.size()) {
            throw new IllegalArgumentException("Invalid rhythm section.");
        }
        if (windowScale <= 0f || hpMul < 0f) {
            throw new IllegalArgumentException("Assist scales must be positive.");
        }

        RhythmChart.Section section = chart.sections.get(index);
        this.sectionIndex = index;
        this.windowScale = windowScale;
        this.hpMul = hpMul;
        this.endTime = section.end;
        this.sectionTotal = 0;
        this.combo = 0;
        pulseCursor = 0;
        Arrays.fill(sectionCounts, 0);
        Arrays.fill(head, 0);
        Arrays.fill(holding, null);
        Arrays.fill(down, false);
        Arrays.fill(glow, 0f);

        for (Note note : allNotes) {
            boolean active = note.time >= section.start && note.time < section.end;
            if (active && sparse && note.group % 4 == 3) active = false;
            note.state = active ? 0 : 2;
            if (active) sectionTotal++;
        }
        overallTotal += sectionTotal;
        for (int lane = 0; lane < LANES; lane++) advanceHead(lane);
    }

    public void beginFullSong(RhythmChart chart, float windowScale, float hpMul) {
        if (chart == null) throw new IllegalArgumentException("chart cannot be null");
        if (windowScale <= 0f || hpMul < 0f) {
            throw new IllegalArgumentException("Assist scales must be positive.");
        }

        reset();
        sectionIndex = 0;
        this.windowScale = windowScale;
        this.hpMul = hpMul;
        endTime = Float.POSITIVE_INFINITY;
        sectionTotal = allNotes.size();
        overallTotal = sectionTotal;
        for (int lane = 0; lane < LANES; lane++) advanceHead(lane);
    }

    public void press(int lane) {
        if (!started || sectionIndex < 0 || lane < 0 || lane >= LANES) return;
        down[lane] = true;
        glow[lane] = 1f;
        Note note = nextPending(lane);
        if (note == null) return;
        float offset = now - note.time;
        float absoluteOffset = Math.abs(offset);
        if (absoluteOffset > WINDOWS[2] * windowScale) return;

        int judgement = absoluteOffset <= WINDOWS[0] * windowScale ? PERFECT
            : absoluteOffset <= WINDOWS[1] * windowScale ? GREAT : GOOD;
        register(judgement, offset, lane);
        if (note.hold) {
            note.state = 1;
            holding[lane] = note;
        } else {
            note.state = 2;
            advanceHead(lane);
        }
    }

    public void release(int lane) {
        if (lane < 0 || lane >= LANES) return;
        down[lane] = false;
        Note note = holding[lane];
        if (note == null) return;
        holding[lane] = null;
        if (now < note.end - HOLD_FORGIVE) {
            note.state = 3;
            sectionCounts[MISS]++;
            overallCounts[MISS]++;
            applyHpDelta(MISS);
            combo = 0;
            missPending = true;
            spawnRipple(lane, true);
        } else {
            note.state = 2;
        }
        advanceHead(lane);
    }

    private Note nextPending(int lane) {
        advanceHead(lane);
        List<Note> notes = lanes.get(lane);
        for (int i = head[lane]; i < notes.size(); i++) {
            Note note = notes.get(i);
            if (note.state == 0) return note;
            if (note.time > now + WINDOWS[2] * windowScale) break;
        }
        return null;
    }

    private void advanceHead(int lane) {
        List<Note> notes = lanes.get(lane);
        while (head[lane] < notes.size() && notes.get(head[lane]).state >= 2) head[lane]++;
    }

    private void register(int judgement, float offset, int lane) {
        sectionCounts[judgement]++;
        overallCounts[judgement]++;
        judgeTime = 0.6f;
        pulse = 1f;
        lastJudge = judgement;
        lastOffset = offset;
        applyHpDelta(judgement);
        spawnRipple(lane, judgement == MISS);
        if (judgement == MISS) {
            combo = 0;
            missPending = true;
        } else {
            combo++;
            maxCombo = Math.max(maxCombo, combo);
            hitPending = true;
        }
    }

    private void applyHpDelta(int judgement) {
        float change = HP_DELTA[judgement];
        if (change < 0f) change *= hpMul;
        hp = MathUtils.clamp(hp + change, 0f, MAX_HP);
    }

    public Result update(float delta, float songPosition) {
        if (!started) {
            now = songPosition;
            started = true;
        } else {
            now += delta;
            float drift = songPosition - now;
            if (Math.abs(drift) > 0.1f) now = songPosition;
            else now += drift * Math.min(1f, delta * 8f);
        }

        judgeTime = Math.max(0f, judgeTime - delta);
        pulse = Math.max(0f, pulse - delta * 4f);
        swell = Math.max(0f, swell - delta * 1.2f);
        waveT += delta;
        updateWind(delta);
        updatePulses();
        if (autoPlay) autoStep();
        for (int i = 0; i < RIPPLE_COUNT; i++) rippleT[i] = Math.max(0f, rippleT[i] - delta / RIPPLE_LIFE);
        for (int lane = 0; lane < LANES; lane++) {
            glow[lane] = Math.max(0f, glow[lane] - delta * (down[lane] ? 1.5f : 5f));
            Note held = holding[lane];
            if (held != null && now >= held.end) {
                held.state = 2;
                holding[lane] = null;
                glow[lane] = 1f;
            }
            advanceHead(lane);
            List<Note> notes = lanes.get(lane);
            float missAfter = Math.max(MISS_AFTER, WINDOWS[2] * windowScale);
            for (int i = head[lane]; i < notes.size(); i++) {
                Note note = notes.get(i);
                if (note.time > now) break;
                if (note.state == 0 && note.time < now - missAfter) {
                    note.state = 3;
                    register(MISS, 0f, lane);
                    advanceHead(lane);
                }
            }
        }
        if (hp <= 0f) return Result.DEAD;
        return now >= endTime ? Result.DONE : Result.RUNNING;
    }

    // tinatap at binibitawan ng laro ang bawat nota pagtapat sa judge line
    private void autoStep() {
        for (int lane = 0; lane < LANES; lane++) {
            Note held = holding[lane];
            if (held != null && now >= held.end - 0.02f) {
                held.state = 2;
                holding[lane] = null;
                down[lane] = false;
                glow[lane] = 1f;
                advanceHead(lane);
            }
            List<Note> notes = lanes.get(lane);
            for (int i = head[lane]; i < notes.size(); i++) {
                Note note = notes.get(i);
                if (note.state != 0) continue;
                if (note.time > now) break;
                register(PERFECT, 0f, lane);
                if (note.hold && now < note.end - 0.02f) {
                    note.state = 1;
                    holding[lane] = note;
                    down[lane] = true;
                } else {
                    note.state = 2;
                }
                advanceHead(lane);
                break;
            }
        }
    }

    // bawat notang tumapat sa judge line: banayad na alon at hangin
    private void updatePulses() {
        if (allNotes.isEmpty()) return;
        while (pulseCursor < allNotes.size() && allNotes.get(pulseCursor).time < now - 2f) {
            pulseCursor++;
        }
        while (pulseCursor < allNotes.size() && allNotes.get(pulseCursor).time <= now) {
            swell = Math.min(1f, swell + 0.15f);
            gust();
            pulseCursor++;
        }
    }

    private void gust() {
        if (!windReady) return;
        int i = MathUtils.random(WIND_COUNT - 1);
        windX[i] = ax - MathUtils.random(aw * 0.35f);
        windY[i] = ay + MathUtils.random(ah);
        windLen[i] = 20f + MathUtils.random(40f);
        windSpd[i] = 40f + MathUtils.random(40f);
        windAlpha[i] = 0.05f + MathUtils.random(0.08f);
    }

    private void updateWind(float delta) {
        if (aw <= 0f || ah <= 0f) return;
        if (!windReady) seedWind();
        float boost = 1f + Math.min(0.4f, combo * 0.01f) + swell * 0.4f;
        for (int i = 0; i < WIND_COUNT; i++) {
            windX[i] += windSpd[i] * boost * delta;
            if (windX[i] > ax + aw + 8f) {
                windX[i] = ax - MathUtils.random(aw * 0.6f);
                windY[i] = ay + MathUtils.random(ah);
                windLen[i] = 10f + MathUtils.random(40f);
                windSpd[i] = 18f + MathUtils.random(34f);
                windAlpha[i] = 0.03f + MathUtils.random(0.09f);
            }
        }
    }

    private void seedWind() {
        for (int i = 0; i < WIND_COUNT; i++) {
            windX[i] = ax - MathUtils.random(aw);
            windY[i] = ay + MathUtils.random(ah);
            windLen[i] = 10f + MathUtils.random(40f);
            windSpd[i] = 18f + MathUtils.random(34f);
            windAlpha[i] = 0.03f + MathUtils.random(0.09f);
        }
        windReady = true;
    }

    private void spawnRipple(int lane, boolean miss) {
        int i = rippleNext;
        rippleNext = (rippleNext + 1) % RIPPLE_COUNT;
        rippleT[i] = 1f;
        rippleX[i] = xAt(1f, -0.5f + (lane + 0.5f) / LANES);
        rippleY[i] = ay + ah * 0.14f;
        rippleMiss[i] = miss;
    }

    public int hp() { return Math.round(hp); }
    public int combo() { return combo; }
    public int maxCombo() { return maxCombo; }
    public float laneGlow(int lane) { return glow[lane]; }
    public float energy() { return swell; }
    public int count(int judgement) { return sectionCounts[judgement]; }
    public int overallCount(int judgement) { return overallCounts[judgement]; }
    public int sectionTotal() { return sectionTotal; }
    public int overallTotal() { return overallTotal; }
    public int lastJudge() { return judgeTime > 0f ? lastJudge : -1; }
    public float lastJudgeAlpha() { return MathUtils.clamp(judgeTime / 0.25f, 0f, 1f); }
    public float lastOffset() { return lastOffset; }
    public boolean consumeHit() { boolean hit = hitPending; hitPending = false; return hit; }
    public boolean consumeMiss() { boolean miss = missPending; missPending = false; return miss; }

    public float accuracy() {
        int judged = sectionCounts[PERFECT] + sectionCounts[GREAT] + sectionCounts[GOOD] + sectionCounts[MISS];
        if (judged == 0) return sectionTotal == 0 ? 1f : 0f;
        return accuracy(sectionCounts, Math.max(judged, sectionTotal));
    }

    public float overallAccuracy() {
        int judged = overallCounts[PERFECT] + overallCounts[GREAT] + overallCounts[GOOD] + overallCounts[MISS];
        if (judged == 0) return overallTotal == 0 ? 1f : 0f;
        return accuracy(overallCounts, Math.max(judged, overallTotal));
    }

    private static float accuracy(int[] counts, int denominator) {
        float score = 0f;
        for (int i = 0; i < counts.length; i++) score += counts[i] * ACCURACY_VALUE[i];
        return score / denominator;
    }

    public void draw(SpriteBatch batch, Texture pixel, float alpha) {
        if (sectionIndex < 0 || alpha <= 0f) return;
        float judgeY = ay + ah * 0.14f;
        float top = ay + ah * 0.97f;

        // salamin na highway sa ibabaw ng background art, walang kahon sa likod
        drawWind(batch, pixel, alpha);

        // ang dulo ng kalsada ay tuluyang natutunaw sa likod
        quad(batch, pixel,
            xAt(1f, -0.5f), judgeY, xAt(FAR, -0.5f), top,
            xAt(FAR, 0.5f), top, xAt(1f, 0.5f), judgeY,
            0.01f, 0.03f, 0.08f, 0.55f * alpha, 0f);

        // lanes: maliwanag sa judge line, pumapasok sa dilim sa horizon
        for (int lane = 0; lane < LANES; lane++) {
            float u0 = -0.5f + lane / (float) LANES, u1 = u0 + 1f / LANES;
            float g = glow[lane];
            quad(batch, pixel,
                xAt(1f, u0), judgeY, xAt(FAR, u0), top,
                xAt(FAR, u1), top, xAt(1f, u1), judgeY,
                LANE_R[lane], LANE_G[lane], LANE_B[lane],
                (0.10f + g * 0.30f) * alpha, (0.01f + g * 0.05f) * alpha);
            // press beam: pumapaitaas ang ilaw sa lane
            if (g > 0.02f) {
                float beam = 0.55f;
                float sTop = 1f - (1f - FAR) * beam;
                float yTop = judgeY + (top - judgeY) * beam;
                quad(batch, pixel,
                    xAt(1f, u0), judgeY, xAt(sTop, u0), yTop,
                    xAt(sTop, u1), yTop, xAt(1f, u1), judgeY,
                    0.8f, 0.94f, 1f, g * 0.45f * alpha, 0f);
            }
        }

        // beat lines na dumudulas papunta sa iyo
        if (beatSec > 0f) {
            float t0 = (float) Math.floor(now / beatSec) * beatSec;
            for (int n = 0; n < 12; n++) {
                float z = (t0 + n * beatSec - now) / APPROACH_TIME;
                if (z < 0f) continue;
                if (z > 1f) break;
                float s = scaleAt(z), y = yAt(s, judgeY, top);
                batch.setColor(0.7f, 0.86f, 1f, 0.16f * s * alpha);
                batch.draw(pixel, xAt(s, -0.5f), y, hw() * s, Math.max(1f, 2f * s));
            }
        }

        // lane dividers at nagniningning na side rails
        for (int i = 0; i <= LANES; i++) {
            float u = -0.5f + i / (float) LANES;
            boolean edge = i == 0 || i == LANES;
            quad(batch, pixel,
                xAt(1f, u) - (edge ? 1.5f : 0.5f), judgeY, xAt(FAR, u) - 0.5f, top,
                xAt(FAR, u) + 0.5f, top, xAt(1f, u) + (edge ? 1.5f : 0.5f), judgeY,
                0.74f, 0.88f, 1f, (edge ? 0.85f : 0.28f) * alpha, 0f);
        }

        drawJudgeSurf(batch, pixel, alpha, judgeY);

        // notes: malayo papunta sa malapit para nasa ibabaw ang papalapit
        for (int lane = 0; lane < LANES; lane++) {
            List<Note> notes = lanes.get(lane);
            float u0 = -0.5f + lane / (float) LANES, u1 = u0 + 1f / LANES;
            float padU = 0.012f;
            int last = head[lane];
            while (last < notes.size()
                && (notes.get(last).time - now) / APPROACH_TIME <= 1.05f) last++;
            for (int i = last - 1; i >= head[lane]; i--) {
                Note note = notes.get(i);
                if (note.state >= 2) continue;
                float z = (note.time - now) / APPROACH_TIME;
                float s = scaleAt(z);
                float y = note.state == 1 ? judgeY : yAt(s, judgeY, top);
                if (note.state == 1) s = 1f;
                // malambot na pagsibol mula sa horizon, at fade out kung na-miss
                float fadeIn = MathUtils.clamp((1f - z) * 3.5f, 0f, 1f);
                float a = (note.state == 3 ? 0.25f : 1f) * alpha * fadeIn
                    * (note.state == 3 ? MathUtils.clamp(1f + z * 10f, 0f, 1f) : 1f);

                if (note.hold) {
                    float zEnd = Math.min((note.end - now) / APPROACH_TIME, 1f);
                    float sE = scaleAt(zEnd), yE = yAt(sE, judgeY, top);
                    float sB = note.state == 1 ? 1f : s, yB = note.state == 1 ? judgeY : y;
                    if (yE > yB) {
                        float inset = 0.07f;
                        quad(batch, pixel,
                            xAt(sB, u0 + inset), yB, xAt(sE, u0 + inset), yE,
                            xAt(sE, u1 - inset), yE, xAt(sB, u1 - inset), yB,
                            0.58f, 0.72f, 1f, 0.55f * a, 0.30f * a);
                    }
                }

                float xL = xAt(s, u0 + padU), xR = xAt(s, u1 - padU);
                float w = xR - xL, h = Math.max(4f, 17f * s);
                // aninag sa tubig sa ilalim ng judge line
                if (y > judgeY) {
                    float depth = y - judgeY;
                    float k = 1f - depth / (top - judgeY);
                    batch.setColor(LANE_R[lane], LANE_G[lane], LANE_B[lane], 0.18f * k * a);
                    batch.draw(pixel, xL, judgeY - depth * 0.35f - h * 0.3f, w, h * 0.6f);
                }
                batch.setColor(0.01f, 0.02f, 0.08f, 0.8f * a);
                batch.draw(pixel, xL - 2f * s, y - h * 0.5f - 2f * s, w + 4f * s, h + 4f * s);
                batch.setColor(LANE_R[lane], LANE_G[lane], LANE_B[lane], 0.95f * a);
                batch.draw(pixel, xL, y - h * 0.5f, w, h);
                // mas malambot na highlight
                batch.setColor(1f, 1f, 1f, 0.35f * a);
                batch.draw(pixel, xL + w * 0.08f, y + h * 0.1f, w * 0.84f,
                    Math.max(1.5f, h * 0.2f));
            }
        }

        drawRipples(batch, pixel, alpha);

        // key pads: lumalapad paunti papunta sa player, parang nakatagilid sa iyo
        for (int lane = 0; lane < LANES; lane++) {
            float u0 = -0.5f + lane / (float) LANES, u1 = u0 + 1f / LANES;
            float padTop = judgeY - 6f, padBot = ay + 6f;
            boolean d = down[lane];
            quad(batch, pixel,
                xAt(KEY_PAD_FLARE, u0 + 0.01f), padBot, xAt(1f, u0 + 0.01f), padTop,
                xAt(1f, u1 - 0.01f), padTop, xAt(KEY_PAD_FLARE, u1 - 0.01f), padBot,
                d ? 0.74f : LANE_R[lane], d ? 0.88f : LANE_G[lane], 1f,
                (d ? 0.55f : 0.16f) * alpha, (d ? 0.30f : 0.08f) * alpha);
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }

    // hunos ng alon sa judge line: makinis at mabagal
    private void drawJudgeSurf(SpriteBatch batch, Texture pixel, float alpha, float judgeY) {
        float left = xAt(1f, -0.5f);
        float width = hw();
        int segments = MathUtils.clamp(Math.round(width / 16f), 16, 120);
        float segmentW = width / segments;
        float glow = 0.5f + pulse * 0.15f + swell * 0.06f;
        for (int i = 0; i < segments; i++) {
            float x = left + i * segmentW;
            float phase = waveT * 0.9f + i * 0.35f;
            float height = 1.8f + MathUtils.sin(phase) * 0.6f + swell * 1.5f;
            float y = judgeY - 1f + MathUtils.sin(phase * 0.7f + 0.6f) * 0.8f;
            batch.setColor(0.84f, 0.95f, 1f, glow * alpha);
            batch.draw(pixel, x, y, segmentW + 1f, height);
            batch.setColor(0.82f, 0.96f, 1f, (0.04f + swell * 0.08f) * alpha);
            batch.draw(pixel, x, y + height, segmentW + 1f, 1f + swell);
        }
    }

    // malawak na dagat: apat na layer ng alon at daanan ng buwan sa gitna
    private void drawOcean(SpriteBatch batch, Texture pixel, float alpha) {
        int bands = 18;
        float bandH = ah / bands;
        for (int i = 0; i < bands; i++) {
            float t = i / (float) (bands - 1);
            batch.setColor(MathUtils.lerp(0.012f, 0.10f, t),
                MathUtils.lerp(0.035f, 0.26f, t),
                MathUtils.lerp(0.10f, 0.37f, t), 0.92f * alpha);
            batch.draw(pixel, ax, ay + i * bandH, aw, bandH + 1f);
        }

        // sinag ng buwan: makitid na daanan ng liwanag na dahan-dahang gumagalaw
        float shimmerW = Math.min(aw * 0.24f, 300f);
        float shimmerX = ax + aw / 2f;
        for (int i = 0; i < 14; i++) {
            float t = i / 13f;
            float y = ay + ah * (0.17f + t * 0.66f);
            float wobble = MathUtils.sin(waveT * 0.6f + i * 0.9f) * shimmerW * 0.2f;
            float lineWidth = shimmerW * (0.28f + 0.72f * MathUtils.sin(t * MathUtils.PI));
            float flicker = 0.04f + 0.03f * MathUtils.sin(waveT * 0.9f + i * 0.8f);
            batch.setColor(0.56f, 0.84f, 1f, (flicker + swell * 0.06f) * alpha);
            batch.draw(pixel, shimmerX - lineWidth / 2f + wobble, y, lineWidth, 2f);
        }

        int waveCols = MathUtils.clamp(Math.round(aw / 30f), 12, 110);
        float colW = aw / waveCols;
        for (int layer = 0; layer < 4; layer++) {
            float baseY = ay + ah * (0.15f + layer * 0.105f) + swell * (2f + layer * 1.5f);
            float amp = 2f + layer * 1.6f + swell * 2.5f;
            float speed = 0.35f + layer * 0.18f;
            float shade = 0.22f + layer * 0.075f;
            for (int c = 0; c < waveCols; c++) {
                float x = ax + c * colW;
                float ph = waveT * speed + c * 0.44f + layer * 1.9f;
                float h = 3f + MathUtils.sin(ph) * amp + MathUtils.sin(ph * 1.7f) * amp * 0.4f;
                if (h < 0.6f) h = 0.6f;
                batch.setColor(shade, shade + 0.36f, shade + 0.52f, (0.12f + layer * 0.035f) * alpha);
                batch.draw(pixel, x, baseY, colW + 1f, h);
                batch.setColor(0.72f, 0.94f, 1f, (0.05f + swell * 0.10f) * alpha);
                batch.draw(pixel, x, baseY + h - 1.1f, colW + 1f, 1.1f);
            }
        }
    }

    // hangin: pahilis na guhit, mahina at mabagal
    private void drawWind(SpriteBatch batch, Texture pixel, float alpha) {
        if (!windReady) return;
        float boost = 0.5f + swell * 0.5f;
        for (int i = 0; i < WIND_COUNT; i++) {
            batch.setColor(0.78f, 0.94f, 1f, windAlpha[i] * boost * alpha);
            batch.draw(pixel, windX[i], windY[i], windLen[i], 1f);
            batch.setColor(0.5f, 0.78f, 0.95f, windAlpha[i] * boost * 0.5f * alpha);
            batch.draw(pixel, windX[i] - windLen[i] * 0.7f, windY[i] + 1.5f,
                windLen[i] * 0.7f, 1f);
        }
    }

    // malambot na elliptical na singsing ng tubig
    private void drawRipples(SpriteBatch batch, Texture pixel, float alpha) {
        final int seg = 28;
        for (int i = 0; i < RIPPLE_COUNT; i++) {
            float t = rippleT[i];
            if (t <= 0.01f) continue;
            float p = 1f - t;
            float rx = 10f + p * 46f, ry = rx * 0.3f, th = 1.3f;
            float a = t * t * 0.4f * alpha;
            float r = rippleMiss[i] ? 0.8f : 0.74f;
            float g = rippleMiss[i] ? 0.45f : 0.95f;
            float b = rippleMiss[i] ? 0.5f : 1f;
            float x = rippleX[i], y = rippleY[i];
            for (int k = 0; k < seg; k++) {
                float a0 = k * MathUtils.PI2 / seg, a1 = (k + 1) * MathUtils.PI2 / seg;
                float c0 = MathUtils.cos(a0), s0 = MathUtils.sin(a0);
                float c1 = MathUtils.cos(a1), s1 = MathUtils.sin(a1);
                quad(batch, pixel,
                    x + c0 * (rx - th), y + s0 * (ry - th * 0.3f),
                    x + c0 * rx, y + s0 * ry,
                    x + c1 * rx, y + s1 * ry,
                    x + c1 * (rx - th), y + s1 * (ry - th * 0.3f),
                    r, g, b, a, a);
            }
        }
    }
}
