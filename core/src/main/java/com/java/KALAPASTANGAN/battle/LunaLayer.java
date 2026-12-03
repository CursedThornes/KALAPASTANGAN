package com.java.KALAPASTANGAN.battle;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

// Renders Luna's notes, moon, and light pillars separately from BattleArena.
// Coordinates are local to the arena (0..L); BattleArena applies the screen transform.
final class LunaLayer {
    private static final float L = 300f;
    private static final int BANDS = 20;
    private static final float FALL = 0.95f;       // Seconds a note falls before the corresponding sound.
    private static final float IMPACT_LEN = 0.34f;

    // Disable reactive effects to inspect the chart without audio-driven animation.
    static boolean REACTIVE = true;

    private static final int E_NOTE = 0, E_RING = 1, E_PILLAR = 2;

    private static final class Note {
        float x, y, dx, dy, spd, acc, sway, swayF, r, warn, age;
        boolean fired;
    }

    private static final class Ring {
        float x, y, r0, spd, thick, gapAng, gapW, warn, age;
        boolean fired;
    }

    private static final class Pillar {
        float x, y, ang, width, warn, on, age;
        boolean fired;
    }

    private static final class Ev {
        float t;
        int k;
        float[] p;
    }

    private static final Comparator<Ev> BY_TIME = new Comparator<Ev>() {
        @Override public int compare(Ev a, Ev b) { return Float.compare(a.t, b.t); }
    };

    private final Texture glowTex, ringTex;
    private final Random rng = new Random();

    private final List<Ev> evs = new ArrayList<Ev>();
    private final List<Note> notes = new ArrayList<Note>();
    private final List<Ring> rings = new ArrayList<Ring>();
    private final List<Pillar> pillars = new ArrayList<Pillar>();
    private final ArrayList<Note> notePool = new ArrayList<Note>();
    private final ArrayList<Ring> ringPool = new ArrayList<Ring>();
    private final ArrayList<Pillar> pillarPool = new ArrayList<Pillar>();
    private int next;

    // chart
    private float beat = 0.391f, grid, len;

    // audio
    private byte[] vis;
    private int visCh, visFps, visFrames;
    private float fluxPrev, fluxAvg, cool;

    // fx state
    private float anim, vt, en, tension, kick;
    private float zoom, zoomV, tilt, tiltV, panX, panY, panVX, panVY, rot;
    private float castV, hitT, impactT, impactP, flash;
    private int hitSeed;
    private float ox, oy, k = 1f;
    private final Matrix4 back = new Matrix4();

    private static final int SN = 360;
    private final float[] sx = new float[SN], sy = new float[SN], svx = new float[SN], svy = new float[SN],
        sLife = new float[SN], sMax = new float[SN], sSize = new float[SN],
        sr = new float[SN], sg = new float[SN], sb = new float[SN];
    private int sCursor;

    private static final int PN = 24;
    private final float[] pxX = new float[PN], pxY = new float[PN], pAge = new float[PN],
        pLife = new float[PN], pR0 = new float[PN], pR1 = new float[PN], pA = new float[PN];

    LunaLayer(Texture glowTex, Texture ringTex) {
        this.glowTex = glowTex;
        this.ringTex = ringTex;
    }

    // setup

    void setSpectrum(byte[] data, int ch, int fps, int frames) {
        vis = data;
        visCh = ch;
        visFps = fps;
        visFrames = frames;
    }

    // Reset the chart, attacks, and visual effects.
    void reset() {
        clearWorld();
        for (int i = 0; i < SN; i++) sLife[i] = 0f;
        for (int i = 0; i < PN; i++) pLife[i] = 0f;
        zoom = zoomV = tilt = tiltV = panX = panY = panVX = panVY = rot = 0f;
        castV = hitT = impactT = flash = 0f;
        fluxPrev = fluxAvg = cool = 0f;
    }

    // Clear chart events and attacks while preserving visual effects.
    void clearWorld() {
        evs.clear();
        next = 0;
        clearAttacks();
    }

    void clearAttacks() {
        notePool.addAll(notes);
        notes.clear();
        ringPool.addAll(rings);
        rings.clear();
        pillarPool.addAll(pillars);
        pillars.clear();
    }

    // Stop Luna-specific motion and effects when she is inactive.
    void idle() {
        zoom = zoomV = tilt = tiltV = panX = panY = panVX = panVY = rot = castV = hitT = 0f;
    }

    float scale() { return 1f + Math.max(0f, zoom); }

    float panX() { return panX; }

    float panY() { return panY; }

    float rot() { return rot; }

    float cast() { return castV; }

    float energy() { return en; }

    // fx hooks

    void tick(float d, float songPos, float energy, float tens, float kickEnv, float offset, float beatLen) {
        anim += d;
        vt = songPos;
        en = energy;
        tension = tens;
        kick = kickEnv;

        zoomV += (-60f * zoom - 9f * zoomV) * d;
        zoom = MathUtils.clamp(zoom + zoomV * d, -0.02f, 0.08f);
        tiltV += (-50f * tilt - 8f * tiltV) * d;
        tilt += tiltV * d;
        castV = Math.max(0f, castV - d * 3.5f);
        hitT = Math.max(0f, hitT - d);
        impactT = Math.max(0f, impactT - d);
        flash = Math.max(0f, flash - d * 3.2f);
        // Add a slow shake that completes one cycle every 16 beats.
        float sway = MathUtils.sin((songPos - offset) / beatLen * MathUtils.PI / 8f) * 1.1f * en;
        rot = MathUtils.clamp(tilt + sway, -3.5f, 3.5f);
        float panPhase = (songPos - offset) / beatLen * MathUtils.PI / 8f;
        float panTargetX = MathUtils.sin(panPhase) * (1.2f + 2.4f * en);
        float panTargetY = MathUtils.sin(panPhase * 0.75f + 1.2f) * (0.8f + 1.2f * en);
        panVX += (18f * (panTargetX - panX) - 8f * panVX) * d;
        panVY += (18f * (panTargetY - panY) - 8f * panVY) * d;
        panX += panVX * d;
        panY += panVY * d;

        for (int i = 0; i < SN; i++) if (sLife[i] > 0f) {
            sLife[i] -= d;
            sx[i] += svx[i] * d;
            sy[i] += svy[i] * d;
            float drag = Math.max(0f, 1f - 2.4f * d);
            svx[i] *= drag;
            svy[i] *= drag;
        }
        for (int i = 0; i < PN; i++) if (pLife[i] > 0f) {
            pAge[i] += d;
            if (pAge[i] >= pLife[i]) pLife[i] = 0f;
        }
    }

    // Synchronize this effect with the piano kick.
    void kick() {
        zoomV += 0.03f + 0.11f * en;
        castV = Math.max(castV, 0.35f);
    }

    // kind: 0 flicker, 1 slam, 2 drop
    void cue(float p, int kind) {
        castV = 1f;
        zoomV += 0.10f + 0.28f * p;
        flash = Math.max(flash, (kind == 2 ? 0.8f : 0.3f) * p);
        if (kind >= 1) {
            impactT = IMPACT_LEN * 0.8f;
            impactP = p;
            tiltV += (rng.nextBoolean() ? 1f : -1f) * (6f + 14f * p);
            pulse(L / 2f, L / 2f, 10f, 460f, 0.8f, 0.8f * p);
            pulse(L / 2f, L / 2f, 30f, 320f, 1.0f, 0.5f * p);
            sparks(L / 2f, L / 2f, 30 + (int) (40f * p), 260f * p + 80f, 0.9f, 3f, 0.8f, 0.92f, 1f);
        }
        if (kind == 2) {
            for (int i = 0; i < 40; i++) {
                sparks(rng.nextFloat() * L, L + 10f, 1, 160f, 1.1f, 3.2f, 0.85f, 0.94f, 1f);
            }
        }
    }

    void hit(float hx, float hy) {
        hitT = 0.55f;
        hitSeed = rng.nextInt(1000);
        zoomV += 0.12f;
        tiltV += (rng.nextBoolean() ? 1f : -1f) * 10f;
        sparks(hx, hy, 26, 200f, 0.6f, 2.8f, 0.7f, 0.9f, 1f);
        pulse(hx, hy, 4f, 110f, 0.4f, 0.8f);
    }

    // may atake na sumabog/tumama sa (x, y)
    void strike(float x, float y) {
        castV = 1f;
        zoomV += 0.025f;
        sparks(x, y, 8, 120f, 0.35f, 2.4f, 0.6f, 0.85f, 1f);
        pulse(x, y, 4f, 66f, 0.3f, 0.45f);
    }

    private void sparks(float x, float y, int n, float spd, float life, float size,
                        float r, float g, float b) {
        for (int i = 0; i < n; i++) {
            int j = sCursor++ % SN;
            float a = rng.nextFloat() * MathUtils.PI2;
            float s = spd * (0.35f + rng.nextFloat() * 0.65f);
            sx[j] = x;
            sy[j] = y;
            svx[j] = MathUtils.cos(a) * s;
            svy[j] = MathUtils.sin(a) * s;
            sLife[j] = life * (0.6f + rng.nextFloat() * 0.4f);
            sMax[j] = sLife[j];
            sSize[j] = size * (0.6f + rng.nextFloat() * 0.8f);
            sr[j] = r;
            sg[j] = g;
            sb[j] = b;
        }
    }

    private int pCursor;

    private void pulse(float x, float y, float r0, float r1, float life, float alpha) {
        int j = pCursor++ % PN;
        pxX[j] = x;
        pxY[j] = y;
        pAge[j] = 0f;
        pLife[j] = life;
        pR0[j] = r0;
        pR1[j] = r1;
        pA[j] = alpha;
    }

    // simulation

    // Return true when a note hits the heart; BattleArena handles player damage.
    boolean step(float roundT, float songPos, float d, float hx, float hy, float hitR,
                 boolean live, int assist) {
        while (next < evs.size() && evs.get(next).t <= roundT) {
            Ev e = evs.get(next++);
            fire(e);
        }
        if (live) reactive(d, songPos, assist);

        boolean hurt = false;

        for (int i = notes.size() - 1; i >= 0; i--) {
            Note n = notes.get(i);
            n.age += d;
            if (n.age < n.warn) continue;
            if (!n.fired) {
                n.fired = true;
                if (n.warn > 0f) sparks(n.x, n.y, 4, 70f, 0.25f, 2.2f, 0.6f, 0.85f, 1f);
            }
            float t = n.age - n.warn;
            float sp = n.spd + n.acc * t;
            float lat = n.sway * MathUtils.cos(n.swayF * t);
            n.x += (n.dx * sp - n.dy * lat) * d;
            n.y += (n.dy * sp + n.dx * lat) * d;
            if (n.x < -160f || n.x > L + 160f || n.y < -160f || n.y > L + 200f) {
                notePool.add(n);
                notes.remove(i);
                continue;
            }
            float dx = n.x - hx, dy = n.y - hy, hr = n.r + hitR;
            if (dx * dx + dy * dy < hr * hr) hurt = true;
        }

        for (int i = rings.size() - 1; i >= 0; i--) {
            Ring r = rings.get(i);
            r.age += d;
            if (r.age < r.warn) continue;
            if (!r.fired) {
                r.fired = true;
                strike(r.x, r.y);
                zoomV += 0.03f;
            }
            float rad = r.r0 + r.spd * (r.age - r.warn);
            if (rad < 6f || rad > 440f) {
                ringPool.add(r);
                rings.remove(i);
                continue;
            }
            float dx = hx - r.x, dy = hy - r.y;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            if (Math.abs(dist - rad) < r.thick / 2f + hitR) {
                float ang = MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees;
                float diff = Math.abs(((ang - r.gapAng + 540f) % 360f) - 180f);
                if (diff >= r.gapW / 2f) hurt = true;
            }
        }

        for (int i = pillars.size() - 1; i >= 0; i--) {
            Pillar p = pillars.get(i);
            p.age += d;
            float rad = p.ang * MathUtils.degreesToRadians;
            if (!p.fired && p.age >= p.warn) {
                p.fired = true;
                strike(p.x, p.y);
                zoomV += 0.03f;
                for (int s = 0; s < 6; s++) {
                    float u = (rng.nextFloat() - 0.5f) * L;
                    sparks(p.x + MathUtils.cos(rad) * u, p.y + MathUtils.sin(rad) * u,
                        2, 80f, 0.4f, 2.4f, 0.7f, 0.9f, 1f);
                }
            }
            if (p.fired && p.age < p.warn + p.on && p.age - p.warn > 0.05f) {
                float dx = hx - p.x, dy = hy - p.y;
                float perp = Math.abs(dx * MathUtils.sin(rad) - dy * MathUtils.cos(rad));
                if (perp < p.width / 2f + hitR - 1f) hurt = true;
            }
            if (p.age > p.warn + p.on + 0.2f) {
                pillarPool.add(p);
                pillars.remove(i);
            }
        }
        return hurt;
    }

    private void fire(Ev e) {
        float[] p = e.p;
        if (e.k == E_NOTE) addNote(p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[8]);
        else if (e.k == E_RING) addRing(p);
        else addPillar(p);
    }

    private void addNote(float x, float y, float ang, float spd, float r, float warn,
                         float acc, float sway, float swayF) {
        if (notes.size() >= 220) return;
        Note n = notePool.isEmpty() ? new Note() : notePool.remove(notePool.size() - 1);
        n.x = x;
        n.y = y;
        n.dx = MathUtils.cosDeg(ang);
        n.dy = MathUtils.sinDeg(ang);
        n.spd = spd;
        n.acc = acc;
        n.sway = sway;
        n.swayF = swayF;
        n.r = r;
        n.warn = warn;
        n.age = 0f;
        n.fired = false;
        notes.add(n);
    }

    private void addRing(float[] p) {
        if (rings.size() >= 24) return;
        Ring r = ringPool.isEmpty() ? new Ring() : ringPool.remove(ringPool.size() - 1);
        r.x = p[0]; r.y = p[1]; r.r0 = p[2]; r.spd = p[3]; r.thick = p[4];
        r.gapAng = p[5]; r.gapW = p[6]; r.warn = p[7];
        r.age = 0f;
        r.fired = false;
        rings.add(r);
    }

    private void addPillar(float[] p) {
        if (pillars.size() >= 24) return;
        Pillar q = pillarPool.isEmpty() ? new Pillar() : pillarPool.remove(pillarPool.size() - 1);
        q.x = p[0]; q.y = p[1]; q.ang = p[2]; q.width = p[3]; q.warn = p[4]; q.on = p[5];
        q.age = 0f;
        q.fired = false;
        pillars.add(q);
    }

    // Look ahead by FALL seconds in the spectrum. Spawn notes so they reach the
    // arena center on the corresponding sound; pitch determines the horizontal position.
    private float sample(float t, int ch) {
        if (vis == null) return 0f;
        float dur = visFrames / (float) visFps;
        float tt = t % dur;
        if (tt < 0f) tt += dur;
        float fp = tt * visFps;
        int i0 = (int) fp;
        float fr = fp - i0;
        int i1 = (i0 + 1) % visFrames;
        i0 = i0 % visFrames;
        float v0 = (vis[2 + i0 * visCh + ch] & 0xff) / 255f;
        float v1 = (vis[2 + i1 * visCh + ch] & 0xff) / 255f;
        return v0 + (v1 - v0) * fr;
    }

    private void reactive(float d, float songPos, int assist) {
        cool -= d;
        if (!REACTIVE || vis == null || songPos < 0f || en < 0.08f) {
            fluxPrev = 0f;
            return;
        }
        float tA = songPos + FALL;
        float flux = 0f, best = 0f;
        int bi = 0;
        for (int i = 0; i < BANDS; i++) {
            float cur = sample(tA, i);
            flux += Math.max(0f, cur - sample(tA - 0.06f, i));
            if (cur > best) {
                best = cur;
                bi = i;
            }
        }
        fluxAvg += (flux - fluxAvg) * Math.min(1f, d * 1.5f);
        float gate = fluxAvg * 1.9f + 0.25f;
        boolean onset = flux > gate && fluxPrev <= gate;
        fluxPrev = flux;
        if (!onset || cool > 0f || best < 0.2f) return;
        cool = MathUtils.lerp(0.62f, 0.24f, en) * (1f + 0.3f * assist);
        float x = 16f + bi / (float) (BANDS - 1) * (L - 32f);
        addNote(x, L + 26f, -90f, 190f, 5.5f, 0f, 0f, 0f, 0f);
        if (en > 0.7f && flux > gate * 1.6f) {
            float twin = MathUtils.clamp(x + (x < L / 2f ? 38f : -38f), 16f, L - 16f);
            addNote(twin, L + 26f, -90f, 190f, 5.5f, 0f, 0f, 0f, 0f);
        }
    }

    // Chart beats are local to the sequence and snapped to the song beat through g().

    private float g(float n) { return grid + n; }

    private float B(float beats) { return beats * beat; }

    private float ra() { return rng.nextFloat() * 360f; }

    private int rg() { return rng.nextInt(5); }

    private void ev(float at, int kind, float... p) {
        if (at >= len) return;     // Ignore events beyond the end of the sequence.
        Ev e = new Ev();
        e.t = at * beat;
        e.k = kind;
        e.p = p;
        evs.add(e);
    }

    private void note(float at, float x, float y, float ang, float spd, float r,
                      float warnBeats, float acc, float sway, float swayF) {
        ev(at, E_NOTE, x, y, ang, spd, r, B(warnBeats), acc, sway, swayF);
    }

    private void ring(float at, float x, float y, float r0, float spd, float gapAng,
                      float gapW, float warnBeats) {
        ev(at, E_RING, x, y, r0, spd, 9f, gapAng, gapW, B(warnBeats));
    }

    private void pillar(float at, float x, float y, float ang, float width,
                        float warnBeats, float onBeats) {
        ev(at, E_PILLAR, x, y, ang, width, B(warnBeats), B(onBeats));
    }

    // dahan-dahang niyebe, umiindayog
    private void snow(float at, int n, float step, float spd) {
        for (int i = 0; i < n; i++) {
            note(at + i * step, 14f + rng.nextFloat() * (L - 28f), L + 24f, -90f,
                spd * (0.85f + 0.3f * rng.nextFloat()), 4.5f, 0f, 0f,
                22f, 2.6f + rng.nextFloat());
        }
    }

    // Glissando across the upper part of the arena.
    private void run(float at, int n, float step, boolean right, float spd) {
        for (int i = 0; i < n; i++) {
            float u = n == 1 ? 0.5f : i / (float) (n - 1);
            if (!right) u = 1f - u;
            note(at + i * step, 16f + u * (L - 32f), L + 24f, -90f, spd, 5.5f, 0f, 0f, 0f, 0f);
        }
    }

    // Drop notes simultaneously while leaving two gaps.
    private void chord(float at, float spd) {
        int gap = rg();
        for (int i = 0; i < 8; i++) {
            if (i == gap || i == gap + 1) continue;
            note(at, 20f + i * 37.1f, L + 24f, -90f, spd, 8f, 0f, 0f, 0f, 0f);
        }
    }

    // Expand rings outward from the center.
    private void ripple(float at, float x, float y, float spd, float gapAng, float gapW, float warn) {
        ring(at, x, y, 4f, spd, gapAng, gapW, warn);
    }

    // Contract the ring inward while preserving a safe gap.
    private void collapse(float at, float gapAng, float spd, float warn) {
        ring(at, L / 2f, L / 2f, 235f, -spd, gapAng, 90f, warn);
    }

    // Activate the light pillars one at a time like piano keys.
    private void keys(float at, int n, float step, boolean vertical, boolean reverse,
                      float warn, float width) {
        for (int i = 0; i < n; i++) {
            float u = (i + 0.5f) / n;
            if (reverse) u = 1f - u;
            float pos = u * L;
            pillar(at + i * step, vertical ? pos : L / 2f, vertical ? L / 2f : pos,
                vertical ? 90f : 0f, width, warn, 0.6f);
        }
    }

    // Create a wall of light with two open columns.
    private void wall(float at, boolean vertical, int n, int gap, float warn) {
        float pitch = L / n;
        for (int i = 0; i < n; i++) {
            if (i == gap || i == gap + 1) continue;
            float pos = pitch * (i + 0.5f);
            pillar(at, vertical ? pos : L / 2f, vertical ? L / 2f : pos,
                vertical ? 90f : 0f, pitch * 1.02f, warn, 0.8f);
        }
    }

    private void bloom(float at, float x, float y, int count, float spd, float warn, float phase) {
        for (int i = 0; i < count; i++) {
            note(at, x, y, phase + i * 360f / count, spd, 5f, warn, 0f, 0f, 0f);
        }
    }

    // metronome
    private void swing(float at, int n, float step, float spd, float deg) {
        for (int i = 0; i < n; i++) {
            note(at + i * step, L / 2f, L + 24f, -90f + MathUtils.sinDeg(i * 28f) * deg,
                spd, 5f, 0f, 0f, 0f, 0f);
        }
    }

    private void fan(float at, int n, float spread, float spd) {
        for (int i = 0; i < n; i++) {
            float a = -90f - spread / 2f + spread * i / Math.max(1, n - 1);
            note(at, L / 2f, L + 24f, a, spd, 5f, 0f, 0f, 0f, 0f);
        }
    }

    // Draw the second afterimage as a mirrored copy of the first.
    private void echo(float at, boolean mirror, boolean withRipple) {
        run(at, 8, 0.4f, !mirror, 155f);
        if (withRipple) ripple(at + 3f, L / 2f, L / 2f, 115f, mirror ? 180f : 0f, 80f, 2.2f);
    }

    // Call at the end of buildSeqLuna. startBeat is the sequence start in song beats.
    // lenBeats is the event duration in beats.
    void build(int idx, float startBeat, float lenBeats, float beatLen) {
        clearWorld();
        beat = beatLen;
        grid = (float) Math.ceil(startBeat) - startBeat;
        len = lenBeats;
        float g;
        switch (idx) {
            case 0: // SNOWFALL
                snow(g(0), 12, 1.5f, 105f);
                run(g(18), 8, 0.5f, true, 140f);
                run(g(26), 8, 0.5f, false, 140f);
                ripple(g(34), L / 2f, L / 2f, 105f, ra(), 80f, 2.5f);
                chord(g(40), 135f);
                chord(g(44), 135f);
                keys(g(48), 6, 0.5f, true, false, 2f, 26f);
                collapse(g(56), ra(), 85f, 2.5f);
                bloom(g(62), 150f, 215f, 10, 90f, 2f, rng.nextFloat() * 36f);
                run(g(66), 10, 0.5f, true, 150f);
                ripple(g(72), L / 2f, L / 2f, 115f, ra(), 70f, 2.5f);
                break;
            case 1: // PAPER MOON
                swing(g(0), 16, 0.5f, 125f, 45f);
                ripple(g(8), L / 2f, L / 2f, 110f, ra(), 75f, 2.5f);
                chord(g(12), 140f);
                chord(g(14), 140f);
                wall(g(16), true, 7, rg(), 2.4f);
                swing(g(22), 18, 0.5f, 135f, 55f);
                collapse(g(30), ra(), 90f, 2.5f);
                run(g(34), 10, 0.4f, false, 150f);
                wall(g(40), false, 7, rg(), 2.2f);
                g = ra();
                ripple(g(44), L / 2f, L / 2f, 115f, g, 75f, 2.3f);
                ripple(g(45.5f), L / 2f, L / 2f, 115f, g + 180f, 75f, 2.3f);
                run(g(48), 12, 0.33f, true, 160f);
                keys(g(54), 8, 0.4f, false, true, 1.8f, 24f);
                bloom(g(60), 150f, 210f, 12, 100f, 2f, 0f);
                break;
            case 2: // HOLLOW
                snow(g(0), 10, 2f, 90f);
                collapse(g(6), ra(), 80f, 3f);
                wall(g(14), true, 7, rg(), 3f);
                ripple(g(22), 80f, 220f, 100f, ra(), 80f, 2.5f);
                chord(g(28), 120f);
                collapse(g(32), ra(), 90f, 2.5f);
                bloom(g(38), 150f, 200f, 12, 85f, 2.5f, 0f);
                run(g(42), 6, 0.6f, true, 130f);
                break;
            case 3: // STILLNESS
                snow(g(0), 8, 2.2f, 80f);
                wall(g(8), true, 7, rg(), 3.2f);
                ripple(g(16), L / 2f, L / 2f, 95f, ra(), 100f, 3f);
                wall(g(24), false, 7, rg(), 3.2f);
                collapse(g(31), ra(), 80f, 3f);
                break;
            case 4: // BLUE HOUR is the sequence peak.
                swing(g(0), 24, 0.5f, 150f, 60f);
                ripple(g(8), L / 2f, L / 2f, 120f, ra(), 70f, 2.2f);
                wall(g(12), true, 7, rg(), 2f);
                run(g(16), 10, 0.4f, true, 165f);
                run(g(21), 10, 0.4f, false, 165f);
                g = ra();
                ripple(g(24), L / 2f, L / 2f, 120f, g, 75f, 2.2f);
                ripple(g(25.5f), L / 2f, L / 2f, 120f, g + 180f, 75f, 2.2f);
                keys(g(28), 8, 0.35f, true, false, 1.8f, 24f);
                chord(g(32), 160f);
                chord(g(35), 165f);
                chord(g(38), 170f);
                g = ra();
                collapse(g(40), g, 100f, 2.2f);
                collapse(g(43), g + 120f, 100f, 2.2f);
                bloom(g(46), 80f, 210f, 14, 100f, 2f, 0f);
                bloom(g(48), 220f, 210f, 14, 100f, 2f, 12f);
                wall(g(52), false, 7, rg(), 1.8f);
                swing(g(56), 28, 0.4f, 160f, 65f);
                run(g(62), 12, 0.33f, true, 170f);
                run(g(67), 12, 0.33f, false, 170f);
                keys(g(72), 8, 0.3f, false, true, 1.6f, 24f);
                g = ra();
                ripple(g(76), L / 2f, L / 2f, 130f, g, 70f, 2f);
                ripple(g(78), L / 2f, L / 2f, 130f, g + 180f, 70f, 2f);
                fan(g(82), 9, 110f, 150f);
                chord(g(86), 175f);
                break;
            case 5: // AFTERIMAGE
                for (int b = 0; b < 7; b++) {
                    echo(g(b * 9f), false, (b & 1) == 0);
                    echo(g(b * 9f + 4.5f), true, (b & 1) == 0);
                }
                keys(g(18), 7, 0.4f, true, false, 1.8f, 24f);
                keys(g(23), 7, 0.4f, true, true, 1.8f, 24f);
                g = ra();
                collapse(g(30), g, 95f, 2.3f);
                collapse(g(33), g + 180f, 95f, 2.3f);
                keys(g(45), 7, 0.4f, false, false, 1.8f, 24f);
                keys(g(50), 7, 0.4f, false, true, 1.8f, 24f);
                chord(g(58), 165f);
                chord(g(62), 165f);
                break;
            default: // THAW
                swing(g(0), 30, 0.4f, 150f, 65f);
                g = ra();
                ripple(g(12), L / 2f, L / 2f, 120f, g, 70f, 2.2f);
                ripple(g(13.5f), L / 2f, L / 2f, 120f, g + 180f, 70f, 2.2f);
                run(g(16), 12, 0.33f, true, 165f);
                run(g(21), 12, 0.33f, false, 165f);
                wall(g(26), true, 7, rg(), 2f);
                bloom(g(30), 150f, 210f, 16, 105f, 2f, 0f);
                g = ra();
                collapse(g(34), g, 105f, 2.2f);
                collapse(g(37), g + 90f, 105f, 2.2f);
                keys(g(40), 8, 0.3f, true, false, 1.6f, 24f);
                keys(g(43), 8, 0.3f, false, true, 1.6f, 24f);
                chord(g(46), 170f);
                chord(g(48), 175f);
                fan(g(50), 11, 120f, 160f);
                // Bring all notes down for the final note.
                snow(g(56), 14, 1.6f, 90f);
                ripple(g(66), L / 2f, L / 2f, 100f, ra(), 120f, 3f);
                snow(g(70), 6, 2f, 80f);
                break;
        }
        Collections.sort(evs, BY_TIME);
    }

    // drawing

    private float wx(float lx) { return ox + lx * k; }

    private float wy(float ly) { return oy + ly * k; }

    private void add(SpriteBatch b) { b.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE); }

    private void norm(SpriteBatch b) { b.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA); }

    private static void bar(SpriteBatch b, Texture px, float cx, float cy, float length,
                            float th, float ang) {
        b.draw(px, cx - length / 2f, cy - th / 2f, length / 2f, th / 2f, length, th, 1f, 1f, ang,
            0, 0, 1, 1, false, false);
    }

    private static void dia(SpriteBatch b, Texture px, float cx, float cy, float side, float rot) {
        b.draw(px, cx - side / 2f, cy - side / 2f, side / 2f, side / 2f, side, side, 1f, 1f,
            45f + rot, 0, 0, 1, 1, false, false);
    }

    private static void disc(SpriteBatch b, Texture t, float cx, float cy, float r) {
        b.draw(t, cx - r, cy - r, r * 2f, r * 2f);
    }

    private static float hash(int n) {
        n = (n << 13) ^ n;
        n = (n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff;
        return n / 2147483647f;
    }

    // ox/oy = kanto ng arena sa screen, kk = scale
    void drawWorld(SpriteBatch b, Texture px, float originX, float originY, float kk, float a) {
        ox = originX;
        oy = originY;
        k = kk;
        add(b);

        for (int i = 0; i < PN; i++) {
            if (pLife[i] <= 0f) continue;
            float u = pAge[i] / pLife[i];
            float r = (pR0[i] + (pR1[i] - pR0[i]) * (1f - (1f - u) * (1f - u))) * k;
            b.setColor(0.55f, 0.82f, 1f, pA[i] * (1f - u) * a);
            disc(b, ringTex, wx(pxX[i]), wy(pxY[i]), r);
        }

        for (Pillar p : pillars) {
            float cx = wx(p.x), cy = wy(p.y), length = 480f * 1.4f * k, wd = p.width * k;
            if (p.age < p.warn) {
                float t = p.age / Math.max(0.01f, p.warn);
                float blink = 0.55f + 0.45f * MathUtils.sin(anim * (12f + 18f * t));
                b.setColor(0.45f, 0.78f, 1f, (0.05f + 0.10f * t) * a);
                bar(b, px, cx, cy, length, wd, p.ang);
                float nx = -MathUtils.sinDeg(p.ang), ny = MathUtils.cosDeg(p.ang);
                b.setColor(0.7f, 0.9f, 1f, (0.25f + 0.5f * t) * blink * a);
                bar(b, px, cx + nx * wd / 2f, cy + ny * wd / 2f, length, 1.6f, p.ang);
                bar(b, px, cx - nx * wd / 2f, cy - ny * wd / 2f, length, 1.6f, p.ang);
            } else {
                float t = p.age - p.warn;
                float env = Math.min(MathUtils.clamp(t / 0.05f, 0f, 1f),
                    MathUtils.clamp((p.on - t) / 0.14f, 0f, 1f));
                float w = wd * env;
                b.setColor(0.3f, 0.6f, 1f, 0.35f * a);
                bar(b, px, cx, cy, length, w * 1.5f, p.ang);
                b.setColor(0.7f, 0.9f, 1f, 0.8f * a);
                bar(b, px, cx, cy, length, w, p.ang);
                b.setColor(1f, 1f, 1f, 0.95f * a);
                bar(b, px, cx, cy, length, w * 0.45f, p.ang);
            }
        }

        for (Ring r : rings) drawRing(b, px, r, a);

        for (Note n : notes) {
            float cx = wx(n.x), cy = wy(n.y), r = n.r * k;
            if (n.age < n.warn) {
                float t = n.age / Math.max(0.01f, n.warn);
                b.setColor(0.6f, 0.85f, 1f, (0.25f + 0.5f * t) * a);
                disc(b, ringTex, cx, cy, r * (3.4f - 2.2f * t));
                b.setColor(0.8f, 0.94f, 1f, (0.3f + 0.5f * t) * a);
                dia(b, px, cx, cy, r * 1.6f, anim * 180f);
                continue;
            }
            float t = n.age - n.warn;
            float sp = n.spd + n.acc * t;
            float ang = MathUtils.atan2(n.dy, n.dx) * MathUtils.radiansToDegrees;
            float tl = Math.min(54f, sp * 0.16f) * k;
            b.setColor(0.35f, 0.65f, 1f, 0.28f * a);
            bar(b, px, cx - n.dx * tl / 2f, cy - n.dy * tl / 2f, tl, r * 0.9f, ang);
            b.setColor(0.4f, 0.7f, 1f, 0.35f * a);
            disc(b, glowTex, cx, cy, r * 3.2f);
            b.setColor(0.9f, 0.97f, 1f, a);
            dia(b, px, cx, cy, r * 2.3f, ang);
        }

        for (int i = 0; i < SN; i++) {
            if (sLife[i] <= 0f) continue;
            float u = sLife[i] / sMax[i];
            b.setColor(sr[i], sg[i], sb[i], u * a);
            float s = sSize[i] * (0.4f + 0.6f * u) * Math.max(0.6f, k);
            b.draw(px, wx(sx[i]) - s / 2f, wy(sy[i]) - s / 2f, s, s);
        }
        norm(b);
        b.setColor(1f, 1f, 1f, 1f);
    }

    private void drawRing(SpriteBatch b, Texture px, Ring r, float a) {
        boolean live = r.age >= r.warn;
        float rad = r.r0 + (live ? r.spd * (r.age - r.warn) : 0f);
        if (rad < 3f) return;
        float t = live ? 1f : r.age / Math.max(0.01f, r.warn);
        float cx = wx(r.x), cy = wy(r.y);
        int seg = rad > 150f ? 120 : 84;
        float step = 360f / seg;
        float segLen = MathUtils.PI2 * rad * k / seg * 1.2f;
        for (int i = 0; i < seg; i++) {
            float ang = i * step;
            float diff = Math.abs(((ang - r.gapAng + 540f) % 360f) - 180f);
            if (diff < r.gapW / 2f) continue;
            float x = cx + MathUtils.cosDeg(ang) * rad * k;
            float y = cy + MathUtils.sinDeg(ang) * rad * k;
            if (live) {
                b.setColor(0.3f, 0.6f, 1f, 0.32f * a);
                bar(b, px, x, y, segLen, r.thick * k * 2.1f, ang + 90f);
                b.setColor(0.85f, 0.95f, 1f, 0.95f * a);
                bar(b, px, x, y, segLen, r.thick * k * 0.7f, ang + 90f);
            } else {
                b.setColor(0.55f, 0.82f, 1f, (0.06f + 0.22f * t) * a);
                bar(b, px, x, y, segLen, 2f, ang + 90f);
            }
        }
        if (!live) {
            // Draw a guide toward the gap to show the safe route.
            float c = MathUtils.cosDeg(r.gapAng), s = MathUtils.sinDeg(r.gapAng);
            b.setColor(0.8f, 0.94f, 1f, (0.12f + 0.4f * t) * a);
            bar(b, px, cx + c * 70f * k, cy + s * 70f * k, 140f * k, 1.8f, r.gapAng);
            float far = Math.max(rad, 40f) * k;
            b.setColor(1f, 1f, 1f, (0.3f + 0.5f * t) * a);
            dia(b, px, cx + c * far, cy + s * far, 7f * k, 0f);
        }
    }

    // Draw the moon, aurora, snow, and spectrum-driven piano keys along the bottom.
    void drawBackdrop(SpriteBatch b, Texture px, float vx, float vy, float vw, float vh, float alpha) {
        add(b);
        float mx = vx + vw * 0.5f, my = vy + vh * 0.60f;
        float mr = vh * (0.34f + 0.03f * kick + 0.04f * castV);
        b.setColor(0.42f, 0.68f, 1f, (0.07f + 0.16f * en + 0.10f * kick) * alpha);
        disc(b, glowTex, mx, my, mr);
        b.setColor(0.7f, 0.88f, 1f, (0.05f + 0.10f * en) * alpha);
        disc(b, ringTex, mx, my, mr * 0.62f);

        for (int i = 0; i < 14; i++) {
            float u = (i + 0.5f) / 14f;
            float x = vx + u * vw + MathUtils.sin(anim * 0.4f + i * 1.7f) * vw * 0.02f;
            float h = vh * (0.35f + 0.25f * MathUtils.sin(anim * 0.7f + i * 0.9f)) * (0.4f + 0.6f * en);
            float a2 = (0.025f + 0.05f * en) * (0.5f + 0.5f * MathUtils.sin(anim * 0.9f + i * 2.3f));
            b.setColor(0.2f, 0.55f + 0.3f * u, 0.9f, a2 * alpha);
            bar(b, px, x, vy + vh - h / 2f, h, vw / 14f * 0.9f, 90f);
        }

        for (int i = 0; i < 70; i++) {
            float s1 = hash(i * 3 + 1), s2 = hash(i * 3 + 2), s3 = hash(i * 3 + 3);
            float fall = 18f + 50f * s2;
            float y = vy + vh - ((anim * fall + s3 * vh) % vh);
            float x = vx + (((s1 * vw + anim * (6f + 10f * s2)
                + MathUtils.sin(anim * 0.8f + i) * 14f) % vw) + vw) % vw;
            float sz = 1.4f + 2.4f * s2;
            b.setColor(0.85f, 0.94f, 1f, (0.18f + 0.35f * s2) * (0.6f + 0.4f * en) * alpha);
            b.draw(px, x, y, sz, sz);
        }

        float bw = vw / BANDS;
        for (int i = 0; i < BANDS; i++) {
            float v = vis != null ? sample(vt, i) : 0.15f + 0.1f * MathUtils.sin(anim * 3f + i);
            float h = (0.03f + v * 0.20f * (0.4f + 0.6f * en)) * vh;
            float x = vx + (i + 0.5f) * bw;
            b.setColor(0.35f, 0.7f, 1f, 0.16f * alpha);
            bar(b, px, x, vy + h / 2f, h, bw * 0.62f, 90f);
            b.setColor(0.9f, 0.96f, 1f, 0.35f * alpha);
            bar(b, px, x, vy + h, bw * 0.62f, 2f, 0f);
        }
        norm(b);
        b.setColor(1f, 1f, 1f, 1f);
    }

    // Draw the topmost effects: letterbox, flash, starburst, and ice cracks.
    void drawOverlay(SpriteBatch b, Texture px, float vx, float vy, float vw, float vh,
                     float heartX, float heartY, float kk, Matrix4 wt) {
        k = kk;
        if (wt != null) back.set(b.getTransformMatrix());
        norm(b);
        if (tension > 0.02f) {
            float bh = tension * 0.075f * vh;
            b.setColor(0.01f, 0.02f, 0.05f, 0.94f);
            b.draw(px, vx, vy, vw, bh);
            b.draw(px, vx, vy + vh - bh, vw, bh);
        }
        if (flash > 0.01f) {
            b.setColor(0.8f, 0.92f, 1f, flash * 0.38f);
            b.draw(px, vx, vy, vw, vh);
        }
        if (wt != null) b.setTransformMatrix(wt);
        add(b);
        if (impactT > 0f) {
            float u = impactT / IMPACT_LEN;
            int seed = (int) (impactP * 100f) + 11;
            for (int i = 0; i < 26; i++) {
                float ang = i * (360f / 26f) + hash(seed + i * 5) * 9f;
                float rad = ang * MathUtils.degreesToRadians;
                float inner = (50f + (1f - u) * 360f) * (0.7f + 0.6f * hash(seed + i * 3));
                float length = (80f + 420f * hash(seed + i * 11)) * u;
                float th = 1.5f + 4f * hash(seed + i * 17) * u;
                if (i % 3 == 0) b.setColor(0.45f, 0.75f, 1f, 0.8f * u * impactP);
                else b.setColor(0.92f, 0.97f, 1f, 0.8f * u * impactP);
                bar(b, px, heartX + MathUtils.cos(rad) * (inner + length / 2f),
                    heartY + MathUtils.sin(rad) * (inner + length / 2f), length, th, ang);
            }
        }
        if (hitT > 0f) {
            float u = hitT / 0.55f;
            for (int i = 0; i < 10; i++) {
                float ang = i * 36f + hash(hitSeed + i) * 20f;
                float length = (24f + 70f * hash(hitSeed + i * 7)) * (1.25f - u) * k;
                float rad = ang * MathUtils.degreesToRadians;
                b.setColor(0.8f, 0.94f, 1f, 0.9f * u);
                bar(b, px, heartX + MathUtils.cos(rad) * length / 2f,
                    heartY + MathUtils.sin(rad) * length / 2f, length, 1.6f + 1.4f * u, ang);
            }
        }
        norm(b);
        if (wt != null) b.setTransformMatrix(back);
        b.setColor(1f, 1f, 1f, 1f);
    }
}