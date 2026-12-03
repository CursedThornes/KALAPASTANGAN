package com.java.KALAPASTANGAN.battle;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.java.KALAPASTANGAN.GameSettings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

// Phase-specific attack charts control arena movement, collision, and rendering.
public class BattleArena {
    public enum Result { RUNNING, DONE, DEAD }

    public static final int MAX_HP = 20;

    // tuning
    private static final float L = 300f;            // local arena size
    private static final float KALEIDO_MAX_SPIN = 150f;
    private static final float MIN_BEAM_WARN = 0.6f;
    private static final float BLIND_LIGHT = 46f;
    private static final float SONAR_LEN = 0.9f, SONAR_R = 330f;
    private static final float HIT_R = 3.6f;        // heart hitbox radius (tiny, bullet-hell style)
    private static final float SPEED = 260f;        // heart speed, local units / s
    private static final float SLOW = 112f;         // while holding SHIFT
    private static final float CURSOR_GAIN = 1f;    // Match keyboard movement speed so mouse input gives no speed advantage.
    private static final float BASE_DAMAGE = 1f;
    private static final float IFRAMES = 0.9f;
    private static final int HEAL_AMOUNT = 4;
    private static final float BEAM_LEN = 480f;
    private static final int BANDS = 20;
    private static final float DROP_BEAT = BattleChart.P1_DROP_BEAT;
    private static final float DRAIN_TIME = BattleChart.P1_DRAIN_TIME;
    private static final float DROP_TIME = BattleChart.P1_DROP_TIME;

    // chart data lives in BattleChart; the arena keeps short aliases for its own reads
    private static final float[][] SEQ = BattleChart.P1_SEQ;
    private static final int[] SEQ_D = BattleChart.P1_DIFFICULTY;
    private static final String[] SEQ_NAMES = BattleChart.P1_NAMES;

    private static final float P2_BPM = BattleChart.P2_BPM;
    private static final float P2_OFFSET = BattleChart.P2_OFFSET;
    private static final float P2_BEAT = BattleChart.P2_BEAT;
    private static final float P2_SONG_LEN = BattleChart.P2_SONG_LEN;
    private static final float P2_DRAIN_TIME = BattleChart.P2_DRAIN_TIME;
    private static final float P2_DROP_TIME = BattleChart.P2_DROP_TIME;
    private static final float[] P2_BLIND = BattleChart.P2_BLIND;
    private static final float[] P2_WALL = BattleChart.P2_WALL;
    private static final float[][] P2_SEQ = BattleChart.P2_SEQ;
    private static final int[] P2_D = BattleChart.P2_DIFFICULTY;
    private static final String[] P2_NAMES = BattleChart.P2_NAMES;
    private static final float[] P2_CUES = BattleChart.P2_CUES;
    private static final float[] P2_SECT = BattleChart.P2_SECT;
    private static final float[] P2_TENS = BattleChart.P2_TENS;

    private static final float P4_BPM = BattleChart.P4_BPM;
    private static final float P4_OFFSET = BattleChart.P4_OFFSET;
    private static final float P4_BEAT = BattleChart.P4_BEAT;
    private static final float P4_SONG_LEN = BattleChart.P4_SONG_LEN;
    private static final float P4_DRAIN_TIME = BattleChart.P4_DRAIN_TIME;
    private static final float P4_DROP_TIME = BattleChart.P4_DROP_TIME;
    private static final float[][] P4_SEQ = BattleChart.P4_SEQ;
    private static final int[] P4_D = BattleChart.P4_DIFFICULTY;
    private static final String[] P4_NAMES = BattleChart.P4_NAMES;
    private static final float[] P4_CUES = BattleChart.P4_CUES;
    private static final float[] P4_SECT = BattleChart.P4_SECT;
    private static final float[] P4_TENS = BattleChart.P4_TENS;

    private static final float TAIL_BEATS = BattleChart.TAIL_BEATS;

    // screen-fx feel
    private static final float FX_SHAKE_X = 7f, FX_SHAKE_Y = 5f, FX_SHAKE_ROT = 0.8f;   // light shake
    private static final float TRAUMA_GAIN = 0.45f;       // scales every shake hit
    private static final float PAN_GAIN = 0.4f;           // scales every camera shove
    private static final float TILT_MAX = 28f;            // tilt target (degrees) aggressive
    private static final float TILT_LIMIT = 36f;          // hard spring limit
    private static final float IMPACT_TIME = 0.34f;       // speed-line impact frame
    private static final float CRACK_LIFE_SCALE = 0.28f;  // cracks vanish fast
    private static final float PROP_BEAM_LEN = L * 0.75f;
    private static final float PROP_BEAM_WIDTH = 18f;

    private static final float[] TP_BEATS = BattleChart.TP_BEATS;
    private static final float TP_LEAD = 3.0f;       // beats of pre-lean before the first blast
    private static final float TP_NUDGE = 0.02f;     // fire slightly early so the frame lands on the hit
    private static final float TP_HOLD = 1.0f;       // beats the last station is held before easing home
    private static final float FIT_MARGIN = 24f;     // keep the arena this far inside the screen edge
    private static final float BOX_FADE = 0.12f;     // dialogue box fade-out after a pick (seconds)
    private static final float[][] TP_ST = BattleChart.TP_ST;

    private static final float[][] P2_PAL = BattleChart.P2_PALETTE;
    private static final float[][] P3_PAL = BattleChart.P3_PALETTE;
    private static final float[][] P4_PAL = BattleChart.P4_PALETTE;
    private static final float[][] PAL = BattleChart.P1_PALETTE;
    private static final float BLAST_LOCK = 0.17f;
    private static final float BLAST_APPEAR = 0.2f;
    private static final float BLAST_LEAVE = 0.28f;
    private static final float BLAST_MOUTH = 0.44f;
    private static final float BLAST_BEAM_LEN = 640f;
    private static final float BLAST_CHARGE_WINDOW = 0.55f;
    private static final float BLAST_WARN_SCALE = 1f;
    private static final float BLAST_R = 238f;
    private static final float AXE_WARNING_TIME = 0.36f;
    private static final float AXE_APPEAR_TIME = 0.12f;
    private static final float AXE_WINDUP_TIME = 0.16f;
    private static final float AXE_SWING_TIME = 0.40f;
    private static final float AXE_IMPACT_TIME = 0.12f;
    private static final float AXE_DISAPPEAR_TIME = 0.18f;
    private static final float AXE_HIT_RADIUS = 50f;
    private static final float AXE_FRAME_CENTER = 216f;
    private static final float AXE_FRAME_SCALE = 430f / 432f;
    // Axe-head centers measured from the pixels of the 432x432 swing frames (alpha
    // Bounding boxes are measured per row across blade pixels so the hitbox follows the blade.
    private static final float[] AXE_SWING_HEAD_X = {
        229.1f, 244.8f, 266.8f, 295.5f, 326.6f, 344.8f, 359.1f, 347.6f, 319.2f, 256.0f
    };
    private static final float[] AXE_SWING_HEAD_Y = {
        53.3f, 55.2f, 61.8f, 75.9f, 104.2f, 150.3f, 206.0f, 274.1f, 316.6f, 366.3f
    };
    // The axe grip is at the frame center. Rotating around it keeps the blade near
    // the edge of a 150-unit arena, so offset the pivot to make the blade cross the center.
    private static final float AXE_PIVOT_PUSH = 150f;
    private static final float AXE_ACTIVE_TIME =
        AXE_APPEAR_TIME + AXE_SWING_TIME + AXE_IMPACT_TIME + AXE_DISAPPEAR_TIME;
    private static final float[] BLAST_WHITE = { 0.92f, 0.94f, 1f };
    private static final float[] BLAST_BLUE = { 0.30f, 0.66f, 1f };
    private static final float[] BLAST_ORANGE = { 1f, 0.60f, 0.10f };
    private static final float[] P3_BLAST_WHITE = { 0.90f, 0.76f, 1f };
    private static final float[] P3_BLAST_BLUE = { 0.66f, 0.34f, 1f };
    private static final float[] P3_BLAST_ORANGE = { 1f, 0.42f, 0.96f };

    // states
    private static final int ST_IDLE = 0, ST_PRE = 1, ST_LIVE = 2, ST_OUT = 3, ST_DEAD = 4,
        ST_OPENING = 5;
    // event kinds
    private static final int K_ORB = 0, K_AIM = 1, K_HOLD = 2, K_BEAM = 3, K_BOMB = 4,
        K_FREEZE = 5, K_PICKUP = 6, K_BONE = 7, K_BLAST = 8,
        K_LUNA_DOLL = 12, K_LUNA_SPEAR = 13;

    public static boolean LUNA_DOLL_MECHANIC_ENABLED = false;
    private static final float SPEAR_LOCK = 0.14f;
    private static final float SPEAR_MIN_WARN = 0.42f;

    // data classes
    private static final class Bullet {
        float x, y, vx, vy, r, age, delay, spd, holdAt = -1f, holdDur, boost = 1f, killR, seen;
        boolean aimed, fired, boosted, grazed, active;
        int hue;
    }

    private static final class Beam {
        float x, y, ang, thick, warn, on, spin, age;
        boolean fake, propellerBeam, slash, active;
        int hue;
    }

    private static final class Bomb {
        float x, y, R, warn, age, spd, rot;
        int count, hue;
        boolean blown, active;
    }

    // isang buto = isang slab, pader = dalawa
    private static final class Bone {
        float x, y0, y1, w, vx, age;
        boolean active;
        int hue;
    }

    private static final class Blaster {
        float x, y, ang, size, warn, on, width, spin, age;
        int type;
        boolean track, fired;
    }

    private static final class AxeSwipe {
        float x, y, ang, warn, age;
        boolean hit;
    }

    private static final class LunaAttack {
        int kind, mode;
        float x, y, warn, on, age, size;
        boolean hit;
    }

    private static final class LunaSpear {
        float x, y, ang, warn, spd, len, age;
        boolean track, fired;
    }

    private static final class Pickup {
        float x, y, age;
        boolean active;
        Pickup(float x, float y) { this.x = x; this.y = y; }
    }

    private static final class Ev {
        float t;
        int k;
        float[] p;
    }

    // fields
    private final Texture orbTex, glowTex, ringTex;
    private final LunaLayer luna;
    private final Texture[] staticFlameBallTex, trackingFlameBallTex;
    private final Texture[] slashWarningTex, slashTex, slashImpactTex;
    private final Texture[] p2SlashWarningTex, p2SlashTex, p2SlashImpactTex;
    private final Texture[] spinIgniteTex, spinLoopTex;
    private final Texture[] bombWarningTex, bombExplosionTex;
    private final Texture[] axeAppearTex, axeWarningTex, axeWindupTex, axeSwingTex,
        axeImpactTex, axeDisappearTex;
    private Texture lunaWarningStrip;
    private TextureRegion[] lunaWarningFrames;
    private Texture lunaDollTex, lunaHandLeftTex, lunaHandRightTex;
    private final Random rng = new Random();
    private Texture px;

    private float bpm = 172f, offset = 0.051f, beat = 60f / 172f;

    // Phase 1 defaults; each phase replaces the relevant chart data.
    private boolean phaseTwo, phaseThree, phaseFour, monochromeCue;
    private boolean fakeDeathDone, fakeDeathPending, colorHintShown, colorHintPending;
    private float blastKick, moveT, stillT;
    private float circularFireUntil = -1f;
    private float axeSwipeUntil = -1f;
    private final List<AxeSwipe> axeSwipes = new ArrayList<AxeSwipe>();
    private final List<Blaster> blasters = new ArrayList<Blaster>();
    private final Texture[] blasterTex = new Texture[2];
    private final Texture[][] phaseThreeBlasterTex = new Texture[4][6];
    private float[][] seq = SEQ;
    private int[] seqDiff = SEQ_D;
    private String[] seqNames = SEQ_NAMES;
    private float[] cues = CUES;
    private float[] sect = SECT;
    private float[] tens = TENS;
    private float[] tpBeats = TP_BEATS;
    private float songLen = SONG_LEN;
    private float dropTime = DROP_TIME;
    private float drainTime = DRAIN_TIME;
    private float ax, ay, aw = L, ah = L, k = 1f;

    private int state = ST_IDLE;
    private int hp = MAX_HP;
    private int roundNo, graze;
    private int assist, shield, roundHits;
    private float dmgMul = 1f;
    private boolean god, hitPending;
    private float hx = L / 2f, hy = L / 2f, hurt;
    // cursor mode: posisyon ng mouse sa loob ng playfield
    private boolean pointerValid;
    private float pointerLX, pointerLY;

    private float preT, roundT, roundLen, outT, deadT, songAnchor, lastSong = -1f;
    private float openingTime, dropImpact;
    private float freeze, burstT, animT, wash;
    private int next, lastGap = 7;
    private boolean openingStill, openingMuted, dropPending;
    private int seqIdx, seqStartFlag = -1, lastBar = -1, lastHalf = -1;
    private float seqStartT, barFlip = 1f, fxBlend;
    private final List<Ev> evs = new ArrayList<Ev>();
    private final List<Bullet> bullets = new ArrayList<Bullet>();
    private final List<Beam> beams = new ArrayList<Beam>();
    private final List<Bomb> bombs = new ArrayList<Bomb>();
    private final List<Pickup> pickups = new ArrayList<Pickup>();
    private final List<Bone> bones = new ArrayList<Bone>();
    private final List<LunaAttack> lunaAttacks = new ArrayList<LunaAttack>();
    private final List<LunaSpear> lunaSpears = new ArrayList<LunaSpear>();

    // Reuse attack objects to avoid garbage-collection spikes during combat.
    private final java.util.ArrayList<Bullet> bulletPool = new java.util.ArrayList<Bullet>();
    private final java.util.ArrayList<Beam> beamPool = new java.util.ArrayList<Beam>();
    private final java.util.ArrayList<Bomb> bombPool = new java.util.ArrayList<Bomb>();
    private final java.util.ArrayList<Pickup> pickupPool = new java.util.ArrayList<Pickup>();
    private final java.util.ArrayList<Bone> bonePool = new java.util.ArrayList<Bone>();
    private final java.util.ArrayList<LunaAttack> lunaAttackPool = new java.util.ArrayList<LunaAttack>();
    private final java.util.ArrayList<LunaSpear> lunaSpearPool = new java.util.ArrayList<LunaSpear>();
    private final java.util.ArrayList<Blaster> blasterPool = new java.util.ArrayList<Blaster>();
    private final java.util.ArrayList<Ev> evPool = new java.util.ArrayList<Ev>();

    private static final Comparator<Ev> EV_COMPARATOR = new Comparator<Ev>() {
        @Override public int compare(Ev a, Ev b) {
            int timeOrder = Float.compare(a.t, b.t);
            if (timeOrder != 0) return timeOrder;
            boolean aCircularBlast = isCircularBlast(a);
            boolean bCircularBlast = isCircularBlast(b);
            return Boolean.compare(bCircularBlast, aCircularBlast);
        }
    };

    private static boolean isCircularBlast(Ev e) {
        return e.k == K_BLAST && e.p.length > 10 && e.p[10] > 0.5f;
    }

    // visualiser
    private byte[] vis;
    private int visCh, visFps, visFrames;
    private float visT, kickEnv, prevKick, kickCool, thumpV, pulseV;
    private long lastTickFrame = -1L;

    private static final int FX_OFF = 0, FX_HALF = 1, FX_FULL = 2;
    private static final float SONG_LEN = BattleChart.P1_SONG_LEN;
    private static final float[] CUES = BattleChart.P1_CUES;
    private static final float[] SECT = BattleChart.P1_SECT;
    private static final float[] TENS = BattleChart.P1_TENS;

    private int fxMode = FX_FULL;
    private boolean fxLive;
    private float holdTilt;
    private float trauma, fxTilt, fxTiltV, fxZoom, fxZoomV, fxPanX, fxPanY, fxPanVX, fxPanVY;
    private float secLevel, tension, tensF, spinLean, spinLeanSm, lastCueT = -1f;
    private float flashV, glitchT, tiltSign = 1f;
    private float focusSm, impactT, impactP, focusBurst;
    private float squeeze;
    private int wallIdx = -1;
    private final Matrix4 overlayTransformBackup = new Matrix4();
    private float tpX, tpY, tpR, tpTX, tpTY, tpTR, tpW, tpStreakT, tpFlash, tpStreakAng, surgeF;
    private float spinAng;
    private int tpFired = -1;
    private float blindF, sonarT = -1f;
    private int lastPingBeat = -1, blindEdge;
    private boolean blindWas, pingPending;
    private int menuIdx = -1, pickKind = -1;
    private float menuT0, menuT1, pickT = -1f;
    private boolean pickDone;
    private float camX, camY, camVX, camVY;                 // camera chase
    private float ghostT, ghX0, ghY0, ghX1, ghY1;           // teleport afterimages
    private float safeX, safeY, safeW, safeH;
    private boolean safeSet;
    private float outX, outY, outRot, outScale = 1f;
    private float scrX, scrY, scrW = 1280f, scrH = 720f;
    private int cueIdx;

    private static final int CRN = 5, CSEG = 80;
    private final float[] cMX = new float[CRN * CSEG], cMY = new float[CRN * CSEG], cL = new float[CRN * CSEG],
        cAng = new float[CRN * CSEG], cD = new float[CRN * CSEG], cW = new float[CRN * CSEG];
    private final int[] cCount = new int[CRN];
    private final float[] cAge = new float[CRN], cLife = new float[CRN], cPow = new float[CRN];
    private int crCursor;

    private static final int SN = 240;
    private final float[] shX = new float[SN], shY = new float[SN], shVX = new float[SN], shVY = new float[SN],
        shR = new float[SN], shRV = new float[SN], shW = new float[SN], shH = new float[SN],
        shLife = new float[SN];
    private final int[] shHue = new int[SN];
    private int shCursor;

    // particles
    private static final int PN = 600;
    private final float[] pX = new float[PN], pY = new float[PN], pVX = new float[PN], pVY = new float[PN],
        pLife = new float[PN], pMax = new float[PN], pSize = new float[PN], pR = new float[PN],
        pG = new float[PN], pB = new float[PN];
    private int pCursor;

    // rings
    private static final int RN = 32;
    private final float[] rX = new float[RN], rY = new float[RN], rAge = new float[RN], rLife = new float[RN],
        rR0 = new float[RN], rR1 = new float[RN], rA = new float[RN];
    private final int[] rHue = new int[RN];
    private final boolean[] rBack = new boolean[RN];
    private int rCursor;

    // death shards
    private final float[] sVX = new float[8], sVY = new float[8];

    private static final int[] HEART = {
        0b011000110, 0b111101111, 0b111111111, 0b111111111,
        0b011111110, 0b001111100, 0b000111000, 0b000010000
    };

    // setup

    public BattleArena() {
        orbTex = makeTex(64, 0);
        glowTex = makeTex(64, 1);
        ringTex = makeTex(128, 2);
        luna = new LunaLayer(glowTex, ringTex);
        staticFlameBallTex = loadFrames("BattleUI/AustineFireBalls/static_flame_ball_", 6, 0, "_x8.png");
        trackingFlameBallTex = loadFrames("BattleUI/AustineFireBalls/tracking_flame_ball_", 6, 0, "_x8.png");
        slashWarningTex = loadFrames("BattleUI/AustineSlash/warning_", 8, 1, ".png");
        slashTex = loadFrames("BattleUI/AustineSlash/slash_", 8, 1, ".png");
        slashImpactTex = loadFrames("BattleUI/AustineSlash/impact_", 8, 1, ".png");
        p2SlashWarningTex = loadTintedFrames("BattleUI/AustineSlash/warning_", 8, 1, ".png");
        p2SlashTex = loadTintedFrames("BattleUI/AustineSlash/slash_", 8, 1, ".png");
        p2SlashImpactTex = loadTintedFrames("BattleUI/AustineSlash/impact_", 8, 1, ".png");
        spinIgniteTex = loadFrames("BattleUI/AustineSpinFire/flame_cross_ignite_", 5, 0, "_150px.png");
        spinLoopTex = loadFrames("BattleUI/AustineSpinFire/flame_cross_loop_", 6, 0, "_150px.png");
        bombWarningTex = loadFrames("BattleUI/AustineExplosion/ground_breaker_warning_", 8, 0, "_80px.png");
        bombExplosionTex = loadFrames("BattleUI/AustineExplosion/ground_breaker_explosion_", 12, 0, "_80px.png");
        axeAppearTex = loadPaddedFrames("BattleUI/AustineAxeSwipe/appear_", 6);
        axeWarningTex = loadPaddedFrames("BattleUI/AustineAxeSwipe/warning_", 10);
        axeWindupTex = loadPaddedFrames("BattleUI/AustineAxeSwipe/windup_", 4);
        axeSwingTex = loadPaddedFrames("BattleUI/AustineAxeSwipe/swing_", 10);
        axeImpactTex = loadPaddedFrames("BattleUI/AustineAxeSwipe/impact_", 3);
        axeDisappearTex = loadPaddedFrames("BattleUI/AustineAxeSwipe/disappear_", 6);
        for (int i = 0; i < RN; i++) rLife[i] = 0f;
        blasterTex[0] = makeBlasterTex(false);
        blasterTex[1] = makeBlasterTex(true);
        String[] blasterStates = { "idle", "charge", "ready", "fire" };
        for (int state = 0; state < blasterStates.length; state++) {
            for (int frame = 0; frame < phaseThreeBlasterTex[state].length; frame++) {
                Texture texture = new Texture(Gdx.files.internal("BattleUI/AustineBlasters/"
                    + blasterStates[state] + "_" + (frame + 1) + ".png"));
                texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                phaseThreeBlasterTex[state][frame] = texture;
            }
        }
    }

    private static Texture makeTex(int size, int kind) {
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        float c = (size - 1) / 2f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float nd = (float) Math.sqrt((x - c) * (x - c) + (y - c) * (y - c)) / (size / 2f);
                float a;
                if (kind == 0) {
                    a = MathUtils.clamp((1f - nd) / 0.08f, 0f, 1f);
                } else if (kind == 1) {
                    a = nd >= 1f ? 0f : (float) Math.pow(1f - nd, 2.2);
                } else {
                    float q = (nd - 0.9f) / 0.05f;
                    a = nd > 1f ? 0f : (float) Math.exp(-q * q);
                }
                pm.setColor(1f, 1f, 1f, a);
                pm.drawPixel(x, y);
            }
        }
        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return t;
    }

    private static Texture[] loadFrames(String prefix, int count, int firstFrame, String suffix) {
        Texture[] frames = new Texture[count];
        for (int i = 0; i < count; i++) {
            frames[i] = new Texture(Gdx.files.internal(prefix + (i + firstFrame) + suffix));
            frames[i].setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
        return frames;
    }

    private static Texture[] loadTintedFrames(String prefix, int count, int firstFrame, String suffix) {
        Texture[] frames = new Texture[count];
        for (int i = 0; i < count; i++) {
            Pixmap pixmap = new Pixmap(
                Gdx.files.internal(prefix + (i + firstFrame) + suffix));
            try {
                pixmap.setBlending(Pixmap.Blending.None);
                for (int y = 0; y < pixmap.getHeight(); y++) {
                    for (int x = 0; x < pixmap.getWidth(); x++) {
                        int rgba = pixmap.getPixel(x, y);
                        int alpha = rgba & 0xff;
                        if (alpha == 0) continue;
                        int intensity = Math.max((rgba >>> 24) & 0xff,
                            Math.max((rgba >>> 16) & 0xff, (rgba >>> 8) & 0xff));
                        int purple = (int) (intensity * 0.62f);
                        int green = (int) (intensity * 0.28f);
                        pixmap.drawPixel(x, y, (purple << 24) | (green << 16)
                            | (intensity << 8) | alpha);
                    }
                }
                frames[i] = new Texture(pixmap);
                frames[i].setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            } finally {
                pixmap.dispose();
            }
        }
        return frames;
    }

    private static Texture[] loadPaddedFrames(String prefix, int count) {
        Texture[] frames = new Texture[count];
        for (int i = 0; i < count; i++) {
            String frame = i < 10 ? "0" + i : Integer.toString(i);
            frames[i] = new Texture(Gdx.files.internal(prefix + frame + ".png"));
            frames[i].setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
        return frames;
    }

    private static Texture loadStrip(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private static TextureRegion[] splitStrip(Texture strip, int count) {
        if (strip.getWidth() % count != 0) {
            throw new IllegalStateException("Invalid sprite strip width: " + strip.getWidth());
        }
        TextureRegion[][] rows = TextureRegion.split(strip, strip.getWidth() / count, strip.getHeight());
        if (rows.length != 1 || rows[0].length != count) {
            throw new IllegalStateException("Invalid sprite strip frame layout.");
        }
        return rows[0];
    }

    /** The skull: drawn in code (no PNG needed). Faces right; frame 1 has the jaw open. */
    private static Texture makeBlasterTex(boolean open) {
        final int W = 72, H = 48;
        Pixmap pm = new Pixmap(W, H, Pixmap.Format.RGBA8888);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();
        for (int pass = 0; pass < 2; pass++) {
            int g = pass == 0 ? 2 : 0;
            pm.setColor(pass == 0 ? 0.02f : 0.94f, pass == 0 ? 0.02f : 0.95f,
                pass == 0 ? 0.03f : 0.98f, 1f);
            pm.fillCircle(26, 22, 14 + g);
            pm.fillRectangle(30 - g, 15 - g, 38 + 2 * g, 12 + 2 * g);
            pm.fillCircle(66, 21, 6 + g);
            pm.fillTriangle(12, 12, 4 - g, 2, 22, 9);
            pm.fillTriangle(22, 9, 19 - g, 1, 32, 8);
            if (!open) pm.fillRectangle(31 - g, 27 - g, 36 + 2 * g, 6 + 2 * g);
            else {
                pm.fillTriangle(32, 27 - g, 32, 33 + g, 66, 41 + g);
                pm.fillTriangle(32, 27 - g, 66, 41 + g, 66, 34 - g);
            }
        }
        pm.setColor(0.02f, 0.02f, 0.03f, 1f);
        pm.fillCircle(28, 19, 6);
        pm.fillRectangle(62, 17, 3, 3);
        if (!open) {
            pm.fillRectangle(32, 27, 34, 1);
            for (int x = 36; x < 66; x += 5) pm.fillRectangle(x, 25, 1, 3);
        } else {
            pm.fillTriangle(32, 27, 66, 27, 66, 34);
            pm.setColor(0.45f, 0.95f, 1f, 0.95f);
            pm.fillTriangle(36, 28, 63, 28, 63, 33);
        }
        pm.setColor(0.4f, 0.95f, 1f, 1f);
        pm.fillCircle(30, 19, open ? 3 : 2);
        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return t;
    }

    public void configure(float bpm, float offset) {
        this.bpm = bpm;
        this.offset = offset;
        this.beat = 60f / bpm;
    }

    // balik sa LIYAB
    public void usePhaseOne() {
        phaseThree = false;
        phaseTwo = false;
        phaseFour = false;
        bpm = BattleChart.P1_BPM;
        offset = BattleChart.P1_OFFSET;
        beat = BattleChart.P1_BEAT;
        seq = SEQ;
        seqDiff = SEQ_D;
        seqNames = SEQ_NAMES;
        cues = CUES;
        sect = SECT;
        tens = TENS;
        tpBeats = TP_BEATS;
        songLen = SONG_LEN;
        dropTime = DROP_TIME;
        drainTime = DRAIN_TIME;
    }

    public void usePhaseTwo() {
        phaseThree = false;
        phaseTwo = true;
        phaseFour = false;
        bpm = P2_BPM;
        offset = P2_OFFSET;
        beat = P2_BEAT;
        seq = P2_SEQ;
        seqDiff = P2_D;
        seqNames = P2_NAMES;
        cues = P2_CUES;
        sect = P2_SECT;
        tens = P2_TENS;
        tpBeats = new float[0];
        songLen = P2_SONG_LEN;
        dropTime = P2_DROP_TIME;
        drainTime = P2_DRAIN_TIME;
    }

    public void usePhaseThree() {
        phaseTwo = false;
        phaseThree = true;
        phaseFour = false;
        bpm = BattleChart.P3_BPM;
        offset = BattleChart.P3_OFFSET;
        beat = BattleChart.P3_BEAT;
        seq = BattleChart.P3_SEQ;
        seqDiff = BattleChart.P3_DIFFICULTY;
        seqNames = BattleChart.P3_NAMES;
        cues = BattleChart.P3_CUES;
        sect = BattleChart.P3_SECT;
        tens = BattleChart.P3_TENS;
        tpBeats = new float[0];
        songLen = BattleChart.P3_SONG_LEN;
        dropTime = BattleChart.P3_DROP_TIME;
        drainTime = BattleChart.P3_DRAIN_TIME;
    }

    public void usePhaseLuna() {
        phaseTwo = false;
        phaseThree = false;
        phaseFour = true;
        bpm = P4_BPM;
        offset = P4_OFFSET;
        beat = P4_BEAT;
        seq = P4_SEQ;
        seqDiff = P4_D;
        seqNames = P4_NAMES;
        cues = P4_CUES;
        sect = P4_SECT;
        tens = P4_TENS;
        tpBeats = new float[0];
        songLen = P4_SONG_LEN;
        dropTime = P4_DROP_TIME;
        drainTime = P4_DRAIN_TIME;
        if (LUNA_DOLL_MECHANIC_ENABLED) {
            ensureLunaWarningTextures();
            ensureLunaDollTextures();
        }
    }

    private void ensureLunaWarningTextures() {
        if (lunaWarningStrip != null) return;
        lunaWarningStrip = loadStrip("BattleUI/LunaAttacks/warning_line_x4.png");
        lunaWarningFrames = splitStrip(lunaWarningStrip, 4);
    }

    private void ensureLunaDollTextures() {
        if (lunaDollTex != null) return;
        lunaDollTex = loadStrip("Images/Characters/LUNA'S DOLL/LunasDoll.png");
        lunaHandLeftTex = loadStrip("Images/Characters/LUNA'S DOLL/HandLeft.png");
        lunaHandRightTex = loadStrip("Images/Characters/LUNA'S DOLL/HandRight.png");
    }

    public boolean consumeMonochromeCue() {
        boolean pending = monochromeCue;
        monochromeCue = false;
        return pending;
    }

    public float consumeBlast() { float b = blastKick; blastKick = 0f; return b; }
    public boolean consumeColorHint() { boolean h = colorHintPending; colorHintPending = false; return h; }
    public boolean consumeFakeDeath() { boolean f = fakeDeathPending; fakeDeathPending = false; return f; }

    // signal hit: zoom sa puso, crack, glitch. mono shader sa boss
    public void signalBurst() {
        focusBurst = 1f;
        glitchT = Math.max(glitchT, 0.42f);
        flashV = Math.max(flashV, 0.65f);
        addTrauma(1.1f);
        fxZoom += 0.2f;
        shatterBox(16, 1f);
        addRing(L / 2f, L / 2f, 18f, 470f, 0.5f, 1, 0.9f, false);
        addRing(L / 2f, L / 2f, 44f, 300f, 0.7f, 4, 0.7f, true);
        sparks(hx, hy, 44, 300f, 0.55f, 3.4f, 0.95f, 0.92f, 1f);
    }

    public void resetHp() {
        hp = MAX_HP;
        shield = 0;
        roundHits = 0;
        fakeDeathDone = false;
        fakeDeathPending = false;
        colorHintShown = false;
        colorHintPending = false;
        roundNo = 0;
        graze = 0;
        state = ST_IDLE;
        hurt = 0f;
        seqIdx = 0;
        seqStartFlag = -1;
        lastBar = -1;
        fxBlend = 0f;
        clearWorld();
        clearFx();
    }

    public void reviveFromFake() {
        hp = MAX_HP;
        state = ST_LIVE;
        deadT = 0f;
        hurt = 1.6f;
        hx = L / 2f;
        hy = L / 2f;
        clearProjectiles();
        wash = 1f;
        addRing(L / 2f, L / 2f, 12f, 420f, 0.6f, 3, 0.9f, false);
        sparks(hx, hy, 40, 280f, 0.6f, 3.2f, 0.9f, 0.95f, 1f);
    }

    private void triggerFakeDeath() {
        fakeDeathDone = true;
        fakeDeathPending = true;
        hp = 0;
        state = ST_DEAD;
        deadT = 0f;
        for (int i = 0; i < 8; i++) {
            float a = rng.nextFloat() * MathUtils.PI2;
            float s = 60f + rng.nextFloat() * 120f;
            sVX[i] = MathUtils.cos(a) * s;
            sVY[i] = MathUtils.sin(a) * s + 40f;
        }
        fxDeath();
    }

    public void heal(int amount) {
        hp = Math.min(MAX_HP, hp + amount);
    }

    public void setFxLive(boolean live) {
        fxLive = live;
    }

    public void setArena(float x, float y, float w, float h) {
        ax = x;
        ay = y;
        aw = w;
        ah = h;
        k = Math.min(w, h) / L;
    }

    // Prefer spectrum data generated by make_vis.py; fall back to beat timing when absent.
    public void loadVis(FileHandle f) {
        vis = null;
        luna.setSpectrum(null, 0, 0, 0);
        if (f == null || !f.exists()) return;
        byte[] b = f.readBytes();
        if (b.length < 4) return;
        visCh = b[0] & 0xff;
        visFps = b[1] & 0xff;
        visFrames = (b.length - 2) / Math.max(1, visCh);
        if (visCh >= BANDS + 2 && visFrames > 2) vis = b;
        luna.setSpectrum(vis, visCh, visFps, visFrames);
    }

    public void dispose() {
        orbTex.dispose();
        glowTex.dispose();
        ringTex.dispose();
        disposeFrames(staticFlameBallTex);
        disposeFrames(trackingFlameBallTex);
        disposeFrames(slashWarningTex);
        disposeFrames(slashTex);
        disposeFrames(slashImpactTex);
        disposeFrames(p2SlashWarningTex);
        disposeFrames(p2SlashTex);
        disposeFrames(p2SlashImpactTex);
        disposeFrames(spinIgniteTex);
        disposeFrames(spinLoopTex);
        disposeFrames(bombWarningTex);
        disposeFrames(bombExplosionTex);
        disposeFrames(axeAppearTex);
        disposeFrames(axeWarningTex);
        disposeFrames(axeWindupTex);
        disposeFrames(axeSwingTex);
        disposeFrames(axeImpactTex);
        disposeFrames(axeDisappearTex);
        blasterTex[0].dispose();
        blasterTex[1].dispose();
        for (Texture[] state : phaseThreeBlasterTex) {
            for (Texture texture : state) texture.dispose();
        }
        if (lunaWarningStrip != null) lunaWarningStrip.dispose();
        if (lunaDollTex != null) lunaDollTex.dispose();
        if (lunaHandLeftTex != null) lunaHandLeftTex.dispose();
        if (lunaHandRightTex != null) lunaHandRightTex.dispose();
    }

    private static void disposeFrames(Texture[] frames) {
        for (Texture texture : frames) texture.dispose();
    }

    public int hp() { return hp; }

    public int hitsThisRound() { return roundHits; }

    public void setAssist(int level) { assist = MathUtils.clamp(level, 0, 2); }

    public int consumeBlindEdge() {
        int edge = blindEdge;
        blindEdge = 0;
        return edge;
    }

    public boolean consumePing() {
        boolean pending = pingPending;
        pingPending = false;
        return pending;
    }

    public float fxX() { return outX; }

    public float fxY() { return outY; }

    public float fxRot() { return outRot; }

    // dagdag na ikot sa box (1:43 spin)
    public float spinAngle() { return spinAng; }

    public float fxScale() { return outScale; }

    public float lunaCamScale() { return phaseFour ? luna.scale() : 1f; }

    public float lunaCamX() { return phaseFour ? luna.panX() : 0f; }

    public float lunaCamY() { return phaseFour ? luna.panY() : 0f; }

    public float lunaCamRot() { return phaseFour ? luna.rot() : 0f; }

    public float lunaCast() { return phaseFour ? luna.cast() : 0f; }

    public float lunaEnergy() { return phaseFour ? luna.energy() : 0f; }

    // 0..1 lalim ng dive ng camera
    public float fxFocus() { return fxMode == FX_OFF ? 0f : focusSm; }

    // Heart position after setArena has initialized the playfield.
    public float heartX() { return wx(hx); }

    public float heartY() { return wy(hy); }

    // Offset the frame to match the arena's current position.
    public float arenaShiftX() { return tpX; }

    public float arenaShiftY() { return tpY; }

    // Keep a safe area around the arena for the HUD.
    public void setSafeRect(float x, float y, float w, float h) {
        safeX = x;
        safeY = y;
        safeW = w;
        safeH = h;
        safeSet = true;
    }

    public float pulse() { return pulseV; }

    // 0..1 lapit ng pader ng phase 2
    public float squeeze() { return squeeze; }

    // Add a spike from 0 to 1 for each strong kick.
    public float thump() { return thumpV; }

    public int sequenceCount() { return seq.length; }

    public String sequenceName(int i) { return seqNames[MathUtils.clamp(i, 0, seq.length - 1)]; }

    // simula ng sequence i, sa segundo
    public float sequenceStartTime(int i) {
        return BattleChart.sequenceStartTime(offset, beat, seq, i);
    }

    private float seqLen(int i) {
        return BattleChart.sequenceLength(beat, seq, i, TAIL_BEATS);
    }

    // The menu occupies the gap between sequences and is aligned to the song boundary.

    public float menuStartTime(int afterSeq) {
        return BattleChart.menuStartTime(offset, beat, seq, afterSeq);
    }

    public float menuEndTime(int afterSeq) {
        return BattleChart.menuEndTime(offset, beat, seq, afterSeq);
    }

    public float menuLength(int afterSeq) {
        return BattleChart.menuLength(offset, beat, seq, afterSeq);
    }

    // countdown, ilagay sa timer bar
    public float menuLeft(int afterSeq, float songPos) {
        return BattleChart.menuLeft(offset, beat, seq, afterSeq, songPos);
    }

    // tawagin paglabas ng menu
    public void beginMenu(int afterSeq) {
        menuIdx = MathUtils.clamp(afterSeq, 0, seq.length - 2);
        menuT0 = menuStartTime(menuIdx);
        menuT1 = menuEndTime(menuIdx);
        pickKind = -1;
        pickT = -1f;
        pickDone = false;
    }

    // Resolve the selected action (0 attack, 1 defend, 2 reason) within half a beat.
    public void pickMenu(int kind) {
        if (menuIdx < 0 || pickT >= 0f) return;
        float half = beat / 2f;
        float x = (visT - offset) / half;
        float into = x - (float) Math.floor(x);
        pickKind = kind;
        pickT = Math.min(visT + (1f - into) * half, Math.max(visT, menuT1 - 0.05f));
    }

    // alpha ng dialogue box
    public float menuBoxAlpha() {
        if (pickT < 0f) return 1f;
        return 1f - MathUtils.clamp((visT - pickT) / BOX_FADE, 0f, 1f);
    }

    // 0..1 ramp ng menu, squared
    public float menuPressure() {
        if (menuIdx < 0 || menuT1 <= menuT0) return 0f;
        float u = MathUtils.clamp((visT - menuT0) / (menuT1 - menuT0), 0f, 1f);
        return u * u;
    }

    // index ng bagong sequence, o -1
    public int consumeSeqStart() {
        int s = seqStartFlag;
        seqStartFlag = -1;
        return s;
    }

    public boolean consumeHit() {
        boolean h = hitPending;
        hitPending = false;
        return h;
    }

    public boolean consumeDrop() {
        boolean d = dropPending;
        dropPending = false;
        return d;
    }

    // visual tick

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

    private float beatPhase(float t) {
        float x = (t - offset) / beat;
        return x - (float) Math.floor(x);
    }

    private boolean sonarBlind() {
        return blindF > 0.01f;
    }

    private float sonarRadius() {
        float u = MathUtils.clamp(sonarT / SONAR_LEN, 0f, 1f);
        return SONAR_R * (1f - (1f - u) * (1f - u));
    }

    private float blindVis(Bullet bullet) {
        if (blindF <= 0.01f) return 1f;
        float dx = bullet.x - hx, dy = bullet.y - hy;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        float near = MathUtils.clamp(1f - (distance - 12f) / BLIND_LIGHT, 0f, 1f);
        float visibility = Math.max(near, MathUtils.clamp(bullet.seen / 0.55f, 0f, 1f));
        if (bullet.aimed && !bullet.fired) visibility = Math.max(visibility, 0.6f);
        return MathUtils.lerp(1f, visibility, blindF);
    }

    // Update every frame, including while the action menu is open.
    public void tickVisual(float d, float songPos) {
        lastTickFrame = Gdx.graphics.getFrameId();
        if (Gdx.input.isKeyJustPressed(Input.Keys.F3)) {
            fxMode = fxMode == FX_OFF ? FX_FULL : fxMode - 1;
        }
        animT += d;
        if (songPos >= 0f) visT = songPos;
        else visT += d;

        float phase = beatPhase(visT);
        float beatEnv = (float) Math.pow(1f - phase, 3.0);
        float kick = vis != null ? sample(visT, BANDS + 1) : phase < 0.08f ? 1f : 0f;
        kickEnv = Math.max(kick, kickEnv - d * 5f);
        kickCool -= d;
        if (kick > 0.55f && prevKick <= 0.55f && kickCool <= 0f) {
            kickCool = 0.12f;
            thumpV = 1f;
            addRing(L / 2f, L / 2f, 40f, 360f, 0.55f, kickEnv > 0.9f ? 2 : 0, 0.34f, true);
            // Synchronize the heart effect with the kick.
            if (state == ST_LIVE || (state == ST_OPENING && !openingStill)) {
                addRing(hx, hy, 3f, 30f + 12f * secLevel, 0.26f, 2, 0.5f, false);
            }
            kickFx();
            if (phaseFour) luna.kick();
        }
        prevKick = kick;
        thumpV = Math.max(0f, thumpV - d * 6f);
        wash = Math.max(0f, wash - d * 2.5f);
        dropImpact = Math.max(0f, dropImpact - d * 1.5f);
        pulseV = Math.min(1f, Math.max(kickEnv * 0.9f, beatEnv * 0.8f));
        if (state == ST_OPENING && openingStill) {
            kickEnv = 0f;
            thumpV = 0f;
            pulseV = 0f;
            wash = 0f;
        }
        advanceFx(d);
        tickFx(d);
    }

    private void advanceFx(float d) {
        for (int i = 0; i < RN; i++) if (rLife[i] > 0f) {
            rAge[i] += d;
            if (rAge[i] >= rLife[i]) rLife[i] = 0f;
        }
        for (int i = 0; i < PN; i++) if (pLife[i] > 0f) {
            pLife[i] -= d;
            pX[i] += pVX[i] * d;
            pY[i] += pVY[i] * d;
            float drag = Math.max(0f, 1f - 2.4f * d);
            pVX[i] *= drag;
            pVY[i] *= drag;
        }
    }

    private void sparks(float x, float y, int n, float spd, float life, float size, float r, float g, float b) {
        for (int i = 0; i < n; i++) {
            int j = pCursor++ % PN;
            float a = rng.nextFloat() * MathUtils.PI2;
            float s = spd * (0.35f + rng.nextFloat() * 0.65f);
            pX[j] = x;
            pY[j] = y;
            pVX[j] = MathUtils.cos(a) * s;
            pVY[j] = MathUtils.sin(a) * s;
            pLife[j] = life * (0.6f + rng.nextFloat() * 0.4f);
            pMax[j] = pLife[j];
            pSize[j] = size * (0.6f + rng.nextFloat() * 0.8f);
            pR[j] = r;
            pG[j] = g;
            pB[j] = b;
        }
    }

    private void slashLanes(float b, boolean vertical, float warnBeats) {
        float off = rng.nextFloat() * 20f;
        float spin = (rng.nextBoolean() ? 1f : -1f) * 180f;
        for (int i = 0; i < 6; i++) {
            float pos = 14f + off + i * 50f;
            ev(b, K_BEAM, vertical ? pos : L / 2f, vertical ? L / 2f : pos,
                vertical ? 90f : 0f, 14f, B(warnBeats), B(0.4f), spin, 0f, 1f, 2f);
        }
    }

    private void beamPropeller(float b, float warnBeats, float durBeats, float degPerSec) {
        ev(b, K_BEAM, L / 2f, L / 2f, 0f, PROP_BEAM_WIDTH, B(warnBeats), B(durBeats),
            degPerSec, 0f, 1f, 1f);
    }

    private void addRing(float x, float y, float r0, float r1, float life, int hue, float alpha, boolean back) {
        int j = rCursor++ % RN;
        rX[j] = x;
        rY[j] = y;
        rR0[j] = r0;
        rR1[j] = r1;
        rAge[j] = 0f;
        rLife[j] = life;
        rHue[j] = hue;
        rA[j] = alpha;
        rBack[j] = back;
    }

    // round control

    private float B(float beats) { return beats * beat; }

    private void clearProjectiles() {
        for (Bullet b : bullets) freeBullet(b);
        bullets.clear();
        for (Beam bm : beams) freeBeam(bm);
        beams.clear();
        for (Bomb bo : bombs) freeBomb(bo);
        bombs.clear();
        for (Pickup p : pickups) freePickup(p);
        pickups.clear();
        for (Bone b : bones) freeBone(b);
        bones.clear();
        for (LunaAttack attack : lunaAttacks) freeLunaAttack(attack);
        lunaAttacks.clear();
        lunaSpearPool.addAll(lunaSpears);
        lunaSpears.clear();
        luna.clearAttacks();
        for (Blaster bl : blasters) freeBlaster(bl);
        blasters.clear();
        axeSwipes.clear();
        axeSwipeUntil = -1f;
    }

    private void clearWorld() {
        clearProjectiles();
        luna.clearWorld();
        for (Ev e : evs) freeEv(e);
        evs.clear();
        next = 0;
        circularFireUntil = -1f;
        freeze = 0f;
        burstT = 0f;
    }

    public void startOpening(float damageMul, float songPos,
                             float x, float y, float w, float h) {
        setArena(x, y, w, h);
        dmgMul = damageMul;
        shield = 0;
        roundHits = 0;
        clearWorld();
        hx = L / 2f;
        hy = L / 2f;
        hurt = 0f;
        openingTime = Math.max(0f, songPos);
        lastSong = songPos;
        openingStill = false;
        openingMuted = true;
        dropPending = false;
        dropImpact = 0f;
        roundNo = 0;
        seqIdx = 0;
        buildOpening();
        state = ST_OPENING;
    }

    private void openingEvent(float at, int kind, float... p) {
        Ev e = obtainEv();
        e.t = at;
        e.k = kind;
        e.p = p;
        evs.add(e);
    }

    private void openingRain(float at, int rows, float step, float speed) {
        int gap = 5 + rng.nextInt(4);
        for (int row = 0; row < rows; row++) {
            gap = MathUtils.clamp(gap + rng.nextInt(3) - 1, 2, 10);
            for (int col = 0; col < 14; col++) {
                if (col == gap || col == gap + 1) continue;
                openingEvent(at + row * step, K_ORB, 10.7f + col * 21.4f, L + 120f,
                    -90f, speed, 7f, 0f);
            }
        }
    }

    private void buildOpening() {
        if (phaseThree) { buildOpeningThree(); return; }
        if (phaseTwo) { buildOpeningTwo(); return; }
        if (phaseFour) { buildOpeningLuna(); return; }
        openingRain(1.25f, 3, 0.95f, 108f);
        openingRain(4.65f, 3, 1.05f, 116f);
        openingEvent(3.2f, K_AIM, -70f, 95f, 132f, 7.5f, 0.8f, 0f);
        openingEvent(7.0f, K_AIM, L + 70f, 205f, 138f, 7.5f, 0.9f, 0f);
        Collections.sort(evs, EV_COMPARATOR);
    }

    private void buildOpeningLuna() {
        // The piano is silent until the 8-second drop; the first chart starts there.
    }

    // phase 2 opening sequence, timed to the 10-second drop
    private void buildOpeningTwo() {
        for (int i = 0; i < 13; i++) {
            openingEvent(0.55f + i * beat, K_BOMB,
                60f + (i * 71f) % 180f, 60f + (i * 47f) % 180f,
                34f, 0.45f, 10f, 105f, i * 13f, (i & 1) == 0 ? 3f : 1f);
        }
        openingRing(4.4f, L / 2f, L / 2f, 10, 62f, 0f);
        openingEvent(6.6f, K_AIM, -70f, 190f, 126f, 7.5f, 0.7f, 3f);
        openingRing(7.8f, 80f, 220f, 12, 72f, 5f);
        openingRain(8.9f, 2, 0.5f, 118f);
        Collections.sort(evs, EV_COMPARATOR);
    }

    private float ob(float beatNo) { return offset + beatNo * beat; }

    private void openingBlast(float beatNo, float x, float y, float ang, float size,
                              float warnBeats, float onBeats, float width, int type, boolean track) {
        openingEvent(ob(beatNo), K_BLAST, x, y, ang, size, B(warnBeats * BLAST_WARN_SCALE),
            B(onBeats), width, type, track ? 1f : 0f, 0f);
    }

    private void buildOpeningThree() {
        openingBlast(32f, -46f, 150f, 0f, 46f, 3f, 1.2f, 24f, 0, true);
        openingBlast(37f, L + 46f, 150f, 180f, 46f, 3f, 1.2f, 24f, 0, true);
        openingBlast(42f, 150f, L + 46f, -90f, 46f, 3f, 1.2f, 24f, 0, true);
        openingBlast(46f, -46f, 70f, 0f, 46f, 3f, 1.2f, 22f, 2, true);
        openingBlast(46f, L + 46f, 230f, 180f, 46f, 3f, 1.2f, 22f, 2, true);
        openingBlast(52f, 150f, L + 54f, -90f, 52f, 3.2f, 1.6f, 70f, 1, false);
        openingBlast(58f, -54f, 150f, 0f, 52f, 3.2f, 1.6f, 70f, 1, false);
        for (int i = 0; i < 8; i++) {
            float b = 64f + i * 4f;
            boolean left = (i & 1) == 0;
            openingBlast(b, left ? -46f : L + 46f, 60f + (i * 53f) % 180f, left ? 0f : 180f,
                46f, 2.6f, 1f, 22f, i % 4 == 3 ? 2 : 0, true);
            openingBlast(b + 2f, 40f + (i * 71f) % 220f, left ? -46f : L + 46f, left ? 90f : -90f,
                46f, 2.6f, 1f, 22f, 0, true);
        }
        for (int i = 0; i < 16; i++) {
            float a = i * 22.5f;
            openingBlast(88f, L / 2f + MathUtils.cosDeg(a) * BLAST_R,
                L / 2f + MathUtils.sinDeg(a) * BLAST_R, a + 192f, 46f, 4f + i * 0.5f,
                1f, 20f, 0, false);
        }
        Collections.sort(evs, EV_COMPARATOR);
    }

    private void openingRing(float at, float x, float y, int count, float spd, float phase) {
        for (int i = 0; i < count; i++) {
            float ang = phase + i * (360f / count);
            float rad = ang * MathUtils.degreesToRadians;
            openingEvent(at, K_ORB, x + MathUtils.cos(rad) * 14f, y + MathUtils.sin(rad) * 14f,
                ang, spd, 6f, i % 2);
        }
    }

    // 11.9s drop: sequence I
    private void triggerDrop(float songPos) {
        clearWorld();
        roundHits = 0;
        openingStill = false;
        openingMuted = false;
        roundNo++;
        seqIdx = 0;
        seqStartT = dropTime;
        seqStartFlag = 0;
        buildSeq(0);
        roundLen = seqLen(0);
        roundT = Math.max(0f, songPos >= 0f ? songPos - dropTime : openingTime - dropTime);
        songAnchor = (songPos >= 0f ? songPos : openingTime) - roundT;
        lastSong = songPos;
        state = ST_LIVE;
        dropImpact = 1f;
        wash = 1f;
        thumpV = 1f;
        addRing(L / 2f, L / 2f, 12f, 390f, 0.65f, 1, 1f, false);
        addRing(L / 2f, L / 2f, 38f, 340f, 0.8f, 1, 0.8f, true);
        dropPending = true;
        fxMega(1f);
        fxImpact(1f);
    }

    // Start the sequence at its song boundary while the camera dives into the arena.
    public void startSequence(int idx, float damageMul, float songPos,
                              float x, float y, float w, float h) {
        setArena(x, y, w, h);
        dmgMul = damageMul;
        shield = dmgMul < 1f ? 2 : 0;
        roundHits = 0;
        clearWorld();
        openingStill = false;
        openingMuted = false;
        dropPending = false;
        hx = L / 2f;
        hy = L / 2f;
        hurt = 0f;
        seqIdx = MathUtils.clamp(idx, 0, seq.length - 1);
        seqStartT = sequenceStartTime(seqIdx);
        roundNo++;
        buildSeq(seqIdx);
        roundT = 0f;
        roundLen = seqLen(seqIdx);
        preT = songPos >= 0f ? Math.max(0f, seqStartT - songPos) : beat * 2f;
        lastSong = songPos;
        state = ST_PRE;
    }

    public Result update(float d, float songPos) {
        if (Gdx.graphics.getFrameId() != lastTickFrame) tickVisual(d, songPos);
        if (GameSettings.DEBUG
            && (Gdx.input.isKeyJustPressed(Input.Keys.F) || Gdx.input.isKeyJustPressed(Input.Keys.F2))) {
            god = !god;
        }
        if (state == ST_DEAD) return Result.DEAD;
        if (state == ST_IDLE) return Result.RUNNING;

        if (state == ST_OPENING) {
            if (songPos >= 0f) openingTime = songPos;
            else openingTime += d;
            if (!openingStill) {
                moveHeart(d);
                hurt = Math.max(0f, hurt - d);
                while (next < evs.size() && evs.get(next).t <= openingTime) fire(evs.get(next++));
                Result openingResult = stepWorld(d);
                if (state == ST_DEAD || openingResult == Result.DEAD) return Result.DEAD;
                if (openingTime >= drainTime) {
                    clearWorld();
                    for (int i = 0; i < PN; i++) pLife[i] = 0f;
                    for (int i = 0; i < RN; i++) rLife[i] = 0f;
                    wash = 0f;
                    openingStill = true;
                    fxFakeOut();
                }
            }
            if (openingTime >= dropTime) triggerDrop(songPos);
            return Result.RUNNING;
        }

        moveHeart(d);
        hurt = Math.max(0f, hurt - d);

        if (state == ST_PRE) {
            boolean go;
            if (songPos >= 0f) {
                go = songPos >= seqStartT;
            } else {
                preT -= d;
                go = preT <= 0f;
            }
            if (go) {
                state = ST_LIVE;
                if (songPos >= 0f) {
                    roundT = Math.max(0f, songPos - seqStartT);
                    songAnchor = songPos - roundT;
                } else {
                    roundT = Math.max(0f, -preT);
                    songAnchor = 0f;
                }
                lastSong = songPos;

                if (phaseThree && !fakeDeathDone && seqIdx == 0 && songPos >= BattleChart.P3_DEATH_TIME) {
                    triggerFakeDeath();
                    return Result.DEAD;
                }
                while (next < evs.size() && evs.get(next).t < roundT - 0.25f) next++;
                seqStartFlag = seqIdx;
                menuIdx = -1;
                pickKind = -1;
                pickT = -1f;
                pickDone = false;
                addRing(L / 2f, L / 2f, 20f, 320f, 0.5f, 3, 0.5f, false);
                wash = 1f;
                fxSeqStart(seqIdx);
                fxImpact(0.85f);
            }
            return Result.RUNNING;
        }

        if (state == ST_LIVE) {
            roundT += d;
            if (songPos >= 0f && lastSong >= 0f) {
                if (songPos + 0.5f < lastSong) {
                    songAnchor = songPos - roundT;                 // the track looped
                } else {
                    float drift = (songPos - songAnchor) - roundT;
                    if (Math.abs(drift) > 0.3f) roundT += drift;
                    else roundT += drift * Math.min(1f, d * 2f);
                }
            }
            lastSong = songPos;

            // The fall can begin mid-sequence, so check the live state rather than ST_PRE.
            float chartPos = songPos >= 0f ? songPos : seqStartT + roundT;
            if (phaseThree && !fakeDeathDone && seqIdx == 0
                && chartPos >= BattleChart.P3_DEATH_TIME) {
                triggerFakeDeath();
                return Result.DEAD;
            }

            while (next < evs.size() && evs.get(next).t <= roundT) {
                Ev e = evs.get(next++);
                fire(e);
            }
            Result r = stepWorld(d);
            if (state == ST_DEAD || r == Result.DEAD) return Result.DEAD;

            if (roundT >= roundLen) {
                state = ST_OUT;
                outT = 0f;
                for (Bullet b : bullets) sparks(b.x, b.y, 2, 60f, 0.5f, 3f, 0.85f, 0.82f, 0.74f);
                for (Bullet b : bullets) freeBullet(b);
                bullets.clear();
                for (Beam bm : beams) freeBeam(bm);
                beams.clear();
                for (Bomb bo : bombs) freeBomb(bo);
                bombs.clear();
                wash = 1f;
                addRing(L / 2f, L / 2f, 20f, 380f, 0.6f, 2, 0.6f, false);
            }
            return Result.RUNNING;
        }

        // ST_OUT
        outT += d;
        return outT > 0.5f ? Result.DONE : Result.RUNNING;
    }

    // heart

    // world -> local na playfield (kaparehong space ng wx()/wy())
    public void setPointer(float worldX, float worldY) {
        if (k <= 0f) {
            pointerValid = false;
            return;
        }
        pointerLX = (worldX - ax - tpX) / k;
        pointerLY = (worldY - ay - tpY) / k;
        pointerValid = true;
    }

    public void clearPointer() {
        pointerValid = false;
    }

    private void moveHeart(float d) {
        float ox = hx, oy = hy;
        boolean slow = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
        float sp = slow ? SLOW : SPEED;
        if (GameSettings.battleMouse && pointerValid) {
            // Follow the pointer while limiting movement to the heart's maximum speed.
            float dx = pointerLX - hx, dy = pointerLY - hy;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len > 0.001f) {
                float step = Math.min(len, sp * CURSOR_GAIN * d);
                if (step >= len) {
                    // Snap to the pointer once within range to avoid a final-frame lag.
                    hx = pointerLX;
                    hy = pointerLY;
                } else {
                    hx += dx / len * step;
                    hy += dy / len * step;
                }
            }
        } else {
            float mx = 0f, my = 0f;
            if (Gdx.input.isKeyPressed(Input.Keys.A)) mx -= 1f;
            if (Gdx.input.isKeyPressed(Input.Keys.D)) mx += 1f;
            if (Gdx.input.isKeyPressed(Input.Keys.W)) my += 1f;
            if (Gdx.input.isKeyPressed(Input.Keys.S)) my -= 1f;
            float len = (float) Math.sqrt(mx * mx + my * my);
            if (len > 1f) {
                mx /= len;
                my /= len;
            }
            hx += mx * sp * d;
            hy += my * sp * d;
        }
        hx = MathUtils.clamp(hx, 5f, L - 5f);
        hy = MathUtils.clamp(hy, 5f, L - 5f);
        if (spinAng != 0f) clampToSpinBox();
        float mvx = hx - ox, mvy = hy - oy;
        if (d > 0f && Math.sqrt(mvx * mvx + mvy * mvy) / d > 30f) { moveT += d; stillT = 0f; }
        else { stillT += d; moveT = 0f; }
    }

    // Keep the heart inside both the playfield and the arena box.
    private float blastEnv(Blaster bl) {
        float t = bl.age - bl.warn;
        float grow = MathUtils.clamp(t / 0.07f, 0f, 1f);
        float shrink = MathUtils.clamp((bl.on - t) / 0.16f, 0f, 1f);
        return Math.min(grow, shrink) * (0.92f + 0.08f * MathUtils.sin(bl.age * 95f));
    }

    private boolean blastHurts(Blaster bl) {
        if (bl.type == 1) return moveT > 0.05f;
        if (bl.type == 2) return stillT > 0.09f;
        return true;
    }

    private float[] blastColor(int type) {
        if (phaseThree) return type == 1 ? P3_BLAST_BLUE : type == 2 ? P3_BLAST_ORANGE : P3_BLAST_WHITE;
        return type == 1 ? BLAST_BLUE : type == 2 ? BLAST_ORANGE : BLAST_WHITE;
    }

    private void fxBlast(Blaster bl) {
        blastKick = Math.max(blastKick, MathUtils.clamp(bl.width / 24f, 0.6f, 1.4f));
        float rad = bl.ang * MathUtils.degreesToRadians;
        float[] c = blastColor(bl.type);
        sparks(bl.x + MathUtils.cos(rad) * bl.size * BLAST_MOUTH,
            bl.y + MathUtils.sin(rad) * bl.size * BLAST_MOUTH,
            10, 160f, 0.3f, 2.6f, c[0], c[1], c[2]);
        if (fxOn()) { addTrauma(0.10f); fxZoom += 0.008f; }
    }

    private void clampToSpinBox() {
        float half = L / 2f - 5f;
        float c = MathUtils.cosDeg(spinAng), s = MathUtils.sinDeg(spinAng);
        for (int it = 0; it < 3; it++) {
            float dx = hx - L / 2f, dy = hy - L / 2f;
            float u = MathUtils.clamp(dx * c + dy * s, -half, half);
            float v = MathUtils.clamp(-dx * s + dy * c, -half, half);
            hx = MathUtils.clamp(L / 2f + u * c - v * s, 5f, L - 5f);
            hy = MathUtils.clamp(L / 2f + u * s + v * c, 5f, L - 5f);
        }
    }

    private void hitPlayer() {
        if (hurt > 0f || (state != ST_LIVE && state != ST_OPENING)) return;
        hurt = IFRAMES + 0.3f * assist;
        if (shield > 0 && !god) {
            shield--;
            sparks(hx, hy, 24, 160f, 0.45f, 2.8f, 0.7f, 0.9f, 1f);
            addRing(hx, hy, 6f, 70f, 0.4f, 3, 0.8f, false);
            fxHit();
            return;
        }
        hitPending = true;
        wash = 1f;
        sparks(hx, hy, 34, 190f, 0.7f, 3.2f, 0.78f, 0.08f, 0.12f);
        addRing(hx, hy, 6f, 90f, 0.45f, 1, 0.8f, false);
        fxHit();
        if (phaseFour) luna.hit(hx, hy);
        if (god) return;
        roundHits++;
        hp -= (int) BASE_DAMAGE;                       // Each hit removes one HP in every phase.
        if (hp <= 0) {
            hp = 0;
            state = ST_DEAD;
            deadT = 0f;
            for (int i = 0; i < 8; i++) {
                float a = rng.nextFloat() * MathUtils.PI2;
                float s = 60f + rng.nextFloat() * 120f;
                sVX[i] = MathUtils.cos(a) * s;
                sVY[i] = MathUtils.sin(a) * s + 40f;
            }
            fxDeath();
        }
    }

    // world step

    private Result stepWorld(float d) {
        if (freeze > 0f) {
            freeze -= d;
            if (freeze <= 0f) {
                burstT = 0.35f;
                fxSlam(0.85f);
                fxImpact(0.75f);
            }
        }
        float bdt = freeze > 0f ? 0f : d * (1f + 0.7f * (burstT / 0.35f));
        burstT = Math.max(0f, burstT - d);

        for (int i = axeSwipes.size() - 1; i >= 0; i--) {
            AxeSwipe swipe = axeSwipes.get(i);
            float previousAge = swipe.age;
            swipe.age += d;
            float hitStart = swipe.warn + AXE_APPEAR_TIME;
            float hitEnd = hitStart + AXE_SWING_TIME;
            float swipeEnd = swipe.warn + AXE_ACTIVE_TIME;
            float testStart = Math.max(previousAge, hitStart);
            float testEnd = Math.min(swipe.age, hitEnd);
            if (!swipe.hit && testEnd >= testStart) {
                float startProgress = (testStart - hitStart) / AXE_SWING_TIME;
                float endProgress = (testEnd - hitStart) / AXE_SWING_TIME;
                float startX = axeSwipeHitX(swipe, startProgress);
                float startY = axeSwipeHitY(swipe, startProgress);
                float endX = axeSwipeHitX(swipe, endProgress);
                float endY = axeSwipeHitY(swipe, endProgress);
                if (distanceToSegmentSquared(hx, hy, startX, startY, endX, endY)
                    <= AXE_HIT_RADIUS * AXE_HIT_RADIUS) {
                    swipe.hit = true;
                    hitPlayer();
                }
            }
            if (swipe.age >= swipeEnd) axeSwipes.remove(i);
        }

        // blasters: the skull tracks the heart until BLAST_LOCK before the shot
        for (int i = blasters.size() - 1; i >= 0; i--) {
            Blaster bl = blasters.get(i);
            bl.age += d;
            if (bl.track && bl.age < bl.warn - BLAST_LOCK) {
                float want = MathUtils.atan2(hy - bl.y, hx - bl.x) * MathUtils.radiansToDegrees;
                float diff = ((want - bl.ang + 540f) % 360f) - 180f;
                bl.ang += diff * Math.min(1f, d * 14f);
            }
            if (!bl.fired && bl.age >= bl.warn) { bl.fired = true; fxBlast(bl); }
            if (bl.age >= bl.warn && bl.age < bl.warn + bl.on) {
                bl.ang += bl.spin * d;
                float rad = bl.ang * MathUtils.degreesToRadians;
                float cs = MathUtils.cos(rad), sn = MathUtils.sin(rad);
                float mx = bl.x + cs * bl.size * BLAST_MOUTH, my = bl.y + sn * bl.size * BLAST_MOUTH;
                float dx = hx - mx, dy = hy - my;
                float along = dx * cs + dy * sn;
                float perp = Math.abs(dx * sn - dy * cs);
                if (along > -4f && perp < bl.width * blastEnv(bl) * 0.5f + HIT_R - 1f && blastHurts(bl)) hitPlayer();
            }
            if (bl.age > bl.warn + bl.on + BLAST_LEAVE) { freeBlaster(bl); blasters.remove(i); }
        }

        // bullets
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet b = bullets.get(i);
            b.age += bdt;
            if (blindF > 0.05f && sonarT >= 0f) {
                float sx = b.x - hx, sy = b.y - hy;
                if (Math.abs((float) Math.sqrt(sx * sx + sy * sy) - sonarRadius()) < 30f)
                    b.seen = 0.55f;
            }
            b.seen = Math.max(0f, b.seen - d);
            boolean waiting = b.aimed && !b.fired;
            if (waiting) {
                if (b.age >= b.delay) {
                    float dx = hx - b.x, dy = hy - b.y;
                    float len = (float) Math.sqrt(dx * dx + dy * dy);
                    if (len < 1f) len = 1f;
                    b.vx = dx / len * b.spd;
                    b.vy = dy / len * b.spd;
                    b.fired = true;
                    waiting = false;
                    sparks(b.x, b.y, 8, 90f, 0.3f, 2.6f, 0.9f, 0.86f, 0.78f);
                }
            } else if (b.holdAt >= 0f && b.age >= b.holdAt && b.age < b.holdAt + b.holdDur) {
                // nakahinto: fake pause
            } else {
                if (b.holdAt >= 0f && !b.boosted && b.age >= b.holdAt + b.holdDur) {
                    b.vx *= b.boost;
                    b.vy *= b.boost;
                    b.boosted = true;
                    sparks(b.x, b.y, 4, 80f, 0.3f, 2.4f, 0.9f, 0.88f, 0.82f);
                }
                b.x += b.vx * bdt;
                b.y += b.vy * bdt;
            }
            if (b.killR > 0f) {                      // implosion bullets vanish at the centre
                float cx = b.x - L / 2f, cy = b.y - L / 2f;
                if (cx * cx + cy * cy < b.killR * b.killR) {
                    sparks(b.x, b.y, 2, 50f, 0.3f, 2.4f, 0.85f, 0.82f, 0.74f);
                    freeBullet(b);
                    bullets.remove(i);
                    continue;
                }
            }
            if (b.x < -220f || b.x > L + 220f || b.y < -220f || b.y > L + 560f) {
                freeBullet(b);
                bullets.remove(i);
                continue;
            }
            if (waiting) continue;
            float dx = b.x - hx, dy = b.y - hy;
            float dist2 = dx * dx + dy * dy;
            float hr = b.r * 0.78f + HIT_R;
            if (dist2 < hr * hr) {
                hitPlayer();
            } else if (!b.grazed && dist2 < (hr + 9f) * (hr + 9f) && hurt <= 0f) {
                b.grazed = true;
                graze++;
                sparks(hx, hy, 3, 70f, 0.25f, 2.2f, 0.88f, 0.85f, 0.76f);
                if (fxOn()) {
                    fxZoom += 0.003f;
                    addRing(hx, hy, 4f, 24f, 0.22f, 2, 0.5f, false);
                }
            }
        }

        // beams
        boolean beamFired = false, beamVert = false;
        spinLean = 0f;
        for (int i = beams.size() - 1; i >= 0; i--) {
            Beam bm = beams.get(i);
            float prevAge = bm.age;
            bm.age += d;
            if (!bm.fake && prevAge < bm.warn && bm.age >= bm.warn) {
                beamFired = true;
                if (Math.abs(MathUtils.sinDeg(bm.ang)) > 0.7f) beamVert = true;
            }
            if (!bm.fake && bm.spin != 0f && bm.age >= bm.warn && bm.age < bm.warn + bm.on) {
                spinLean = MathUtils.clamp(bm.spin * 0.1f, -9f, 9f);
            }
            boolean active = !bm.fake && bm.age >= bm.warn && bm.age < bm.warn + bm.on;
            if ((bm.propellerBeam && bm.age < bm.warn + bm.on)
                || (bm.age >= bm.warn && bm.age < bm.warn + bm.on)) {
                bm.ang += bm.spin * d;
            }
            if (active && bm.propellerBeam) {
                float dx = hx - bm.x, dy = hy - bm.y;
                for (int blade = 0; blade < 4; blade++) {
                    float rad = (bm.ang + blade * 90f) * MathUtils.degreesToRadians;
                    float along = dx * MathUtils.cos(rad) + dy * MathUtils.sin(rad);
                    float across = Math.abs(-dx * MathUtils.sin(rad) + dy * MathUtils.cos(rad));
                    if (along >= 0f && along <= PROP_BEAM_LEN
                        && across < PROP_BEAM_WIDTH / 2f + HIT_R) {
                        hitPlayer();
                    }
                }
            } else if (active) {
                float rad = bm.ang * MathUtils.degreesToRadians;
                float dx = hx - bm.x, dy = hy - bm.y;
                float perp = Math.abs(dx * MathUtils.sin(rad) - dy * MathUtils.cos(rad));
                if (perp < bm.thick / 2f + HIT_R - 1f) hitPlayer();
            }
            if (bm.age > bm.warn + bm.on + 0.2f) { freeBeam(bm); beams.remove(i); continue; }
        }
        if (beamFired) fxBeam(beamVert);

        // bombs
        for (int i = bombs.size() - 1; i >= 0; i--) {
            Bomb bo = bombs.get(i);
            bo.age += d;
            if (!bo.blown && bo.age >= bo.warn) {
                bo.blown = true;
                for (int n = 0; n < bo.count; n++) {
                    float ang = bo.rot + n * 360f / bo.count;
                    addBullet(bo.x, bo.y, ang, bo.spd, 6f, n % 2 == 0 ? bo.hue : 2);
                }
                float[] sparkColor = activePalette()[3];
                sparks(bo.x, bo.y, 40, 220f, 0.6f, 3.4f,
                    sparkColor[0], sparkColor[1], sparkColor[2]);
                wash = 1f;
                fxBomb(bo.x, bo.y);
            }
            if (bo.blown && bo.age < bo.warn + 0.14f) {
                float dx = bo.x - hx, dy = bo.y - hy;
                float rr = bo.R + HIT_R * 0.5f;
                if (dx * dx + dy * dy < rr * rr) hitPlayer();
            }
            if (bo.age > bo.warn + 0.4f) { freeBomb(bo); bombs.remove(i); continue; }
        }

        for (int i = lunaAttacks.size() - 1; i >= 0; i--) {
            LunaAttack attack = lunaAttacks.get(i);
            float previousAge = attack.age;
            attack.age += d;
            if (previousAge < attack.warn && attack.age >= attack.warn) {
                luna.strike(attack.x, attack.y);
            }
            float activeAge = attack.age - attack.warn;
            if (!attack.hit && attack.kind == K_LUNA_DOLL && attack.mode == 0
                && activeAge >= 0f && activeAge < attack.on && moveT > 0.05f) {
                attack.hit = true;
                hitPlayer();
            }
            if (attack.age >= attack.warn + attack.on + 0.22f) {
                freeLunaAttack(attack);
                lunaAttacks.remove(i);
            }
        }

        for (int i = lunaSpears.size() - 1; i >= 0; i--) {
            LunaSpear spear = lunaSpears.get(i);
            spear.age += d;
            if (spear.track && spear.age < spear.warn - SPEAR_LOCK) {
                float wanted = MathUtils.atan2(hy - spear.y, hx - spear.x)
                    * MathUtils.radiansToDegrees;
                float difference = ((wanted - spear.ang + 540f) % 360f) - 180f;
                spear.ang += difference * Math.min(1f, d * 12f);
            }
            if (!spear.fired && spear.age >= spear.warn) {
                spear.fired = true;
                sparks(spear.x, spear.y, 6, 90f, 0.25f, 2.4f, 0.5f, 0.85f, 1f);
            }
            if (spear.fired) {
                float cos = MathUtils.cosDeg(spear.ang), sin = MathUtils.sinDeg(spear.ang);
                spear.x += cos * spear.spd * d;
                spear.y += sin * spear.spd * d;
                float tailX = spear.x - cos * spear.len;
                float tailY = spear.y - sin * spear.len;
                float hitRadius = 2.6f + HIT_R;
                if (distanceToSegmentSquared(hx, hy, tailX, tailY, spear.x, spear.y)
                    <= hitRadius * hitRadius) {
                    hitPlayer();
                }
                if (spear.x < -300f || spear.x > L + 300f
                    || spear.y < -300f || spear.y > L + 300f) {
                    lunaSpearPool.add(spear);
                    lunaSpears.remove(i);
                }
            }
        }
        if (phaseFour && luna.step(roundT, visT, d, hx, hy, HIT_R, state == ST_LIVE, assist)) {
            hitPlayer();
        }

        // Keep the 1:36 bone lane moving after the music stops.
        boolean boneHit = false;
        for (int i = bones.size() - 1; i >= 0; i--) {
            Bone b = bones.get(i);
            b.age += d;
            b.x += b.vx * d;
            if (b.x < -40f) { freeBone(b); bones.remove(i); continue; }
            float cx = MathUtils.clamp(hx, b.x - b.w / 2f, b.x + b.w / 2f);
            float cy = MathUtils.clamp(hy, b.y0, b.y1);
            float bdx = hx - cx, bdy = hy - cy;
            if (bdx * bdx + bdy * bdy < HIT_R * HIT_R) boneHit = true;
        }
        if (boneHit) hitPlayer();

        // pickups
        for (int i = pickups.size() - 1; i >= 0; i--) {
            Pickup p = pickups.get(i);
            p.age += d;
            float dx = p.x - hx, dy = p.y - hy;
            if (dx * dx + dy * dy < 12f * 12f) {
                hp = Math.min(MAX_HP, hp + HEAL_AMOUNT + assist);
                sparks(p.x, p.y, 26, 150f, 0.7f, 3f, 0.62f, 0.9f, 0.78f);
                addRing(p.x, p.y, 6f, 70f, 0.5f, 2, 0.7f, false);
                freePickup(p);
                pickups.remove(i);
                continue;
            } else if (p.age > 3.6f) {
                freePickup(p);
                pickups.remove(i);
            }
        }
        return Result.RUNNING;
    }

    // spawning

    private Bullet addBullet(float x, float y, float angDeg, float spd, float r, int hue) {
        Bullet b = obtainBullet();
        b.x = x;
        b.y = y;
        b.active = true;
        b.aimed = false;
        b.fired = false;
        b.boosted = false;
        b.grazed = false;
        b.holdAt = -1f;
        b.holdDur = 0f;
        b.boost = 1f;
        b.killR = 0f;
        b.seen = 0f;
        float rad = angDeg * MathUtils.degreesToRadians;
        b.vx = MathUtils.cos(rad) * spd;
        b.vy = MathUtils.sin(rad) * spd;
        b.r = r;
        b.hue = hue;
        b.age = 0f;
        b.delay = 0f;
        if (bullets.size() < 1200) bullets.add(b);
        return b;
    }

    private Bullet obtainBullet() {
        if (!bulletPool.isEmpty()) return bulletPool.remove(bulletPool.size() - 1);
        return new Bullet();
    }

    private void freeBullet(Bullet b) {
        if (!b.active) return;
        b.active = false;
        bulletPool.add(b);
    }

    private Beam obtainBeam() {
        if (!beamPool.isEmpty()) return beamPool.remove(beamPool.size() - 1);
        return new Beam();
    }

    private void freeBeam(Beam bm) {
        if (!bm.active) return;
        bm.active = false;
        beamPool.add(bm);
    }

    private Bomb obtainBomb() {
        if (!bombPool.isEmpty()) return bombPool.remove(bombPool.size() - 1);
        return new Bomb();
    }

    private void freeBomb(Bomb bo) {
        if (!bo.active) return;
        bo.active = false;
        bombPool.add(bo);
    }

    private Pickup obtainPickup(float x, float y) {
        if (!pickupPool.isEmpty()) {
            Pickup p = pickupPool.remove(pickupPool.size() - 1);
            p.x = x;
            p.y = y;
            p.age = 0f;
            p.active = true;
            return p;
        }
        Pickup p = new Pickup(x, y);
        p.active = true;
        return p;
    }

    private void freePickup(Pickup p) {
        if (!p.active) return;
        p.active = false;
        pickupPool.add(p);
    }

    private LunaAttack obtainLunaAttack() {
        if (!lunaAttackPool.isEmpty()) return lunaAttackPool.remove(lunaAttackPool.size() - 1);
        return new LunaAttack();
    }

    private void freeLunaAttack(LunaAttack attack) {
        attack.hit = false;
        lunaAttackPool.add(attack);
    }

    private void addLunaSpear(float[] p) {
        if (lunaSpears.size() >= 64) return;
        LunaSpear spear = lunaSpearPool.isEmpty()
            ? new LunaSpear() : lunaSpearPool.remove(lunaSpearPool.size() - 1);
        spear.x = p[0];
        spear.y = p[1];
        spear.ang = p[2];
        spear.warn = p[3];
        spear.spd = p[4];
        spear.len = p[5];
        spear.track = p[6] > 0.5f;
        spear.age = 0f;
        spear.fired = false;
        lunaSpears.add(spear);
    }

    private void addLunaAttack(int kind, float[] p) {
        if (lunaAttacks.size() >= 128) return;
        LunaAttack attack = obtainLunaAttack();
        attack.kind = kind;
        attack.age = 0f;
        attack.hit = false;
        attack.mode = p[0] > 0.5f ? 1 : 0;
        attack.warn = p[1]; attack.on = p[2];
        attack.x = L / 2f;
        attack.y = L - 58f;
        attack.size = 78f;
        lunaAttacks.add(attack);
    }

    private boolean isPhaseOne() {
        return !phaseTwo && !phaseThree && !phaseFour;
    }

    private boolean attackAllowedInCurrentPhase(Ev e) {
        if (e.k == K_FREEZE || e.k == K_PICKUP) return true;
        if (phaseFour) {
            return e.k == K_LUNA_SPEAR
                || (LUNA_DOLL_MECHANIC_ENABLED && e.k == K_LUNA_DOLL);
        }
        if (phaseThree) return e.k == K_BLAST;
        if (e.k == K_ORB || e.k == K_AIM || e.k == K_HOLD) return true;
        if (e.k == K_BOMB) return phaseTwo;
        if (e.k != K_BEAM) return false;

        float[] p = e.p;
        boolean crossFlame = p.length > 9 && p[9] > 0.5f && p[9] < 1.5f;
        if (phaseTwo) return crossFlame || p.length <= 7 || p[7] <= 0.5f;
        return false;
    }

    // The axe pivot is in world coordinates: swipe.x/y is the arena center, and
    // Offset the grip back toward the outside of the arena.
    private float axePivotX(AxeSwipe swipe) {
        return swipe.x - MathUtils.cosDeg(swipe.ang) * AXE_PIVOT_PUSH;
    }

    private float axePivotY(AxeSwipe swipe) {
        return swipe.y - MathUtils.sinDeg(swipe.ang) * AXE_PIVOT_PUSH;
    }

    private float axeSwipeHitX(AxeSwipe swipe, float progress) {
        float framePosition = MathUtils.clamp(progress, 0f, 1f) * (AXE_SWING_HEAD_X.length - 1);
        int first = (int) framePosition;
        int second = Math.min(first + 1, AXE_SWING_HEAD_X.length - 1);
        float blend = framePosition - first;
        float localX = MathUtils.lerp(AXE_SWING_HEAD_X[first], AXE_SWING_HEAD_X[second], blend);
        float localY = MathUtils.lerp(AXE_SWING_HEAD_Y[first], AXE_SWING_HEAD_Y[second], blend);
        float dx = (localX - AXE_FRAME_CENTER) * AXE_FRAME_SCALE;
        float dy = (AXE_FRAME_CENTER - localY) * AXE_FRAME_SCALE;
        return axePivotX(swipe) + MathUtils.cosDeg(swipe.ang) * dx
            - MathUtils.sinDeg(swipe.ang) * dy;
    }

    private float axeSwipeHitY(AxeSwipe swipe, float progress) {
        float framePosition = MathUtils.clamp(progress, 0f, 1f) * (AXE_SWING_HEAD_Y.length - 1);
        int first = (int) framePosition;
        int second = Math.min(first + 1, AXE_SWING_HEAD_Y.length - 1);
        float blend = framePosition - first;
        float localX = MathUtils.lerp(AXE_SWING_HEAD_X[first], AXE_SWING_HEAD_X[second], blend);
        float localY = MathUtils.lerp(AXE_SWING_HEAD_Y[first], AXE_SWING_HEAD_Y[second], blend);
        float dx = (localX - AXE_FRAME_CENTER) * AXE_FRAME_SCALE;
        float dy = (AXE_FRAME_CENTER - localY) * AXE_FRAME_SCALE;
        return axePivotY(swipe) + MathUtils.sinDeg(swipe.ang) * dx
            + MathUtils.cosDeg(swipe.ang) * dy;
    }

    private static float distanceToSegmentSquared(float px, float py, float x1, float y1,
                                                  float x2, float y2) {
        float dx = x2 - x1, dy = y2 - y1;
        float lengthSquared = dx * dx + dy * dy;
        float t = lengthSquared == 0f ? 0f
            : MathUtils.clamp(((px - x1) * dx + (py - y1) * dy) / lengthSquared, 0f, 1f);
        float closestX = x1 + t * dx, closestY = y1 + t * dy;
        float offsetX = px - closestX, offsetY = py - closestY;
        return offsetX * offsetX + offsetY * offsetY;
    }

    private void fireReplacementProjectiles(Ev e) {
        float[] p = e.p;
        if (isPhaseOne() && (e.k == K_BOMB || e.k == K_BEAM)) {
            float swipeWarn = AXE_WARNING_TIME;
            float on = e.k == K_BEAM ? Math.max(0f, p[5]) : 0f;
            float swipeDuration = swipeWarn + AXE_ACTIVE_TIME;
            int repeats = e.k == K_BEAM && on > 0f
                ? Math.max(1, (int) Math.ceil(on / swipeDuration)) : 1;
            float angle = e.k == K_BOMB ? p[6] : p[2];
            for (Bullet bullet : bullets) freeBullet(bullet);
            bullets.clear();
            // Randomize each attack's rotation and space repeats evenly to prevent
            // the blades from overlapping at any angle.
            float spin = rng.nextFloat() * 360f;
            float step = 360f / Math.max(1, repeats);
            for (int i = 0; i < repeats; i++) {
                AxeSwipe swipe = new AxeSwipe();
                swipe.x = L / 2f;
                swipe.y = L / 2f;
                swipe.ang = angle + spin + i * step;
                swipe.warn = swipeWarn;
                swipe.age = -i * swipeDuration;
                axeSwipes.add(swipe);
            }
            axeSwipeUntil = Math.max(axeSwipeUntil, roundT + swipeDuration * repeats);
            return;
        }
        if (e.k == K_BOMB) {
            int count = Math.max(1, (int) p[4]);
            int waves = !phaseTwo && !phaseThree ? 2 : 1;
            for (int wave = 0; wave < waves; wave++) {
                int waveCount = wave == 0 ? count : Math.max(4, count / 2);
                float angleOffset = wave == 0 ? 0f : 180f / count;
                for (int i = 0; i < waveCount; i++) {
                    Bullet bullet = addBullet(p[0], p[1],
                        p[6] + angleOffset + i * 360f / waveCount,
                        p[5] * (wave == 0 ? 1f : 0.9f), 6f, (int) p[7]);
                    bullet.holdAt = 0f;
                    bullet.holdDur = p[3] + wave * 0.14f;
                }
            }
        } else if (e.k == K_BEAM) {
            float on = Math.max(0f, p[5]);
            int volleys = MathUtils.clamp((int) Math.ceil(on / 0.3f), 2, 8);
            float volleyStep = on / volleys;
            float warn = p[4];
            int hue = p.length > 8 ? (int) p[8] : 0;
            for (int volley = 0; volley < volleys; volley++) {
                float angle = p[2] + p[6] * volley * volleyStep;
                float rad = angle * MathUtils.degreesToRadians;
                float dx = MathUtils.cos(rad) * BEAM_LEN * 0.5f;
                float dy = MathUtils.sin(rad) * BEAM_LEN * 0.5f;
                for (int side = -1; side <= 1; side += 2) {
                    float x = p[0] + side * dx;
                    float y = p[1] + side * dy;
                    float shotAngle = angle + (side > 0 ? 180f : 0f);
                    Bullet bullet = addBullet(x, y, shotAngle, 210f, 7f, hue);
                    bullet.holdAt = 0f;
                    bullet.holdDur = warn + volley * volleyStep;
                }
            }
        } else if (e.k == K_BONE) {
            float gapBottom = p[0] - p[1] * 0.5f;
            float gapTop = p[0] + p[1] * 0.5f;
            for (float y = 10f; y < L; y += 20f) {
                if (y >= gapBottom && y <= gapTop) continue;
                addBullet(L + 70f, y, 180f, p[2], 7f, (int) p[4]);
            }
        }
    }

    private void fire(Ev e) {
        if (isPhaseOne() && e.k != K_FREEZE && e.k != K_PICKUP && roundT < axeSwipeUntil) return;
        if (!attackAllowedInCurrentPhase(e)) {
            fireReplacementProjectiles(e);
            return;
        }
        float[] p = e.p;
        switch (e.k) {
            case K_ORB: {
                if (phaseTwo && squeeze > 0.2f && p.length <= 6
                    && rng.nextFloat() < 0.38f * (squeeze / 0.72f)) break;
                Bullet b = addBullet(p[0], p[1], p[2], p[3], p[4], (int) p[5]);
                if (p.length > 6) b.killR = p[6];
                break;
            }
            case K_AIM: {
                Bullet b = addBullet(p[0], p[1], 0f, 0f, p[3], (int) p[5]);
                b.aimed = true;
                b.spd = p[2];
                b.delay = p[4];
                break;
            }
            case K_HOLD: {
                Bullet b = addBullet(p[0], p[1], p[2], p[3], p[4], (int) p[8]);
                b.holdAt = p[5];
                b.holdDur = p[6];
                b.boost = p[7];
                break;
            }
            case K_BEAM: {
                Beam bm = obtainBeam();
                bm.x = p[0];
                bm.y = p[1];
                bm.ang = p[2];
                bm.thick = p[3];
                bm.warn = p[4];
                bm.on = p[5];
                bm.spin = p[6];
                bm.fake = p[7] > 0.5f;
                bm.hue = (int) p[8];
                bm.propellerBeam = p.length > 9 && p[9] < 1.5f && p[9] > 0.5f;
                bm.slash = p.length > 9 && p[9] > 1.5f;
                bm.age = 0f;
                bm.active = true;
                beams.add(bm);
                break;
            }
            case K_BOMB: {
                Bomb bo = obtainBomb();
                bo.x = p[0];
                bo.y = p[1];
                bo.R = p[2];
                bo.warn = p[3];
                bo.count = (int) p[4];
                bo.spd = p[5];
                bo.rot = p[6];
                bo.hue = (int) p[7];
                bo.age = 0f;
                bo.blown = false;
                bo.active = true;
                bombs.add(bo);
                break;
            }
            case K_FREEZE:
                freeze = p[0];
                wash = 1f;
                fxFreezeStart();
                break;
            case K_PICKUP:
                if (hp < MAX_HP) pickups.add(obtainPickup(p[0], p[1]));
                break;
            case K_BONE: {
                // p: gap center, height, speed, thickness, and hue.
                float gapC = p[0], gapH = p[1], spd = p[2], thick = p[3];
                int hue = (int) p[4];
                addBone(L + 70f, 0f, gapC - gapH / 2f, spd, thick, hue);
                addBone(L + 70f, gapC + gapH / 2f, L, spd, thick, hue);
                break;
            }
            case K_BLAST: {
                boolean circular = isCircularBlast(e);
                if (!circular && e.t <= circularFireUntil) break;
                Blaster bl = obtainBlaster();
                bl.x = p[0]; bl.y = p[1]; bl.ang = p[2]; bl.size = p[3];
                bl.warn = p[4]; bl.on = p[5]; bl.width = p[6];
                bl.type = (int) p[7]; bl.track = p[8] > 0.5f;
                bl.spin = p.length > 9 ? p[9] : 0f;
                if (circular) {
                    circularFireUntil = Math.max(circularFireUntil, e.t + bl.warn + bl.on + BLAST_LEAVE);
                }
                if (blasters.size() < 48) blasters.add(bl);
                if (bl.type != 0 && !colorHintShown) { colorHintShown = true; colorHintPending = true; }
                break;
            }
            case K_LUNA_DOLL:
                addLunaAttack(e.k, p);
                break;
            case K_LUNA_SPEAR:
                addLunaSpear(p);
                break;
            default:
                break;
        }
    }

    // the charts

    private void ev(float atBeat, int kind, float... p) {
        Ev e = obtainEv();
        e.t = atBeat * beat;
        e.k = kind;
        e.p = p;
        evs.add(e);
    }

    private Ev obtainEv() {
        if (!evPool.isEmpty()) return evPool.remove(evPool.size() - 1);
        return new Ev();
    }

    private void freeEv(Ev e) {
        e.p = null;
        evPool.add(e);
    }

    // Calculate the maximum hop distance in columns from the available travel time.
    private int maxShiftCols(float step, float spd) {
        float sep = spd * step * beat;
        float free = sep - 18.1f;
        if (free <= 0f) return 0;
        float reach = SPEED * 0.7f * (free / spd);
        return (int) (reach / 21.4f);
    }

    private void rain(float b0, int n, float step, float spd, boolean wide) {
        int maxShift = maxShiftCols(step, spd) + (wide ? 1 : 0);
        for (int i = 0; i < n; i++) {
            int shift = maxShift > 0 ? rng.nextInt(maxShift * 2 + 1) - maxShift : 0;
            int g = MathUtils.clamp(lastGap + shift, 1, 12);
            lastGap = g;
            for (int c = 0; c < 14; c++) {
                if (c == g || (wide && c == g + 1)) continue;
                float x = 10.7f + c * 21.4f;
                ev(b0 + i * step, K_ORB, x, L + 120f, -90f, spd, 7f, ((c + i) % 3 == 0) ? 2 : 0);
            }
        }
    }

    private void aimBurst(float b, int n, float gapBeats, float hoverBeats, int side, float spd) {
        for (int i = 0; i < n; i++) {
            float u = 0.12f + 0.76f * (n == 1 ? 0.5f : i / (float) (n - 1));
            float x, y;
            switch (side) {
                case 0: x = -70f; y = u * L; break;
                case 1: x = L + 70f; y = u * L; break;
                case 2: x = u * L; y = -70f; break;
                default: x = u * L; y = L + 100f; break;
            }
            ev(b, K_AIM, x, y, spd, 7.5f, B(hoverBeats + i * gapBeats), (i % 2 == 0) ? 1 : 2);
        }
    }

    private void holdWave(float b, int rows, float spd, float holdAtBeats, float holdBeats) {
        int gap = 1 + rng.nextInt(rows - 2);
        float rowSp = L / rows;
        for (int r = 0; r < rows; r++) {
            if (r == gap) continue;
            ev(b, K_HOLD, -60f, rowSp * (r + 0.5f), 0f, spd, 7.5f, B(holdAtBeats), B(holdBeats), 2.2f, 2f);
        }
    }

    // anim na beam, 28 lapad, 50 pitch = 22 units na ligtas
    private void lanes(float b, boolean vertical, float warnBeats, boolean fake) {
        float off = rng.nextFloat() * 20f;
        for (int i = 0; i < 6; i++) {
            float pos = 14f + off + i * 50f;
            ev(b, K_BEAM, vertical ? pos : L / 2f, vertical ? L / 2f : pos, vertical ? 90f : 0f,
                28f, B(warnBeats), 0.2f, 0f, fake ? 1f : 0f, 1f);
        }
    }

    private void spinCross(float b, float warnBeats, float durBeats, float degPerSec) {
        float a0 = rng.nextInt(4) * 22.5f;
        ev(b, K_BEAM, L / 2f, L / 2f, a0, PROP_BEAM_WIDTH, B(warnBeats), B(durBeats),
            degPerSec, 0f, 1f, 1f);
    }

    private void bombSet(float b, int n, float warnBeats, float spd, int count) {
        float[] bx = new float[n], by = new float[n];
        for (int i = 0; i < n; i++) {
            int tries = 0;
            do {
                bx[i] = 70f + rng.nextFloat() * 160f;
                by[i] = 70f + rng.nextFloat() * 160f;
                tries++;
            } while (tries < 20 && tooClose(bx, by, i));
            ev(b + i * 0.5f, K_BOMB, bx[i], by[i], 46f, B(warnBeats), count, spd, rng.nextFloat() * 30f, 1f);
        }
    }

    // Spawn one bomb; it explodes warnBeats after appearing.
    private void bombAt(float spawnBeat, float warnBeats, float x, float y, float spd, int count) {
        ev(spawnBeat, K_BOMB, x, y, 46f, B(warnBeats), count, spd, rng.nextFloat() * 30f, 1f);
    }

    private void addBone(float x, float y0, float y1, float spd, float w, int hue) {
        float lo = Math.max(0f, y0), hi = Math.min(L, y1);
        if (hi - lo < 3f) return;
        Bone b = obtainBone();
        b.x = x;
        b.y0 = lo;
        b.y1 = hi;
        b.w = w;
        b.vx = -spd;
        b.hue = hue;
        b.age = 0f;
        b.active = true;
        bones.add(b);
    }

    private Bone obtainBone() {
        if (!bonePool.isEmpty()) return bonePool.remove(bonePool.size() - 1);
        return new Bone();
    }

    private void freeBone(Bone b) {
        b.active = false;
        bonePool.add(b);
    }

    private Blaster obtainBlaster() {
        Blaster bl = blasterPool.isEmpty()
            ? new Blaster() : blasterPool.remove(blasterPool.size() - 1);
        bl.age = 0f;
        bl.fired = false;
        return bl;
    }

    private void freeBlaster(Blaster bl) {
        blasterPool.add(bl);
    }

    // 1:36 bone lane: follow the single safe gap through this attack.
    private void boneLane(float fromBeat, float toBeat) {
        // Build a thick, fast wall with a new segment every 0.42 beats.
        float step = 0.42f;
        float spd = 245f;
        int i = 0;
        float prevC = L / 2f;
        for (float b = fromBeat; b < toBeat; b += step) {
            // Move the gap as a wave to create a winding corridor.
            float c = L / 2f + MathUtils.sin(i * 0.26f + 0.4f) * (L / 2f - 40f);
            // Keep the next gap reachable even at this attack density.
            c = MathUtils.clamp(c, prevC - 26f, prevC + 26f);
            prevC = c;
            float gapH = MathUtils.clamp(72f - i * 0.5f, 54f, 72f);
            ev(b, K_BONE, c, gapH, spd + 7f * (i % 3), 20f, (i & 1) == 0 ? 3 : 2);
            i++;
        }
    }

    private boolean tooClose(float[] bx, float[] by, int i) {
        for (int j = 0; j < i; j++) {
            float dx = bx[i] - bx[j], dy = by[i] - by[j];
            if (dx * dx + dy * dy < 90f * 90f) return true;
        }
        return false;
    }

    // A ring closes around one gap, then fades at the center instead of returning.
    private void implode(float b, float gapDeg, float spd, int count, int gapCount) {
        float step = 360f / count;
        float R = 262f;
        for (int i = 0; i < count; i++) {
            float ang = i * step;
            float da = Math.abs(((ang - gapDeg + 540f) % 360f) - 180f);
            if (da < gapCount * step / 2f) continue;
            float rad = ang * MathUtils.degreesToRadians;
            ev(b, K_ORB, L / 2f + MathUtils.cos(rad) * R, L / 2f + MathUtils.sin(rad) * R,
                ang + 180f, spd, 7.5f, (i % 3 == 0) ? 2 : 0, 3f);
        }
    }

    private float nextGap(float prev) {
        float shift = (rng.nextBoolean() ? 1f : -1f) * (60f + 40f * rng.nextFloat());
        return (prev + shift + 360f) % 360f;
    }

    // stream na tatluhan, umiindayog
    private void weave(float b, int n, float stepBeats, float spd, float phase) {
        for (int i = 0; i < n; i++) {
            float x = L / 2f + MathUtils.sin(phase + i * 0.5f) * 100f;
            for (int s = -1; s <= 1; s++) {
                ev(b + i * stepBeats, K_ORB, x + s * 26f, L + 90f, -90f + s * 7f, spd, 6.5f, s == 0 ? 2 : 0);
            }
        }
    }

    private void sortEvents() {
        Collections.sort(evs, EV_COMPARATOR);
    }

    private void blast(float b, float x, float y, float ang, float size, float warnBeats,
                       float onBeats, float width, int type, boolean track, float spin) {
        blast(b, x, y, ang, size, warnBeats, onBeats, width, type, track, spin, false);
    }

    private void blast(float b, float x, float y, float ang, float size, float warnBeats,
                       float onBeats, float width, int type, boolean track, float spin,
                       boolean circular) {
        ev(b, K_BLAST, x, y, ang, size, B(warnBeats * BLAST_WARN_SCALE), B(onBeats),
            width, type, track ? 1f : 0f, spin, circular ? 1f : 0f);
    }

    private void blastRing(float b, int count, float radius, float startDeg, float dir,
                           float stepBeats, float warnBeats, float onBeats, float width,
                           float size, int type, boolean track, float laneDeg) {
        boolean verdictRing = count == 18 && width >= 70f;
        int ringCount = verdictRing ? count : count * 2;
        float ringStep = (verdictRing ? stepBeats : stepBeats * 0.5f) * (phaseThree ? 0.85f : 1f);
        float ringRadius = verdictRing ? radius : radius - 8f;
        int cycles = phaseThree && !verdictRing ? 3 : 1;
        float cycleStep = warnBeats + (ringCount - 1) * ringStep + onBeats + BLAST_LEAVE / beat;
        for (int cycle = 0; cycle < cycles; cycle++) {
            for (int i = 0; i < ringCount; i++) {
                float a = startDeg + dir * i * 360f / ringCount;
                float x = L / 2f + MathUtils.cosDeg(a) * ringRadius;
                float y = L / 2f + MathUtils.sinDeg(a) * ringRadius;
                float aim = a + 180f + ((i & 1) == 0 ? laneDeg : -laneDeg);
                blast(b + cycle * cycleStep, x, y, aim, size,
                    warnBeats + i * ringStep, onBeats, width, type, track, 0f, phaseThree);
            }
        }
    }

    private void blastCurtain(float b, int edge, float pos, float width, float size,
                              float warnBeats, float onBeats, int type) {
        float off = 56f;
        switch (edge) {
            case 0: blast(b, -off, pos, 0f, size, warnBeats, onBeats, width, type, false, 0f); break;
            case 1: blast(b, L + off, pos, 180f, size, warnBeats, onBeats, width, type, false, 0f); break;
            case 2: blast(b, pos, -off, 90f, size, warnBeats, onBeats, width, type, false, 0f); break;
            default: blast(b, pos, L + off, -90f, size, warnBeats, onBeats, width, type, false, 0f); break;
        }
    }

    private void blastComb(float b, int edge, int n, int gap, float warnBeats,
                           float onBeats, float width) {
        float pitch = L / n;
        for (int i = 0; i < n; i++) {
            if (i != gap) blastCurtain(b, edge, pitch * (i + 0.5f), width, 40f, warnBeats, onBeats, 0);
        }
    }

    private void blastTrackBurst(float b, int n, float stepBeats, float warnBeats,
                                float onBeats, float width, int type) {
        for (int i = 0; i < n; i++) {
            float a = rng.nextFloat() * 360f;
            blast(b + i * stepBeats, L / 2f + MathUtils.cosDeg(a) * BLAST_R,
                L / 2f + MathUtils.sinDeg(a) * BLAST_R, a + 180f, 44f,
                warnBeats, onBeats, width, type, true, 0f);
        }
    }

    private void blastSweep(float b, float a, float spanDeg, float warnBeats,
                            float onBeats, float width, int type) {
        float x = L / 2f + MathUtils.cosDeg(a) * BLAST_R, y = L / 2f + MathUtils.sinDeg(a) * BLAST_R;
        blast(b, x, y, a + 180f - spanDeg / 2f, 54f, warnBeats, onBeats, width, type, false,
            spanDeg / B(onBeats));
    }

    private void buildSeqThree(int idx) {
        float dir = (roundNo & 1) == 0 ? 1f : -1f;
        lastGap = 7;
        if (idx == 0) {
            blastRing(0f, 10, BLAST_R, 90f, dir, 0.5f, 2.5f, 1.1f, 22f, 46f, 0, false, 0f);
            blastRing(7f, 12, BLAST_R, 0f, -dir, 0.4f, 3f, 1f, 20f, 46f, 0, true, 0f);
            blastCurtain(13.5f, 3, 150f, 74f, 54f, 2.5f, 1.4f, 1);
            blastRing(15f, 12, BLAST_R + 2f, 30f, dir, 0.33f, 2.6f, 0.9f, 20f, 46f, 0, false, 14f);
            blastCurtain(23.5f, 0, 150f, 74f, 54f, 2.5f, 1.4f, 2);
            blastRing(25f, 14, BLAST_R + 4f, 10f, -dir, 0.3f, 3f, 0.9f, 20f, 46f, 0, true, 0f);
            ev(28f, K_PICKUP, 150f, 40f);
            blastComb(33f, 3, 6, 3, 2.4f, 1.2f, 46f);
            blastTrackBurst(36.5f, 7, 0.5f, 2.2f, 0.9f, 20f, 0);
            blastCurtain(43f, 1, 80f, 74f, 54f, 2.5f, 1.4f, 2);
            blastSweep(43.5f, 200f, 60f, 2.2f, 3f, 18f, 0);
            blastCurtain(48f, 2, 150f, 74f, 54f, 2.5f, 1.4f, 1);
            blastComb(52.5f, 0, 6, 4, 2.4f, 1.2f, 46f);
            blastRing(55f, 12, BLAST_R + 2f, 0f, dir, 0.25f, 2.4f, 0.9f, 20f, 46f, 0, false, 8f);
            ev(58f, K_PICKUP, 262f, 38f);
            blastTrackBurst(61f, 9, 0.3f, 2f, 0.8f, 20f, 0);
            blastRing(66f, 18, BLAST_R, 0f, 1f, 0f, 3.5f, 2.2f, 70f, 46f, 0, false, 0f);
            blastRing(72f, 16, BLAST_R, 0f, dir, 0.2f, 2.2f, 0.9f, 18f, 44f, 0, true, 0f);
            blastComb(78.5f, 1, 6, 2, 2.2f, 1.1f, 46f);
            blastSweep(81f, 20f, 60f, 2.2f, 3f, 18f, 0);
            blastSweep(81f, 200f, 60f, 2.2f, 3f, 18f, 0);
            blastCurtain(85f, 3, 150f, 74f, 54f, 2.5f, 1.4f, 2);
            blastRing(86f, 12, BLAST_R + 2f, 20f, -dir, 0.25f, 2.4f, 0.9f, 20f, 46f, 0, false, 10f);
            blastCurtain(92f, 0, 150f, 74f, 54f, 2.5f, 1.4f, 1);
            blastComb(96f, 2, 6, 1, 1.8f, 0.7f, 46f);
        } else {
            blastTrackBurst(0f, 6, 0.5f, 2f, 0.9f, 20f, 0);
            blastComb(4.5f, 3, 6, 2, 2f, 1f, 46f);
            blastTrackBurst(8f, 8, 0.33f, 1.8f, 0.8f, 20f, 0);
            blastCurtain(12f, 0, 220f, 74f, 54f, 2.4f, 1.3f, 2);
            blastTrackBurst(13f, 10, 0.2f, 1.6f, 0.7f, 18f, 0);
            blastCurtain(16.5f, 1, 150f, 74f, 54f, 2.4f, 1.3f, 1);
            blastRing(20f, 16, BLAST_R, 90f, dir, 0.16f, 2.2f, 0.8f, 20f, 46f, 0, false, 10f);
            blastRing(27f, 14, BLAST_R + 2f, 0f, -dir, 0.22f, 2.2f, 0.8f, 18f, 46f, 0, true, 0f);
            blastCurtain(34f, 3, 150f, 74f, 54f, 2.4f, 1.3f, 1);
            blastRing(38.5f, 16, BLAST_R + 4f, 45f, dir, 0.15f, 2f, 0.8f, 20f, 46f, 0, false, 14f);
            blastCurtain(44f, 2, 150f, 74f, 54f, 2.4f, 1.3f, 2);
            blastRing(45f, 14, BLAST_R + 2f, 20f, -dir, 0.2f, 2.4f, 0.8f, 18f, 46f, 0, true, 0f);
            ev(52f, K_PICKUP, 150f, 40f);
            blastSweep(52f, 90f, 60f, 2f, 3f, 18f, 0);
            blastSweep(52f, 270f, 60f, 2f, 3f, 18f, 0);
            blastComb(56f, 0, 6, 3, 2.4f, 1.2f, 46f);
            blastComb(60.5f, 1, 6, 3, 2.4f, 1.2f, 46f);
            blastCurtain(65f, 0, 220f, 74f, 54f, 2.4f, 1.3f, 2);
            blastCurtain(65f, 1, 80f, 74f, 54f, 2.4f, 1.3f, 2);
            blastCurtain(70f, 3, 80f, 74f, 54f, 2.4f, 1.3f, 1);
            blastCurtain(70f, 2, 220f, 74f, 54f, 2.4f, 1.3f, 1);
            blastTrackBurst(74f, 10, 0.3f, 2f, 0.8f, 20f, 0);
            blastRing(79f, 12, BLAST_R + 2f, 0f, dir, 0.25f, 2.4f, 0.9f, 20f, 46f, 0, false, 12f);
            ev(84f, K_PICKUP, 38f, 38f);
            blastComb(86f, 3, 6, 1, 2.2f, 1.1f, 46f);
            blastSweep(88f, 160f, 60f, 2f, 3f, 18f, 0);
            blastRing(92f, 18, BLAST_R + 2f, 90f, dir, 0.14f, 2.2f, 0.8f, 18f, 46f, 0, true, 0f);
            blastRing(100f, 14, BLAST_R + 2f, 0f, -dir, 0.2f, 2.2f, 0.8f, 20f, 46f, 0, false, 12f);
            blastCurtain(106f, 2, 150f, 74f, 54f, 2.4f, 1.3f, 1);
            blastTrackBurst(110f, 9, 0.25f, 1.8f, 0.7f, 18f, 0);
            blastCurtain(114f, 0, 150f, 74f, 54f, 2.4f, 1.3f, 2);
            blastComb(116.5f, 1, 6, 4, 2.2f, 1f, 46f);
            blastCurtain(120f, 3, 150f, 90f, 60f, 3f, 1.6f, 1);
            blastSweep(123f, 45f, 70f, 3f, 4f, 20f, 0);
            ev(127f, K_PICKUP, 150f, 40f);
            blastCurtain(129f, 1, 150f, 90f, 60f, 3f, 1.6f, 2);
            blastRing(132f, 12, BLAST_R + 2f, 10f, dir, 0.3f, 3f, 1f, 22f, 46f, 0, false, 12f);
            blastTrackBurst(140f, 8, 0.25f, 1.6f, 0.6f, 18f, 0);
            blastComb(143f, 0, 6, 2, 1.8f, 0.8f, 46f);
            blastTrackBurst(146f, 10, 0.2f, 1.5f, 0.6f, 18f, 0);
            blastRing(149f, 16, BLAST_R, 0f, dir, 0.1f, 1.8f, 0.6f, 18f, 44f, 0, true, 0f);
        }
    }

    private void lunaDoll(float at, boolean covered, float warnBeats, float activeBeats) {
        if (LUNA_DOLL_MECHANIC_ENABLED) {
            ev(at, K_LUNA_DOLL, covered ? 1f : 0f, B(warnBeats), B(activeBeats));
        }
    }

    // side: 0 left, 1 right, 2 bottom, 3 top. u: 0..1 along that edge
    private void spearEdge(float at, int side, float u, float warnBeats, float speed, boolean track) {
        float pos = u * L, x, y, angle;
        switch (side) {
            case 0: x = -34f; y = pos; angle = 0f; break;
            case 1: x = L + 34f; y = pos; angle = 180f; break;
            case 2: x = pos; y = -34f; angle = 90f; break;
            default: x = pos; y = L + 34f; angle = -90f; break;
        }
        ev(at, K_LUNA_SPEAR, x, y, angle, Math.max(SPEAR_MIN_WARN, B(warnBeats)),
            speed, 66f, track ? 1f : 0f);
    }

    private void spearBarrage(float at, int count, float stepBeats, float warnBeats, float speed) {
        int firstSide = rng.nextInt(4);
        for (int i = 0; i < count; i++) {
            int side = (firstSide + i * 2 + i / 2) % 4;
            spearEdge(at + i * stepBeats, side, 0.2f + 0.6f * rng.nextFloat(),
                warnBeats, speed, true);
        }
    }

    private void spearCross(float at, float warnBeats, float speed) {
        for (int side = 0; side < 4; side++) {
            spearEdge(at, side, 0.5f, warnBeats, speed, true);
        }
    }

    private void spearWall(float at, int side, int count, int gap,
                           float warnBeats, float speed) {
        for (int i = 0; i < count; i++) {
            if (i == gap || i == gap + 1) continue;
            spearEdge(at, side, (i + 0.5f) / count, warnBeats, speed, false);
        }
    }

    private void spearSweep(float at, int side, int count, float stepBeats,
                            float warnBeats, float speed) {
        boolean reverse = (roundNo & 1) == 1;
        for (int i = 0; i < count; i++) {
            int index = reverse ? count - 1 - i : i;
            spearEdge(at + i * stepBeats, side, (index + 0.5f) / count,
                warnBeats, speed, false);
        }
    }

    private void spearRing(float at, int count, float warnBeats,
                           float stepBeats, float speed) {
        float firstAngle = rng.nextFloat() * 360f;
        for (int i = 0; i < count; i++) {
            float angle = firstAngle + i * 360f / count * 3f;
            float x = L / 2f + MathUtils.cosDeg(angle) * 215f;
            float y = L / 2f + MathUtils.sinDeg(angle) * 215f;
            ev(at + i * stepBeats, K_LUNA_SPEAR, x, y, angle + 180f,
                Math.max(SPEAR_MIN_WARN, B(warnBeats)), speed, 66f, 1f);
        }
    }

    private void spearFan(float at, int side, int count, float spreadDeg,
                          float warnBeats, float speed) {
        float base, x, y;
        switch (side) {
            case 0: base = 0f; x = -34f; y = L / 2f; break;
            case 1: base = 180f; x = L + 34f; y = L / 2f; break;
            case 2: base = 90f; x = L / 2f; y = -34f; break;
            default: base = -90f; x = L / 2f; y = L + 34f; break;
        }
        for (int i = 0; i < count; i++) {
            float t = count == 1 ? 0.5f : i / (float) (count - 1);
            float angle = base - spreadDeg / 2f + spreadDeg * t;
            ev(at, K_LUNA_SPEAR, x, y, angle, Math.max(SPEAR_MIN_WARN, B(warnBeats)),
                speed, 66f, 0f);
        }
    }

    private void spearPincer(float at, int axis, int pairs, float stepBeats,
                             float warnBeats, float speed) {
        for (int i = 0; i < pairs; i++) {
            float u = 0.2f + 0.6f * rng.nextFloat();
            float t = at + i * stepBeats;
            spearEdge(t, axis * 2, u, warnBeats, speed, true);
            spearEdge(t, axis * 2 + 1, 1f - u, warnBeats, speed, true);
        }
    }

    private void spearZigzag(float at, int count, float stepBeats,
                             float warnBeats, float speed) {
        boolean reverse = (roundNo & 1) == 1;
        for (int i = 0; i < count; i++) {
            float t = 0.12f + 0.76f * (reverse ? count - 1 - i : i)
                / Math.max(1, count - 1);
            spearEdge(at + i * stepBeats, i & 1, t, warnBeats, speed, false);
        }
    }

    private void spearRain(float at, int count, float stepBeats,
                           float warnBeats, float speed) {
        for (int i = 0; i < count; i++) {
            spearEdge(at + i * stepBeats, 3, 0.06f + 0.88f * rng.nextFloat(),
                warnBeats, speed, false);
        }
    }

    private void spearSpiral(float at, int count, float stepBeats,
                             float warnBeats, float speed) {
        if (count < 1) return;
        float firstAngle = rng.nextFloat() * 360f;
        float direction = (roundNo & 1) == 1 ? -1f : 1f;
        for (int i = 0; i < count; i++) {
            float angle = firstAngle + direction * i * 360f / count;
            float x = L / 2f + MathUtils.cosDeg(angle) * 215f;
            float y = L / 2f + MathUtils.sinDeg(angle) * 215f;
            ev(at + i * stepBeats, K_LUNA_SPEAR, x, y, angle + 180f,
                Math.max(SPEAR_MIN_WARN, B(warnBeats)), speed, 66f, 0f);
        }
    }

    private void spearDouble(float at, int side, float gapBeats,
                             float warnBeats, float speed) {
        float u = 0.25f + 0.5f * rng.nextFloat();
        spearEdge(at, side, u, warnBeats, speed, true);
        spearEdge(at + gapBeats, side, 1f - u, warnBeats + gapBeats * 0.5f,
            speed * 1.08f, true);
    }

    private void spearStream(float at, int count, float stepBeats,
                             float warnBeats, float speed) {
        int side = rng.nextInt(4);
        for (int i = 0; i < count; i++) {
            spearEdge(at + i * stepBeats, side, 0.15f + 0.7f * rng.nextFloat(),
                warnBeats, speed, true);
        }
    }

    private void spearBox(float at, int count, float stepBeats,
                          float warnBeats, float speed) {
        if (count < 2) return;
        int gap = rng.nextInt(count - 1);
        int[] sides = {0, 2, 1, 3};
        for (int i = 0; i < sides.length; i++) {
            int rowGap = (i & 1) == 0 ? gap : count - 2 - gap;
            spearWall(at + i * stepBeats, sides[i], count, rowGap, warnBeats, speed);
        }
    }

    private void spearCorners(float at, float warnBeats, float speed) {
        for (int corner = 0; corner < 4; corner++) {
            float x = (corner & 1) == 0 ? -34f : L + 34f;
            float y = (corner & 2) == 0 ? -34f : L + 34f;
            float angle = MathUtils.atan2(L / 2f - y, L / 2f - x)
                * MathUtils.radiansToDegrees;
            ev(at, K_LUNA_SPEAR, x, y, angle, Math.max(SPEAR_MIN_WARN, B(warnBeats)),
                speed, 66f, 1f);
        }
    }

    private void spearStar(float at, float warnBeats, float speed) {
        spearCross(at, warnBeats, speed);
        spearCorners(at, warnBeats * 1.12f, speed);
    }

    private void buildSeqLuna(int idx) {
        switch (idx) {
            case 0:
                lunaDoll(38f, true, 1.5f, 6f);
                ev(70f, K_PICKUP, 150f, 40f);
                break;
            case 1:
                lunaDoll(38f, false, 1.5f, 5f);
                ev(61f, K_PICKUP, 150f, 42f);
                break;
            case 2:
                spearBarrage(9f, 3, 0.8f, 1.3f, 300f);
                ev(34f, K_PICKUP, 42f, 150f);
                lunaDoll(37f, true, 1.5f, 6f);
                break;
            case 3:
                lunaDoll(22f, false, 1.5f, 5f);
                ev(35f, K_PICKUP, 150f, 38f);
                break;
            case 4:
                ev(1f, K_PICKUP, 150f, 40f);
                lunaDoll(35f, true, 1.5f, 6f);
                lunaDoll(76f, false, 1.5f, 5f);
                break;
            case 5:
                lunaDoll(34f, false, 1.5f, 5f);
                ev(50f, K_PICKUP, 150f, 40f);
                break;
            default:
                lunaDoll(41f, true, 1.5f, 5f);
                break;
        }
        buildLunaSpears(idx);
        // buildLunaSpears2(idx); // pinalitan ng LunaLayer
        luna.build(idx, seq[idx][0], seqLen(idx) / beat, beat);
    }

    // Undyne-style spear layer. Slots between the knife/slash/orb attacks.
    private void buildLunaSpears(int idx) {
        switch (idx) {
            case 0:
                spearBarrage(0.5f, 3, 1f, 1.4f, 300f);
                spearBarrage(15.5f, 4, 0.75f, 1.3f, 310f);
                spearWall(20.5f, 2, 7, 3, 1.6f, 300f);
                spearSweep(26.5f, 0, 7, 0.3f, 1.2f, 320f);
                spearCross(31.5f, 1.5f, 320f);
                spearBarrage(40f, 5, 0.6f, 1.2f, 320f);
                spearWall(46f, 1, 7, 2, 1.5f, 310f);
                spearRing(53f, 8, 1.4f, 0.35f, 330f);
                spearBarrage(60f, 5, 0.5f, 1.2f, 330f);
                spearCross(67f, 1.4f, 330f);
                break;
            case 1:
                spearWall(0.5f, 2, 7, 4, 1.5f, 300f);
                spearBarrage(9.5f, 4, 0.6f, 1.2f, 320f);
                spearCross(14.5f, 1.4f, 330f);
                spearSweep(25.5f, 3, 7, 0.28f, 1.2f, 330f);
                spearRing(36f, 8, 1.4f, 0.3f, 340f);
                spearBarrage(47f, 5, 0.5f, 1.2f, 340f);
                spearCross(50f, 1.4f, 340f);
                spearBarrage(58f, 6, 0.45f, 1.1f, 340f);
                break;
            case 2:
                spearWall(24f, 3, 7, 2, 1.5f, 310f);
                spearBarrage(33f, 4, 0.5f, 1.2f, 330f);
                spearCross(38.5f, 1.4f, 330f);
                spearRing(41f, 8, 1.3f, 0.3f, 340f);
                break;
            case 3: // STILLNESS: narrow gaps made by alternating walls and edge sweeps
                spearWall(0.5f, 0, 7, 3, 1.5f, 310f);
                spearSweep(10f, 2, 8, 0.32f, 1.2f, 325f);
                spearCross(17f, 1.4f, 330f);
                spearSweep(23f, 1, 7, 0.28f, 1.15f, 335f);
                spearWall(31f, 3, 8, 3, 1.2f, 340f);
                spearBarrage(35f, 3, 0.4f, 1.0f, 345f);
                break;
            case 4:
                spearBarrage(8.5f, 5, 0.5f, 1.2f, 330f);
                spearCross(17.5f, 1.4f, 340f);
                spearRing(23f, 8, 1.3f, 0.3f, 345f);
                spearSweep(31.5f, 1, 8, 0.25f, 1.1f, 350f);
                spearBarrage(39f, 6, 0.45f, 1.1f, 350f);
                spearWall(46f, 2, 8, 3, 1.4f, 340f);
                spearCross(54f, 1.3f, 350f);
                spearRing(61f, 10, 1.3f, 0.25f, 355f);
                spearBarrage(70f, 6, 0.4f, 1.0f, 360f);
                spearCross(78f, 1.2f, 360f);
                break;
            case 5: // AFTERIMAGE: mirrored sweeps and delayed follow-up volleys
                spearWall(0.5f, 0, 7, 3, 1.5f, 320f);
                spearSweep(9f, 3, 7, 0.35f, 1.25f, 330f);
                spearRing(20f, 8, 1.3f, 0.3f, 345f);
                spearBarrage(32f, 5, 0.5f, 1.15f, 345f);
                spearSweep(44f, 1, 8, 0.28f, 1.1f, 350f);
                spearWall(56f, 2, 8, 3, 1.35f, 350f);
                spearBarrage(64f, 5, 0.4f, 1.0f, 355f);
                break;
            default: // THAW: rotating ring, converging cross, then a short final barrage
                spearBarrage(1f, 4, 0.5f, 1.2f, 340f);
                spearCross(8.5f, 1.3f, 350f);
                spearRing(14.5f, 10, 1.3f, 0.25f, 355f);
                spearWall(27f, 0, 9, 4, 1.25f, 360f);
                spearSweep(38f, 3, 8, 0.22f, 1.1f, 360f);
                spearBarrage(49f, 6, 0.4f, 1.0f, 365f);
                spearRing(61f, 10, 1.2f, 0.22f, 370f);
                spearCross(75f, 1.1f, 370f);
                break;
        }
    }

    // Ikalawang spear layer: fills quieter gaps pero ends before each sequence boundary.
    private void buildLunaSpears2(int idx) {
        switch (idx) {
            case 0:
                spearZigzag(5f, 6, 0.5f, 1.3f, 310f);
                spearPincer(9.5f, 0, 3, 0.8f, 1.3f, 315f);
                spearFan(12.5f, 3, 5, 55f, 1.5f, 310f);
                spearRain(17f, 8, 0.3f, 1.2f, 320f);
                spearDouble(23.5f, 1, 1f, 1.3f, 320f);
                spearSpiral(28f, 8, 0.35f, 1.4f, 325f);
                spearStream(34f, 6, 0.35f, 1.1f, 330f);
                spearBox(36.5f, 7, 1.1f, 1.5f, 320f);
                spearCorners(43f, 1.4f, 330f);
                spearFan(49f, 0, 6, 60f, 1.4f, 330f);
                spearZigzag(56f, 8, 0.35f, 1.2f, 335f);
                spearPincer(63f, 1, 4, 0.6f, 1.2f, 335f);
                spearStar(71f, 1.5f, 335f);
                spearRain(72.5f, 10, 0.25f, 1.1f, 340f);
                break;
            case 1:
                spearFan(4f, 2, 5, 50f, 1.5f, 310f);
                spearZigzag(7f, 6, 0.45f, 1.3f, 320f);
                spearPincer(12f, 1, 3, 0.7f, 1.3f, 325f);
                spearRain(18f, 8, 0.3f, 1.2f, 325f);
                spearBox(21f, 7, 1.0f, 1.5f, 325f);
                spearDouble(29f, 0, 1f, 1.3f, 330f);
                spearSpiral(31f, 8, 0.3f, 1.4f, 335f);
                spearStream(40f, 7, 0.3f, 1.1f, 335f);
                spearCorners(44f, 1.3f, 340f);
                spearFan(53f, 1, 6, 60f, 1.3f, 340f);
                spearZigzag(54.5f, 8, 0.3f, 1.2f, 340f);
                spearPincer(56f, 0, 4, 0.5f, 1.1f, 345f);
                spearStar(58f, 1.4f, 345f);
                break;
            case 2:
                spearFan(19f, 3, 4, 45f, 1.6f, 305f);
                spearZigzag(21f, 5, 0.5f, 1.4f, 315f);
                spearPincer(28f, 0, 3, 0.8f, 1.3f, 325f);
                spearRain(30f, 8, 0.3f, 1.2f, 330f);
                spearDouble(35.5f, 2, 1f, 1.3f, 335f);
                spearSpiral(39f, 8, 0.3f, 1.4f, 340f);
                spearStream(40.5f, 6, 0.3f, 1.1f, 345f);
                break;
            case 3:
                spearZigzag(4f, 6, 0.45f, 1.3f, 320f);
                spearFan(8f, 1, 5, 55f, 1.4f, 325f);
                spearPincer(13.5f, 1, 3, 0.7f, 1.3f, 330f);
                spearRain(18f, 8, 0.3f, 1.2f, 330f);
                spearBox(24f, 7, 1.0f, 1.4f, 335f);
                spearDouble(29f, 3, 1f, 1.2f, 340f);
                spearSpiral(33f, 8, 0.3f, 1.3f, 340f);
                spearCorners(32.5f, 1.1f, 340f);
                break;
            case 4:
                spearFan(3f, 0, 5, 50f, 1.5f, 320f);
                spearZigzag(5f, 6, 0.4f, 1.3f, 330f);
                spearPincer(13f, 0, 4, 0.6f, 1.2f, 335f);
                spearRain(20f, 10, 0.25f, 1.1f, 340f);
                spearBox(27f, 8, 0.9f, 1.4f, 340f);
                spearDouble(35.5f, 2, 1f, 1.2f, 345f);
                spearSpiral(43f, 10, 0.25f, 1.3f, 345f);
                spearStream(50f, 8, 0.28f, 1.1f, 350f);
                spearCorners(57f, 1.3f, 350f);
                spearFan(58.5f, 3, 7, 70f, 1.3f, 355f);
                spearZigzag(65f, 8, 0.3f, 1.1f, 355f);
                spearPincer(73f, 1, 4, 0.5f, 1.1f, 360f);
                spearStar(75f, 1.3f, 360f);
                spearRain(82f, 10, 0.22f, 1.0f, 365f);
                break;
            case 5:
                spearFan(4f, 1, 5, 55f, 1.4f, 330f);
                spearZigzag(7f, 6, 0.4f, 1.3f, 335f);
                spearPincer(14.5f, 0, 4, 0.6f, 1.2f, 340f);
                spearRain(22f, 10, 0.25f, 1.1f, 345f);
                spearSpiral(30f, 10, 0.25f, 1.3f, 350f);
                spearStream(43f, 8, 0.28f, 1.1f, 350f);
                spearBox(44.5f, 8, 0.9f, 1.4f, 350f);
                spearDouble(52f, 0, 1f, 1.2f, 355f);
                spearCorners(54f, 1.3f, 355f);
                spearFan(60f, 3, 7, 70f, 1.3f, 360f);
                spearStar(61f, 1.3f, 360f);
                spearZigzag(62f, 8, 0.28f, 1.1f, 360f);
                break;
            default:
                spearFan(4f, 3, 5, 55f, 1.4f, 340f);
                spearZigzag(5.5f, 6, 0.4f, 1.2f, 345f);
                spearPincer(11f, 1, 4, 0.55f, 1.1f, 350f);
                spearRain(17f, 10, 0.22f, 1.0f, 355f);
                spearBox(23f, 8, 0.85f, 1.3f, 355f);
                spearDouble(31f, 1, 1f, 1.1f, 360f);
                spearSpiral(31.5f, 10, 0.22f, 1.2f, 360f);
                spearStream(39f, 10, 0.25f, 1.0f, 365f);
                spearCorners(47f, 1.2f, 365f);
                spearFan(50f, 0, 8, 75f, 1.2f, 365f);
                spearStar(58f, 1.3f, 365f);
                spearZigzag(66f, 10, 0.25f, 1.0f, 370f);
                spearPincer(68f, 0, 5, 0.45f, 1.0f, 370f);
                spearBox(62f, 8, 0.7f, 1.2f, 370f);
                spearStar(70f, 1.1f, 375f);
                spearRain(74f, 10, 0.2f, 0.95f, 375f);
                break;
        }
    }

    // Each chart is relative to its sequence start; rain begins about 3.4 beats before impact.
    private void buildSeq(int idx) {
        if (phaseFour) {
            buildSeqLuna(idx);
            sortEvents();
            return;
        }
        if (phaseThree) {
            buildSeqThree(idx);
            sortEvents();
            return;
        }
        if (phaseTwo) {
            buildSeqTwo(idx);
            sortEvents();
            return;
        }
        int d = seqDiff[idx];
        float spd = 215f + 12f * d;
        int aimN = Math.min(7, 3 + d);
        float dir = (roundNo & 1) == 0 ? 1f : -1f;
        lastGap = 7;
        float spin = dir * (58f + 8f * d);

        switch (idx) {
            case 0: {   // IGNITION: rain, beams, axes, slash lanes
                rain(0f, 3, 1f, spd, false);
                rain(3f, 3, 1f, spd, true);
                aimBurst(2.5f, aimN, 0.25f, 1.25f, 0, 245f);
                holdWave(9f, 6, 150f, 2f, 1.5f);
                bombSet(9.5f, 2, 1.5f, 150f, 14);
                slashLanes(14f, true, 2f);
                slashLanes(16.5f, false, 1.5f);
                beamPropeller(19.5f, 1.5f, 6f, Math.max(130f, Math.abs(spin) * 2.4f));
                aimBurst(21f, aimN, 0.25f, 1.25f, 1, 250f);
                ev(21f, K_PICKUP, 38f, 38f);
                aimBurst(25f, aimN, 0.25f, 1.25f, 3, 250f);
                break;
            }
            case 1: {   // LATTICE: beams, sweep, spinning cross
                lanes(0f, true, 2f, false);
                lanes(2.5f, false, 1.5f, false);
                aimBurst(1f, aimN, 0.25f, 1.25f, 2, 250f);
                rain(5f, 4, 1f, spd, false);
                lanes(6.5f, false, 1.5f, false);
                lanes(9f, false, 1.5f, false);
                holdWave(11.5f, 6, 150f, 2f, 2f);
                bombSet(12f, 3, 1.5f, 150f, 14);
                lanes(17f, true, 2f, false);
                spinCross(20f, 1.5f, 6f, spin);
                aimBurst(22f, aimN, 0.25f, 1.25f, 1, 250f);
                ev(21.5f, K_PICKUP, 262f, 38f);
                aimBurst(25.5f, aimN, 0.25f, 1.25f, 3, 250f);
                bombSet(26.5f, 2, 2f, 150f, 14);
                break;
            }
            case 2: {   // STANDSTILL: bombs, tapos tahimik. freeze, decoy beams, launch sa hit
                rain(0f, 3, 1f, spd, false);
                aimBurst(2f, aimN, 0.25f, 1.25f, 0, 250f);
                rain(3.5f, 3, 1f, spd, true);
                aimBurst(5.5f, aimN, 0.25f, 1.25f, 1, 250f);
                ev(8f, K_PICKUP, 150f, 40f);
                bombSet(7.5f, 3, 2f, 150f, 16);
                // apat na blast: beats 141/143/145/147
                bombAt(9f, 2f, 80f, 220f, 150f, 16);
                bombAt(11f, 2f, 220f, 80f, 150f, 16);
                bombAt(13f, 2f, 80f, 80f, 150f, 16);
                bombAt(15f, 2f, 220f, 220f, 150f, 16);
                aimBurst(10.75f, 2, 0.5f, 1.25f, 0, 250f);   // fires on the off-beats between blasts
                aimBurst(12.75f, 2, 0.5f, 1.25f, 1, 250f);
                aimBurst(14.75f, 2, 0.5f, 1.25f, 3, 250f);
                holdWave(17f, 6, 170f, 1f, 1.5f);             // the release: rows stall, then rocket out
                aimBurst(19.5f, aimN, 0.25f, 1.25f, 3, 250f);
                lanes(21f, true, 2f, false);
                lanes(23.5f, false, 1.5f, false);
                rain(24f, 4, 1f, spd, false);
                ev(28.5f, K_FREEZE, B(1.5f));                 // camera dives on the heart, then the burst
                break;
            }
            case 3: {   // COLLAPSE: rings, streams, decoys, spin
                float g = rng.nextFloat() * 360f;
                implode(1.5f, g, 112f, 36, 4);
                g = nextGap(g);
                implode(5.5f, g, 112f, 36, 4);
                g = nextGap(g);
                implode(9.5f, g, 112f, 36, 4);
                weave(12f, 14, 0.5f, 240f, rng.nextFloat() * MathUtils.PI2);
                aimBurst(14f, aimN, 0.25f, 1.25f, 1, 255f);
                lanes(19f, true, 2f, false);
                lanes(21.5f, false, 1.5f, false);
                ev(22f, K_PICKUP, 150f, 40f);
                lanes(24f, true, 2.5f, true);
                rain(24.5f, 4, 1f, spd, false);
                lanes(25.5f, false, 1.5f, false);
                spinCross(29f, 1.5f, 6f, spin);
                aimBurst(31f, aimN, 0.25f, 1.25f, 3, 255f);
                aimBurst(34f, aimN, 0.25f, 1.25f, 0, 255f);
                g = nextGap(g);
                implode(36.5f, g, 112f, 36, 4);
                bombSet(38f, 2, 2f, 150f, 16);
                g = nextGap(g);
                implode(40f, g, 112f, 36, 4);
                aimBurst(43f, 6, 0.35f, 1.1f, 0, spd + 25f);
                break;
            }
            default: {  // INFERNO: everything, faster, no breathing room, two heals
                // act I: walls + volleys + fake pause
                rain(1.5f, 4, 1f, spd, true);
                aimBurst(2f, aimN, 0.25f, 1.25f, 0, 260f);
                aimBurst(6.5f, aimN, 0.25f, 1.25f, 1, 260f);
                holdWave(8f, 6, 160f, 2f, 1.5f);
                bombSet(9f, 3, 1.5f, 150f, 16);
                ev(14f, K_PICKUP, 150f, 40f);
                // act II: rings, then the lattice
                float g = rng.nextFloat() * 360f;
                implode(16.5f, g, 115f, 40, 4);
                g = nextGap(g);
                implode(20.5f, g, 115f, 40, 4);
                lanes(26.5f, true, 2f, false);
                lanes(29f, false, 1.5f, false);
                lanes(31f, true, 1.5f, false);
                lanes(33f, false, 1.5f, false);
                // act III: double spin
                spinCross(35f, 1.5f, 6f, spin);
                aimBurst(37f, aimN, 0.25f, 1.25f, 3, 260f);
                aimBurst(40f, aimN, 0.25f, 1.25f, 2, 260f);
                bombSet(42f, 4, 2f, 150f, 18);
                ev(47f, K_PICKUP, 262f, 38f);
                // act IV: stream, decoys, rain curtain, freeze, closing bombs
                weave(48f, 14, 0.5f, 250f, rng.nextFloat() * MathUtils.PI2);
                aimBurst(50f, aimN, 0.25f, 1.25f, 1, 260f);
                lanes(54f, true, 2.5f, true);
                rain(54.5f, 5, 1f, spd, false);
                lanes(55.5f, false, 1.5f, false);
                lanes(58f, false, 1.5f, false);
                ev(60f, K_FREEZE, B(1.5f));
                bombSet(61f, 3, 2f, 150f, 20);
                aimBurst(62f, aimN, 0.25f, 1.25f, 0, 260f);
                lanes(63.5f, false, 1.5f, false);
                break;
            }
        }
        sortEvents();
    }

    // Prevent phase 2 from falling back to phase 1.

    // Spiral outward.
    private void spiral(float b0, int steps, float stepBeats, float spd, int arms, float turn) {
        float cx = L / 2f, cy = L / 2f;
        for (int s = 0; s < steps; s++) {
            float base = s * turn;
            for (int a = 0; a < arms; a++) {
                float ang = base + a * (360f / arms);
                float rad = ang * MathUtils.degreesToRadians;
                ev(b0 + s * stepBeats, K_ORB, cx + MathUtils.cos(rad) * 16f,
                    cy + MathUtils.sin(rad) * 16f, ang, spd, 6.5f, (s + a) % 3 == 0 ? 2 : 1);
            }
        }
    }

    // Expand the bloom outward from a single point.
    private void bloom(float b, float x, float y, int count, float spd, float phase) {
        for (int i = 0; i < count; i++) {
            float ang = phase + i * (360f / count);
            float rad = ang * MathUtils.degreesToRadians;
            ev(b, K_ORB, x + MathUtils.cos(rad) * 14f, y + MathUtils.sin(rad) * 14f,
                ang, spd, 6f, i % 2 == 0 ? 3 : 1);
        }
    }

    // pincer: dalawang pader, magkaibang butas
    private void pincer(float b, float spd, boolean horizontal) {
        int gapA = 2 + rng.nextInt(10), gapB = 2 + rng.nextInt(10);
        for (int c = 0; c < 14; c++) {
            float p = 10.7f + c * 21.4f;
            if (c != gapA) {
                if (horizontal) ev(b, K_ORB, -70f, p, 0f, spd, 7f, 0);
                else ev(b, K_ORB, p, -70f, 90f, spd, 7f, 0);
            }
            if (c != gapB) {
                if (horizontal) ev(b, K_ORB, L + 70f, p, 180f, spd, 7f, 2);
                else ev(b, K_ORB, p, L + 70f, -90f, spd, 7f, 2);
            }
        }
    }

    // Create a zipper pattern by alternating gaps on each row.
    private void zipper(float b0, int n, float stepBeats, float spd, int gap) {
        float step = Math.max(stepBeats, 0.12f / beat);
        int maxShift = maxShiftCols(step, spd);
        int g = MathUtils.clamp(gap, 1, 12);
        for (int i = 0; i < n; i++) {
            int requestedShift = (i & 1) == 0 ? 3 : -2;
            int shift = MathUtils.clamp(requestedShift, -maxShift, maxShift);
            g = MathUtils.clamp(g + shift, 1, 12);
            for (int c = 0; c < 14; c++) {
                if (c == g || c == g + 1) continue;
                ev(b0 + i * step, K_ORB, 10.7f + c * 21.4f, L + 120f, -90f, spd, 7f,
                    (c + i) % 2 == 0 ? 1 : 0);
            }
        }
    }

    // Rotate the ring of lights.
    private void kaleido(float b, float warnBeats, float durBeats, float spin, int arms) {
        float warn = Math.max(B(warnBeats), MIN_BEAM_WARN);
        float lead = (warn - B(warnBeats)) / beat;
        float over = Math.abs(spin) / KALEIDO_MAX_SPIN;
        float armScale = Math.max(1f, arms / 4f);
        float spinSpeed = Math.min(KALEIDO_MAX_SPIN,
            Math.abs(spin) * Math.max(1f, armScale + (over > 1.6f ? 0.5f : 0f)));
        spin = Math.signum(spin) * spinSpeed;
        ev(b - lead, K_BEAM, L / 2f, L / 2f, 0f, PROP_BEAM_WIDTH, warn, B(durBeats),
            spin, 0f, 4f, 1f);
    }

    // Fire from alternating sides.
    private void crossfire(float b0, int n, float stepBeats, float spd) {
        for (int i = 0; i < n; i++) {
            float u = 0.15f + rng.nextFloat() * 0.7f;
            float x, y;
            switch (i % 4) {
                case 0: x = -60f; y = u * L; break;
                case 1: x = L + 60f; y = u * L; break;
                case 2: x = u * L; y = -60f; break;
                default: x = u * L; y = L + 60f; break;
            }
            ev(b0 + i * stepBeats, K_AIM, x, y, spd, 6.5f, B(1.25f), (i % 2 == 0) ? 1 : 4);
        }
    }

    private void buildSeqTwo(int idx) {
        int d = seqDiff[idx];
        float spd = 190f + 11f * d;
        float spin = ((roundNo & 1) == 0 ? 1f : -1f) * (65f + 9f * d);
        lastGap = 7;

        switch (idx) {
            case 0: {   // MAYDAY: one heavy hit per beat, followed by the guitar cue.
                for (int i = 0; i < 12; i++) {
                    bombAt(i * 1.5f, 1.1f, 55f + (i * 71f) % 190f, 55f + (i * 47f) % 190f,
                        spd + 5f, 10);
                }
                aimBurst(1f, 4, 1f, 1.2f, 0, spd);
                aimBurst(6f, 4, 1f, 1.2f, 2, spd);
                ev(10f, K_PICKUP, 150f, 40f);
                zipper(13f, 8, 0.5f, spd + 12f, 4);
                kaleido(15f, 1.25f, 5f, spin, 6);
                crossfire(17f, 8, 0.75f, spd + 22f);
                pincer(21f, spd + 18f, true);
                spiral(23f, 12, 0.5f, spd + 8f, 3, 20f);
                bloom(25f, L / 2f, L / 2f, 22, 150f, 0f);
                ev(27f, K_PICKUP, 262f, 38f);
                kaleido(28f, 1.25f, 5f, -spin, 8);
                zipper(30f, 8, 0.45f, spd + 26f, 8);
                crossfire(32f, 10, 0.5f, spd + 30f);
                implode(35f, rng.nextFloat() * 360f, 118f, 36, 4);
                pincer(37f, spd + 32f, false);
                bloom(39f, 90f, 210f, 24, 165f, 14f);
                spiral(41f, 10, 0.4f, spd + 16f, 4, -24f);
                crossfire(43f, 8, 0.3f, spd + 36f);
                ev(44f, K_FREEZE, B(1f));
                break;
            }
            case 1: {   // RUPTURE: pader na palapit sa dalawang gilid
                kaleido(0f, 1.25f, 5f, spin, 6);
                pincer(2f, spd + 10f, true);
                spiral(5f, 14, 0.5f, spd + 5f, 4, -20f);
                crossfire(9f, 10, 0.5f, spd + 24f);
                zipper(11f, 8, 0.5f, spd + 20f, 3);
                bloom(14f, L / 2f, L / 2f, 26, 155f, 0f);
                ev(16f, K_PICKUP, 38f, 38f);
                kaleido(17f, 1.25f, 5f, -spin, 8);
                pincer(19f, spd + 15f, false);
                spiral(22f, 12, 0.5f, spd + 12f, 3, 22f);
                crossfire(25f, 10, 0.5f, spd + 28f);
                zipper(27f, 8, 0.45f, spd + 24f, 9);
                implode(30f, rng.nextFloat() * 360f, 120f, 40, 4);
                bloom(33f, 90f, 210f, 24, 165f, 18f);
                pincer(35f, spd + 24f, true);
                crossfire(37f, 12, 0.35f, spd + 32f);
                ev(39f, K_PICKUP, 262f, 38f);
                spiral(39f, 12, 0.5f, spd + 18f, 4, -26f);
                ev(41f, K_FREEZE, B(1f));
                break;
            }
            case 2: {   // STATIC: 1:36, bone lane
                spiral(0f, 16, 0.5f, spd + 6f, 4, 24f);
                kaleido(3f, 1f, 5f, spin * 1.2f, 8);
                zipper(5f, 8, 0.5f, spd + 26f, 6);
                crossfire(7f, 10, 0.5f, spd + 30f);
                bloom(9f, L / 2f, L / 2f, 28, 160f, 0f);
                pincer(11f, spd + 26f, true);
                ev(13f, K_PICKUP, 150f, 40f);
                kaleido(14f, 1f, 5f, -spin * 1.4f, 8);
                spiral(16f, 14, 0.4f, spd + 14f, 3, -28f);
                crossfire(19f, 12, 0.4f, spd + 34f);
                implode(22f, rng.nextFloat() * 360f, 122f, 40, 4);
                zipper(25f, 8, 0.4f, spd + 32f, 4);
                bloom(27f, 90f, 210f, 26, 170f, 20f);
                ev(29f, K_FREEZE, B(1.2f));
                // 1:36 remix: projectiles lead into the bone-lane replacement
                crossfire(31.5f, 6, 0.5f, spd + 24f);
                boneLane(35.5f, 46.4f);
                ev(46.1f, K_PICKUP, 150f, 40f);
                break;
            }
            case 3: {   // SIGNAL: lanes, fakes, rings hanggang 2:14
                lanes(0f, true, 1.5f, false);
                kaleido(2f, 1.25f, 5f, spin, 7);
                spiral(4f, 14, 0.5f, spd + 8f, 4, 22f);
                zipper(7f, 8, 0.5f, spd + 22f, 5);
                ev(9f, K_PICKUP, 262f, 38f);
                crossfire(10f, 10, 0.5f, spd + 26f);
                bloom(12f, L / 2f, L / 2f, 26, 150f, 0f);
                pincer(14f, spd + 20f, false);
                lanes(16f, false, 1.5f, true);
                implode(18f, rng.nextFloat() * 360f, 120f, 40, 4);
                kaleido(20f, 1f, 5f, -spin, 8);
                spiral(22f, 12, 0.4f, spd + 16f, 3, -26f);
                ev(24f, K_FREEZE, B(1f));
                crossfire(25f, 10, 0.35f, spd + 30f);
                zipper(27f, 8, 0.4f, spd + 28f, 7);
                bloom(29f, 90f, 210f, 24, 165f, 16f);
                pincer(31f, spd + 26f, true);
                ev(33f, K_PICKUP, 38f, 38f);
                lanes(34f, true, 1.2f, false);
                crossfire(35f, 12, 0.3f, spd + 36f);
                spiral(37f, 12, 0.3f, spd + 22f, 4, 30f);
                kaleido(39f, 0.75f, 4f, spin * 1.5f, 8);
                bloom(41f, L / 2f, L / 2f, 26, 175f, 0f);
                break;
            }
            default: {  // SIGAW: the last scream, with one held breath before the end
                spiral(0f, 18, 0.5f, spd + 10f, 4, 26f);
                kaleido(3f, 1f, 5f, spin * 1.3f, 8);
                pincer(5f, spd + 28f, true);
                crossfire(7f, 12, 0.5f, spd + 34f);
                zipper(9f, 8, 0.4f, spd + 30f, 4);
                bloom(11f, L / 2f, L / 2f, 30, 170f, 0f);
                ev(13f, K_PICKUP, 150f, 40f);
                implode(15f, rng.nextFloat() * 360f, 125f, 42, 4);
                kaleido(18f, 0.75f, 4f, -spin * 1.6f, 10);
                spiral(20f, 12, 0.4f, spd + 20f, 3, -30f);
                ev(23f, K_FREEZE, B(1.2f));
                crossfire(24f, 10, 0.35f, spd + 38f);
                bloom(26f, 90f, 210f, 26, 175f, 20f);
                zipper(28f, 8, 0.35f, spd + 36f, 9);
                pincer(30f, spd + 34f, false);
                ev(32f, K_PICKUP, 262f, 38f);
                crossfire(33f, 12, 0.3f, spd + 42f);
                kaleido(35f, 0.75f, 4f, spin * 1.8f, 10);
                spiral(36f, 14, 0.35f, spd + 26f, 4, 34f);
                bloom(38f, L / 2f, L / 2f, 32, 185f, 0f);
                implode(40f, rng.nextFloat() * 360f, 128f, 44, 4);
                pincer(42f, spd + 38f, true);
                zipper(44f, 8, 0.3f, spd + 40f, 6);
                crossfire(46f, 14, 0.25f, spd + 46f);
                ev(48f, K_PICKUP, 38f, 262f);
                kaleido(49f, 0.5f, 4f, -spin * 2f, 10);
                spiral(50f, 12, 0.25f, spd + 30f, 5, -36f);
                bloom(52f, L / 2f, L / 2f, 34, 190f, 0f);
                crossfire(53f, 6, 0.25f, spd + 50f);
                break;
            }
        }
    }

    // screen effects

    private void clearFx() {
        trauma = fxTilt = fxTiltV = fxZoom = fxZoomV = fxPanX = fxPanY = fxPanVX = fxPanVY = 0f;
        flashV = glitchT = tension = tensF = spinLean = spinLeanSm = holdTilt = 0f;
        focusSm = impactT = impactP = focusBurst = 0f;
        squeeze = 0f;
        wallIdx = -1;
        tpX = tpY = tpR = tpTX = tpTY = tpTR = tpW = tpStreakT = tpFlash = surgeF = 0f;
        camX = camY = camVX = camVY = ghostT = 0f;
        tpFired = -1;
        lastHalf = -1;
        menuIdx = -1;
        pickKind = -1;
        pickT = -1f;
        pickDone = false;
        outX = outY = outRot = 0f;
        outScale = 1f;
        spinAng = 0f;
        blindF = 0f;
        sonarT = -1f;
        blindWas = false;
        blindEdge = 0;
        pingPending = false;
        lastPingBeat = -1;
        for (int i = 0; i < CRN; i++) cLife[i] = 0f;
        for (int i = 0; i < SN; i++) shLife[i] = 0f;
        cueIdx = 0;
        lastCueT = -1f;
        monochromeCue = false;
        luna.reset();
    }

    private float songTime() {
        float s = visT % songLen;
        return s < 0f ? s + songLen : s;
    }

    private static float table(float[] t, float x) {
        return BattleChart.table(t, x);
    }

    private float cueTime(int i) { return BattleChart.cueTime(offset, beat, cues, i); }

    private int firstCueAfter(float st) {
        int n = cues.length / 3;
        for (int i = 0; i < n; i++) if (cueTime(i) > st) return i;
        return n;
    }

    private boolean cueNear(float st) {
        int n = cues.length / 3;
        for (int i = 0; i < n; i++) {
            if (Math.abs(cueTime(i) - st) < 0.3f && cues[i * 3 + 1] >= 0.7f) return true;
        }
        return false;
    }

    private float noise(float seed, float t) {
        return (MathUtils.sin(t * 43.7f + seed * 12.9f)
            + 0.7f * MathUtils.sin(t * 71.3f + seed * 78.2f + 1.7f)
            + 0.5f * MathUtils.sin(t * 113.1f + seed * 37.7f + 4.2f)) / 2.2f;
    }

    private float hash(int n) {
        n = (n << 13) ^ n;
        n = (n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff;
        return n / 2147483647f;
    }

    private void addTrauma(float amount) { trauma = Math.min(1.4f, trauma + amount * TRAUMA_GAIN); }

    private void panKick(float amount) {
        float a = rng.nextFloat() * MathUtils.PI2;
        fxPanVX += MathUtils.cos(a) * amount * PAN_GAIN;
        fxPanVY += MathUtils.sin(a) * amount * 0.7f * PAN_GAIN;
    }

    private void newTilt(float degrees) {
        tiltSign = -tiltSign;
        holdTilt = tiltSign * degrees;
        fxTiltV += tiltSign * degrees * 16f;
    }

    private boolean fxOn() { return fxLive && fxMode != FX_OFF; }

    // teleport set-piece + menu pick

    private float tpTime(int i) { return offset + tpBeats[i] * beat - TP_NUDGE; }

    // Return the largest scale that fits on screen at the current tilt.
    private float fitScale(float rotDeg, float panX, float panY) {
        return BattleChart.fitScale(aw, ah, ax + tpX + aw / 2f + panX, ay + tpY + ah / 2f + panY,
            rotDeg, scrX, scrY, scrW, scrH, FIT_MARGIN);
    }

    // f sa -1..1 ng libreng space
    private float roomFit(float f, float half, float c0, float scrHalf) {
        return BattleChart.roomFit(f, half, c0, scrHalf, FIT_MARGIN);
    }

    private static final float TP_FOLLOW = 0.8f;   // camera ends up this far toward the arena

    // Return the arena's impact point for blast i.
    private void station(int i) {
        float[] st = TP_ST[i];
        float sinr = MathUtils.sinDeg(Math.abs(st[2])), cosr = MathUtils.cosDeg(st[2]);
        float hw = ((aw / 2f) * cosr + (ah / 2f) * sinr) * 1.08f;
        float hh = ((aw / 2f) * sinr + (ah / 2f) * cosr) * 1.08f;
        float sx = safeSet ? safeX : scrX + scrW * 0.12f;
        float sy = safeSet ? safeY : scrY + scrH * 0.14f;
        float sw = safeSet ? safeW : scrW * 0.76f;
        float sh2 = safeSet ? safeH : scrH * 0.72f;
        float lox = sx + hw, hix = sx + sw - hw, loy = sy + hh, hiy = sy + sh2 - hh;
        float mx = (lox + hix) / 2f, my = (loy + hiy) / 2f;
        float rx = Math.max(0f, (hix - lox) / 2f), ry = Math.max(0f, (hiy - loy) / 2f);
        tpTX = mx + st[0] * rx - (ax + aw / 2f);
        tpTY = my + st[1] * ry - (ay + ah / 2f);
        tpTR = st[2];
    }

    private void tickTeleport(float d, float st) {
        if (tpBeats.length == 0) {
            tpTX = tpTY = tpTR = 0f;
            float e = 1f - (float) Math.exp(-5.5f * d);
            tpX += (0f - tpX) * e;
            tpY += (0f - tpY) * e;
            tpR += (0f - tpR) * e;
            float snap = Math.round(spinAng / 90f) * 90f;
            spinAng += (snap - spinAng) * (1f - (float) Math.exp(-14f * d));
            if (Math.abs(snap - spinAng) < 0.3f) spinAng = 0f;
            camVX += (-62f * camX - 8.5f * camVX) * d;
            camVY += (-62f * camY - 8.5f * camVY) * d;
            camX += camVX * d;
            camY += camVY * d;
            tpW += (0f - tpW) * Math.min(1f, d * 2.5f);
            tpStreakT = Math.max(0f, tpStreakT - d);
            tpFlash = Math.max(0f, tpFlash - d * 9f);
            ghostT = Math.max(0f, ghostT - d);
            return;
        }
        int last = tpBeats.length - 1;
        float tStart = tpTime(0) - TP_LEAD * beat;
        float tEnd = tpTime(last) + TP_HOLD * beat;
        boolean inSeq = state == ST_LIVE && seqIdx == 2;
        boolean win = fxOn() && inSeq && st >= tStart && st < tEnd;
        surgeF = (inSeq && st >= tpTime(last) && st < offset + seq[2][1] * beat) ? 1f : 0f;
        if (st < tStart) tpFired = -1;

        if (fxOn() && inSeq && tpFired == last && st >= tEnd && st < tEnd + 0.3f) {
            tpFired = tpBeats.length;                  // released: glide home and keep the energy UP
            fxSlam(1f);
            fxImpact(1f);
            tpFlash = 1f;
        }

        if (win) {
            if (st < tpTime(0)) {                       // pre-lean: the camera starts to tip
                float u = MathUtils.clamp(1f - (tpTime(0) - st) / (TP_LEAD * beat), 0f, 1f);
                tpTX = tpTY = 0f;
                tpTR = TP_ST[0][2] * 0.4f * u;
            }
            while (tpFired + 1 < tpBeats.length && st >= tpTime(tpFired + 1)) {
                int i = ++tpFired;
                if (st - tpTime(i) < 0.25f) fireTeleport(i);
            }
        } else {
            tpTX = tpTY = tpTR = 0f;
        }

        boolean held = win && tpFired >= 0;
        if (held) {
            tpX = tpTX;                                 // teleport: no travel time
            tpY = tpTY;
        } else {
            float ae = 1f - (float) Math.exp(-5.5f * d);
            tpX += (tpTX - tpX) * ae;
            tpY += (tpTY - tpY) * ae;
        }
        tpR += (tpTR - tpR) * (1f - (float) Math.exp(-(held ? 14f : 5.5f) * d));

        // Add slight overshoot to make the chase movement feel less mechanical.
        camVX += (-62f * (camX - tpX * TP_FOLLOW) - 8.5f * camVX) * d;
        camVY += (-62f * (camY - tpY * TP_FOLLOW) - 8.5f * camVY) * d;
        camX += camVX * d;
        camY += camVY * d;

        tpW += ((win ? 1f : 0f) - tpW) * Math.min(1f, d * (win ? 6f : 2.5f));
        tpStreakT = Math.max(0f, tpStreakT - d);
        tpFlash = Math.max(0f, tpFlash - d * 9f);
        ghostT = Math.max(0f, ghostT - d);
    }

    private void fireTeleport(int i) {
        float ox = tpX, oy = tpY;
        station(i);
        ghX0 = ox;
        ghY0 = oy;
        ghX1 = tpTX;
        ghY1 = tpTY;
        ghostT = 0.4f;
        float dx = tpTX - ox, dy = tpTY - oy;
        tpX = tpTX;                                     // the arena is already there
        tpY = tpTY;
        camVX += dx * TP_FOLLOW * 3f;                   // camera lurches after it
        camVY += dy * TP_FOLLOW * 3f;
        tpStreakAng = MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees;
        tpStreakT = 0.28f;
        tpFlash = 1f;
        fxTiltV += (dx > 0f ? -1f : 1f) * 150f;
        float p = (i == tpBeats.length - 1) ? 1f : 0.7f + 0.1f * i;
        addTrauma(0.35f * p);
        fxZoom += 0.07f * p;
        flashV = Math.max(flashV, 0.4f * p);
        glitchT = Math.max(glitchT, 0.12f);
        impactT = IMPACT_TIME * 0.7f;
        impactP = 0.8f * p;
        addRing(L / 2f, L / 2f, 10f, 460f, 0.55f, (i & 1) == 0 ? 1 : 3, 0.9f, false);
        sparks(hx, hy, 30, 240f, 0.5f, 3f, 0.95f, 0.9f, 0.82f);
        shatterBox(14 + 6 * i, p);
    }

    private void tickMenuPick() {
        if (pickT >= 0f && !pickDone && visT >= pickT) {
            pickDone = true;
            fxPick(pickKind);
        }
    }

    // Apply the impact animation after the player selects an action.
    private void fxPick(int kind) {
        sparks(hx, hy, 22, 170f, 0.5f, 3f, 0.95f, 0.9f, 0.82f);
        if (kind == 0) {                                // ATTACK: red slap out of the heart
            addRing(hx, hy, 4f, 220f, 0.45f, 1, 0.9f, false);
        } else if (kind == 1) {                         // DEFEND: the box draws in
            addRing(L / 2f, L / 2f, 300f, 20f, 0.5f, 3, 0.8f, false);
        } else {                                        // REASON: violet ripples
            addRing(hx, hy, 4f, 180f, 0.6f, 4, 0.8f, false);
            addRing(hx, hy, 4f, 120f, 0.45f, 4, 0.6f, false);
        }
        if (!fxOn()) return;
        if (kind == 0) {
            addTrauma(0.3f);
            fxZoom += 0.06f;
            flashV = Math.max(flashV, 0.35f);
            fxTiltV += 60f;
        } else if (kind == 1) {
            newTilt(3f);
            fxZoom += 0.03f;
            flashV = Math.max(flashV, 0.15f);
        } else {
            glitchT = Math.max(glitchT, 0.3f);
            flashV = Math.max(flashV, 0.2f);
            fxTiltV -= 50f;
        }
    }

    private void tickFx(float d) {
        float st = songTime();
        float target = table(sect, st);
        secLevel += (target - secLevel) * Math.min(1f, d * (target > secLevel ? 14f : 3f));

        // Animate the phase 2 walls with a breathing motion.
        float sq = 0f;
        int wallNow = -1;
        if (phaseTwo) {
            for (int i = 0; i < P2_WALL.length; i += 3) {
                float a = P2_WALL[i], b = P2_WALL[i + 1], dep = P2_WALL[i + 2];
                if (st >= a && st < b) {
                    float edge = Math.min((st - a) / 0.9f, (b - st) / 0.9f);
                    sq = Math.max(sq, dep * MathUtils.clamp(edge, 0f, 1f));
                    wallNow = i / 3;
                }
            }
        }
        if (wallNow >= 0 && wallNow != wallIdx) {
            wallIdx = wallNow;
            addTrauma(0.55f);
            fxZoom += 0.07f;
            flashV = Math.max(flashV, 0.3f);
            glitchT = Math.max(glitchT, 0.22f);
            shatterBox(26, 0.9f);
            addRing(L / 2f, L / 2f, 214f, 22f, 0.5f, 3, 0.7f, false);
            for (int s = 0; s < 4; s++) {
                float ang = s * 90f;
                sparks(L / 2f + MathUtils.cosDeg(ang) * 140f, L / 2f + MathUtils.sinDeg(ang) * 140f,
                    10, 190f, 0.45f, 2.6f, 0.95f, 0.93f, 1f);
            }
        } else if (wallNow < 0) {
            wallIdx = -1;
        }
        squeeze += (sq - squeeze) * Math.min(1f, d * (sq > squeeze ? 4.5f : 6f));

        boolean blind = phaseTwo && st >= P2_BLIND[0] && st < P2_BLIND[1]
            && (state == ST_LIVE || state == ST_PRE || state == ST_OUT);
        if (blind != blindWas) {
            blindWas = blind;
            blindEdge = blind ? 1 : -1;
        }
        blindF += ((blind ? 1f : 0f) - blindF) * Math.min(1f, d * (blind ? 6f : 9f));
        int pingBeat = (int) Math.floor((visT - offset) / beat);
        if (blindF > 0.05f && pingBeat != lastPingBeat && (pingBeat & 1) == 0) {
            sonarT = 0f;
            pingPending = true;
        }
        lastPingBeat = pingBeat;
        if (sonarT >= 0f) {
            sonarT += d;
            if (sonarT > SONAR_LEN) sonarT = -1f;
        }

        float tn = 0f;
        for (int i = 0; i < tens.length; i += 2) {
            if (st >= tens[i] && st < tens[i + 1]) {
                float u = (st - tens[i]) / (tens[i + 1] - tens[i]);
                tn = u * u;
            }
        }
        tensF += ((freeze > 0f ? 1f : 0f) - tensF) * Math.min(1f, d * 8f);
        tn = Math.max(tn, tensF * 0.8f);
        tn = Math.max(tn, menuPressure() * 0.85f);
        tension = tn > tension ? tension + (tn - tension) * Math.min(1f, d * 10f) : tn;

        // heart focus: dive sa puso
        float focusTarget = 0f;
        if (fxLive) {
            if (state == ST_OPENING && openingStill) {
                float u = MathUtils.clamp((visT - drainTime) / (dropTime - drainTime), 0f, 1f);
                float dive = 1f - (1f - u) * (1f - u) * (1f - u);
                focusTarget = Math.max(tension, dive);
            } else if (state == ST_PRE && seqIdx >= 1) {
                float left = seqStartT - visT;
                float u = MathUtils.clamp(1f - left / (5f * beat), 0f, 1f);
                focusTarget = u * u;
            }
            focusTarget = Math.max(focusTarget, tensF);
            if (pickT >= 0f) focusTarget = Math.max(focusTarget, menuPressure());
            focusBurst = Math.max(0f, focusBurst - d * 2.4f);
            focusTarget = Math.max(focusTarget, focusBurst);
        }
        focusSm += (focusTarget - focusSm) * Math.min(1f, d * (focusTarget > focusSm ? 6f : 22f));

        impactT = Math.max(0f, impactT - d);
        fxBlend += ((fxLive ? 1f : 0f) - fxBlend) * Math.min(1f, d * (fxLive ? 8f : 3.5f));

        int nCues = cues.length / 3;
        if (st < lastCueT - 0.4f) {
            cueIdx = firstCueAfter(st);
        } else {
            while (cueIdx < nCues && cueTime(cueIdx) <= st) {
                if (st - cueTime(cueIdx) < 0.25f) fireCue(cueIdx);
                cueIdx++;
            }
        }
        lastCueT = st;
        tickTeleport(d, st);
        tickMenuPick();

        // Add a slight camera rock on each downbeat.
        int barIdx = (int) Math.floor((visT - offset) / (beat * 4f));
        if (barIdx != lastBar) {
            if (lastBar >= 0 && state == ST_LIVE && fxOn()) barFx();
            lastBar = barIdx;
        }

        int half = (int) Math.floor((visT - offset) / (beat * 0.5f));
        if (half != lastHalf) {
            if (lastHalf >= 0 && surgeF > 0.5f && state == ST_LIVE && fxOn()) {
                fxZoom += 0.018f;
                addTrauma(0.05f);
                barFlip = -barFlip;
                fxTiltV += barFlip * 55f;
            }
            lastHalf = half;
        }

        if (!fxLive) {
            holdTilt = spinLean = spinLeanSm = 0f;
        }

        if (state != ST_LIVE && state != ST_OPENING) spinLean = 0f;
        spinLeanSm += (spinLean - spinLeanSm) * Math.min(1f, d * 4f);
        holdTilt *= Math.max(0f, 1f - 0.5f * d);
        float hold = fxLive && secLevel >= 0.15f ? holdTilt : 0f;
        float side = (roundNo & 1) == 0 ? 1f : -1f;
        float lean = fxLive ? (tension * 8f + focusSm * 9f) * side : 0f;
        float sway = fxLive ? MathUtils.sin((visT - offset) / beat * MathUtils.PI / 4f)
            * (5f + 4f * surgeF) * secLevel : 0f;
        float steer = (fxLive && (state == ST_LIVE || state == ST_OPENING))
            ? -((hx - L / 2f) / (L / 2f)) * 5f * secLevel : 0f;
        float calm = 1f - 0.85f * tpW;
        float tiltTarget = MathUtils.clamp((hold + spinLeanSm + lean + sway + steer) * calm, -TILT_MAX, TILT_MAX);

        fxTiltV += (-90f * (fxTilt - tiltTarget) - 10f * fxTiltV) * d;
        fxTilt = MathUtils.clamp(fxTilt + fxTiltV * d, -TILT_LIMIT, TILT_LIMIT);
        fxZoomV += (-70f * fxZoom - 11f * fxZoomV) * d;
        fxZoom += fxZoomV * d;
        fxPanVX += (-120f * fxPanX - 12f * fxPanVX) * d;
        fxPanVY += (-120f * fxPanY - 12f * fxPanVY) * d;
        fxPanX += fxPanVX * d;
        fxPanY += fxPanVY * d;
        trauma = Math.max(0f, trauma - d * (1.1f + 0.5f * (1f - secLevel)));
        flashV = Math.max(0f, flashV - d * 3.2f);
        glitchT = Math.max(0f, glitchT - d);

        float fs = fxMode == FX_FULL ? 1f : fxMode == FX_HALF ? 0.5f : 0f;
        float tr = Math.min(1f, trauma);
        float sh = Math.min(1f, tr * tr + (fxLive ? tension * tension * 0.12f : 0f));
        outX = fs * (sh * FX_SHAKE_X * noise(1f, animT) + fxPanX - camX);
        outY = fs * (sh * FX_SHAKE_Y * noise(2f, animT) + fxPanY - camY);
        outRot = fs * (fxTilt + tpR + sh * FX_SHAKE_ROT * noise(3f, animT));
        // Let the arena pass through the frame during tilt to emphasize the lunge.
        float want = 1f + fs * Math.max(0f, fxZoom
            + (fxLive ? tension * 0.05f + 0.03f * kickEnv * secLevel : 0f)
            + (Math.abs(fxTilt) + Math.abs(tpR)) * 0.004f + 0.03f * tpW);
        outScale = fs == 0f ? 1f : want;
        if (phaseFour) luna.tick(d, visT, secLevel, tension, kickEnv, offset, beat);
        else luna.idle();

        for (int i = 0; i < CRN; i++) if (cLife[i] > 0f) {
            cAge[i] += d;
            if (cAge[i] >= cLife[i]) cLife[i] = 0f;
        }
        for (int i = 0; i < SN; i++) if (shLife[i] > 0f) {
            shLife[i] -= d;
            shVY[i] -= 760f * d;
            shX[i] += shVX[i] * d;
            shY[i] += shVY[i] * d;
            shR[i] += shRV[i] * d;
        }
    }

    private void kickFx() {
        if (!fxOn() || (state == ST_OPENING && openingStill)) return;
        float lv = secLevel;
        addTrauma(0.03f + 0.10f * lv * lv);
        fxZoom += 0.005f + 0.026f * lv;
        fxPanVY += (30f + 160f * lv) * 0.5f;
    }

    private void barFx() {
        float lv = secLevel;
        fxZoom += 0.005f + 0.02f * lv;
        barFlip = -barFlip;
        fxTiltV += barFlip * (20f + 70f * lv);
        if (seqIdx >= 3) addTrauma(0.06f * lv);
    }

    private void fireCue(int i) {
        if (phaseFour) {
            luna.cue(cues[i * 3 + 1], (int) cues[i * 3 + 2]);
            return;
        }
        if (!fxOn()) return;
        float p = cues[i * 3 + 1];
        int kind = (int) cues[i * 3 + 2];
        if (kind == 3) {
            monochromeCue = true;
            addTrauma(0.12f * p);
            glitchT = Math.max(glitchT, 0.10f * p);
        } else if (kind == 2) {
            if (state != ST_OPENING) fxMega(p);
        } else if (kind == 1) {
            fxSlam(p);
        } else {
            addTrauma(0.40f * p);
            fxZoom += 0.04f * p;
            panKick(300f * p);
            fxTiltV += (rng.nextBoolean() ? 1f : -1f) * 70f * p;
            glitchT = Math.max(glitchT, 0.06f);
            shatterBox(4, p);
            if (p >= 0.7f) miniImpact(0.6f * p);
        }
    }

    // Trigger the impact frame when the held breath is released.
    private void fxImpact(float p) {
        if (!fxOn()) return;
        focusSm *= 0.4f;
        impactT = IMPACT_TIME;
        impactP = p;
        flashV = Math.max(flashV, 1f * p);
        glitchT = Math.max(glitchT, 0.22f * p);
        fxZoom += 0.10f * p;
        addRing(hx, hy, 4f, 300f, 0.5f, 3, 0.9f * p, false);
        sparks(hx, hy, 36, 260f, 0.6f, 3.2f, 0.95f, 0.9f, 0.82f);
    }

    private void miniImpact(float p) {
        if (impactT > IMPACT_TIME * 0.5f) return;
        impactT = IMPACT_TIME * 0.55f;
        impactP = p;
    }

    private void fxSeqStart(int idx) {
        if (!fxOn() || idx == 0 || cueNear(songTime())) return;
        fxSlam(0.35f + 0.08f * idx);
        fxImpact(0.5f + 0.1f * idx);
    }

    private void fxMega(float p) {
        if (!fxOn()) return;
        addTrauma(1.3f * p);
        newTilt(18f * p);
        fxZoom += 0.20f * p;
        panKick(800f * p);
        flashV = Math.max(flashV, 0.9f * p);
        glitchT = Math.max(glitchT, 0.4f * p);
        float cx = wx(L / 2f), cy = wy(L / 2f);
        addCrack(cx, cy, p, 5.5f);
        addCrack(cx + (rng.nextFloat() - 0.5f) * scrW * 0.5f, cy + (rng.nextFloat() - 0.5f) * scrH * 0.4f,
            0.8f * p, 4.5f);
        shatterBox(46, p);
        shatterAt(cx, cy, 26, 520f * p, 0);
        debris(34, p);
        addRing(L / 2f, L / 2f, 10f, 520f, 0.9f, 3, 1f, false);
    }

    private void fxSlam(float p) {
        if (!fxOn()) return;
        addTrauma(0.70f * p);
        newTilt(14f * p);
        fxZoom += 0.10f * p;
        panKick(560f * p);
        flashV = Math.max(flashV, 0.35f * p);
        glitchT = Math.max(glitchT, 0.2f * p);
        addCrack(wx(L / 2f) + (rng.nextFloat() - 0.5f) * 220f,
            wy(L / 2f) + (rng.nextFloat() - 0.5f) * 160f, 0.55f * p, 3f);
        shatterBox(18, p);
        debris(12, p);
        addRing(L / 2f, L / 2f, 10f, 420f, 0.6f, 1, 0.8f, false);
        miniImpact(0.6f * p);
    }

    private void fxFakeOut() {
        if (!fxOn()) return;
        addCrack(wx(hx), wy(hy), 1f, 4f);
        addCrack(wx(L / 2f), wy(L / 2f), 0.7f, 3f);
        addTrauma(0.9f);
        fxZoom += 0.12f;
        flashV = Math.max(flashV, 0.7f);
        glitchT = Math.max(glitchT, 0.25f);
        impactT = IMPACT_TIME;
        impactP = 0.9f;
        newTilt(10f);
        shatterBox(26, 0.8f);
    }

    private void fxFreezeStart() {
        if (!fxOn()) return;
        addCrack(wx(hx), wy(hy), 0.9f, 4f);
        addTrauma(0.5f);
        fxZoom += 0.08f;
        flashV = Math.max(flashV, 0.5f);
        glitchT = Math.max(glitchT, 0.15f);
        impactT = IMPACT_TIME * 0.7f;
        impactP = 0.5f;
    }

    private void fxHit() {
        if (!fxOn()) return;
        addTrauma(0.40f);
        fxZoom += 0.06f;
        fxTiltV += (rng.nextBoolean() ? 1f : -1f) * 90f;
        panKick(420f);
        flashV = Math.max(flashV, 0.22f);
        glitchT = Math.max(glitchT, 0.15f);
        shatterAt(wx(hx), wy(hy), 12, 240f, 1);
    }

    private void fxDeath() {
        if (!fxOn()) return;
        addTrauma(1.6f);
        newTilt(15f);
        fxZoom += 0.22f;
        panKick(1200f);
        flashV = 0.85f;
        glitchT = 0.5f;
        addCrack(wx(hx), wy(hy), 1f, 40f);
        addCrack(wx(L / 2f), wy(L / 2f), 0.8f, 40f);
        shatterAt(wx(hx), wy(hy), 40, 420f, 1);
        shatterBox(40, 1f);
        debris(40, 1f);
    }

    private void fxBomb(float lx, float ly) {
        if (!fxOn()) return;
        addTrauma(0.30f);
        fxZoom += 0.03f;
        shatterAt(wx(lx), wy(ly), 12, 260f, 1);
        miniImpact(0.4f);
    }

    private void fxBeam(boolean vertical) {
        if (!fxOn()) return;
        addTrauma(0.35f);
        if (vertical) fxPanVX += (rng.nextBoolean() ? 1f : -1f) * 450f * PAN_GAIN;
        else fxPanVY += (rng.nextBoolean() ? 1f : -1f) * 450f * PAN_GAIN;
        fxTiltV += (rng.nextBoolean() ? 1f : -1f) * 50f;
        glitchT = Math.max(glitchT, 0.08f);
        miniImpact(0.35f);
    }

    private int crackWalk(int base, int n, float x, float y, float angDeg, float len, float w,
                          float dist0, boolean allowFork) {
        float dist = dist0;
        float px0 = x, py0 = y;
        float end = dist0 + len;
        while (dist < end && n < CSEG - 1) {
            float step = 10f + rng.nextFloat() * 22f;
            angDeg += (rng.nextFloat() - 0.5f) * 50f;
            float rad = angDeg * MathUtils.degreesToRadians;
            float nx = px0 + MathUtils.cos(rad) * step, ny = py0 + MathUtils.sin(rad) * step;
            dist += step;
            int i = base + n++;
            cMX[i] = (px0 + nx) / 2f;
            cMY[i] = (py0 + ny) / 2f;
            cL[i] = step;
            cAng[i] = angDeg;
            cD[i] = dist;
            cW[i] = w * (1f - 0.55f * (dist - dist0) / Math.max(1f, len));
            if (allowFork && n < CSEG - 14 && rng.nextFloat() < 0.13f) {
                float side = rng.nextBoolean() ? 1f : -1f;
                n = crackWalk(base, n, nx, ny, angDeg + side * (28f + rng.nextFloat() * 30f),
                    len * 0.32f, w * 0.6f, dist, false);
            }
            px0 = nx;
            py0 = ny;
        }
        return n;
    }

    // Fade the crack effect quickly.
    private void addCrack(float x, float y, float power, float life) {
        int c = crCursor++ % CRN;
        int base = c * CSEG;
        int n = 0;
        int branches = 4 + (int) (power * 6f);
        float reach = 0.30f * Math.max(scrW, scrH) * (0.5f + power);
        float w = 1.6f + 2.2f * power;
        for (int b = 0; b < branches && n < CSEG - 6; b++) {
            float ang = b * 360f / branches + (rng.nextFloat() - 0.5f) * 40f;
            n = crackWalk(base, n, x, y, ang, reach * (0.45f + 0.55f * rng.nextFloat()), w, 0f, true);
        }
        cCount[c] = n;
        cAge[c] = 0f;
        cLife[c] = Math.min(life, 4f) * CRACK_LIFE_SCALE;
        cPow[c] = power;
    }

    private void spawnShard(float x, float y, float vx, float vy, float w, float h, float life, int hue) {
        int j = shCursor++ % SN;
        shX[j] = x;
        shY[j] = y;
        shVX[j] = vx;
        shVY[j] = vy;
        shW[j] = w;
        shH[j] = h;
        shR[j] = rng.nextFloat() * 360f;
        shRV[j] = (rng.nextFloat() - 0.5f) * 900f;
        shLife[j] = life;
        shHue[j] = hue;
    }

    private void shatterAt(float x, float y, int n, float spd, int hue) {
        for (int i = 0; i < n; i++) {
            float a = rng.nextFloat() * MathUtils.PI2;
            float s = spd * (0.3f + rng.nextFloat() * 0.7f);
            spawnShard(x, y, MathUtils.cos(a) * s, MathUtils.sin(a) * s + 60f,
                5f + rng.nextFloat() * 9f, 2f + rng.nextFloat() * 4f,
                0.6f + rng.nextFloat() * 0.6f, rng.nextInt(3) == 0 ? 1 : hue);
        }
    }

    private void shatterBox(int n, float p) {
        float bx = ax + tpX, by = ay + tpY;
        float cx = bx + aw / 2f, cy = by + ah / 2f;
        for (int i = 0; i < n; i++) {
            float x, y;
            int side = rng.nextInt(4);
            float u = rng.nextFloat();
            if (side == 0) { x = bx + u * aw; y = by; }
            else if (side == 1) { x = bx + u * aw; y = by + ah; }
            else if (side == 2) { x = bx; y = by + u * ah; }
            else { x = bx + aw; y = by + u * ah; }
            float dx = x - cx, dy = y - cy;
            float len = Math.max(1f, (float) Math.sqrt(dx * dx + dy * dy));
            float s = (120f + rng.nextFloat() * 380f) * (0.5f + p);
            spawnShard(x, y, dx / len * s + (rng.nextFloat() - 0.5f) * 120f, dy / len * s + 80f,
                6f + rng.nextFloat() * 16f, 2f + rng.nextFloat() * 5f,
                0.8f + rng.nextFloat() * 0.7f, rng.nextInt(5) == 0 ? 1 : 0);
        }
    }

    private void debris(int n, float p) {
        for (int i = 0; i < n; i++) {
            float x = scrX + rng.nextFloat() * scrW;
            float y = scrY + scrH + 10f + rng.nextFloat() * 40f;
            spawnShard(x, y, (rng.nextFloat() - 0.5f) * 90f, -60f - rng.nextFloat() * 240f,
                5f + rng.nextFloat() * 15f * p, 2f + rng.nextFloat() * 5f,
                1f + rng.nextFloat() * 0.7f, rng.nextInt(4) == 0 ? 1 : (rng.nextBoolean() ? 0 : 2));
        }
    }

    // Fade overlay effects independently from the scene.
    public void drawOverlay(SpriteBatch batch, Texture pixel, float vx, float vy, float vw, float vh) {
        drawOverlay(batch, pixel, vx, vy, vw, vh, null);
    }

    public void drawOverlay(SpriteBatch batch, Texture pixel, float vx, float vy, float vw, float vh,
                            Matrix4 worldTransform) {
        px = pixel;
        scrX = vx;
        scrY = vy;
        scrW = vw;
        scrH = vh;
        if (phaseFour) {
            luna.drawOverlay(batch, pixel, vx, vy, vw, vh, wx(hx), wy(hy), k, worldTransform);
            return;
        }
        float fb = fxBlend;
        if (fxMode == FX_OFF || fb < 0.01f) return;
        if (worldTransform != null) overlayTransformBackup.set(batch.getTransformMatrix());

        if (tension > 0.02f || focusSm > 0.02f) {
            normal(batch);
            float bh = Math.max(tension * 0.11f, focusSm * 0.09f) * vh;
            batch.setColor(0f, 0f, 0f, 0.92f * fb);
            batch.draw(pixel, vx, vy, vw, bh);
            batch.draw(pixel, vx, vy + vh - bh, vw, bh);
        }

        additive(batch);
        if (worldTransform != null) batch.setTransformMatrix(worldTransform);
        for (int c = 0; c < CRN; c++) {
            if (cLife[c] <= 0f) continue;
            float age = cAge[c];
            float fade = 1f - MathUtils.clamp((age - cLife[c] * 0.15f) / (cLife[c] * 0.85f), 0f, 1f);
            fade *= fade * fb;
            float reveal = age * 4200f;
            int base = c * CSEG;
            for (int s = 0; s < cCount[c]; s++) {
                int i = base + s;
                if (cD[i] > reveal) continue;
                batch.setColor(0.55f, 0.03f, 0.07f, (0.20f + 0.35f * kickEnv) * fade);
                bar(batch, cMX[i], cMY[i], cL[i] + 2f, cW[i] * 3.4f, cAng[i]);
                batch.setColor(0.97f, 0.94f, 0.88f, 0.85f * fade);
                bar(batch, cMX[i], cMY[i], cL[i] + 1f, cW[i], cAng[i]);
            }
        }
        if (worldTransform != null) batch.setTransformMatrix(overlayTransformBackup);

        // camera whip
        if (tpStreakT > 0f) {
            float u = tpStreakT / 0.28f;
            float rad = tpStreakAng * MathUtils.degreesToRadians;
            float nx = -MathUtils.sin(rad), ny = MathUtils.cos(rad);
            float cx0 = vx + vw / 2f, cy0 = vy + vh / 2f;
            float diag = (float) Math.sqrt(vw * vw + vh * vh);
            int seed = (int) Math.abs(tpStreakAng * 10f) + 3;
            for (int i = 0; i < 22; i++) {
                float o = (i / 21f - 0.5f) * diag * 0.7f;
                float len = diag * (0.25f + 0.5f * hash(seed + i * 7)) * u;
                float th = 1.5f + 5f * hash(seed + i * 13) * u;
                if (i % 4 == 0) batch.setColor(0.8f, 0.05f, 0.1f, 0.55f * u * fb);
                else batch.setColor(0.97f, 0.94f, 0.88f, 0.5f * u * fb);
                bar(batch, cx0 + nx * o, cy0 + ny * o, len, th, tpStreakAng);
            }
        }

        // impact frame
        if (impactT > 0f) {
            float u = impactT / IMPACT_TIME;
            float hxs = wx(hx), hys = wy(hy);
            float pop = Math.max(0f, (u - 0.65f) / 0.35f) * impactP;
            if (pop > 0.01f) {
                batch.setColor(1f, 0.97f, 0.92f, 0.7f * pop * fb);
                batch.draw(pixel, vx, vy, vw, vh);
            }
            if (worldTransform != null) batch.setTransformMatrix(worldTransform);
            int lines = 30;
            int seed = (int) (impactP * 100f) + 7;
            for (int i = 0; i < lines; i++) {
                float ang = i * (360f / lines) + hash(seed + i * 5) * 9f;
                float rad = ang * MathUtils.degreesToRadians;
                float inner = (50f + (1f - u) * 360f) * (0.7f + 0.6f * hash(seed + i * 3));
                float len = (80f + 420f * hash(seed + i * 11)) * u;
                float th = 1.5f + 5f * hash(seed + i * 17) * u;
                if ((i & 3) == 0) batch.setColor(0.8f, 0.05f, 0.1f, 0.75f * u * impactP * fb);
                else batch.setColor(0.97f, 0.94f, 0.88f, 0.8f * u * impactP * fb);
                bar(batch, hxs + MathUtils.cos(rad) * (inner + len / 2f),
                    hys + MathUtils.sin(rad) * (inner + len / 2f), len, th, ang);
            }
            if (worldTransform != null) batch.setTransformMatrix(overlayTransformBackup);
        }

        if (glitchT > 0f) {
            int seed = (int) (animT * 26f);
            float g = Math.min(1f, glitchT / 0.25f);
            int n = 5 + (int) (g * 7f);
            for (int i = 0; i < n; i++) {
                float r1 = hash(seed * 31 + i * 7), r2 = hash(seed * 17 + i * 13 + 5);
                float y = vy + r1 * vh, h = 3f + r2 * r2 * vh * 0.07f * (0.4f + g);
                if ((i & 1) == 0) batch.setColor(0.8f, 0.05f, 0.1f, 0.16f * g * fb);
                else batch.setColor(0.9f, 0.88f, 0.8f, 0.12f * g * fb);
                batch.draw(pixel, vx, y, vw, h);
            }
        }

        if (flashV > 0.01f) {
            batch.setColor(1f, 0.97f, 0.92f, flashV * 0.55f * fb);
            batch.draw(pixel, vx, vy, vw, vh);
        }

        if (tpFlash > 0.01f) {
            batch.setColor(1f, 0.97f, 0.92f, 0.85f * tpFlash * tpFlash * fb);
            batch.draw(pixel, vx, vy, vw, vh);
            if (worldTransform != null) batch.setTransformMatrix(worldTransform);
            batch.setColor(1f, 0.9f, 0.8f, tpFlash * fb);
            disc(batch, glowTex, wx(L / 2f), wy(L / 2f), 330f * k * (1.4f - 0.4f * tpFlash));
            if (worldTransform != null) batch.setTransformMatrix(overlayTransformBackup);
        }

        normal(batch);
        if (worldTransform != null) batch.setTransformMatrix(worldTransform);
        for (int i = 0; i < SN; i++) {
            if (shLife[i] <= 0f) continue;
            float a = Math.min(1f, shLife[i] / 0.3f) * fb;
            float w = shW[i], h = shH[i];
            switch (shHue[i]) {
                case 1: batch.setColor(0.72f, 0.07f, 0.12f, a); break;
                case 2: batch.setColor(0.34f, 0.30f, 0.38f, a); break;
                default: batch.setColor(0.84f, 0.82f, 0.76f, a); break;
            }
            batch.draw(pixel, shX[i] - w / 2f, shY[i] - h / 2f, w / 2f, h / 2f, w, h, 1f, 1f, shR[i],
                0, 0, 1, 1, false, false);
            if (w > 6f && h > 3.4f) {
                batch.setColor(0.02f, 0.02f, 0.03f, a * 0.8f);
                batch.draw(pixel, shX[i] - (w - 2.4f) / 2f, shY[i] - (h - 2.4f) / 2f,
                    (w - 2.4f) / 2f, (h - 2.4f) / 2f, w - 2.4f, h - 2.4f, 1f, 1f,
                    shR[i], 0, 0, 1, 1, false, false);
            }
        }
        if (worldTransform != null) batch.setTransformMatrix(overlayTransformBackup);
        batch.setColor(1f, 1f, 1f, 1f);
    }

    private void drawLunaRegion(SpriteBatch batch, TextureRegion frame, float cx, float cy,
                                float width, float height, float rotation, float alpha) {
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(frame, cx - width / 2f, cy - height / 2f, width / 2f, height / 2f,
            width, height, 1f, 1f, rotation);
    }

    private void drawLunaAttacks(SpriteBatch batch, float alpha) {
        if (!phaseFour) return;
        luna.drawWorld(batch, px, ax + tpX, ay + tpY, k, alpha);
        for (LunaSpear spear : lunaSpears) drawLunaSpear(batch, spear, alpha);
        for (LunaAttack attack : lunaAttacks) {
            float activeAge = attack.age - attack.warn;
            if (activeAge < 0f) {
                float progress = MathUtils.clamp(attack.age / Math.max(0.01f, attack.warn), 0f, 0.999f);
                TextureRegion warning = lunaWarningFrames[(int) (progress * lunaWarningFrames.length)];
                drawLunaRegion(batch, warning, wx(attack.x), wy(attack.y),
                    100f * k, 34f * k, 0f, alpha * 0.7f);
                continue;
            }

            if (attack.kind == K_LUNA_DOLL && activeAge < attack.on
                && lunaDollTex != null && lunaHandLeftTex != null && lunaHandRightTex != null) {
                float cx = wx(attack.x), cy = wy(attack.y);
                float h = attack.size * k;
                float w = h * lunaDollTex.getWidth() / lunaDollTex.getHeight();
                float bottom = cy - h / 2f;
                batch.setColor(1f, 1f, 1f, alpha);
                batch.draw(lunaDollTex, cx - w / 2f, bottom, w, h);
                if (attack.mode == 1) {
                    float handH = h * 0.32f;
                    float leftW = handH * lunaHandLeftTex.getWidth() / lunaHandLeftTex.getHeight();
                    float rightW = handH * lunaHandRightTex.getWidth() / lunaHandRightTex.getHeight();
                    float handY = bottom + h * 0.58f;
                    batch.draw(lunaHandLeftTex, cx - w * 0.28f - leftW / 2f, handY, leftW, handH);
                    batch.draw(lunaHandRightTex, cx + w * 0.28f - rightW / 2f, handY, rightW, handH);
                }
            }
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }

    private void drawLunaSpear(SpriteBatch batch, LunaSpear spear, float alpha) {
        float cos = MathUtils.cosDeg(spear.ang), sin = MathUtils.sinDeg(spear.ang);
        float progress = MathUtils.clamp(spear.age / Math.max(0.01f, spear.warn), 0f, 1f);
        float pullback = spear.fired ? 0f : 14f * (1f - progress) * (1f - progress);
        float tipX = wx(spear.x - cos * pullback), tipY = wy(spear.y - sin * pullback);
        float bodyLength = spear.len * k;
        float live = spear.fired ? 1f : 0.55f;

        if (!spear.fired) {
            float telegraphLength = 520f * k;
            float flicker = 0.7f + 0.3f * (float) Math.sin(animT * 30f);
            batch.setColor(0.5f, 0.85f, 1f,
                (0.08f + 0.42f * progress) * flicker * alpha);
            bar(batch, tipX + cos * telegraphLength / 2f,
                tipY + sin * telegraphLength / 2f, telegraphLength,
                1.4f + 2f * progress, spear.ang);
        }

        float bodyX = tipX - cos * bodyLength / 2f;
        float bodyY = tipY - sin * bodyLength / 2f;
        batch.setColor(0.28f, 0.58f, 1f, 0.38f * live * alpha);
        bar(batch, bodyX, bodyY, bodyLength, 7f * k, spear.ang);
        batch.setColor(0.86f, 0.95f, 1f, live * alpha);
        bar(batch, bodyX, bodyY, bodyLength, 3.2f * k, spear.ang);
        bar(batch, tipX - cos * bodyLength * 0.95f,
            tipY - sin * bodyLength * 0.95f, 11f * k, 2f * k, spear.ang + 90f);
        dia(batch, tipX - cos * 3f * k, tipY - sin * 3f * k, 9f * k, spear.ang);
        batch.setColor(1f, 1f, 1f, 1f);
    }

    // drawing helpers

    private float wx(float lx) { return ax + tpX + lx * k; }

    private float wy(float ly) { return ay + tpY + ly * k; }

    private void additive(SpriteBatch b) { b.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE); }

    private void normal(SpriteBatch b) { b.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA); }

    private void tint(SpriteBatch b, int hue, float a) {
        float[] c = activePalette()[Math.abs(hue) % PAL.length];
        float al = MathUtils.clamp(a, 0f, 1f);
        if (openingMuted) {
            if (phaseFour) b.setColor(0.15f, 0.28f, 0.44f, al);
            else if (phaseThree) b.setColor(0.42f, 0.30f, 0.58f, al);
            else if (phaseTwo) b.setColor(0.28f, 0.12f, 0.36f, al);
            else b.setColor(0.58f, 0.32f, 0.12f, al);
            return;
        }
        if (dropImpact > 0f) {
            float t = MathUtils.clamp(dropImpact, 0f, 1f);
            float r = phaseFour || phaseThree || phaseTwo ? 1f : 0.98f;
            float g = phaseThree ? 0.78f : phaseTwo ? 0.82f : phaseFour ? 0.92f : 0.4f;
            float bl = phaseFour || phaseThree || phaseTwo ? 1f : 0.045f;
            b.setColor(MathUtils.lerp(c[0], r, t), MathUtils.lerp(c[1], g, t),
                MathUtils.lerp(c[2], bl, t), MathUtils.clamp(a, 0f, 1f));
            return;
        }
        b.setColor(c[0], c[1], c[2], MathUtils.clamp(a, 0f, 1f));
    }

    private float[][] activePalette() {
        return phaseFour ? P4_PAL : phaseThree ? P3_PAL : phaseTwo ? P2_PAL : PAL;
    }

    private void bar(SpriteBatch b, float cx, float cy, float len, float th, float ang) {
        b.draw(px, cx - len / 2f, cy - th / 2f, len / 2f, th / 2f, len, th, 1f, 1f, ang, 0, 0, 1, 1, false, false);
    }

    private void drawCenteredSprite(SpriteBatch b, Texture texture, float cx, float cy,
                                    float maxSize, float rotation, boolean flipY) {
        float w, h;
        if (texture.getWidth() >= texture.getHeight()) {
            w = maxSize;
            h = maxSize * texture.getHeight() / texture.getWidth();
        } else {
            h = maxSize;
            w = maxSize * texture.getWidth() / texture.getHeight();
        }
        b.draw(texture, cx - w / 2f, cy - h / 2f, w / 2f, h / 2f, w, h, 1f, 1f, rotation,
            0, 0, texture.getWidth(), texture.getHeight(), false, flipY);
    }

    private void drawFrameAnimation(SpriteBatch batch, Texture[] frames, float progress,
                                    float cx, float cy, float size, float rotation, float alpha) {
        float framePosition = MathUtils.clamp(progress, 0f, 1f) * (frames.length - 1);
        int firstFrame = (int) framePosition;
        int secondFrame = Math.min(firstFrame + 1, frames.length - 1);
        float blend = framePosition - firstFrame;

        batch.setColor(1f, 1f, 1f, alpha * (1f - blend));
        drawCenteredSprite(batch, frames[firstFrame], cx, cy, size, rotation, false);
        if (secondFrame != firstFrame) {
            batch.setColor(1f, 1f, 1f, alpha * blend);
            drawCenteredSprite(batch, frames[secondFrame], cx, cy, size, rotation, false);
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }

    private void drawArenaEdgeTrail(SpriteBatch batch, float alpha) {
        float left = wx(0f), right = wx(L), bottom = wy(0f), top = wy(L);
        float[] color = activePalette()[1];
        float width = right - left, height = top - bottom;
        batch.setColor(color[0], color[1], color[2], 0.12f * alpha);
        bar(batch, (left + right) / 2f, bottom, width, Math.max(1f, k), 0f);
        bar(batch, (left + right) / 2f, top, width, Math.max(1f, k), 0f);
        bar(batch, left, (bottom + top) / 2f, height, Math.max(1f, k), 90f);
        bar(batch, right, (bottom + top) / 2f, height, Math.max(1f, k), 90f);

        float perimeter = 4f * L;
        float distance = (animT * 105f) % perimeter;
        float remaining = 30f;
        batch.setColor(color[0], color[1], color[2], 0.62f * alpha);
        for (int i = 0; remaining > 0.001f && i < 4; i++) {
            int edge = (int) (distance / L);
            float along = distance - edge * L;
            float segment = Math.min(remaining, L - along);
            float center = along + segment / 2f;
            float cx, cy, angle;
            if (edge == 0) {
                cx = left + center * k;
                cy = bottom;
                angle = 0f;
            } else if (edge == 1) {
                cx = right;
                cy = bottom + center * k;
                angle = 90f;
            } else if (edge == 2) {
                cx = right - center * k;
                cy = top;
                angle = 0f;
            } else {
                cx = left;
                cy = top - center * k;
                angle = 90f;
            }
            bar(batch, cx, cy, segment * k, 2.2f * k, angle);
            distance = (distance + segment) % perimeter;
            remaining -= segment;
        }
    }

    private void disc(SpriteBatch b, Texture t, float cx, float cy, float r) {
        b.draw(t, cx - r, cy - r, r * 2f, r * 2f);
    }

    private void dia(SpriteBatch b, float cx, float cy, float side, float rot) {
        b.draw(px, cx - side / 2f, cy - side / 2f, side / 2f, side / 2f, side, side, 1f, 1f, 45f + rot,
            0, 0, 1, 1, false, false);
    }

    public static void drawHeart(SpriteBatch batch, Texture pixel, float x, float y, float alpha) {
        drawHeartScaled(batch, pixel, x, y, 2f, 1f, 0.05f, 0.1f, alpha);
    }

    private static void drawHeartScaled(SpriteBatch batch, Texture pixel, float x, float y, float s,
                                        float r, float g, float bl, float alpha) {
        batch.setColor(r, g, bl, alpha);
        for (int row = 0; row < 8; row++) {
            int bits = HEART[row];
            for (int col = 0; col < 9; col++) {
                if (((bits >> (8 - col)) & 1) != 0) batch.draw(pixel, x + col * s, y + (7 - row) * s, s, s);
            }
        }
    }

    // Draw the backdrop glow before drawing the scene frame.
    public void drawBackdrop(SpriteBatch batch, Texture pixel, float vx, float vy, float vw, float vh, float alpha) {
        if (alpha <= 0.01f) return;
        alpha *= 1f - 0.75f * blindF;
        px = pixel;
        normal(batch);
        batch.setColor(0f, 0f, 0f, (0.35f - 0.3f * kickEnv) * secLevel * alpha);
        batch.draw(pixel, vx - vw, vy - vh, vw * 3f, vh * 3f);
        additive(batch);

        // Apply a color wash on each beat and increase it during a riser.
        float heat = seqIdx / (float) (seq.length - 1);
        float wa = (0.035f + 0.11f * pulseV + 0.22f * wash + 0.12f * thumpV + 0.2f * tension) * alpha
            * (1f + 0.35f * heat);
        if (phaseFour) batch.setColor(0.035f, 0.13f, 0.22f, wa * 0.9f);
        else if (phaseThree) batch.setColor(0.10f, 0.035f, 0.18f, wa * 0.9f);
        else if (openingMuted && phaseTwo) batch.setColor(0.08f, 0.035f, 0.12f, wa * 0.72f);
        else if (openingMuted) batch.setColor(0.22f, 0.09f, 0.025f, wa * 0.72f);
        else if (phaseTwo) batch.setColor(0.20f, 0.045f, 0.25f, wa * 0.9f);
        else batch.setColor(0.24f, 0.075f, 0.018f, wa * 0.85f);
        batch.draw(pixel, vx - vw, vy - vh, vw * 3f, vh * 3f);

        if (phaseFour) luna.drawBackdrop(batch, pixel, vx, vy, vw, vh, alpha);

        // shockwave ng kick
        for (int i = 0; i < RN; i++) {
            if (rLife[i] <= 0f || !rBack[i]) continue;
            float u = rAge[i] / rLife[i];
            float r = (rR0[i] + (rR1[i] - rR0[i]) * (1f - (1f - u) * (1f - u))) * k;
            tint(batch, rHue[i], rA[i] * (1f - u) * alpha);
            disc(batch, ringTex, wx(rX[i]), wy(rY[i]), r);
        }

        normal(batch);
        batch.setColor(1f, 1f, 1f, 1f);
    }

    // arena drawing

    public void draw(SpriteBatch batch, Texture pixel, float alpha) {
        px = pixel;
        float a = alpha;
        float pr = 1f + 0.16f * kickEnv;          // bullets swell on the kick
        boolean blind = sonarBlind();

        if (state == ST_DEAD) {
            deadT += Math.min(0.05f, Gdx.graphics.getDeltaTime());
        }

        // additive pass
        additive(batch);

        // afterimage ng teleport
        if (ghostT > 0f) {
            float gu = ghostT / 0.4f;
            for (int g = 0; g < 3; g++) {
                float f = (g + 1) / 4f;
                float gx = ax + ghX0 + (ghX1 - ghX0) * f, gy = ay + ghY0 + (ghY1 - ghY0) * f;
                float gcx = gx + aw / 2f, gcy = gy + ah / 2f;
                batch.setColor(0.85f, 0.1f, 0.15f, (0.5f - 0.12f * g) * gu * a);
                bar(batch, gcx, gy, aw, 3f, 0f);
                bar(batch, gcx, gy + ah, aw, 3f, 0f);
                bar(batch, gx, gcy, ah, 3f, 90f);
                bar(batch, gx + aw, gcy, ah, 3f, 90f);
            }
        }

        // buto: casing, shaft, core
        for (int i = 0; i < bones.size(); i++) {
            Bone b = bones.get(i);
            if (!b.active) continue;
            float bcx = wx(b.x), bcy = wy((b.y0 + b.y1) / 2f);
            float blen = (b.y1 - b.y0) * k, bw = b.w * k;
            float[] bpc = activePalette()[Math.abs(b.hue) % PAL.length];
            batch.setColor(0.04f, 0.05f, 0.07f, 0.9f * a);
            bar(batch, bcx, bcy, blen + bw * 1.4f, bw * 1.7f, 90f);
            batch.setColor(0.86f, 0.89f, 0.95f, 0.97f * a);
            bar(batch, bcx, bcy, blen, bw * 0.8f, 90f);
            batch.setColor(bpc[0], bpc[1], bpc[2], 0.85f * a);
            bar(batch, bcx, bcy, blen, bw * 0.26f, 90f);
            batch.setColor(0.86f, 0.89f, 0.95f, 0.97f * a);
            disc(batch, orbTex, bcx, wy(b.y0) + bw * 0.1f, bw * 0.9f);
            disc(batch, orbTex, bcx, wy(b.y1) - bw * 0.1f, bw * 0.9f);
        }

        for (int i = 0; i < pickups.size(); i++) {
            Pickup p = pickups.get(i);
            if (!p.active) continue;
            float cx = wx(p.x), cy = wy(p.y);
            float life = 1f - p.age / 3.6f;
            float bob = 0.75f + 0.25f * (float) Math.sin(animT * 9f);
            batch.setColor(0.62f, 0.9f, 0.78f, 0.6f * bob * Math.min(1f, life * 4f) * a);
            disc(batch, glowTex, cx, cy, 24f * k);
            disc(batch, ringTex, cx, cy, (13f + 3f * bob) * k);
        }

        // beams
        for (int i = 0; i < beams.size(); i++) {
            Beam bm = beams.get(i);
            if (!bm.active) continue;
            float cx = wx(bm.x), cy = wy(bm.y);
            float th = bm.thick * k, len = BEAM_LEN * k;
            float rad = bm.ang * MathUtils.degreesToRadians;
            if (bm.propellerBeam) {
                boolean warning = bm.age < bm.warn;
                float fade = warning ? 0.55f
                    : 1f - MathUtils.clamp((bm.age - bm.warn - bm.on) / 0.2f, 0f, 1f);
                Texture frame;
                if (warning) {
                    float progress = MathUtils.clamp(bm.age / Math.max(0.01f, bm.warn), 0f, 0.999f);
                    frame = spinIgniteTex[(int) (progress * spinIgniteTex.length)];
                } else {
                    int frameIdx = (int) ((bm.age - bm.warn) * 24f) % spinLoopTex.length;
                    frame = spinLoopTex[frameIdx];
                }
                batch.setColor(1f, 1f, 1f, fade * a);
                drawCenteredSprite(batch, frame, cx, cy, PROP_BEAM_LEN * 2f * k, bm.ang, false);
            } else if ((bm.slash || !bm.fake) && bm.age < bm.warn + bm.on + 0.2f) {
                Texture frame;
                Texture[] warningFrames = phaseTwo ? p2SlashWarningTex : slashWarningTex;
                Texture[] slashFrames = phaseTwo ? p2SlashTex : slashTex;
                Texture[] impactFrames = phaseTwo ? p2SlashImpactTex : slashImpactTex;
                float fade = 1f;
                if (bm.age < bm.warn) {
                    float progress = MathUtils.clamp(bm.age / Math.max(0.01f, bm.warn), 0f, 0.999f);
                    frame = warningFrames[(int) (progress * warningFrames.length)];
                } else if (bm.age < bm.warn + bm.on) {
                    float progress = MathUtils.clamp((bm.age - bm.warn) / Math.max(0.01f, bm.on), 0f, 0.999f);
                    frame = slashFrames[(int) (progress * slashFrames.length)];
                } else {
                    float progress = MathUtils.clamp((bm.age - bm.warn - bm.on) / 0.14f, 0f, 0.999f);
                    frame = impactFrames[(int) (progress * impactFrames.length)];
                    fade = 1f - progress;
                }
                batch.setColor(1f, 1f, 1f, fade * a);
                float slashWidth = len;
                float slashHeight = slashWidth * frame.getHeight() / frame.getWidth() * 0.55f;
                batch.draw(frame, cx - slashWidth / 2f, cy - slashHeight / 2f,
                    slashWidth / 2f, slashHeight / 2f, slashWidth, slashHeight, 1f, 1f,
                    bm.ang, 0, 0, frame.getWidth(), frame.getHeight(), false, false);
            } else if (bm.fake && bm.age < bm.warn) {
                float t = bm.age / bm.warn;
                float blink = 0.5f + 0.5f * (float) Math.sin(animT * (10f + 14f * t));
                float[] base = activePalette()[Math.abs(bm.hue) % PAL.length];
                float tell = MathUtils.clamp((t - 0.55f) / 0.2f, 0f, 1f);
                float cr = MathUtils.lerp(base[0], 0.55f, tell);
                float cg = MathUtils.lerp(base[1], 0.62f, tell);
                float cb = MathUtils.lerp(base[2], 0.75f, tell);
                float aa = 1f - MathUtils.clamp((t - 0.8f) / 0.2f, 0f, 1f);
                batch.setColor(cr, cg, cb, (0.06f + 0.10f * t) * aa * a);
                bar(batch, cx, cy, len, th, bm.ang);
                float nx = -MathUtils.sin(rad), ny = MathUtils.cos(rad);
                batch.setColor(cr, cg, cb, (0.4f + 0.35f * blink) * aa * a);
                bar(batch, cx + nx * th / 2f, cy + ny * th / 2f, len, 2f, bm.ang);
                bar(batch, cx - nx * th / 2f, cy - ny * th / 2f, len, 2f, bm.ang);
            }
        }

        // bombs
        for (int i = 0; i < bombs.size(); i++) {
            Bomb bo = bombs.get(i);
            if (!bo.active) continue;
            float cx = wx(bo.x), cy = wy(bo.y);
            float size = bo.R * 4.4f * k;
            Texture[] frames;
            float progress;
            if (!bo.blown) {
                frames = bombWarningTex;
                progress = MathUtils.clamp(bo.age / Math.max(0.001f, bo.warn), 0f, 1f);
            } else {
                frames = bombExplosionTex;
                progress = MathUtils.clamp((bo.age - bo.warn) / 0.4f, 0f, 1f);
                size *= 0.75f + 0.5f * MathUtils.sin(progress * MathUtils.PI);
            }
            int frame = Math.min(frames.length - 1, (int) (progress * frames.length));
            batch.setColor(1f, 1f, 1f, a);
            batch.draw(frames[frame], cx - size * 0.5f, cy - size * 0.5f, size, size);
        }

        // blasters: charge line + glow, then the beam
        for (int i = 0; i < blasters.size(); i++) {
            Blaster bl = blasters.get(i);
            float[] col = blastColor(bl.type);
            float rad = bl.ang * MathUtils.degreesToRadians;
            float cs = MathUtils.cos(rad), sn = MathUtils.sin(rad);
            float mx = wx(bl.x + cs * bl.size * BLAST_MOUTH), my = wy(bl.y + sn * bl.size * BLAST_MOUTH);
            float len = BLAST_BEAM_LEN * k;
            float bcx = mx + cs * len / 2f, bcy = my + sn * len / 2f;
            float sk = bl.size / 46f;
            if (bl.age < BLAST_APPEAR) {
                float u = bl.age / BLAST_APPEAR;
                batch.setColor(1f, 1f, 1f, (1f - u) * 0.8f * a);
                disc(batch, glowTex, wx(bl.x), wy(bl.y), 36f * k * sk * (0.6f + u));
            }
            float left = bl.warn - bl.age;
            if (left > 0f) {
                float win = Math.min(bl.warn, BLAST_CHARGE_WINDOW);
                if (left < win) {
                    float c = 1f - left / win;
                    boolean locked = !bl.track || left <= BLAST_LOCK;
                    batch.setColor(col[0], col[1], col[2],
                        (locked ? 0.22f + 0.5f * c : 0.07f + 0.16f * c) * a);
                    bar(batch, bcx, bcy, len, locked ? 2.4f : 1.4f, bl.ang);
                    batch.setColor(col[0], col[1], col[2], (0.25f + 0.7f * c) * a);
                    disc(batch, glowTex, mx, my, (8f + 22f * c) * k * sk);
                }
            } else if (bl.age < bl.warn + bl.on + 0.2f) {
                float env = blastEnv(bl);
                float w = bl.width * k * env;
                batch.setColor(col[0], col[1], col[2], 0.38f * a);
                bar(batch, bcx, bcy, len, w * 1.9f, bl.ang);
                batch.setColor(MathUtils.lerp(col[0], 1f, 0.5f),
                    MathUtils.lerp(col[1], 1f, 0.5f),
                    MathUtils.lerp(col[2], 1f, 0.5f), 0.78f * a);
                bar(batch, bcx, bcy, len, w * 1.2f, bl.ang);
                batch.setColor(1f, 1f, 1f, 0.97f * a);
                bar(batch, bcx, bcy, len, w * 0.62f, bl.ang);
                batch.setColor(col[0], col[1], col[2], 0.6f * env * a);
                disc(batch, glowTex, mx, my, (14f + bl.width * env * 0.9f) * k);
            }
        }

        // aim lines, glow, trail
        for (int i = 0; i < bullets.size(); i++) {
            Bullet b = bullets.get(i);
            if (!b.active) continue;
            float cx = wx(b.x), cy = wy(b.y), r = b.r * k * pr;
            float bulletA = a * (blind ? blindVis(b) : 1f);
            boolean waiting = b.aimed && !b.fired;
            boolean held = b.holdAt >= 0f && b.age >= b.holdAt && b.age < b.holdAt + b.holdDur;
            if (waiting) {
                float t = MathUtils.clamp(b.age / b.delay, 0f, 1f);
                float tx = wx(hx), ty = wy(hy);
                float ang = (float) Math.atan2(ty - cy, tx - cx) * MathUtils.radiansToDegrees;
                float len = (float) Math.sqrt((tx - cx) * (tx - cx) + (ty - cy) * (ty - cy));
                tint(batch, b.hue, (0.10f + 0.28f * t)
                    * (0.6f + 0.4f * (float) Math.sin(animT * 22f)) * bulletA);
                bar(batch, (cx + tx) / 2f, (cy + ty) / 2f, len, 1.5f, ang);
                tint(batch, b.hue, 0.55f * bulletA);
                disc(batch, ringTex, cx, cy, r * (3.2f - 2f * t));
            }
            tint(batch, 1, (waiting ? 0.10f : 0.22f + 0.12f * kickEnv) * bulletA);
            disc(batch, glowTex, cx, cy, r * 2.6f);
            float sp = (float) Math.sqrt(b.vx * b.vx + b.vy * b.vy);
            if (!waiting && !held && freeze <= 0f && sp > 40f) {
                float ang = (float) Math.atan2(b.vy, b.vx) * MathUtils.radiansToDegrees;
                float tl = Math.min(46f, sp * 0.12f) * k;
                float cs = MathUtils.cosDeg(ang), sn = MathUtils.sinDeg(ang);
                tint(batch, b.hue, 0.30f * bulletA);
                bar(batch, cx - cs * tl / 2f, cy - sn * tl / 2f, tl, 1.6f, ang);
            }
        }

        // particles + rings
        for (int i = 0; i < PN; i++) {
            if (pLife[i] <= 0f) continue;
            float u = pLife[i] / pMax[i];
            batch.setColor(pR[i], pG[i], pB[i], u * a);
            float s = pSize[i] * (0.4f + 0.6f * u) * Math.max(0.6f, k);
            batch.draw(pixel, wx(pX[i]) - s / 2f, wy(pY[i]) - s / 2f, s, s);
        }
        for (int i = 0; i < RN; i++) {
            if (rLife[i] <= 0f || rBack[i]) continue;
            float u = rAge[i] / rLife[i];
            float r = (rR0[i] + (rR1[i] - rR0[i]) * (1f - (1f - u) * (1f - u))) * k;
            tint(batch, rHue[i], rA[i] * (1f - u) * a);
            disc(batch, ringTex, wx(rX[i]), wy(rY[i]), r);
        }

        // PRE: kumakaliit na ring, malapit na
        if (state == ST_PRE) {
            float ph = beatPhase(visT);
            batch.setColor(0.88f, 0.86f, 0.8f, (0.5f + 0.4f * focusSm) * (1f - ph) * a);
            disc(batch, ringTex, wx(hx), wy(hy), (46f - 36f * ph) * k);
        }

        if (blindF > 0.02f) {
            batch.setColor(0.5f, 0.8f, 1f, 0.22f * blindF * a);
            disc(batch, glowTex, wx(hx), wy(hy), BLIND_LIGHT * 1.15f * k);
            if (sonarT >= 0f) {
                float u = sonarT / SONAR_LEN;
                batch.setColor(0.6f, 0.9f, 1f, (1f - u) * 0.85f * blindF * a);
                disc(batch, ringTex, wx(hx), wy(hy), sonarRadius() * k);
            }
        }

        // normal pass
        normal(batch);
        drawLunaAttacks(batch, a);

        for (int i = 0; i < bullets.size(); i++) {
            Bullet b = bullets.get(i);
            if (!b.active) continue;
            float cx = wx(b.x), cy = wy(b.y), r = b.r * k * pr;
            float bulletA = a * (blind ? blindVis(b) : 1f);
            boolean waiting = b.aimed && !b.fired;
            boolean held = b.holdAt >= 0f && b.age >= b.holdAt && b.age < b.holdAt + b.holdDur;
            if (held || freeze > 0f) {
                cx += (float) Math.sin(animT * 90f + i) * 1.2f * k;
            }
            float ds = r * (waiting ? 1f : 1.55f);
            int flameFrame = (int) (animT * 20f) % 6;
            if (b.aimed) {
                float flameAngle = waiting
                    ? MathUtils.atan2(hy - b.y, hx - b.x) * MathUtils.radiansToDegrees
                    : MathUtils.atan2(b.vy, b.vx) * MathUtils.radiansToDegrees;
                batch.setColor(1f, 1f, 1f, (waiting ? 0.55f : 1f) * bulletA);
                drawCenteredSprite(batch, trackingFlameBallTex[flameFrame], cx, cy,
                    ds * 2f, flameAngle, false);
            } else {
                float oa = (waiting ? 0.55f : 1f) * bulletA;
                float flameAngle = 0f;
                boolean flipY = Math.abs(b.vx) < 0.001f && b.vy > 0f;
                if (Math.abs(b.vx) >= 0.001f) {
                    flameAngle = MathUtils.atan2(b.vy, b.vx) * MathUtils.radiansToDegrees + 90f;
                }
                batch.setColor(1f, 1f, 1f, oa);
                drawCenteredSprite(batch, staticFlameBallTex[flameFrame], cx, cy,
                    ds * 2f, flameAngle, flipY);
            }
        }

        for (AxeSwipe swipe : axeSwipes) {
            if (swipe.age < 0f) continue;
            float px2 = wx(axePivotX(swipe)), py2 = wy(axePivotY(swipe));
            if (swipe.age < swipe.warn) {
                float warningProgress = swipe.age / Math.max(0.001f, swipe.warn);
                drawFrameAnimation(batch, axeWarningTex, warningProgress,
                    px2, py2, 430f * k, swipe.ang, a);
                continue;
            }

            float swingAge = swipe.age - swipe.warn;
            float cx = px2, cy = py2;
            if (swingAge < AXE_APPEAR_TIME) {
                drawFrameAnimation(batch, axeAppearTex, swingAge / AXE_APPEAR_TIME,
                    cx, cy, 430f * k, swipe.ang, a);
            } else if (swingAge < AXE_APPEAR_TIME + AXE_SWING_TIME) {
                float swingTime = swingAge - AXE_APPEAR_TIME;
                float swingProgress = swingTime / AXE_SWING_TIME;
                if (swingTime < AXE_WINDUP_TIME) {
                    float windupProgress = swingTime / AXE_WINDUP_TIME;
                    drawFrameAnimation(batch, axeWindupTex, windupProgress,
                        cx, cy, 430f * k, swipe.ang, 0.30f * a);
                }
                drawFrameAnimation(batch, axeSwingTex, swingProgress,
                    cx, cy, 430f * k, swipe.ang, a);
            } else if (swingAge < AXE_APPEAR_TIME + AXE_SWING_TIME + AXE_IMPACT_TIME) {
                float impactProgress =
                    (swingAge - AXE_APPEAR_TIME - AXE_SWING_TIME) / AXE_IMPACT_TIME;
                drawFrameAnimation(batch, axeImpactTex, impactProgress,
                    cx, cy, 430f * k, swipe.ang, a);
            } else {
                float disappearProgress = (swingAge - AXE_APPEAR_TIME
                    - AXE_SWING_TIME - AXE_IMPACT_TIME) / AXE_DISAPPEAR_TIME;
                drawFrameAnimation(batch, axeDisappearTex, disappearProgress,
                    cx, cy, 430f * k, swipe.ang, a);
            }
        }

        for (int i = 0; i < pickups.size(); i++) {
            Pickup p = pickups.get(i);
            if (!p.active) continue;
            float cx = wx(p.x), cy = wy(p.y);
            batch.setColor(0.8f, 0.95f, 0.86f, a);
            batch.draw(pixel, cx - 2.5f * k, cy - 7f * k, 5f * k, 14f * k);
            batch.draw(pixel, cx - 7f * k, cy - 2.5f * k, 14f * k, 5f * k);
        }

        // blaster skulls
        for (int i = 0; i < blasters.size(); i++) {
            Blaster bl = blasters.get(i);
            float u = MathUtils.clamp(bl.age / BLAST_APPEAR, 0f, 1f);
            float e = 1f - (1f - u) * (1f - u) * (1f - u);
            float gone = bl.age > bl.warn + bl.on
                ? MathUtils.clamp((bl.age - bl.warn - bl.on) / BLAST_LEAVE, 0f, 1f) : 0f;
            float rad = bl.ang * MathUtils.degreesToRadians;
            float cs = MathUtils.cos(rad), sn = MathUtils.sin(rad);
            float recoil = bl.fired
                ? (1f - MathUtils.clamp((bl.age - bl.warn) / 0.18f, 0f, 1f)) * 9f + gone * 70f : 0f;
            float cx = wx(bl.x) - cs * recoil * k, cy = wy(bl.y) - sn * recoil * k;
            float drawAng = bl.ang + (1f - e) * 80f;
            if (phaseThree) {
                int animState;
                int frame;
                if (bl.age >= bl.warn && bl.age < bl.warn + bl.on) {
                    animState = 3;
                    float fireDuration = Math.max(0.001f, Math.min(bl.on, 0.5f));
                    frame = Math.min(5, (int) ((bl.age - bl.warn) / fireDuration * 6f));
                } else if (bl.age >= bl.warn + bl.on) {
                    animState = 0;
                    frame = (int) (bl.age * 8f) % 6;
                } else if (bl.age >= bl.warn - BLAST_LOCK) {
                    animState = 2;
                    float readyDuration = Math.max(0.001f, Math.min(bl.warn, BLAST_LOCK));
                    frame = Math.min(5,
                        (int) ((bl.age - (bl.warn - readyDuration)) / readyDuration * 6f));
                } else if (bl.age >= bl.warn - BLAST_CHARGE_WINDOW) {
                    animState = 1;
                    float chargeDuration = Math.max(0.001f,
                        Math.min(bl.warn, BLAST_CHARGE_WINDOW) - Math.min(bl.warn, BLAST_LOCK));
                    frame = Math.min(5, (int) ((bl.age - (bl.warn - Math.min(bl.warn,
                        BLAST_CHARGE_WINDOW))) / chargeDuration * 6f));
                } else {
                    animState = 0;
                    frame = (int) (bl.age * 8f) % 6;
                }
                Texture t = phaseThreeBlasterTex[animState][frame];
                float w = bl.size * 2.2f * k * (0.35f + 0.65f * e);
                float h = w * 1.5f;
                float mouthX = wx(bl.x + MathUtils.cosDeg(drawAng) * bl.size * BLAST_MOUTH);
                float mouthY = wy(bl.y + MathUtils.sinDeg(drawAng) * bl.size * BLAST_MOUTH);
                float originX = w * 0.5f;
                float originY = h * (306f / t.getHeight());
                batch.setColor(1f, 1f, 1f, e * (1f - gone) * a);
                batch.draw(t, mouthX - originX, mouthY - originY, originX, originY, w, h,
                    1f, 1f, drawAng + 90f, 0, 0, t.getWidth(), t.getHeight(), false, false);
                continue;
            }
            boolean open = bl.age >= bl.warn - 0.3f && bl.age < bl.warn + bl.on + 0.12f;
            Texture t = blasterTex[open ? 1 : 0];
            float w = bl.size * k * (0.35f + 0.65f * e);
            float h = w * t.getHeight() / t.getWidth();
            batch.setColor(bl.type == 1 ? 0.78f : 1f,
                bl.type == 1 ? 0.90f : bl.type == 2 ? 0.85f : 1f,
                bl.type == 2 ? 0.70f : 1f, e * (1f - gone) * a);
            boolean flip = MathUtils.cosDeg(drawAng) < 0f;
            batch.draw(t, cx - w / 2f, cy - h / 2f, w / 2f, h / 2f, w, h, 1f, 1f, drawAng,
                0, 0, t.getWidth(), t.getHeight(), false, flip);
        }

        // heart
        float hcx = wx(hx), hcy = wy(hy);
        float s = (1.6f + 0.25f * kickEnv + 0.35f * focusSm) * k;
        if (state == ST_DEAD) {
            if (deadT < 0.45f) {
                drawHeartScaled(batch, pixel, hcx - 4.5f * s + (float) Math.sin(deadT * 90f) * 1.5f, hcy - 4f * s, s,
                    1f, 0.1f, 0.15f, a);
            } else {
                float t = deadT - 0.45f;
                for (int i = 0; i < 8; i++) {
                    float sx = hcx + sVX[i] * t * k;
                    float sy = hcy + (sVY[i] * t - 160f * t * t) * k;
                    batch.setColor(1f, 0.1f, 0.15f, a * Math.max(0f, 1f - t * 0.8f));
                    batch.draw(pixel, sx - 2.5f * k, sy - 2.5f * k, 5f * k, 5f * k);
                }
            }
        } else if (state != ST_IDLE) {
            boolean visible = hurt <= 0f || (((int) (hurt * 22f)) & 1) == 0;
            if (visible) {
                if (god) {
                    drawHeartScaled(batch, pixel, hcx - 4.5f * s - 1f, hcy - 4f * s - 1f, s + 0.25f,
                        0.16f, 0.62f, 1f, 0.8f * a);
                    drawHeartScaled(batch, pixel, hcx - 4.5f * s, hcy - 4f * s, s, 0.2f, 0.48f, 1f, a);
                } else {
                    drawHeartScaled(batch, pixel, hcx - 4.5f * s, hcy - 4f * s, s, 1f, 0.06f, 0.12f, a);
                }
            }
            if (Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)) {
                batch.setColor(1f, 1f, 1f, a);
                disc(batch, orbTex, hcx, hcy, HIT_R * k);
            }
        }
        if (shield > 0) {
            batch.setColor(0.7f, 0.9f, 1f, 0.7f * a);
            disc(batch, ringTex, wx(hx), wy(hy), 11f * k);
        }
        drawArenaEdgeTrail(batch, a);
        batch.setColor(1f, 1f, 1f, 1f);
    }
}