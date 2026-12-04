package com.java.KALAPASTANGAN.battle;
import com.java.KALAPASTANGAN.dialogue.RichText;
import com.java.KALAPASTANGAN.dialogue.DialogueScript;
import com.java.KALAPASTANGAN.dialogue.DialogueRunner;
import com.java.KALAPASTANGAN.ui.MenuScreen;
import com.java.KALAPASTANGAN.ui.MenuTextures;
import com.java.KALAPASTANGAN.GameSettings;
import com.java.KALAPASTANGAN.GameSaveSlots;
import com.java.KALAPASTANGAN.Main;
import com.java.KALAPASTANGAN.SchoolMapScreen;
import com.java.KALAPASTANGAN.SnowpathScreen;
import com.java.KALAPASTANGAN.TextureStream;
import com.java.KALAPASTANGAN.ui.ToBeContinuedScreen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Austine's battle flow with reusable dialogue presentation support.
public class BossBattleScreen extends ScreenAdapter {
    // files
    private static final String TYPEWRITER_FONT = "Fonts/Type Machine.ttf";
    private static final String NAME_FONT = "Fonts/Trajan Pro Regular.ttf";
    private static final String SCRIPT_FILE = "Dialogue/scene1.txt";
    private static final String BLIP_FILE = "Audio/SFX/Gameplay/blip.wav";
    private static final String DIALOGUE_BLIP_FILE = "Audio/SFX/Dialogue/dialogue-blip.wav";
    private static final String CARD_DRAW_SOUND = "Audio/SFX/Cards/CardDraw.MP3";
    private static final String CARD_FLIP_SOUND = "Audio/SFX/Cards/CardFlip.MP3";
    private static final String CHOSEN_SOUND = "Audio/SFX/Menu/CHOSEN.MP3";
    private static final String BATTLE_OST = "Audio/Music/Austine Phase 1.mp3";
    private static final String BATTLE_VIS = "Audio/Music/Austine_Phase_1.vis";
    private static final String BATTLE_OST_2 = "Audio/Music/Austine Phase 3.mp3";
    private static final String BATTLE_VIS_2 = "Audio/Music/Austine_Phase_3.vis";
    private static final String BATTLE_OST_3 = "Audio/Music/Austine Phase 4.mp3";
    private static final String BATTLE_VIS_3 = "Audio/Music/Austine_Phase_4.vis";
    private static final String BATTLE_OST_4 = "Audio/Music/Luna Phase 1.mp3";
    private static final String BATTLE_VIS_4 = "Audio/Music/Luna_Phase_1.vis";
    private static final String PHASE_THREE_PATTERN = "hatol";
    private static final String LUNA_PATTERN = "luna";
    private static final String[] CHOICE_CARD_RANKS = { "JACK", "KING", "QUEEN" };
    private static final String[] TAROT_CARD_NAMES = { "FOOL", "MAGICIAN", "HIGHPRIEST", "EMPRESS", "DEATH" };

    // Load battle textures incrementally to avoid long frame stalls.
    private static final String BACKGROUND_TEXTURE = "Images/Backgrounds/Gameplay/BackgroundTest.png";
    private static final String TOP_LINE_TEXTURE = "Images/UI/Menu/TOPLINE1.png";
    private static final String CHOICE_INDICATOR_TEXTURE =
        "Images/UI/ChoiceIndicator/TarotCardIndicator.png";
    private static final String CHOICE_CARD_BACK_TEXTURE = "Images/Cards/Choice/BackCards.png";
    private static final String SPRITE_FOLDER = "Images/Characters/AUSTINE/Sprites/";
    private static final String MARK_PORTRAIT_FOLDER = "Images/Characters/MARK/Portraits/";
    private static final String TAROT_FOLDER = "Images/Cards/Tarot/";
    private static final String CHOICE_FOLDER = "Images/Cards/Choice/";
    private static int preloadCursor;

    // tuning
    private static final float TEXT_SPEED = 42f;
    private static final float SHAKE_TIME = 0.45f;
    private static final float AUTO_DELAY = 1.1f;
    private static final float SKIP_INTERVAL = 0.07f;
    private static final float INTRO_TIME = 1f;
    private static final float CHAPTER_TIME = 3.6f;
    private static final float BOX_SHRINK_TIME = 0.5f;
    private static final float BOX_GROW_TIME = 0.45f;
    // libGDX caps volume at 1.0, so both later battle tracks use the cap
    private static final float BATTLE_MUSIC_VOLUME = 0.88f;
    private static final float PHASE3_MUSIC_VOLUME = 1f;
    private static final float BATTLE_BPM = 172f;
    private static final float BEAT_OFFSET = 0.051f;
    private static final String ENEMY_NAME = "Austin E. Araw";
    private static final int ENEMY_MAX = 80;
    private static final int ENEMY_MAX_2 = 160;
    private static final int ENEMY_MAX_3 = 100;
    private static final int ENEMY_MAX_4 = 140;
    private static final float PHASE_INTRO_TIME = 3.6f;
    // Align these effects to the loudness peaks at 27.74s and 42.75s; earlier
    // timings triggered before the corresponding audio hits.
    private static final float[] P2_GLITCH_HITS = {
        27.720f, 37.370f, 42.720f, 46.995f, 51.810f, 56.615f, 61.425f, 65.785f, 70.750f
    };
    private static final float P2_GLITCH_DURATION = 0.36f;
    private static final float P2_MAYDAY_START = 10f, P2_MAYDAY_END = 20f, P2_MAYDAY_STROBE = 0.48f;
    private static final String PHASE_TWO_PATTERN = "sigaw";
    private static final int TRUST_NEEDED = 3;
    private static final int GRAIN_SIZE = 256;
    private static final String PRESENTATION_IDLE_ONE = "presentation_idle1";
    private static final String PRESENTATION_IDLE_TWO = "presentation_idle2";
    private static final String PRESENTATION_TALKING = "presentation_talking";
    private static final String PRESENTATION_LAUGHING = "presentation_laughing";
    // Show a silhouette until the script reveals the character.
    private static final String PRESENTATION_SHADOW = "shadow";
    private static final DialoguePresentation LUNA_PRESENTATION = new DialoguePresentation(
        "Dialogue/scene2.txt",
        "Images/Backgrounds/Gameplay/LunasBackground.png",
        "Images/Characters/LUNA/Sprites/Luna_expressionless1.png",
        "Images/Characters/LUNA/Sprites/Luna_expressionless2.png",
        "Images/Characters/LUNA/Sprites/Luna_talking (3).png",
        null,
        null,
        null,
        "LUNA",
        "luna");
    private static final DialoguePresentation BASILYO_PRESENTATION = new DialoguePresentation(
        "Dialogue/scene3.txt",
        "Images/Backgrounds/Gameplay/BasilyoBG.png",
        "Images/Characters/BASILYO/Sprites/smirking_basilyo.png",
        "Images/Characters/BASILYO/Sprites/smirking_basilyo.png",
        "Images/Characters/BASILYO/Sprites/talking_basilyo.png",
        null,
        null,
        null,
        "BASILYO",
        null,
        "Images/Characters/BASILYO/Sprites/laughing_basilyo.png");
    private static final String[] PRELOAD_PATHS = buildPreloadPaths();

    private static final class DialoguePresentation {
        private final String scriptPath;
        private final String backgroundPath;
        private final String idleOnePath;
        private final String idleTwoPath;
        private final String talkingPath;
        private final String propPath;
        private final String leftHandPath;
        private final String rightHandPath;
        private final String speakerName;
        private final String statSubject;
        private final String laughingPath;

        private DialoguePresentation(String scriptPath, String backgroundPath, String idleOnePath,
                                     String idleTwoPath, String talkingPath, String propPath,
                                     String leftHandPath, String rightHandPath, String speakerName,
                                     String statSubject) {
            this(scriptPath, backgroundPath, idleOnePath, idleTwoPath, talkingPath, propPath,
                leftHandPath, rightHandPath, speakerName, statSubject, null);
        }

        private DialoguePresentation(String scriptPath, String backgroundPath, String idleOnePath,
                                     String idleTwoPath, String talkingPath, String propPath,
                                     String leftHandPath, String rightHandPath, String speakerName,
                                     String statSubject, String laughingPath) {
            this.scriptPath = scriptPath;
            this.backgroundPath = backgroundPath;
            this.idleOnePath = idleOnePath;
            this.idleTwoPath = idleTwoPath;
            this.talkingPath = talkingPath;
            this.propPath = propPath;
            this.leftHandPath = leftHandPath;
            this.rightHandPath = rightHandPath;
            this.speakerName = speakerName;
            this.statSubject = statSubject;
            this.laughingPath = laughingPath;
        }
    }

    private enum LeaveTarget {
        MENU, SCHOOL_MAP, CONTINUATION
    }

    // isang 1:52 pass: 4 menu sa pagitan ng 5 sequence
    private static final float PICK_MIN = 2.2f, PICK_MAX = 4.5f;
    private static final float RESULT_SLACK = 2.3f;
    private static final float RESULT_HOLD = 0.5f;
    private static final int MENU_HEAL = 5;                 // HP restored each time the menu opens
    private static final float BATTLE_SHAKE_GAIN = 1.0f;    // scene shake multiplier during the fight
    private static final float FOCUS_ZOOM = 2.1f;           // how hard the camera dives on the heart
    private static final float LUNA_FOCUS_ZOOM = 1.14f;
    private static final float BATTLE_CAMERA_MARGIN = 6f;
    private static final float SEQ_TITLE_TIME = 2.6f;
    private static final String[] ROMAN = { "I", "II", "III", "IV", "V", "VI", "VII" };

    private static final Color TEXT = new Color(0.88f, 0.86f, 0.8f, 1f);
    private static final Color NARRATION = new Color(0.7f, 0.69f, 0.65f, 1f);
    private static final Color CHOICE_ON = new Color(0.98f, 0.95f, 0.88f, 1f);
    private static final Color CHOICE_OFF = new Color(0.62f, 0.6f, 0.57f, 1f);

    private static final String[] MENU_LABELS = { "ATTACK", "DEFEND", "MERCY" };
    private static final String[] LUNA_ACTION_LABELS = { "ATTACK", "DEFEND", "REASON" };
    private static final int MERCY_OPTION = 2;
    private static final String[] QUICK_LABELS_RELEASE = { "LOG", "AUTO", "SKIP", "MENU" };
    private static final String MONO_VERT =
        "attribute vec4 a_position;\nattribute vec4 a_color;\nattribute vec2 a_texCoord0;\n"
            + "uniform mat4 u_projTrans;\nvarying vec4 v_color;\nvarying vec2 v_texCoords;\n"
            + "void main(){v_color=a_color;v_color.a=v_color.a*(255.0/254.0);"
            + "v_texCoords=a_texCoord0;gl_Position=u_projTrans*a_position;}";
    private static final String MONO_FRAG =
        "#ifdef GL_ES\nprecision mediump float;\n#endif\n"
            + "varying vec4 v_color;\nvarying vec2 v_texCoords;\nuniform sampler2D u_texture;\n"
            + "uniform float u_mono;\nuniform float u_static;\nuniform float u_seed;\n"
            + "float h21(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}\n"
            + "void main(){\n"
            + " vec2 uv=v_texCoords;\n"
            + " vec2 sp=gl_FragCoord.xy/vec2(1280.0,720.0);\n"
            + " float band=floor(sp.y*64.0+u_seed*9.0);\n"
            + " float tear=(h21(vec2(band,u_seed*3.1))-0.5)*0.24*u_static;\n"
            + " uv.x=fract(uv.x+tear);\n"
            + " vec4 c=v_color*texture2D(u_texture,uv);\n"
            + " float g=clamp((dot(c.rgb,vec3(0.299,0.587,0.114))-0.5)*1.15+0.5,0.0,1.0);\n"
            + " vec3 base=mix(c.rgb,vec3(g),u_mono);\n"
            + " float n=h21(floor(gl_FragCoord.xy)+vec2(u_seed*17.0,u_seed*7.0));\n"
            + " float scan=0.5+0.5*sin(gl_FragCoord.y*2.4+u_seed*38.0);\n"
            + " vec3 st=vec3(n*0.9+0.14*scan);\n"
            + " base=mix(base,st,u_static*(0.55+0.45*n));\n"
            + " gl_FragColor=vec4(base,c.a);\n"
            + "}";
    private static final String[] FLAVOR = {
        "* Lumapit ang anino. Amoy-basa ang hangin.",
        "* May yabag sa likod mo. Mabagal. Papalapit.",
        "* Hindi gumagalaw ang anino, pero lumalaki ito.",
        "* Tahimik. Masyadong tahimik."
    };
    private static final String MERCY_LINE = "* You lower your weapon and offer mercy.";

    // battle phases
    private static final int B_NONE = 0, B_INTRO = 1, B_MENU = 2, B_RESULT = 3, B_SHRINK = 4,
        B_DODGE = 5, B_GROW = 6, B_DEAD = 7, B_END = 8, B_P2_INTRO = 9, B_P3_INTRO = 10,
        B_FAKE_DEAD = 11, B_P4_INTRO = 12, B_LUNA_BREATHER = 13;

    // objects
    private final Main game;
    private final int saveSlot;
    private float savedPlaySeconds;
    private float saveTimer;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new ExtendViewport(Main.WORLD_WIDTH, Main.WORLD_HEIGHT, camera);
    private final Matrix4 arenaTransform = new Matrix4();
    private final Matrix4 worldTransform = new Matrix4();
    private final Matrix4 identityTransform = new Matrix4();
    private final Texture background, topLine, choiceIndicator, choiceCardBack, grain, vignette, pixel;
    private final ShaderProgram monoShader;
    private final TextureRegion pixelRegion, topLineRegion;
    private final Map<String, Texture> sprites = new HashMap<String, Texture>();
    private final Map<String, Texture> portraits = new HashMap<String, Texture>();
    private final Map<String, Texture> cardTex = new HashMap<String, Texture>();
    private final BitmapFont dialogueFont, nameFont, uiFont, choiceFont, titleFont;
    private final Sound blip, dialogueBlip, cardDrawSfx, cardFlipSfx, chosenSfx;
    private final Music battleMusic;
    private final Music phaseTwoMusic;
    private final Music phaseThreeMusic;
    private final Music phaseFourMusic;
    private final GlyphLayout glyph = new GlyphLayout();
    private final Vector2 mouse = new Vector2();
    private final Color tempColor = new Color();
    private Cursor hiddenCursor;
    private boolean systemCursorHidden;
    private DialogueRunner runner;
    private final BattleArena arena = new BattleArena();
    private DialoguePresentation dialoguePresentation;
    private Texture presentationBackground, presentationProp, presentationLeftHand,
        presentationRightHand;

    // dialogue state
    private DialogueScript.Node line, choiceNode, chapterNode;
    private RichText rich;
    private float layoutWidth = -1f, textTime;
    private int revealed;
    private String lastSpeaker = "", tagText = "";
    private Texture portraitTexture;
    private DialogueScript.Node portraitNode;
    private Texture portraitLookup;
    private int selectedChoice;
    private int hoveredChoice = -1;
    private boolean choiceKeyboardFocused;
    private boolean auto, skipMode, leaving, transitioned, confirmQuit, logOpen;
    private LeaveTarget leaveTarget = LeaveTarget.MENU;
    private int logScroll;
    private final List<String> logSpeaker = new ArrayList<String>();
    private final List<String> logText = new ArrayList<String>();

    // chapter card
    private float chapterT;
    private String chapterCard = "FOOL", chapterTitle = "";
    private String chapterArt = "DEATH";

    // battle state
    private int battlePhase;
    private float battleMix, battleUi, phaseT, hitFlash, shakeAmount, battleMusicMix, cameraFxBlend;
    private float arenaScreenTop;
    // Transform pointer coordinates from camera space into arena space.
    private float arenaViewCx, arenaViewCy, arenaPivotX, arenaPivotY, arenaRot, arenaScale = 1f;
    private boolean arenaPointerReady;
    private int menuSel, enemyHp = ENEMY_MAX, trust, round, deaths;
    private int austineAttackChoices, austineDefendChoices;
    private int lunaAttackChoices, lunaDefendChoices, lunaReasonChoices;
    private boolean defending, battleMusicStarted, openingPending, openingRoundActive;
    private boolean phaseTwo, phaseThree, phaseFour, phaseThreeOpened, phaseTwoOpened,
        phaseEnding, lunaBattleStarted, lunaBattleComplete, snowpathStarted;
    private float charShakeAmp, voiceGlitchT, hintT;
    private float fakeT, shatterT = -1f;
    private boolean fakeHold, shatterCapture;
    private TextureRegion shatterShot;
    private static final int SH_COLS = 16, SH_ROWS = 9;
    private static final float SHATTER_LEN = 1.35f;
    private static final float P3_FAKE_DEATH_TIME = 5f;
    private static final float P3_VOICE_END = 11.4f;
    private final float[] tileVx = new float[SH_COLS * SH_ROWS], tileVy = new float[SH_COLS * SH_ROWS],
        tileRot = new float[SH_COLS * SH_ROWS];
    private final boolean[] optBroken = new boolean[3];
    private final float[] optBreakT = new float[3];
    private float p3MenuDoneT = -1f;
    private float impactT, impactStrength, fxTime, monoT, monoLen, monoStrength;
    private int p2HitIdx, maydayStrobe = -1;
    private float glitchTextT;
    private float maydayCinema;
    private String battlePattern = "default", outcome;
    private RichText bRich;
    private float bLayoutW = -1f, bTextT;
    private int nextSeq, curSeq;                    // next sequence to start / sequence last started
    private float pickSeconds = 4f, seqTitleT;
    private float lunaChoiceDeadlineSong, lunaChoiceDuration;
    private boolean lunaChoiceUsesSongTime, lunaActionChosen;
    private String seqTitle = "";
    private volatile boolean battleMusicEnded;
    private boolean musicHeld;

    // animation state
    private String shownExpression;
    private Texture previousSprite;
    private float crossFade = 1f, time, intro, tagVisibility, portraitVisibility, choiceTime,
        selectionAnimation, talkHop, flash, fadeOut, autoTimer, skipTimer, characterShakeTime,
        dialogueShakeTime,
        grainU, grainV;
    private int lastMx = -1, lastMy = -1;

    // layout
    private float visX, visY, visW = Main.WORLD_WIDTH, visH = Main.WORLD_HEIGHT;
    private float sceneX, sceneY, sceneW, sceneH;
    private float panelX, panelY, panelW, panelH;
    private float portX, portY, portW, portH;
    private float arenaX, arenaY, arenaS;
    private float battleSafeX, battleSafeY, battleSafeW, battleSafeH;
    private float qmX0, qmY, cqYesX, cqNoX, cqY;
    private static final float QM_W = 72f, QM_H = 26f, QM_GAP = 6f, CQ_W = 150f, CQ_H = 44f;
    private final float[] rect = new float[4];
    private final float[] choiceGeo = new float[5];
    private float[] choicePop = new float[8];
    private boolean[] choiceDrawPlayed = new boolean[8];
    private float[] choiceFlipProgress = new float[8];
    private float pressureT;

    public BossBattleScreen(Main game) {
        this(game, -1, null, 0f);
    }

    public BossBattleScreen(Main game, int saveSlot, String chapter, float playSeconds) {
        this.game = game;
        this.saveSlot = saveSlot;
        this.savedPlaySeconds = Math.max(0f, playSeconds);

        background = loadTexture(BACKGROUND_TEXTURE);
        topLine = loadTexture(TOP_LINE_TEXTURE);
        topLineRegion = new TextureRegion(topLine, 8, 151, 650, 47);
        choiceIndicator = loadTexture(CHOICE_INDICATOR_TEXTURE);
        choiceCardBack = loadTexture(CHOICE_CARD_BACK_TEXTURE);
        grain = MenuTextures.grain(GRAIN_SIZE);
        vignette = MenuTextures.vignette();

        // Each character has separate sprite and portrait folders under Images/Characters/<NAME>.
        sprites.put("normal", loadTexture(SPRITE_FOLDER + "Austine_bandageOff.png"));
        sprites.put("bandageoff", loadTexture(SPRITE_FOLDER + "Austine_bandageOff.png"));
        sprites.put("screaming", loadTexture(SPRITE_FOLDER + "Austine_screaming.png"));
        sprites.put("screaming_bandageoff",
            loadTexture(SPRITE_FOLDER + "Austine_Screaming_bandageOff.png"));
        sprites.put("angry", loadTexture(SPRITE_FOLDER + "Austine_Angry.png"));
        portraits.put("MARK_SERIOUS",
            loadTexture(MARK_PORTRAIT_FOLDER + "Mark_serious.png"));
        portraits.put("MARK_FOCUSED",
            loadTexture(MARK_PORTRAIT_FOLDER + "Mark_focused.png"));
        portraits.put("MARK_BLOOD1",
            loadTexture(MARK_PORTRAIT_FOLDER + "Mark_blood1.png"));
        portraits.put("MARK_BLOOD2",
            loadTexture(MARK_PORTRAIT_FOLDER + "Mark_blood2.png"));

        for (String name : TAROT_CARD_NAMES) {
            cardTex.put(name, loadTexture(TAROT_FOLDER + name + ".jpg"));
        }
        for (String rank : CHOICE_CARD_RANKS) {
            cardTex.put(rank, loadTexture(CHOICE_FOLDER + rank + ".png"));
        }

        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        pixel = new Texture(pm);
        pm.dispose();
        pixelRegion = new TextureRegion(pixel);
        monoShader = createMonoShader();

        FreeTypeFontGenerator typeGen = new FreeTypeFontGenerator(Gdx.files.internal(TYPEWRITER_FONT));
        dialogueFont = makeFont(typeGen, 26);
        typeGen.dispose();
        FreeTypeFontGenerator nameGen = new FreeTypeFontGenerator(Gdx.files.internal(NAME_FONT));
        nameFont = makeFont(nameGen, 22);
        uiFont = makeFont(nameGen, 16);
        choiceFont = makeFont(nameGen, 17);
        titleFont = makeFont(nameGen, 44);
        nameGen.dispose();

        FileHandle blipFile = Gdx.files.internal(BLIP_FILE);
        blip = blipFile.exists() ? Gdx.audio.newSound(blipFile) : null;
        dialogueBlip = loadSound(DIALOGUE_BLIP_FILE);
        cardDrawSfx = loadSound(CARD_DRAW_SOUND);
        cardFlipSfx = loadSound(CARD_FLIP_SOUND);
        chosenSfx = loadSound(CHOSEN_SOUND);

        FileHandle ost = Gdx.files.internal(BATTLE_OST);
        if (ost.exists()) {
            battleMusic = Gdx.audio.newMusic(ost);
            battleMusic.setLooping(false);          // one pass: the fight is scheduled against the song
            battleMusic.setVolume(0f);
            battleMusic.setOnCompletionListener(new Music.OnCompletionListener() {
                @Override
                public void onCompletion(Music music) {
                    battleMusicEnded = true;
                }
            });
        } else {
            Gdx.app.error("BossBattleScreen",
                "Battle music not found: " + ost.path() + ". Add Austine Phase 1.mp3 to Audio/Music.");
            battleMusic = null;
        }
        FileHandle ost2 = Gdx.files.internal(BATTLE_OST_2);
        if (ost2.exists()) {
            phaseTwoMusic = Gdx.audio.newMusic(ost2);
            phaseTwoMusic.setLooping(false);
            phaseTwoMusic.setVolume(0f);
            phaseTwoMusic.setOnCompletionListener(new Music.OnCompletionListener() {
                @Override
                public void onCompletion(Music music) {
                    battleMusicEnded = true;
                }
            });
        } else {
            Gdx.app.error("BossBattleScreen",
                "Phase 2 music not found: " + ost2.path() + ". Add Austine Phase 3.mp3 to Audio/Music.");
            phaseTwoMusic = null;
        }
        FileHandle ost3 = Gdx.files.internal(BATTLE_OST_3);
        if (ost3.exists()) {
            phaseThreeMusic = Gdx.audio.newMusic(ost3);
            phaseThreeMusic.setLooping(false);
            phaseThreeMusic.setVolume(0f);
            phaseThreeMusic.setOnCompletionListener(new Music.OnCompletionListener() {
                @Override public void onCompletion(Music music) { battleMusicEnded = true; }
            });
        } else {
            Gdx.app.error("BossBattleScreen",
                "Phase 3 music not found: " + ost3.path() + ". Add Austine Phase 4.mp3 to Audio/Music.");
            phaseThreeMusic = null;
        }
        FileHandle ost4 = Gdx.files.internal(BATTLE_OST_4);
        if (ost4.exists()) {
            phaseFourMusic = Gdx.audio.newMusic(ost4);
            phaseFourMusic.setLooping(false);
            phaseFourMusic.setVolume(0f);
            phaseFourMusic.setOnCompletionListener(new Music.OnCompletionListener() {
                @Override public void onCompletion(Music music) { battleMusicEnded = true; }
            });
        } else {
            Gdx.app.error("BossBattleScreen",
                "Luna music not found: " + ost4.path() + ". Add Luna Phase 1.mp3 to Audio/Music.");
            phaseFourMusic = null;
        }
        arena.configure(BATTLE_BPM, BEAT_OFFSET);
        arena.loadVis(Gdx.files.internal(BATTLE_VIS));
        // Chapter 2 begins with Luna's dialogue before her battle.
        if (LUNA_PRESENTATION.speakerName.equalsIgnoreCase(chapter)) {
            startDialoguePresentation(LUNA_PRESENTATION);
        } else if (BASILYO_PRESENTATION.speakerName.equalsIgnoreCase(chapter)) {
            startDialoguePresentation(BASILYO_PRESENTATION);
        } else {
            runner = new DialogueRunner(DialogueScript.load(Gdx.files.internal(SCRIPT_FILE)));
            if (chapter != null) runner.startAtChapter(chapter);
            shownExpression = runner.expression();
        }
    }

    public void setSavedPlaySeconds(float playSeconds) {
        savedPlaySeconds = Math.max(0f, playSeconds);
    }

    private ShaderProgram createMonoShader() {
        boolean previousPedantic = ShaderProgram.pedantic;
        ShaderProgram shader;
        ShaderProgram.pedantic = false;
        try {
            shader = new ShaderProgram(MONO_VERT, MONO_FRAG);
        } finally {
            ShaderProgram.pedantic = previousPedantic;
        }
        if (shader.isCompiled()) return shader;

        Gdx.app.error("BossBattleScreen", "Monochrome shader failed to compile: " + shader.getLog());
        shader.dispose();
        return null;
    }

    private static String[] buildPreloadPaths() {
        List<String> paths = new ArrayList<>();
        paths.add(BACKGROUND_TEXTURE);
        paths.add(TOP_LINE_TEXTURE);
        paths.add(CHOICE_INDICATOR_TEXTURE);
        paths.add(CHOICE_CARD_BACK_TEXTURE);
        paths.add(SPRITE_FOLDER + "Austine_bandageOff.png");
        paths.add(SPRITE_FOLDER + "Austine_screaming.png");
        paths.add(SPRITE_FOLDER + "Austine_Screaming_bandageOff.png");
        paths.add(SPRITE_FOLDER + "Austine_Angry.png");
        for (String name : TAROT_CARD_NAMES) paths.add(TAROT_FOLDER + name + ".jpg");
        for (String rank : CHOICE_CARD_RANKS) paths.add(CHOICE_FOLDER + rank + ".png");
        // Preload the heavier second-scene assets while the cutscene is still playing.
        paths.add(LUNA_PRESENTATION.backgroundPath);
        paths.add(LUNA_PRESENTATION.idleOnePath);
        paths.add(LUNA_PRESENTATION.idleTwoPath);
        paths.add(LUNA_PRESENTATION.talkingPath);
        paths.add(BASILYO_PRESENTATION.backgroundPath);
        paths.add(BASILYO_PRESENTATION.idleOnePath);
        paths.add(BASILYO_PRESENTATION.talkingPath);
        if (BASILYO_PRESENTATION.laughingPath != null) {
            paths.add(BASILYO_PRESENTATION.laughingPath);
        }
        return paths.toArray(new String[0]);
    }

    /**
     * Queue each asset once and upload one texture per frame. Decoding runs on a
     * background thread to avoid long pauses.
     * @return true when every requested texture has been uploaded to the GPU.
     */
    public static boolean preloadStep() {
        if (preloadCursor < PRELOAD_PATHS.length) {
            TextureStream.request(PRELOAD_PATHS[preloadCursor++], true);
        }
        // Main.render() performs the single-per-frame upload; avoid duplicate uploads here.
        if (preloadCursor < PRELOAD_PATHS.length) return false;
        for (String path : PRELOAD_PATHS) {
            if (TextureStream.isPending(path)) return false;
        }
        return true;
    }

    /** Release preloaded textures that were not consumed when leaving gameplay. */
    public static void releasePreload() {
        TextureStream.releaseAll();
        preloadCursor = 0;
    }

    private Texture loadTexture(String path) {
        Texture streamed = TextureStream.take(path);
        if (streamed != null) {
            streamed.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            return streamed;
        }
        return createTexture(path);
    }

    private static Texture createTexture(String path) {
        Texture t = new Texture(Gdx.files.internal(path), true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return t;
    }

    private Sound loadSound(String path) {
        FileHandle file = Gdx.files.internal(path);
        return file.exists() ? Gdx.audio.newSound(file) : null;
    }

    private void playCardSound(Sound sound, float volume) {
        if (sound != null) sound.play(volume * GameSettings.sfxVolume());
    }

    private float dialogueBlipPitch() {
        if (line == null) return 1f;
        if ("AUSTINE".equalsIgnoreCase(line.speaker)) return 0.58f;
        if ("LUNA".equalsIgnoreCase(line.speaker)) return 1.72f;
        return 1f;
    }

    private BitmapFont makeFont(FreeTypeFontGenerator generator, int size) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = size * 2;
        p.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "\u201C\u201D\u2019\u2014\u2026";
        p.genMipMaps = true;
        p.minFilter = Texture.TextureFilter.MipMapLinearLinear;
        p.magFilter = Texture.TextureFilter.Linear;
        BitmapFont font = generator.generateFont(p);
        font.getData().setScale(0.5f);
        font.setUseIntegerPositions(false);
        font.setColor(TEXT);
        return font;
    }

    // input

    @Override
    public void show() {
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int k) {
                if (leaving) return true;
                if (confirmQuit) {
                    if (k == Input.Keys.Y || k == Input.Keys.ENTER) leave();
                    else if (k == Input.Keys.N || k == Input.Keys.ESCAPE) confirmQuit = false;
                    return true;
                }
                if (logOpen) {
                    if (k == Input.Keys.ESCAPE || k == Input.Keys.L) logOpen = false;
                    else if (k == Input.Keys.UP || k == Input.Keys.W) scrollLog(1);
                    else if (k == Input.Keys.DOWN || k == Input.Keys.S) scrollLog(-1);
                    return true;
                }
                if (k == Input.Keys.ESCAPE) {
                    confirmQuit = true;
                    return true;
                }
                if (chapterActive()) {
                    if (k == Input.Keys.SPACE || k == Input.Keys.ENTER) skipChapter();
                    return true;
                }
                int debugPhase = debugPhaseKey(k);
                if (debugPhase > 0) {
                    jumpToPhase(debugPhase);
                    return true;
                }
                if (battlePhase != B_NONE) return battleKey(k);
                if (k == Input.Keys.L) {
                    openLog();
                    return true;
                }
                if (choicesOpen()) {
                    int n = runner.current().choices.size();
                    if (k == Input.Keys.UP || k == Input.Keys.W || k == Input.Keys.LEFT) {
                        selectedChoice = (selectedChoice + n - 1) % n;
                        choiceKeyboardFocused = true;
                        return true;
                    }
                    if (k == Input.Keys.DOWN || k == Input.Keys.S || k == Input.Keys.RIGHT || k == Input.Keys.D) {
                        selectedChoice = (selectedChoice + 1) % n;
                        choiceKeyboardFocused = true;
                        return true;
                    }
                    if (k >= Input.Keys.NUM_1 && k < Input.Keys.NUM_1 + n) {
                        chooseOption(k - Input.Keys.NUM_1);
                        return true;
                    }
                    if (k == Input.Keys.SPACE || k == Input.Keys.ENTER) {
                        chooseOption(selectedChoice);
                        return true;
                    }
                    return false;
                }
                if (k == Input.Keys.A) {
                    auto = !auto;
                    autoTimer = 0f;
                    return true;
                }
                if (k == Input.Keys.SPACE || k == Input.Keys.ENTER) {
                    confirm();
                    return true;
                }
                return false;
            }

            @Override
            public boolean touchDown(int sx, int sy, int pointer, int button) {
                if (leaving) return true;
                toWorld(sx, sy);
                if (confirmQuit) {
                    if (hit(cqYesX, cqY, CQ_W, CQ_H)) leave();
                    else if (hit(cqNoX, cqY, CQ_W, CQ_H)) confirmQuit = false;
                    return true;
                }
                if (logOpen) {
                    logOpen = false;
                    return true;
                }
                if (quickVisible()) {
                    String[] labels = quickLabels();
                    for (int i = 0; i < labels.length; i++) {
                        float buttonX = quickButtonX(i);
                        if (hit(buttonX, qmY, quickButtonWidth(i), QM_H)) {
                            quickAction(i);
                            return true;
                        }
                    }
                }
                if (chapterActive()) {
                    skipChapter();
                    return true;
                }
                if (battlePhase != B_NONE) {
                    battleClick();
                    return true;
                }
                if (choicesOpen()) {
                    int c = choiceAt();
                    if (c >= 0) chooseOption(c);
                    return true;
                }
                confirm();
                return true;
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                if (logOpen) scrollLog(amountY < 0 ? 1 : -1);
                return true;
            }
        });
    }

    private void toWorld(int sx, int sy) {
        mouse.set(sx, sy);
        viewport.unproject(mouse);
    }

    private boolean pointerAvailable() {
        int x = Gdx.input.getX(), y = Gdx.input.getY();
        return game.isWindowActive() && x >= 0 && y >= 0
            && x < Gdx.graphics.getWidth() && y < Gdx.graphics.getHeight();
    }

    private void updateSystemCursor() {
        boolean hide = GameSettings.battleMouse && battlePhase == B_DODGE
            && !confirmQuit && !logOpen && game.isWindowActive();
        if (hide == systemCursorHidden) return;
        if (hide) {
            if (hiddenCursor == null) {
                Pixmap cursorPixmap = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
                cursorPixmap.setColor(0f, 0f, 0f, 0f);
                cursorPixmap.fill();
                try {
                    hiddenCursor = Gdx.graphics.newCursor(cursorPixmap, 0, 0);
                } finally {
                    cursorPixmap.dispose();
                }
            }
            Gdx.graphics.setCursor(hiddenCursor);
        } else {
            Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
        }
        systemCursorHidden = hide;
    }

    // Convert camera-space coordinates into arena space so the heart follows the pointer.
    private void updateArenaPointer(boolean available) {
        if (battlePhase == B_NONE || !available || !arenaPointerReady || arenaScale <= 0.0001f) {
            arena.clearPointer();
            return;
        }
        float dx = mouse.x - arenaViewCx, dy = mouse.y - arenaViewCy;
        float c = MathUtils.cosDeg(arenaRot), s = MathUtils.sinDeg(arenaRot);
        float ux = (dx * c + dy * s) / arenaScale;
        float uy = (-dx * s + dy * c) / arenaScale;
        arena.setPointer(arenaPivotX + ux, arenaPivotY + uy);
    }

    private boolean hit(float x, float y, float w, float h) {
        return mouse.x >= x && mouse.x <= x + w && mouse.y >= y && mouse.y <= y + h;
    }

    private void leave() {
        beginLeave(LeaveTarget.MENU);
    }

    private void leaveToSchoolMap() {
        chapterCard = "SCHOOL";
        chapterTitle = "The Abandoned School";
        saveProgress();
        beginLeave(LeaveTarget.SCHOOL_MAP);
    }

    private void leaveToContinuation() {
        chapterCard = "CREDITS";
        chapterTitle = "To Be Continued";
        saveProgress();
        beginLeave(LeaveTarget.CONTINUATION);
    }

    private void beginLeave(LeaveTarget target) {
        if (leaving) return;
        leaving = true;
        confirmQuit = false;
        leaveTarget = target;
    }

    private void leaveToLunaPhaseOne() {
        if (snowpathStarted) return;
        snowpathStarted = true;
        chapterCard = "SNOWPATH";
        chapterTitle = "The Snowpath";
        game.transitionTo(new SnowpathScreen(game, saveSlot, savedPlaySeconds));
    }

    private void startDialoguePresentation(DialoguePresentation presentation) {
        if (dialoguePresentation != null) return;
        lunaBattleStarted = false;
        lunaBattleComplete = false;
        // Stop battle music before starting the dialogue presentation.
        if (battleMusic != null) battleMusic.stop();
        if (phaseTwoMusic != null) phaseTwoMusic.stop();
        if (phaseThreeMusic != null) phaseThreeMusic.stop();
        if (phaseFourMusic != null) phaseFourMusic.stop();
        battleMusicStarted = false;
        FileHandle script = Gdx.files.internal(presentation.scriptPath);
        if (!script.exists()) {
            Gdx.app.error("BossBattleScreen", "Dialogue script missing: " + script.path());
            leave();
            return;
        }
        ensurePresentationAssets(presentation);

        dialoguePresentation = presentation;
        runner = new DialogueRunner(DialogueScript.load(script));
        line = null;
        choiceNode = null;
        chapterNode = null;
        rich = null;
        portraitNode = null;
        portraitLookup = null;
        portraitTexture = null;
        lastSpeaker = "";
        tagText = "";
        textTime = 0f;
        revealed = 0;
        layoutWidth = -1f;
        auto = false;
        skipMode = false;
        // Keep the stage empty until the script introduces a character with
        // !expr shadow or !expr luna.
        shownExpression = "none";
        previousSprite = null;
        crossFade = 1f;
        intro = 0f;
    }

    private void ensurePresentationAssets(DialoguePresentation presentation) {
        if (presentationBackground == null) {
            presentationBackground = loadTexture(presentation.backgroundPath);
        }
        if (presentationProp == null && presentation.propPath != null) {
            presentationProp = loadTexture(presentation.propPath);
        }
        if (presentationLeftHand == null && presentation.leftHandPath != null) {
            presentationLeftHand = loadTexture(presentation.leftHandPath);
        }
        if (presentationRightHand == null && presentation.rightHandPath != null) {
            presentationRightHand = loadTexture(presentation.rightHandPath);
        }
        if (!sprites.containsKey(PRESENTATION_IDLE_ONE)) {
            sprites.put(PRESENTATION_IDLE_ONE, loadTexture(presentation.idleOnePath));
        }
        if (!presentation.idleOnePath.equals(presentation.idleTwoPath)
            && !sprites.containsKey(PRESENTATION_IDLE_TWO)) {
            sprites.put(PRESENTATION_IDLE_TWO, loadTexture(presentation.idleTwoPath));
        }
        if (!sprites.containsKey(PRESENTATION_TALKING)) {
            sprites.put(PRESENTATION_TALKING, loadTexture(presentation.talkingPath));
        }
        if (presentation.laughingPath != null && !sprites.containsKey(PRESENTATION_LAUGHING)) {
            sprites.put(PRESENTATION_LAUGHING, loadTexture(presentation.laughingPath));
        }
    }

    private void openLog() {
        logOpen = true;
        logScroll = 0;
    }

    private void scrollLog(int dir) {
        logScroll = MathUtils.clamp(logScroll + dir, 0, Math.max(0, logText.size() - 1));
    }

    private boolean quickVisible() {
        return battlePhase == B_NONE && !chapterActive() && intro >= 0.9f && !leaving;
    }

    private void quickAction(int i) {
        if (i == 0) openLog();
        else if (i == 1) { auto = !auto; autoTimer = 0f; }
        else if (i == 2) skipMode = !skipMode;
        else confirmQuit = true;
    }

    private String[] quickLabels() {
        return QUICK_LABELS_RELEASE;
    }

    // Start directly at the requested phase for debugging.
    private void jumpToPhase(int phase) {
        deaths = 0;
        if (phase == 2) startPhaseTwo(false);
        else if (phase == 3) startPhaseThree(false);
        else if (phase == 4) startPhaseFour(false);
        else startBattle("default");
    }

    public void debugStartPhase(int phase) {
        if (!GameSettings.DEBUG) {
            throw new IllegalStateException("Debug phase jumps are disabled.");
        }
        if (phase < 1 || phase > 4) {
            throw new IllegalArgumentException("Debug phase must be between 1 and 4.");
        }
        while (chapterActive()) runner.next();
        chapterNode = null;
        chapterT = 0f;
        jumpToPhase(phase);
    }

    private int debugPhaseKey(int k) {
        if (!GameSettings.DEBUG) return 0;
        if (k == Input.Keys.F5) return 1;
        if (k == Input.Keys.F6) return 2;
        if (k == Input.Keys.F7) return 3;
        if (k == Input.Keys.F8) return 4;
        return 0;
    }

    private float quickButtonWidth(int i) {
        return QM_W;
    }

    private float quickMenuWidth() {
        String[] labels = quickLabels();
        float width = (labels.length - 1) * QM_GAP;
        for (int i = 0; i < labels.length; i++) width += quickButtonWidth(i);
        return width;
    }

    private float quickButtonX(int i) {
        float x = qmX0;
        for (int button = 0; button < i; button++) {
            x += quickButtonWidth(button) + QM_GAP;
        }
        return x;
    }

    private boolean chapterActive() {
        DialogueScript.Node c = runner.current();
        return c != null && c.type == DialogueScript.Type.CHAPTER;
    }

    private void skipChapter() {
        if (chapterT > 1f && chapterT < CHAPTER_TIME - 0.6f) chapterT = CHAPTER_TIME - 0.6f;
    }

    private boolean choicesOpen() {
        DialogueScript.Node c = runner.current();
        return c != null && c.type == DialogueScript.Type.CHOICE && intro >= 0.8f && battlePhase == B_NONE;
    }

    private void confirm() {
        if (leaving || intro < 0.8f || line == null || runner.isFinished() || choicesOpen()) return;
        DialogueScript.Node c = runner.current();
        if (c == null || c.type != DialogueScript.Type.LINE) return;
        if (rich != null && textTime < rich.totalTime) {
            textTime = rich.totalTime;
            revealed = rich.chars.size();
        } else {
            runner.next();
        }
    }

    private void chooseOption(int index) {
        DialogueScript.Node node = runner.current();
        if (node != null && index >= 0 && index < node.choices.size()) {
            playCardSound(chosenSfx, 1f);
            logSpeaker.add("");
            logText.add("> " + node.choices.get(index).text);
        }
        runner.choose(index);
        selectedChoice = 0;
    }

    // choice cards: naka-fan na baraha
    private void cardGeo(int i, int n) {
        float maxW = visW * 0.78f / (1f + (n - 1) * 0.5f);
        float baseW = Math.min(196f, maxW);
        float baseH = baseW * 1.5f;
        float pop = choicePop[i];
        float mid = (n - 1) / 2f;
        float theta = (i - mid) * (n > 1 ? 15f : 0f);
        float radius = baseH * 1.5f;
        float restCy = panelY + panelH + 34f + baseH / 2f;
        float pivotX = visX + visW / 2f;
        float pivotY = restCy - radius;
        float distance = radius + pop * 60f;
        float radians = theta * MathUtils.degreesToRadians;
        float scale = 1f + 0.14f * pop;
        choiceGeo[0] = pivotX + MathUtils.sin(radians) * distance;
        choiceGeo[1] = pivotY + MathUtils.cos(radians) * distance;
        choiceGeo[2] = baseW * scale;
        choiceGeo[3] = baseH * scale;
        choiceGeo[4] = -theta * (1f - pop);
    }

    private boolean hitChoice(int i, int n) {
        cardGeo(i, n);
        float dx = mouse.x - choiceGeo[0], dy = mouse.y - choiceGeo[1];
        float cos = MathUtils.cosDeg(choiceGeo[4]), sin = MathUtils.sinDeg(choiceGeo[4]);
        float localX = dx * cos + dy * sin;
        float localY = -dx * sin + dy * cos;
        return Math.abs(localX) <= choiceGeo[2] / 2f && Math.abs(localY) <= choiceGeo[3] / 2f;
    }

    private int choiceAt() {
        if (!choicesOpen()) return -1;
        int n = runner.current().choices.size();
        int focus = choiceKeyboardFocused ? selectedChoice : hoveredChoice;
        if (focus >= 0 && focus < n && hitChoice(focus, n)) return focus;
        for (int i = n - 1; i >= 0; i--) {
            if (i != focus && hitChoice(i, n)) return i;
        }
        return -1;
    }

    // layout

    private void computeLayout() {
        panelW = Math.min(visW * 0.86f, 1160f);
        panelH = visH * 0.215f;
        panelX = visX + (visW - panelW) / 2f;
        panelY = visY + visH * 0.035f;

        sceneX = panelX;
        sceneY = panelY + panelH + visH * 0.065f;
        sceneW = panelW;
        sceneH = visH * 0.56f;

        portH = panelH * 0.98f;
        portW = portH;
        portX = panelX + 20f;
        portY = panelY + 14f;

        arenaS = Math.min(visH * 0.4f, 300f);
        arenaX = visX + (visW - arenaS) / 2f;
        battleSafeX = visX + 32f;
        battleSafeY = panelY + panelH + 55f;
        battleSafeW = Math.max(1f, visW - 64f);
        float safeTop = visY + visH - 130f;
        battleSafeH = Math.max(arenaS + 16f, safeTop - battleSafeY);
        arena.setSafeRect(battleSafeX, battleSafeY, battleSafeW, battleSafeH);
        arenaY = panelY;

        qmX0 = visX + visW - 28f - quickMenuWidth();
        qmY = visY + visH - 34f;

        cqYesX = visX + visW / 2f - 190f;
        cqNoX = visX + visW / 2f + 40f;
        cqY = visY + visH / 2f - 50f;
    }

    private void updateVisibleArea() {
        visW = viewport.getWorldWidth();
        visH = viewport.getWorldHeight();
        visX = Main.WORLD_WIDTH / 2f - visW / 2f;
        visY = Main.WORLD_HEIGHT / 2f - visH / 2f;
    }

    private Texture portraitFor(DialogueScript.Node n) {
        if (n == null || n.speaker.isEmpty()) return null;
        if (n == portraitNode) return portraitLookup;   // Cache one portrait lookup per line instead of repeating it every frame.
        portraitNode = n;
        String speaker = n.speaker.toUpperCase(Locale.ROOT);
        if ("MARK".equals(speaker)) {
            portraitLookup = markPortraitFor(n);
        } else {
            portraitLookup = portraits.get(speaker);
        }
        return portraitLookup;
    }

    private Texture markPortraitFor(DialogueScript.Node n) {
        boolean badRoute = false;
        if (runner != null) {
            if (runner.hasFlag("luna_good_ending")) {
                badRoute = false;
            } else if (lunaBattleComplete) {
                badRoute = lunaDefendChoices + lunaReasonChoices <= lunaAttackChoices;
            } else {
                badRoute = runner.hasFlag("austine_attack_path")
                    || runner.hasFlag("austine_defend_path") == false
                        && austineAttackChoices > austineDefendChoices;
            }
        }

        if (badRoute) {
            String text = n.text.toLowerCase(Locale.ROOT);
            return portraits.get(text.contains("{shake}") || text.contains("{red}")
                ? "MARK_BLOOD2" : "MARK_BLOOD1");
        }

        String text = n.text.toLowerCase(Locale.ROOT);
        if (text.contains("{gray}") || text.contains("{slow}")
            || text.contains("{wave}")) {
            return portraits.get("MARK_FOCUSED");
        }
        return portraits.get("MARK_SERIOUS");
    }

    // helpers

    private static float ease(float v) {
        float c = MathUtils.clamp(v, 0f, 1f);
        float i = 1f - c;
        return 1f - i * i * i;
    }

    private static final String[] CHAR_CACHE = new String[256];

    private static String str(char c) {
        if (c < CHAR_CACHE.length) {
            if (CHAR_CACHE[c] == null) CHAR_CACHE[c] = String.valueOf(c);
            return CHAR_CACHE[c];
        }
        return String.valueOf(c);
    }

    private void startLine(DialogueScript.Node n) {
        line = n;
        rich = RichText.parse(n.text, n.speaker.isEmpty() ? NARRATION : TEXT, TEXT_SPEED * GameSettings.textSpeed);
        layoutWidth = -1f;
        textTime = 0f;
        revealed = 0;
        autoTimer = 0f;
        skipTimer = 0f;
        logSpeaker.add(n.speaker.toUpperCase(Locale.ROOT));
        logText.add(RichText.strip(n.text));
        if (!n.speaker.equals(lastSpeaker)) {
            lastSpeaker = n.speaker;
            tagText = n.speaker.isEmpty() ? "" : n.speaker.toUpperCase(Locale.ROOT);
            tagVisibility = 0f;
            if (portraitFor(n) != null) portraitVisibility = 0f;
        }
        if (!n.speaker.isEmpty()) talkHop = 1f;
    }

    // chapter

    private void updateChapter(float d, DialogueScript.Node cur) {
        if (cur == null || cur.type != DialogueScript.Type.CHAPTER) return;
        if (cur != chapterNode) {
            chapterNode = cur;
            chapterT = 0f;
            String[] parts = cur.text.split("\\|", 2);
            chapterCard = parts[0].trim().toUpperCase(Locale.ROOT);
            chapterArt = dialoguePresentation == null ? "DEATH"
                : dialoguePresentation == LUNA_PRESENTATION ? "HIGHPRIEST" : "MAGICIAN";
            chapterTitle = parts.length > 1 ? parts[1].trim() : "";
            saveProgress();
        }

        chapterT += d;
        if (chapterT >= CHAPTER_TIME) runner.next();
    }

    private float chapterAlpha() {
        return Math.min(ease(chapterT / 0.6f), ease((CHAPTER_TIME - chapterT) / 0.6f));
    }

    // battle

    // Return the soundtrack for the current phase.
    private Music activeMusic() {
        return phaseFour ? phaseFourMusic : phaseThree ? phaseThreeMusic
            : phaseTwo ? phaseTwoMusic : battleMusic;
    }

    private int enemyMax() {
        if (phaseFour) return ENEMY_MAX_4;
        if (phaseThree) return ENEMY_MAX_3;
        if (phaseTwo) return ENEMY_MAX_2;
        return ENEMY_MAX;
    }

    private float songPosition() {
        Music m = activeMusic();
        if (m != null && m.isPlaying()) return m.getPosition();
        return -1f;
    }

    private void startBattle(String pattern) {
        if (LUNA_PATTERN.equals(pattern)) {
            startPhaseFour(true);
            return;
        }
        if ("default".equals(pattern)) {
            austineAttackChoices = 0;
            austineDefendChoices = 0;
        }
        battlePattern = pattern;
        phaseTwo = PHASE_TWO_PATTERN.equals(pattern);
        phaseThree = PHASE_THREE_PATTERN.equals(pattern);
        phaseFour = false;
        phaseThreeOpened = false;
        resetPhaseThreeStage();
        phaseTwoOpened = false;
        if (phaseThree) {
            arena.usePhaseThree();
            arena.loadVis(Gdx.files.internal(BATTLE_VIS_3));
        } else if (phaseTwo) {
            arena.usePhaseTwo();
            arena.loadVis(Gdx.files.internal(BATTLE_VIS_2));
        } else {
            arena.usePhaseOne();
            arena.loadVis(Gdx.files.internal(BATTLE_VIS));
        }
        battleMusicStarted = false;
        if (phaseTwoMusic != null) phaseTwoMusic.stop();
        if (phaseThreeMusic != null) phaseThreeMusic.stop();
        if (phaseFourMusic != null) phaseFourMusic.stop();
        if (battleMusic != null) {
            battleMusic.stop();
            battleMusic.setVolume(0f);
        }
        battlePhase = B_SHRINK;
        phaseT = 0f;
        monoT = monoLen = monoStrength = 0f;
        p2HitIdx = 0;
        glitchTextT = 0f;
        maydayStrobe = -1;
        battleMix = 0f;
        battleUi = 0f;
        enemyHp = enemyMax();
        trust = 0;
        round = 0;
        nextSeq = 0;
        curSeq = 0;
        seqTitleT = 0f;
        pickSeconds = 4f;
        defending = false;
        openingPending = !phaseTwo && !phaseThree && !phaseFour;
        openingRoundActive = false;
        outcome = null;
        phaseEnding = false;
        menuSel = 0;
        arena.resetHp();
        auto = false;
        skipMode = false;
        characterShakeTime = SHAKE_TIME;
        bRich = null;
        if (!phaseTwo && !phaseThree && !phaseFour) startBattleMusic();
    }

    private void retryBattle() {
        deaths++;
        if (phaseFour) { startPhaseFour(false); return; }
        if (phaseThree) { startPhaseThree(false); return; }
        if (phaseTwo) {
            startPhaseTwo(false);
            return;
        }
        arena.resetHp();
        startBattle(battlePattern);
    }

    private void setBattleText(String s) {
        bRich = RichText.parse(s, TEXT, TEXT_SPEED * GameSettings.textSpeed);
        bLayoutW = -1f;
        bTextT = 0f;
    }

    private boolean battleTextDone() {
        return bRich == null || bTextT >= bRich.totalTime;
    }

    private String menuFlavor() {
        return FLAVOR[round % FLAVOR.length];
    }

    // Phase 3 has the highest action pressure; other phases use one lower step.
    private float battleMusicGain() {
        return (phaseTwo || phaseThree || phaseFour) ? PHASE3_MUSIC_VOLUME : BATTLE_MUSIC_VOLUME;
    }

    private void startBattleMusic() {
        Music m = activeMusic();
        if (m == null) return;
        battleMusicStarted = true;
        battleMusicEnded = false;
        musicHeld = false;
        m.stop();
        m.setPosition(0f);
        battleMusicMix = 1f;
        m.setVolume(battleMusicGain() * GameSettings.musicVolume());
        m.play();
    }

    private void updateBattleMusic(float delta) {
        Music m = activeMusic();
        if (m == null) return;
        // Stop the song-locked track when leaving this phase.
        if (confirmQuit || logOpen || fakeHold) {
            if (m.isPlaying()) {
                m.pause();
                musicHeld = true;
            }
            return;
        }
        if (musicHeld) {
            musicHeld = false;
            if (battleMusicStarted && !battleMusicEnded && battlePhase != B_NONE && battlePhase != B_END) {
                m.play();
            }
        }
        boolean on = battleMusicStarted && battlePhase != B_NONE && battlePhase != B_END && !leaving;
        if (on) {
            battleMusicMix = Math.min(1f, battleMusicMix + delta / 0.35f);
            if (!m.isPlaying() && !battleMusicEnded) m.play();
        } else {
            battleMusicMix = Math.max(0f, battleMusicMix - delta / 0.45f);
            if (battleMusicMix <= 0f) {
                if (m.isPlaying()) m.stop();
                battleMusicStarted = false;
            }
        }
        m.setVolume(battleMusicMix * battleMusicGain() * GameSettings.musicVolume());
    }

    // The remaining time is the interval until the next sequence boundary.
    private float computePickSeconds() {
        float pos = songPosition();
        if (pos < 0f || nextSeq >= arena.sequenceCount()) return 4f;
        float remain = arena.sequenceStartTime(nextSeq) - pos;
        return MathUtils.clamp(remain - RESULT_SLACK, PICK_MIN, PICK_MAX);
    }

    private void enterMenu() {
        if (phaseFour) {
            enterLunaBreather();
            return;
        }
        battlePhase = B_MENU;
        phaseT = 0f;
        menuSel = 0;
        pickSeconds = computePickSeconds();
        arena.heal(MENU_HEAL);
        if (phaseEnding) {
            if (phaseThree) {
                Arrays.fill(optBroken, false);
                Arrays.fill(optBreakT, 0f);
            }
            setBattleText("* The phase is over. What will you do?");
        } else if (phaseThree) {
            Arrays.fill(optBroken, false);
            Arrays.fill(optBreakT, 0f);
            p3MenuDoneT = -1f;
            setBattleText("* No. You must survive.");
        } else setBattleText(menuFlavor());
    }

    private void enterLunaBreather() {
        battlePhase = B_LUNA_BREATHER;
        phaseT = 0f;
        menuSel = 0;
        lunaActionChosen = false;
        lunaChoiceUsesSongTime = !phaseEnding && nextSeq < arena.sequenceCount()
            && songPosition() >= 0f;
        lunaChoiceDuration = computePickSeconds();
        if (lunaChoiceUsesSongTime) {
            lunaChoiceDeadlineSong = songPosition() + lunaChoiceDuration;
        } else {
            lunaChoiceDeadlineSong = 0f;
        }
        arena.heal(MENU_HEAL);
        setBattleText(phaseEnding
            ? "* The final note hangs in the cold air."
            : "* The piano holds its breath. Choose how to meet the next note.");
    }

    private void advanceLunaBreather() {
        if (!phaseEnding) {
            chooseLunaAction(menuSel);
            return;
        }
        if (bRich != null && !battleTextDone()) {
            bTextT = bRich.totalTime;
            return;
        }
        battlePhase = B_END;
        phaseT = 0f;
    }

    private void chooseLunaAction(int action) {
        if (phaseEnding || lunaActionChosen || action < 0 || action >= LUNA_ACTION_LABELS.length) {
            return;
        }
        menuSel = action;
        lunaActionChosen = true;
        if (action == 0) {
            lunaAttackChoices++;
            defending = false;
            setBattleText("* You strike through the silence. Luna's next note turns sharp.");
        } else if (action == 1) {
            lunaDefendChoices++;
            defending = true;
            setBattleText("* You hold your ground. Luna waits to see if you'll strike.");
        } else {
            lunaReasonChoices++;
            defending = true;
            arena.heal(MENU_HEAL);
            setBattleText("* You call Luna's name instead of swinging. Her next phrase softens. (+5 HP)");
        }
    }

    private float lunaChoiceRemaining() {
        if (lunaChoiceUsesSongTime) {
            float pos = songPosition();
            if (pos >= 0f) return Math.max(0f, lunaChoiceDeadlineSong - pos);
        }
        return Math.max(0f, lunaChoiceDuration - phaseT);
    }

    private boolean lunaChoiceDeadlineReached() {
        if (lunaChoiceUsesSongTime) {
            float pos = songPosition();
            if (pos >= 0f) return pos >= lunaChoiceDeadlineSong;
        }
        return phaseT >= lunaChoiceDuration;
    }

    // If no action resolves, use the first choice recorded.
    private void resolveOutcome() {
        if (phaseFour) { outcome = "survived"; return; }
        if (phaseThree) { outcome = "survived"; return; }
        float trustFrac = trust / (float) TRUST_NEEDED;
        float harmFrac = (enemyMax() - enemyHp) / (float) enemyMax();
        outcome = trustFrac >= harmFrac ? "spared" : "killed";
    }

    private void chooseBattleAction(int i) {
        int optionCount = battleOptionCount();
        if (i < 0 || i >= optionCount || !isBattleOptionEnabled(i)) return;
        menuSel = i;
        if (phaseThree && !phaseEnding) { breakOption(i); return; }
        if (!phaseFour) {
            if (i == 0) austineAttackChoices++;
            else if (i == 1) austineDefendChoices++;
        }
        String result;
        if (i == 0) {
            int dmg = MathUtils.random(24, 32);
            enemyHp = Math.max(0, enemyHp - dmg);
            characterShakeTime = SHAKE_TIME;
            flash = 0.5f;
            result = "* You killed the enemy. (-" + dmg + ")";
            if (enemyHp <= 0) {
                outcome = "killed";
                result += "* The enemy  has been defeated.";
            }
        } else if (i == 1) {
            defending = true;
            result = phaseEnding
                ? "* You lower your guard as the phase comes to an end."
                : "* You didn't attack. Next swing is weaker.";
        } else if (i == MERCY_OPTION) {
            trust = TRUST_NEEDED;
            outcome = "spared";
            result = MERCY_LINE;
        } else {
            return;
        }
        setBattleText(result);
        battlePhase = B_RESULT;
        phaseT = 0f;
    }

    private void breakOption(int i) {
        if (i < 0 || i >= optBroken.length || optBroken[i]
            || !isBattleOptionEnabled(i)) return;
        optBroken[i] = true;
        optBreakT[i] = 0f;
        shakeAmount = Math.max(shakeAmount, 1.1f);
        triggerImpactFrame(0.45f);
        if (blip != null) blip.play(0.9f * GameSettings.sfxVolume(), 0.2f, 0f);
        boolean all = true;
        for (int j = 0; j < optBroken.length; j++) {
            if (isBattleOptionEnabled(j)) all &= optBroken[j];
        }
        if (all) { p3MenuDoneT = 0f; setBattleText("* ..."); }
        else setBattleText("* It won't work.");
    }

    private void updateFakeMenu(float d) {
        for (int i = 0; i < optBroken.length; i++) if (optBroken[i]) optBreakT[i] += d;
        if (p3MenuDoneT >= 0f) {
            p3MenuDoneT += d;
            if (p3MenuDoneT > 1.1f) afterResult();
        } else if (phaseT >= pickSeconds) {
            for (int i = 0; i < optBroken.length; i++) {
                if (isBattleOptionEnabled(i)) breakOption(i);
            }
        }
    }

    private void updatePhaseThreeStage(float d) {
        hintT = Math.max(0f, hintT - d);
        if (shatterT >= 0f) {
            shatterT += d;
            if (shatterT > SHATTER_LEN) { shatterT = -1f; disposeShatter(); }
        }
        if (battlePhase == B_NONE || battlePhase == B_END) { charShakeAmp = 0f; return; }
        float pos = songPosition();
        boolean voice = pos >= 0f && pos < P3_VOICE_END && battlePhase != B_FAKE_DEAD;
        charShakeAmp += ((voice ? 1f : 0f) - charShakeAmp) * Math.min(1f, d * (voice ? 8f : 3f));
        if (voice) {
            voiceGlitchT -= d;
            if (voiceGlitchT <= 0f) {
                voiceGlitchT = 0.1f + MathUtils.random() * 0.3f;
                monoLen = 0.08f + MathUtils.random() * 0.14f;
                monoT = monoLen;
                monoStrength = 0.3f;
                if (blip != null) blip.play(0.4f * GameSettings.sfxVolume(),
                    0.12f + MathUtils.random() * 0.35f, MathUtils.random() * 2f - 1f);
            }
        }
        if (arena.consumeMonochromeCue()) {
            monoLen = 0.28f;
            monoT = monoLen;
            monoStrength = 1f;
            triggerImpactFrame(0.6f);
            shakeAmount = Math.max(shakeAmount, 1.4f);
        }
        float bs = arena.consumeBlast();
        if (bs > 0f) shakeAmount = Math.max(shakeAmount, 0.38f * bs);
        if (arena.consumeColorHint()) hintT = 4.5f;
    }

    private void beginFakeDeath() {
        battlePhase = B_FAKE_DEAD;
        fakeT = 0f;
        fakeHold = true;
        disposeShatter();
        shatterCapture = false;
        shatterT = -1f;
        monoT = 0f;
        shakeAmount = 2.2f;
        flash = 1f;
        hitFlash = 1f;
        triggerImpactFrame(1f);
    }

    private void endFakeDeath() {
        arena.reviveFromFake();
        fakeHold = false;
        battlePhase = B_DODGE;
        initShatter();
        shatterT = 0f;
        triggerImpactFrame(1f);
        shakeAmount = 3f;
        flash = 1f;
        hitFlash = 0.6f;
    }

    private void initShatter() {
        float ix = visX + visW * 0.5f, iy = visY + visH * 0.5f;
        float tw = visW / SH_COLS, th = visH / SH_ROWS;
        for (int r = 0; r < SH_ROWS; r++) {
            for (int c = 0; c < SH_COLS; c++) {
                int i = r * SH_COLS + c;
                float dx = visX + (c + 0.5f) * tw - ix, dy = visY + (r + 0.5f) * th - iy;
                float dist = Math.max(30f, (float) Math.sqrt(dx * dx + dy * dy));
                float spd = 240f + MathUtils.random() * 520f + 90000f / (dist + 120f);
                tileVx[i] = dx / dist * spd + (MathUtils.random() - 0.5f) * 140f;
                tileVy[i] = dy / dist * spd + 120f + MathUtils.random() * 200f;
                tileRot[i] = (MathUtils.random() - 0.5f) * 460f;
            }
        }
    }

    private void afterResult() {
        phaseT = 0f;
        if (phaseEnding && outcome == null) {
            resolveOutcome();
            battlePhase = B_END;
        } else if (outcome != null) {
            battlePhase = B_END;
        } else {
            battlePhase = B_SHRINK;
            round++;
        }
    }

    private void finishBattle() {
        DialogueScript.Node cur = runner.current();
        if (outcome != null) runner.setFlag(outcome);
        if (phaseFour) {
            lunaBattleComplete = true;
            runner.setFlag("luna_good_ending",
                lunaDefendChoices + lunaReasonChoices > lunaAttackChoices);
        } else if (austineAttackChoices + austineDefendChoices > 0) {
            runner.setFlag("austine_attack_path", austineAttackChoices > austineDefendChoices);
            runner.setFlag("austine_defend_path", austineDefendChoices >= austineAttackChoices);
        }
        battlePhase = B_NONE;
        battleMix = 0f;
        battleUi = 0f;
        monoT = monoLen = monoStrength = 0f;
        p2HitIdx = 0;
        glitchTextT = 0f;
        maydayStrobe = -1;
        // A debug-started phase may not have a script battle node to complete.
        if (cur != null && cur.type == DialogueScript.Type.BATTLE) runner.completeBattle();
    }

    private boolean battleKey(int k) {
        int debugPhase = debugPhaseKey(k);
        if (debugPhase > 0) {
            jumpToPhase(debugPhase);
            return true;
        }
        if (battlePhase == B_FAKE_DEAD) return true;
        if (battlePhase == B_P2_INTRO || battlePhase == B_P3_INTRO || battlePhase == B_P4_INTRO) {
            if (phaseT > 0.4f) phaseT = PHASE_INTRO_TIME;
            return true;
        }
        if (battlePhase == B_LUNA_BREATHER) {
            if (phaseEnding) {
                if (k == Input.Keys.ENTER || k == Input.Keys.SPACE) advanceLunaBreather();
                return true;
            }
            if (lunaActionChosen) return true;
            if (k == Input.Keys.LEFT || k == Input.Keys.A) moveBattleMenuSelection(-1);
            else if (k == Input.Keys.RIGHT || k == Input.Keys.D) moveBattleMenuSelection(1);
            else if (k >= Input.Keys.NUM_1 && k < Input.Keys.NUM_1 + LUNA_ACTION_LABELS.length) {
                chooseLunaAction(k - Input.Keys.NUM_1);
            } else if (k == Input.Keys.ENTER || k == Input.Keys.SPACE) {
                chooseLunaAction(menuSel);
            }
            return true;
        }
        if (battlePhase == B_MENU) {
            if (k == Input.Keys.LEFT || k == Input.Keys.A) moveBattleMenuSelection(-1);
            else if (k == Input.Keys.RIGHT || k == Input.Keys.D) moveBattleMenuSelection(1);
            else if (k >= Input.Keys.NUM_1 && k < Input.Keys.NUM_1 + MENU_LABELS.length) {
                chooseBattleAction(k - Input.Keys.NUM_1);
            }
            else if (k == Input.Keys.ENTER || k == Input.Keys.SPACE) chooseBattleAction(menuSel);
        } else if (battlePhase == B_RESULT) {
            if (k == Input.Keys.ENTER || k == Input.Keys.SPACE) {
                if (battleTextDone()) afterResult();
                else bTextT = bRich.totalTime;
            }
        } else if (battlePhase == B_DEAD && phaseT > 0.8f) {
            if (k == Input.Keys.R || k == Input.Keys.ENTER || k == Input.Keys.SPACE) retryBattle();
            else if (k == Input.Keys.M) leave();
        }
        return true;
    }

    private void battleClick() {
        if (battlePhase == B_FAKE_DEAD) return;
        if (battlePhase == B_P2_INTRO || battlePhase == B_P3_INTRO || battlePhase == B_P4_INTRO) {
            if (phaseT > 0.4f) phaseT = PHASE_INTRO_TIME;
            return;
        }
        if (battlePhase == B_LUNA_BREATHER) {
            if (phaseEnding) {
                advanceLunaBreather();
            } else if (!lunaActionChosen) {
                int i = battleOptionAt();
                if (i >= 0) chooseLunaAction(i);
            }
        } else if (battlePhase == B_MENU) {
            int i = battleOptionAt();
            if (i >= 0) chooseBattleAction(i);
        } else if (battlePhase == B_RESULT) {
            if (battleTextDone()) afterResult();
            else bTextT = bRich.totalTime;
        } else if (battlePhase == B_DEAD && phaseT > 0.8f) {
            retryBattle();
        }
    }

    private float optionCenterX(int i) {
        return panelX + panelW * (0.2f + 0.3f * i);
    }

    private int battleOptionCount() {
        return MENU_LABELS.length;
    }

    private boolean isBattleOptionEnabled(int index) {
        if (phaseFour) return true;
        return index != MERCY_OPTION || phaseEnding;
    }

    private String battleOptionLabel(int index) {
        return phaseFour ? LUNA_ACTION_LABELS[index] : MENU_LABELS[index];
    }

    private void moveBattleMenuSelection(int direction) {
        int candidate = menuSel;
        for (int i = 0; i < MENU_LABELS.length; i++) {
            candidate = (candidate + direction + MENU_LABELS.length) % MENU_LABELS.length;
            if (isBattleOptionEnabled(candidate)) {
                menuSel = candidate;
                return;
            }
        }
    }

    private int battleOptionAt() {
        for (int i = 0; i < battleOptionCount(); i++) {
            if (!isBattleOptionEnabled(i)) continue;
            if (hit(optionCenterX(i) - 100f, panelY + 10f, 200f, 60f)) return i;
        }
        return -1;
    }

    private void startPhaseTwo(boolean withIntro) {
        battlePattern = PHASE_TWO_PATTERN;
        phaseTwo = true;
        phaseThree = false;
        phaseFour = false;
        phaseTwoOpened = true;
        phaseThreeOpened = false;
        fakeHold = false;
        battleMusicStarted = false;
        if (battleMusic != null) battleMusic.stop();
        if (phaseTwoMusic != null) {
            phaseTwoMusic.stop();
            phaseTwoMusic.setPosition(0f);
        }
        if (phaseThreeMusic != null) phaseThreeMusic.stop();
        if (phaseFourMusic != null) phaseFourMusic.stop();
        enemyHp = ENEMY_MAX_2;
        trust = 0;
        round = 0;
        nextSeq = 0;
        curSeq = 0;
        seqTitleT = 0f;
        pickSeconds = 4f;
        defending = false;
        openingPending = false;
        openingRoundActive = true;
        outcome = null;
        phaseEnding = false;
        menuSel = 0;
        bRich = null;
        monoT = monoLen = monoStrength = 0f;
        p2HitIdx = 0;
        glitchTextT = 0f;
        maydayStrobe = -1;
        arena.usePhaseTwo();
        arena.loadVis(Gdx.files.internal(BATTLE_VIS_2));
        arena.resetHp();
        battleUi = 1f;
        battleMix = 1f;
        phaseT = 0f;
        hitFlash = 0f;
        startBattleMusic();
        arena.startOpening(1f, songPosition() >= 0f ? songPosition() : 0f,
            arenaX + 4f, arenaY + 4f, arenaS - 8f, arenaS - 8f);
        battlePhase = withIntro ? B_P2_INTRO : B_DODGE;
    }

    private void startPhaseThree(boolean withIntro) {
        battlePattern = PHASE_THREE_PATTERN;
        phaseTwo = false;
        phaseThree = true;
        phaseFour = false;
        phaseTwoOpened = false;
        phaseThreeOpened = true;
        battleMusicStarted = false;
        if (battleMusic != null) battleMusic.stop();
        if (phaseTwoMusic != null) phaseTwoMusic.stop();
        if (phaseThreeMusic != null) { phaseThreeMusic.stop(); phaseThreeMusic.setPosition(0f); }
        if (phaseFourMusic != null) phaseFourMusic.stop();
        enemyHp = ENEMY_MAX_3;
        trust = 0;
        round = 0;
        nextSeq = 0;
        curSeq = 0;
        seqTitleT = 0f;
        pickSeconds = 4f;
        defending = false;
        openingPending = false;
        openingRoundActive = true;
        outcome = null;
        phaseEnding = false;
        menuSel = 0;
        bRich = null;
        resetPhaseThreeStage();
        arena.usePhaseThree();
        arena.loadVis(Gdx.files.internal(BATTLE_VIS_3));
        arena.resetHp();
        battleUi = 1f;
        battleMix = 1f;
        phaseT = 0f;
        hitFlash = 0f;
        startBattleMusic();
        float pos = songPosition();
        arena.startOpening(1f, pos >= 0f ? pos : 0f,
            arenaX + 4f, arenaY + 4f, arenaS - 8f, arenaS - 8f);
        battlePhase = withIntro ? B_P3_INTRO : B_DODGE;
    }

    private void startPhaseFour(boolean withIntro) {
        ensurePresentationAssets(LUNA_PRESENTATION);
        battlePattern = LUNA_PATTERN;
        phaseTwo = false;
        phaseThree = false;
        phaseFour = true;
        phaseTwoOpened = false;
        phaseThreeOpened = false;
        lunaBattleStarted = true;
        lunaBattleComplete = false;
        fakeHold = false;
        battleMusicStarted = false;
        cameraFxBlend = 0f;
        if (battleMusic != null) battleMusic.stop();
        if (phaseTwoMusic != null) phaseTwoMusic.stop();
        if (phaseThreeMusic != null) phaseThreeMusic.stop();
        if (phaseFourMusic != null) {
            phaseFourMusic.stop();
            phaseFourMusic.setPosition(0f);
        }
        enemyHp = ENEMY_MAX_4;
        lunaAttackChoices = 0;
        lunaDefendChoices = 0;
        lunaReasonChoices = 0;
        trust = 0;
        round = 0;
        nextSeq = 0;
        curSeq = 0;
        seqTitleT = 0f;
        pickSeconds = 4f;
        defending = false;
        openingPending = false;
        openingRoundActive = true;
        outcome = null;
        phaseEnding = false;
        menuSel = 0;
        bRich = null;
        monoT = monoLen = monoStrength = 0f;
        p2HitIdx = 0;
        glitchTextT = 0f;
        maydayStrobe = -1;
        arena.usePhaseLuna();
        arena.loadVis(Gdx.files.internal(BATTLE_VIS_4));
        arena.resetHp();
        battleUi = 1f;
        battleMix = 1f;
        phaseT = 0f;
        hitFlash = 0f;
        startBattleMusic();
        float pos = songPosition();
        arena.startOpening(1f, pos >= 0f ? pos : 0f,
            arenaX + 4f, arenaY + 4f, arenaS - 8f, arenaS - 8f);
        battlePhase = withIntro ? B_P4_INTRO : B_DODGE;
    }

    private void beginPhaseThreeOpening() {
        phaseTwo = false;
        phaseThree = true;
        phaseFour = false;
        phaseThreeOpened = true;
        if (battleMusic != null) battleMusic.stop();
        if (phaseTwoMusic != null) phaseTwoMusic.stop();
        if (phaseThreeMusic != null) { phaseThreeMusic.stop(); phaseThreeMusic.setPosition(0f); }
        if (phaseFourMusic != null) phaseFourMusic.stop();
        resetPhaseThreeStage();
        battlePhase = B_P3_INTRO;
        phaseT = 0f;
        curSeq = 0;
        nextSeq = 0;
        openingPending = false;
        openingRoundActive = true;
        battleMusicEnded = false;
        battleMix = 1f;
        battleUi = 1f;
        startBattleMusic();
        arena.usePhaseThree();
        arena.loadVis(Gdx.files.internal(BATTLE_VIS_3));
        arena.startOpening(1f, songPosition() >= 0f ? songPosition() : 0f,
            arenaX + 4f, arenaY + 4f, arenaS - 8f, arenaS - 8f);
    }

    private void resetPhaseThreeStage() {
        fakeHold = false;
        fakeT = 0f;
        shatterT = -1f;
        shatterCapture = false;
        disposeShatter();
        charShakeAmp = 0f;
        voiceGlitchT = 0.4f;
        hintT = 0f;
        monoT = monoLen = monoStrength = 0f;
        Arrays.fill(optBroken, false);
        Arrays.fill(optBreakT, 0f);
        p3MenuDoneT = -1f;
    }

    private void disposeShatter() {
        if (shatterShot != null) {
            shatterShot.getTexture().dispose();
            shatterShot = null;
        }
    }

    private void beginPhaseTwoOpening() {
        phaseTwo = true;
        phaseThree = false;
        phaseFour = false;
        phaseTwoOpened = true;
        phaseThreeOpened = false;
        fakeHold = false;
        if (battleMusic != null) battleMusic.stop();
        if (phaseThreeMusic != null) phaseThreeMusic.stop();
        if (phaseFourMusic != null) phaseFourMusic.stop();
        if (phaseTwoMusic != null) {
            phaseTwoMusic.stop();
            phaseTwoMusic.setPosition(0f);
        }
        battlePhase = B_P2_INTRO;
        phaseT = 0f;
        curSeq = 0;
        nextSeq = 0;
        openingPending = false;
        openingRoundActive = true;
        battleMusicEnded = false;
        battleMix = 1f;
        battleUi = 1f;
        startBattleMusic();
        arena.usePhaseTwo();
        arena.loadVis(Gdx.files.internal(BATTLE_VIS_2));
        arena.startOpening(1f, songPosition() >= 0f ? songPosition() : 0f,
            arenaX + 4f, arenaY + 4f, arenaS - 8f, arenaS - 8f);
    }

    private boolean fxPhase() {
        return battlePhase == B_SHRINK || battlePhase == B_DODGE || battlePhase == B_GROW
            || battlePhase == B_DEAD || battlePhase == B_FAKE_DEAD
            || battlePhase == B_P2_INTRO || battlePhase == B_P3_INTRO || battlePhase == B_P4_INTRO;
    }

    // Phase 2 signal breaks: timed mono hits, shake, impact frame, and heart zoom.
    private void updatePhaseTwoHits(float d) {
        glitchTextT = Math.max(0f, glitchTextT - d);
        if (battlePhase == B_NONE || battlePhase == B_END) return;
        float pos = songPosition();
        if (pos < 0f) return;
        while (p2HitIdx < P2_GLITCH_HITS.length && pos >= P2_GLITCH_HITS[p2HitIdx]) {
            p2HitIdx++;
            firePhaseTwoGlitch();
        }
        boolean mayday = pos >= P2_MAYDAY_START && pos < P2_MAYDAY_END;
        int strobe = mayday ? (int) ((pos - P2_MAYDAY_START) / P2_MAYDAY_STROBE) : -1;
        if (strobe >= 0 && strobe != maydayStrobe && blip != null) {
            blip.play(0.8f * GameSettings.sfxVolume(), (strobe & 1) == 0 ? 0.30f : 0.48f,
                (strobe & 1) == 0 ? -0.7f : 0.7f);
        }
        maydayStrobe = strobe;
    }

    private void firePhaseTwoGlitch() {
        monoLen = P2_GLITCH_DURATION;
        monoT = monoLen;
        monoStrength = 1f;
        triggerImpactFrame(1f);
        shakeAmount = Math.max(shakeAmount, 6f);
        flash = Math.max(flash, 1f);
        hitFlash = Math.max(hitFlash, 0.9f);
        glitchTextT = P2_GLITCH_DURATION;
        arena.signalBurst();
        if (blip != null) blip.play(1f * GameSettings.sfxVolume(), 0.18f, 0f);
    }

    // 0..1 window ng MAYDAY, may slide in at out
    private float maydayCinemaTarget() {
        if (battlePhase == B_NONE || battlePhase == B_END) return 0f;
        float pos = songPosition();
        if (pos < P2_MAYDAY_START || pos >= P2_MAYDAY_END) return 0f;
        float u = Math.min((pos - P2_MAYDAY_START) / 0.6f, (P2_MAYDAY_END - pos) / 0.6f);
        return MathUtils.clamp(u, 0f, 1f);
    }

    // MAYDAY uses white, beat-synchronized lines as a visual voice caption.
    private void drawPhaseTwoSignal(SpriteBatch batch) {
        float a = battleUi;
        if (a <= 0.01f) return;
        float pos = songPosition();
        if (pos >= P2_MAYDAY_START && pos < P2_MAYDAY_END) {
            float t = pos - P2_MAYDAY_START;
            int beat = (int) (t / P2_MAYDAY_STROBE);
            float oldSX = titleFont.getData().scaleX, oldSY = titleFont.getData().scaleY;
            titleFont.getData().setScale(oldSX * 1.45f, oldSY * 1.45f);
            glyph.setText(titleFont, "MAYDAY MAYDAY");
            float tw = glyph.width;
            // Each call is thrown off alternating sides and fades as it leaves the screen.
            for (int i = 0; i < 4; i++) {
                int n = beat - i;
                if (n < 0) continue;
                float age = t - n * P2_MAYDAY_STROBE;
                float life = P2_MAYDAY_STROBE * 2.1f;
                float fly = ease(age / life);
                float fade = 1f - ease((age - 0.18f) / (life - 0.18f));
                float pop = MathUtils.clamp(age / 0.07f, 0f, 1f);
                float al = fade * pop * a;
                if (al <= 0.01f) continue;
                float direction = (n & 1) == 0 ? -1f : 1f;
                float travel = visW * 0.5f + tw * 0.6f;
                float x = visX + (visW - tw) * 0.5f + direction * travel * fly;
                float y = visY + visH * (0.58f - i * 0.12f);
                titleFont.setColor(1f, 1f, 1f, al);
                titleFont.draw(batch, "MAYDAY MAYDAY", x, y);
            }
            titleFont.setColor(TEXT);
            titleFont.getData().setScale(oldSX, oldSY);
        }
        if (glitchTextT > 0f) {
            float g = MathUtils.clamp(glitchTextT / P2_GLITCH_DURATION, 0f, 1f);
            drawGlitchWord(batch, "SIGNAL LOST", visX + visW / 2f, visY + visH * 0.52f, g * a);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawBrokenOption(SpriteBatch batch, String label, float x, float y,
                                  float t, int idx, float alpha) {
        float life = 0.8f;
        if (t >= life) return;
        float u = t / life;
        glyph.setText(nameFont, label);
        float w = glyph.width;
        float a = alpha * (1f - u);
        nameFont.setColor(0.93f, 0.90f, 0.82f, a);
        nameFont.draw(batch, label, x + (float) Math.sin(t * 95f) * 4f * (1f - u), y - 80f * u * u);
        batch.setColor(0.93f, 0.90f, 0.82f, a);
        for (int j = 0; j < 18; j++) {
            float ang = (j * 20f + idx * 7f) * MathUtils.degreesToRadians;
            float spd = 70f + (j * 37 % 90);
            float px = x + w * ((j * 13 % 18) / 17f) + MathUtils.cos(ang) * spd * t;
            float py = y - 10f + MathUtils.sin(ang) * spd * t - 420f * t * t;
            float s = 2f + (j % 3) * 1.5f;
            batch.draw(pixel, px, py, s, s);
        }
        nameFont.setColor(TEXT);
        batch.setColor(Color.WHITE);
    }

    private void drawGlitchWord(SpriteBatch batch, String text, float cx, float y, float alpha) {
        float oldScaleX = titleFont.getData().scaleX;
        float oldScaleY = titleFont.getData().scaleY;
        titleFont.getData().setScale(oldScaleX * 2.1f, oldScaleY * 2.1f);
        glyph.setText(titleFont, text);
        float w = glyph.width;
        float h = titleFont.getCapHeight();
        float x = cx - w / 2f;
        float jx = (float) Math.sin(fxTime * 61f) * 12f + (float) Math.sin(fxTime * 143f) * 6f;
        float jy = (float) Math.cos(fxTime * 53f) * 7f;
        titleFont.setColor(1f, 0.04f, 0.12f, alpha * 0.82f);
        titleFont.draw(batch, text, x - 13f + jx, y + jy);
        titleFont.setColor(0.05f, 0.82f, 1f, alpha * 0.82f);
        titleFont.draw(batch, text, x + 13f + jx, y + jy);
        titleFont.setColor(1f, 1f, 1f, alpha);
        titleFont.draw(batch, text, x + jx, y + jy);
        batch.setColor(0f, 0f, 0f, alpha * 0.95f);
        batch.draw(pixel, x - 20f + jx, y + h * 0.42f, w + 40f, Math.max(8f, h * 0.18f));
        batch.setColor(1f, 1f, 1f, alpha * 0.95f);
        batch.draw(pixel, x - 20f - jx, y + h * 0.72f, w + 40f, Math.max(3f, h * 0.04f));
        batch.setColor(Color.WHITE);
        titleFont.setColor(TEXT);
        titleFont.getData().setScale(oldScaleX, oldScaleY);
    }

    private void updateBattle(float d, float realDelta, DialogueScript.Node cur, boolean moved) {
        fxTime += d;
        impactT = Math.max(0f, impactT - d);
        monoT = Math.max(0f, monoT - d);
        boolean cameraEffects = fxPhase() && !phaseFour;
        arena.setFxLive(cameraEffects);
        float cameraFxTarget = cameraEffects ? 1f : 0f;
        cameraFxBlend += (cameraFxTarget - cameraFxBlend)
            * Math.min(1f, d * (cameraFxTarget > cameraFxBlend ? 6f : 3.5f));
        if (battlePhase != B_NONE && battlePhase != B_FAKE_DEAD) {
            syncArena();
            arena.tickVisual(d, songPosition());
        }
        hitFlash = Math.max(0f, hitFlash - d * 3f);
        shakeAmount = Math.max(0f, shakeAmount - d * 3.5f);
        seqTitleT = Math.max(0f, seqTitleT - d);
        updateBattleMusic(realDelta);
        if (phaseTwo) {
            updatePhaseTwoHits(d);
            if (arena.consumePing() && blip != null) blip.play(0.6f * GameSettings.sfxVolume(), 1.9f, 0f);
            if (arena.consumeBlindEdge() != 0) firePhaseTwoGlitch();
        }
        if (phaseThree) updatePhaseThreeStage(d);
        float cinT = phaseTwo ? maydayCinemaTarget() : 0f;
        maydayCinema += (cinT - maydayCinema) * Math.min(1f, d * (cinT > maydayCinema ? 9f : 6f));

        if (battlePhase == B_NONE) {
            if (cur != null && cur.type == DialogueScript.Type.BATTLE && intro >= 0.8f && !leaving) {
                deaths = 0;
                startBattle(cur.text);
            }
            return;
        }

        float uiTarget = battlePhase == B_END ? 0f : 1f;
        battleUi = MathUtils.clamp(battleUi + (uiTarget > battleUi ? d / 0.4f : -d / 0.5f), 0f, 1f);
        if (bRich != null && bTextT < bRich.totalTime) bTextT += d;

        if ((battlePhase == B_MENU
            || (battlePhase == B_LUNA_BREATHER && !phaseEnding && !lunaActionChosen))
            && moved && !confirmQuit && !logOpen) {
            int i = battleOptionAt();
            if (i >= 0) menuSel = i;
        }

        switch (battlePhase) {
            case B_INTRO:
                phaseT += d;
                if (phaseT > 1.6f && battleTextDone()) enterMenu();
                break;
            case B_MENU:
                phaseT += d;
                if (phaseThree && !phaseEnding) updateFakeMenu(d);
                else if (phaseT >= pickSeconds) chooseBattleAction(1);
                break;
            case B_RESULT:
                if (battleTextDone()) {
                    phaseT += d;
                    if (phaseT > RESULT_HOLD) afterResult();
                }
                break;
            case B_SHRINK:
                battleMix = Math.min(1f, battleMix + d / BOX_SHRINK_TIME);
                if (battleMix >= 1f) {
                    battlePhase = B_DODGE;
                    if (phaseTwo && !phaseTwoOpened) {
                        beginPhaseTwoOpening();
                    } else if (phaseThree && !phaseThreeOpened) {
                        beginPhaseThreeOpening();
                    } else if (openingPending) {
                        openingPending = false;
                        openingRoundActive = true;
                        curSeq = 0;
                        arena.startOpening(1f, songPosition(),
                            arenaX + 4f, arenaY + 4f, arenaS - 8f, arenaS - 8f);
                    } else {
                        int idx = Math.min(nextSeq, arena.sequenceCount() - 1);
                        arena.startSequence(idx, defending ? 0.5f : 1f, songPosition(),
                            arenaX + 4f, arenaY + 4f, arenaS - 8f, arenaS - 8f);
                        curSeq = idx;
                        nextSeq = idx + 1;
                        defending = false;
                    }
                }
                break;
            case B_DODGE:
                syncArena();
                BattleArena.Result r = arena.update(d, songPosition());
                int started = arena.consumeSeqStart();
                if (started >= 0) {
                    String roman = ROMAN[Math.min(started, ROMAN.length - 1)];
                    seqTitle = "[ " + roman + " - " + arena.sequenceName(started) + " ]";
                    seqTitleT = SEQ_TITLE_TIME;
                    if (phaseTwo || phaseThree) triggerImpactFrame(0.85f);
                }
                if (phaseTwo) arena.consumeMonochromeCue();
                if (arena.consumeHit()) {
                    hitFlash = 1f;
                    shakeAmount = 1.0f;
                }
                if (arena.consumeDrop()) {
                    if (!phaseFour) {
                        if (phaseTwo || phaseThree) triggerImpactFrame(1f);
                        shakeAmount = 2.4f;
                        flash = 1f;
                        hitFlash = 0.5f;
                        characterShakeTime = SHAKE_TIME;
                        dialogueShakeTime = SHAKE_TIME;
                    }
                }
                if (r == BattleArena.Result.DEAD) {
                    if (phaseThree && arena.consumeFakeDeath()) {
                        beginFakeDeath();
                    } else {
                        Gdx.app.log("BALANCE", "DIED in seq " + (curSeq + 1) + " "
                            + arena.sequenceName(curSeq) + " at song " + songPosition());
                        battlePhase = B_DEAD;
                        phaseT = 0f;
                    }
                } else if (r == BattleArena.Result.DONE) {
                    Gdx.app.log("BALANCE", (phaseThree ? "P3" : phaseTwo ? "P2" : "P1")
                        + " seq " + (curSeq + 1) + "/" + arena.sequenceCount() + " "
                        + arena.sequenceName(curSeq) + "  hits=" + arena.hitsThisRound()
                        + "  hp=" + arena.hp() + "/" + BattleArena.MAX_HP + "  deaths=" + deaths);
                    if (openingRoundActive) {
                        openingRoundActive = false;
                        nextSeq = 1;
                        round++;
                    }
                    if (nextSeq >= arena.sequenceCount() && outcome == null) {
                        phaseEnding = true;
                    }
                    battlePhase = B_GROW;
                }
                break;
            case B_GROW:
                battleMix = Math.max(0f, battleMix - d / BOX_GROW_TIME);
                if (battleMix <= 0f) {
                    if (outcome != null) {
                        battlePhase = B_END;
                        phaseT = 0f;
                    } else {
                        enterMenu();
                    }
                }
                break;
            case B_LUNA_BREATHER:
                phaseT += d;
                if (phaseEnding) {
                    if (phaseT >= 2.8f && battleTextDone()) {
                        battlePhase = B_END;
                        phaseT = 0f;
                    }
                } else if (lunaChoiceDeadlineReached()) {
                    if (!lunaActionChosen) chooseLunaAction(1);
                    battlePhase = B_SHRINK;
                    phaseT = 0f;
                }
                break;
            case B_DEAD:
                phaseT += d;
                break;
            case B_FAKE_DEAD:
                fakeT += d;
                if (fakeT >= P3_FAKE_DEATH_TIME) {
                    if (shatterShot != null) endFakeDeath();
                    else shatterCapture = true;
                }
                break;
            case B_END:
                phaseT += d;
                if (phaseT > 0.7f) finishBattle();
                break;
            case B_P2_INTRO:
            case B_P3_INTRO:
            case B_P4_INTRO: {
                phaseT += d;
                syncArena();
                BattleArena.Result pr = arena.update(d, songPosition());
                int pstarted = arena.consumeSeqStart();
                if (pstarted >= 0) {
                    curSeq = pstarted;
                }
                if (phaseTwo) arena.consumeMonochromeCue();
                if (pr == BattleArena.Result.DEAD) {
                    battlePhase = B_DEAD;
                    phaseT = 0f;
                } else if (phaseT >= PHASE_INTRO_TIME) {
                    battlePhase = B_DODGE;
                }
                break;
            }
            default:
                break;
        }
    }

    // camera

    private float fitWorldScale(float desired, float rot) {
        float half = arenaS / 2f;
        float radians = Math.abs(rot) * MathUtils.degreesToRadians;
        float extent = half * (Math.abs(MathUtils.cos(radians)) + Math.abs(MathUtils.sin(radians)));
        float maxX = (visW / 2f - BATTLE_CAMERA_MARGIN) / extent;
        float maxY = (visH / 2f - BATTLE_CAMERA_MARGIN) / extent;
        return MathUtils.clamp(desired, 1f, Math.max(1f, Math.min(maxX, maxY)));
    }

    private float lunaCinematicFocus(float songPos) {
        if (songPos < 0f) return 0f;
        float focus = Math.max(lunaFocusWindow(songPos, 64f, 77f, 0.34f),
            lunaFocusWindow(songPos, 144f, 160f, 0.72f));
        focus = Math.max(focus, lunaFocusWindow(songPos, 184f, 196f, 0.38f));
        focus = Math.max(focus, lunaFocusWindow(songPos, 200f, 211.5f, 0.48f));
        focus = Math.max(focus, lunaFocusWindow(songPos, 216f, 231f, 0.40f));
        focus = Math.max(focus, lunaFocusWindow(songPos, 236f, 248f, 0.55f));
        return focus * BattleChart.table(BattleChart.P4_SECT, songPos);
    }

    private float lunaFocusWindow(float songPos, float start, float end, float strength) {
        float fadeIn = ease((songPos - start) / 2f);
        float fadeOut = ease((end - songPos) / 2f);
        return strength * Math.min(fadeIn, fadeOut);
    }

    private float fitWorldCenter(float center, float start, float size, float extent, float scale) {
        float inset = extent * scale + BATTLE_CAMERA_MARGIN;
        float min = start + inset;
        float max = start + size - inset;
        return min > max ? start + size / 2f : MathUtils.clamp(center, min, max);
    }

    // render

    @Override
    public void render(float delta) {
        delta = Math.min(delta, 0.05f);
        float gd = (confirmQuit || logOpen) ? 0f : delta; // game time stops while a popup is open
        if (saveSlot >= 0 && gd > 0f) {
            savedPlaySeconds += gd;
            saveTimer += gd;
            if (saveTimer >= 10f) {
                saveProgress();
                saveTimer = 0f;
            }
        }
        time += delta;
        grainU += delta * 0.015f;
        grainV += delta * 0.01f;
        intro = Math.min(1f, intro + delta / INTRO_TIME);
        characterShakeTime = Math.max(0f, characterShakeTime - gd);
        dialogueShakeTime = Math.max(0f, dialogueShakeTime - gd);
        talkHop = Math.max(0f, talkHop - gd * 3.5f);
        flash = Math.max(0f, flash - gd * 2.2f);
        if (crossFade < 1f) {
            crossFade = Math.min(1f, crossFade + gd / 0.3f);
            if (crossFade >= 1f) previousSprite = null;
        }

        camera.position.set(Main.WORLD_WIDTH / 2f, Main.WORLD_HEIGHT / 2f, 0f);
        camera.update();
        updateVisibleArea();
        computeLayout();

        int mxs = Gdx.input.getX(), mys = Gdx.input.getY();
        boolean pointerAvailable = pointerAvailable();
        boolean moved = pointerAvailable && (mxs != lastMx || mys != lastMy);
        lastMx = mxs;
        lastMy = mys;
        toWorld(mxs, mys);
        updateArenaPointer(pointerAvailable);

        if (runner.consumeShake()) {
            characterShakeTime = SHAKE_TIME;
            dialogueShakeTime = SHAKE_TIME;
        }
        if (runner.consumeMindSpike()) {
            characterShakeTime = Math.max(characterShakeTime, SHAKE_TIME * 0.85f);
            dialogueShakeTime = Math.max(dialogueShakeTime, SHAKE_TIME * 0.6f);
        }
        if (runner.consumeFlash()) flash = 1f;

        DialogueScript.Node current = runner.current();
        updateChapter(gd, current);
        current = runner.current();
        updateBattle(gd, delta, current, moved);
        current = runner.current();
        if (!runner.expression().equals(shownExpression)) {
            previousSprite = sprites.get(shownExpression);
            shownExpression = runner.expression();
            crossFade = 0f;
        }

        if (current != null && current.type == DialogueScript.Type.LINE && current != line) startLine(current);
        if (current != null && current.type == DialogueScript.Type.CHOICE && current != choiceNode) {
            choiceNode = current;
            selectedChoice = 0;
            hoveredChoice = -1;
            choiceKeyboardFocused = false;
            selectionAnimation = -1f;
            choiceTime = 0f;
            pressureT = 0f;
            if (choicePop.length < current.choices.size()) {
                int size = current.choices.size();
                choicePop = Arrays.copyOf(choicePop, size);
                choiceDrawPlayed = Arrays.copyOf(choiceDrawPlayed, size);
                choiceFlipProgress = Arrays.copyOf(choiceFlipProgress, size);
            }
            for (int i = 0; i < choicePop.length; i++) {
                choicePop[i] = 0f;
                choiceDrawPlayed[i] = false;
                choiceFlipProgress[i] = 0f;
            }
            skipMode = false;
            auto = false;
        }
        // Austine leads to Luna, then the school map hands off to Basilyo.
        if (runner.isFinished() && !leaving) {
            if (dialoguePresentation != null) {
                if (dialoguePresentation == LUNA_PRESENTATION) {
                    if (!lunaBattleStarted) startPhaseFour(true);
                    else if (lunaBattleComplete) leaveToSchoolMap();
                } else if (dialoguePresentation == BASILYO_PRESENTATION) {
                    leaveToContinuation();
                }
            } else if (!phaseTwo && !phaseThree && !phaseFour) {
                deaths = 0;
                startPhaseTwo(true);
            } else if (phaseTwo && !phaseThree) {
                if (battlePhase == B_NONE) {
                    deaths = 0;
                    startPhaseThree(true);
                }
            } else if (phaseFour) {
                leave();
            } else if (battlePhase == B_NONE) {
                leaveToLunaPhaseOne();
            }
        }
        boolean fighting = battlePhase != B_NONE;
        boolean choices = choicesOpen();
        boolean chapter = chapterActive();
        updateSystemCursor();
        if (choices && !confirmQuit && !logOpen) {
            if (moved) choiceKeyboardFocused = false;
            if (!choiceKeyboardFocused) {
                hoveredChoice = pointerAvailable ? choiceAt() : -1;
                if (hoveredChoice >= 0) selectedChoice = hoveredChoice;
            }
        } else {
            hoveredChoice = -1;
            choiceKeyboardFocused = false;
        }

        Texture currentPortrait = portraitFor(line);
        if (currentPortrait != null) portraitTexture = currentPortrait;
        boolean showPortrait = !fighting && currentPortrait != null;
        float textX = showPortrait ? portX + portW + 28f : panelX + 40f;
        float rightLimit = panelX + panelW - 48f;
        float textWidth = Math.max(50f, rightLimit - textX);

        if (rich != null && Math.abs(layoutWidth - textWidth) > 0.5f) {
            rich.layout(dialogueFont, textWidth);
            layoutWidth = textWidth;
        }
        float battleTextW = panelW - 88f;
        if (bRich != null && Math.abs(bLayoutW - battleTextW) > 0.5f) {
            bRich.layout(dialogueFont, battleTextW);
            bLayoutW = battleTextW;
        }

        // Typewriter for dialogue
        if (rich != null && textTime < rich.totalTime && !fighting && !chapter) textTime += gd;
        boolean typing = rich != null && textTime < rich.totalTime;
        if (rich != null && !fighting) {
            int before = revealed;
            boolean playBlip = false;
            while (revealed < rich.chars.size() && rich.chars.get(revealed).revealTime <= textTime) {
                if (!Character.isWhitespace(rich.chars.get(revealed).value) && (revealed & 1) == 0) {
                    playBlip = true;
                }
                revealed++;
            }
            if (playBlip && dialogueBlip != null && revealed - before <= 3 && gd > 0f) {
                float pitch = dialogueBlipPitch() * (0.96f + MathUtils.random() * 0.08f);
                dialogueBlip.play(0.25f * GameSettings.voiceVolume(), pitch, 0f);
            }
        }

        // Skip and auto
        boolean ctrl = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
        boolean skipping = (ctrl || skipMode) && !fighting;
        if (!leaving && !fighting && gd > 0f && intro >= 0.8f && current != null && current == line
            && current.type == DialogueScript.Type.LINE) {
            if (skipping) {
                if (typing) {
                    textTime = rich.totalTime;
                    revealed = rich.chars.size();
                }
                skipTimer += gd;
                if (skipTimer >= SKIP_INTERVAL) {
                    skipTimer = 0f;
                    runner.next();
                }
            } else if (auto && !typing) {
                autoTimer += gd;
                if (autoTimer >= AUTO_DELAY + line.text.length() * 0.02f) {
                    autoTimer = 0f;
                    runner.next();
                }
            }
        }

        // Animations for the tag, portrait and choices
        boolean tagWanted = !fighting && line != null && !line.speaker.isEmpty();
        tagVisibility = MathUtils.clamp(tagVisibility + (tagWanted ? gd / 0.25f : -gd / 0.2f), 0f, 1f);
        boolean portraitWanted = showPortrait;
        portraitVisibility = MathUtils.clamp(
            portraitVisibility + (portraitWanted ? gd / 0.3f : -gd / 0.2f), 0f, 1f);
        if (choices) {
            choiceTime += gd;
            if (current != null) {
                for (int i = 0; i < current.choices.size(); i++) {
                    if (!choiceDrawPlayed[i] && choiceTime >= i * 0.1f) {
                        playCardSound(cardDrawSfx, 0.65f);
                        choiceDrawPlayed[i] = true;
                    }
                }
            }
            if (!confirmQuit && !logOpen && current != null && current.timeLimit > 0f
                && choiceTime > 0.4f) {
                pressureT += gd;
                if (pressureT >= current.timeLimit) {
                    logSpeaker.add("");
                    logText.add("> (You stayed silent.)");
                    runner.timeout();
                    pressureT = 0f;
                    choiceNode = null;
                    choiceTime = 0f;
                    hoveredChoice = -1;
                    selectedChoice = 0;
                    choiceKeyboardFocused = false;
                    current = runner.current();
                    if (current != null && current.type == DialogueScript.Type.LINE && current != line) {
                        startLine(current);
                    }
                }
            }
        } else {
            choiceTime = 0f;
        }
        float choiceTarget = choiceKeyboardFocused ? selectedChoice : hoveredChoice;
        selectionAnimation += (choiceTarget - selectionAnimation) * Math.min(1f, delta * 14f);
        int popFocus = choiceKeyboardFocused ? selectedChoice : hoveredChoice;
        for (int i = 0; i < choicePop.length; i++) {
            float target = choices && i == popFocus ? 1f : 0f;
            choicePop[i] += (target - choicePop[i]) * Math.min(1f, delta * 12f);
            float flip = MathUtils.clamp(choicePop[i], 0f, 1f);
            float previousFlip = choiceFlipProgress[i];
            if (choices && ((previousFlip < 0.5f && flip >= 0.5f)
                || (previousFlip >= 0.5f && flip < 0.5f))) {
                playCardSound(cardFlipSfx, 0.55f);
            }
            choiceFlipProgress[i] = flip;
        }

        if (leaving) {
            fadeOut = Math.min(1f, fadeOut + delta / 0.2f);
            if (fadeOut >= 1f && !transitioned) {
                transitioned = true;
                if (leaveTarget == LeaveTarget.SCHOOL_MAP) {
                    game.transitionFromBlack(
                        new SchoolMapScreen(game, saveSlot, savedPlaySeconds));
                } else if (leaveTarget == LeaveTarget.CONTINUATION) {
                    game.transitionFromBlack(new ToBeContinuedScreen(game));
                } else {
                    game.transitionFromBlack(new MenuScreen(game));
                }
            }
        }

        // drawing
        float boxEase = ease((intro - 0.15f) / 0.6f);
        float boxOffsetY = -(1f - boxEase) * (panelH + 48f);
        float be = ease(battleMix);
        float charAlpha = ease((intro - 0.3f) / 0.7f) * MathUtils.lerp(1f, 0.55f, be);

        ScreenUtils.clear(0f, 0f, 0f, 1f);
        float sceneShake = Math.max(shakeAmount, dialogueShakeTime / SHAKE_TIME)
            * (fighting ? BATTLE_SHAKE_GAIN : 1f);
        float shakeX = 0f, shakeY = 0f;
        if (sceneShake > 0.01f) {
            shakeX = MathUtils.random(-8f, 8f) * sceneShake;
            shakeY = MathUtils.random(-6f, 6f) * sceneShake;
        }
        float offX = 0f, offY = 0f, rot = 0f, scale = 1f, focus = 0f;
        if (fighting && phaseFour) {
            offX = arena.lunaCamX();
            offY = arena.lunaCamY();
            rot = arena.lunaCamRot();
            focus = lunaCinematicFocus(songPosition());
        } else if (fighting && cameraFxBlend > 0.001f) {
            offX += arena.fxX() * cameraFxBlend;
            offY += arena.fxY() * cameraFxBlend;
            rot = arena.fxRot() * cameraFxBlend;
            scale = MathUtils.lerp(1f, arena.fxScale(), cameraFxBlend);
            focus = arena.fxFocus() * cameraFxBlend;
        }
        // From 0:10 to 0:20, the broadcast pulls the camera toward the heart.
        float camFocus = Math.max(focus, maydayCinema * 0.62f);
        camera.update();
        viewport.apply(false);
        SpriteBatch batch = game.batch;
        batch.setProjectionMatrix(camera.combined);
        float worldScale = 1f, pivotX = 0f, pivotY = 0f;
        if (fighting) {
            float acx = arenaX + arenaS / 2f + arena.arenaShiftX();
            float acy = arenaY + arenaS / 2f + arena.arenaShiftY();
            // The arena rotates around its own axes, so include its frame when fitting it.
            float boxSpin = be >= 0.99f && !phaseFour ? arena.spinAngle() : 0f;
            float radians = Math.abs(rot + boxSpin) * MathUtils.degreesToRadians;
            float extent = arenaS / 2f * (Math.abs(MathUtils.cos(radians)) + Math.abs(MathUtils.sin(radians)));
            float requestedScale = phaseFour
                ? scale * MathUtils.lerp(1f, LUNA_FOCUS_ZOOM, camFocus) * arena.lunaCamScale()
                : scale * MathUtils.lerp(1f, FOCUS_ZOOM, camFocus);
            worldScale = fitWorldScale(requestedScale, rot + boxSpin);
            float baseX = fitWorldCenter(acx + offX, visX, visW, extent, worldScale);
            float baseY = fitWorldCenter(acy + offY, visY, visH, extent, worldScale);
            pivotX = MathUtils.lerp(acx, arena.heartX(), camFocus);
            pivotY = MathUtils.lerp(acy, arena.heartY(), camFocus);
            float viewCx = MathUtils.lerp(baseX, visX + visW / 2f, camFocus) + shakeX;
            float viewCy = MathUtils.lerp(baseY, visY + visH / 2f, camFocus) + shakeY;
            worldTransform.idt()
                .translate(viewCx, viewCy, 0f)
                .rotate(0f, 0f, 1f, rot)
                .scale(worldScale, worldScale, 1f)
                .translate(-pivotX, -pivotY, 0f);
            // Preserve the transform so pointer coordinates can be converted back into arena space.
            arenaViewCx = viewCx;
            arenaViewCy = viewCy;
            arenaPivotX = pivotX;
            arenaPivotY = pivotY;
            arenaRot = rot;
            arenaScale = worldScale;
            arenaPointerReady = true;
            arenaScreenTop = viewCy + (acy - pivotY) * worldScale + extent * worldScale;
            arenaTransform.set(worldTransform);
            if (boxSpin != 0f) {
                arenaTransform.translate(acx, acy, 0f).rotate(0f, 0f, 1f, boxSpin)
                    .translate(-acx, -acy, 0f);
            }
            arenaScreenTop = viewCy + (acy - pivotY) * worldScale + extent * worldScale;
        }

        batch.begin();
        // Apply nine full-screen monochrome impacts.
        boolean monochromeActive = (phaseTwo || phaseThree) && monoShader != null && monoT > 0f;
        if (monochromeActive) {
            batch.setShader(monoShader);
            float mf = monoLen > 0f ? MathUtils.clamp(monoT / monoLen, 0f, 1f) : 0f;
            monoShader.setUniformf("u_mono", monoStrength * mf);
            monoShader.setUniformf("u_static", mf);
            monoShader.setUniformf("u_seed", fxTime);
        }
        if (fighting) batch.setTransformMatrix(worldTransform);

        // Scene
        float zoom = 1.04f + 0.015f * (float) Math.sin(time * 0.22f);
        if (dialoguePresentation != null || phaseFour) batch.setColor(Color.WHITE);
        else batch.setColor(0.74f, 0.7f, 0.66f, 1f);
        Texture sceneBackground = (dialoguePresentation != null || phaseFour)
            && presentationBackground != null ? presentationBackground : background;
        drawCover(batch, sceneBackground,
            sceneX, sceneY, sceneW, sceneH, zoom,
            (float) Math.sin(time * 0.11f) * 0.0035f, (float) Math.cos(time * 0.09f) * 0.0025f);
        drawFrame(batch, sceneX, sceneY, sceneW, sceneH, 1.5f, 0.82f);
        drawCharacter(batch, charAlpha);
        if (phaseFour && !lunaBattleComplete) drawLunaBattleSprite(batch, charAlpha);
        batch.setTransformMatrix(identityTransform);
        float mindFear = dialogueMind() / (float) DialogueRunner.STAT_MAX;
        if (mindFear > 0.35f && !chapter) {
            batch.setColor(0.05f, 0f, 0.02f, (mindFear - 0.35f) * 0.55f);
            batch.draw(pixel, visX, visY, visW, visH);
        }
        if (flash > 0.01f) {
            batch.setColor(1f, 1f, 1f, flash * 0.75f);
            batch.draw(pixel, visX, visY, visW, visH);
        }
        if (hitFlash > 0.01f) {
            batch.setColor(0.8f, 0f, 0f, hitFlash * 0.35f);
            batch.draw(pixel, visX, visY, visW, visH);
        }
        if (choices) {
            batch.setColor(0f, 0f, 0f, 0.4f * ease(choiceTime / 0.25f));
            batch.draw(pixel, visX, visY, visW, visH);
        }
        if (fighting) batch.setTransformMatrix(worldTransform);

        // panel, pumapasok sa battle square
        float pY = panelY + boxOffsetY;
        float bx = MathUtils.lerp(panelX, arenaX, be);
        float bw = MathUtils.lerp(panelW, arenaS, be);
        float bh = MathUtils.lerp(panelH, arenaS, be);
        float by = MathUtils.lerp(pY, arenaY, be);
        // phase 2: the walls breathe with the playfield
        if (fighting && be > 0.99f) {
            float ins = arenaInset();
            bx += ins; by += ins; bw -= ins * 2f; bh -= ins * 2f;
        }
        float boxX = bx + (fighting ? be * arena.arenaShiftX() : 0f);
        float boxY = by + (fighting ? be * arena.arenaShiftY() : 0f);
        float pulse = arena.pulse();
        if (fighting) {
            float bs = worldScale * 0.9f;
            arena.drawBackdrop(batch, pixel, pivotX - visW / 2f / bs, pivotY - visH / 2f / bs,
                visW / bs, visH / bs, battleUi);
        }

        if (fighting) batch.setTransformMatrix(arenaTransform);
        drawBattleBox(batch, be, boxEase, boxX, boxY, bw, bh, pulse);
        if (fighting) batch.setTransformMatrix(worldTransform);

        // Battle contents
        if (fighting) {
            if (battlePhase == B_DODGE || battlePhase == B_DEAD || battlePhase == B_FAKE_DEAD
                || battlePhase == B_P2_INTRO || battlePhase == B_P3_INTRO || battlePhase == B_P4_INTRO) {
                arena.draw(batch, pixel, 1f);
            }
            batch.setTransformMatrix(identityTransform);
            float textA = battleUi * (1f - be);
            if (bRich != null && textA > 0.01f && battlePhase != B_DODGE
                && battlePhase != B_DEAD && battlePhase != B_FAKE_DEAD) {
                drawRichText(batch, bRich, bTextT, panelX + 44f, pY + panelH - 34f,
                    dialogueFont.getLineHeight(), textA);
            }
            if (battlePhase == B_LUNA_BREATHER) drawLunaBreather(batch, battleUi);
            if (battlePhase == B_MENU) drawBattleMenu(batch, battleUi);
        }

        // Fade this effect independently.
        if (fighting) arena.drawOverlay(batch, pixel, visX, visY, visW, visH, worldTransform);
        if (fighting) {
            batch.setTransformMatrix(identityTransform);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            drawImpactFrames(batch);
            drawMaydayCinema(batch);
            drawColorHint(batch);
            drawSeqTitle(batch);
            batch.setTransformMatrix(worldTransform);
            drawBattleHud(batch,
                battlePhase == B_P2_INTRO || battlePhase == B_P3_INTRO || battlePhase == B_P4_INTRO
                    ? 0f : battleUi);
            batch.setTransformMatrix(identityTransform);
        }
        // text ng broadcast sa taas
        if (phaseTwo && (battlePhase == B_DODGE || battlePhase == B_P2_INTRO))
            drawPhaseTwoSignal(batch);

        // Portrait, name plate, dialogue text
        if (!fighting) {
            drawPortrait(batch, boxOffsetY);
            drawNameTag(batch, pY, boxEase, showPortrait ? portX + portW + 28f : panelX + 40f);
            drawStateMeters(batch, boxEase * (chapter ? 0f : 1f));
            if (rich != null && line != null) {
                drawRichText(batch, rich, textTime, textX, pY + panelH - 62f,
                    dialogueFont.getLineHeight(), boxEase);
                if (!typing && !leaving && intro >= 0.9f && !choices
                    && (current == null || current.type == DialogueScript.Type.LINE)) {
                    float bob = (float) Math.sin(time * 5f) * 3f;
                    drawArrow(batch, panelX + panelW - 40f, pY + 24f + bob);
                }
            }
        }

        if (quickVisible()) drawQuickMenu(batch, skipping);

        if (choices && current != null && current.type == DialogueScript.Type.CHOICE) {
            drawChoiceCards(batch, current);
            if (current.timeLimit > 0f) drawPressure(batch, current);
        }

        if (battlePhase == B_DEAD) drawGameOver(batch);
        if (battlePhase == B_FAKE_DEAD) drawFakeDeath(batch);
        if (battlePhase == B_P2_INTRO || battlePhase == B_P3_INTRO || battlePhase == B_P4_INTRO)
            drawPhaseTwoIntro(batch);

        batch.setColor(1f, 1f, 1f, 0.32f);
        batch.draw(grain, visX, visY, visW, visH,
            grainU, grainV, grainU + visW / GRAIN_SIZE, grainV + visH / GRAIN_SIZE);
        batch.setColor(Color.WHITE);
        batch.draw(vignette, visX, visY, visW, visH);
        if (!phaseFour) drawShatter(batch);

        if (chapter) drawChapter(batch);
        if (logOpen) drawLog(batch);
        if (confirmQuit) drawConfirm(batch);

        float black = Math.max(1f - MathUtils.clamp(intro / 0.5f, 0f, 1f), fadeOut);
        if (black > 0.01f) {
            batch.setColor(0f, 0f, 0f, black);
            batch.draw(pixel, visX, visY, visW, visH);
        }
        batch.setColor(Color.WHITE);
        if (monochromeActive) batch.setShader(null);
        batch.end();
        if (shatterCapture && battlePhase == B_FAKE_DEAD && shatterShot == null) {
            shatterShot = ScreenUtils.getFrameBufferTexture();
            shatterCapture = false;
        }
        resetCamera();
    }

    private void resetCamera() {
        camera.up.set(0f, 1f, 0f);
        camera.direction.set(0f, 0f, -1f);
        camera.zoom = 1f;
        camera.position.set(Main.WORLD_WIDTH / 2f, Main.WORLD_HEIGHT / 2f, 0f);
        camera.update();
    }

    // drawing pieces

    private void drawSeqTitle(SpriteBatch batch) {
        if (seqTitleT <= 0f || seqTitle.isEmpty() || battlePhase == B_DEAD) return;
        float in = ease((SEQ_TITLE_TIME - seqTitleT) / 0.35f);
        float out = MathUtils.clamp(seqTitleT / 0.6f, 0f, 1f);
        float a = Math.min(in, out) * battleUi;
        if (a <= 0.01f) return;
        glyph.setText(nameFont, seqTitle);
        float x = clampHudX(visX + visW / 2f - glyph.width / 2f, glyph.width);
        float y = clampHudY(arenaScreenTop + 16f + (1f - in) * 12f, nameFont.getLineHeight());
        nameFont.setColor(TEXT.r, TEXT.g, TEXT.b, a);
        nameFont.draw(batch, seqTitle, x, y);
        batch.setColor(0.78f, 0.09f, 0.14f, 0.8f * a);
        batch.draw(pixel, x, y - 8f - nameFont.getCapHeight(), glyph.width * in, 1.5f);
        nameFont.setColor(TEXT);
        batch.setColor(Color.WHITE);
    }

    private void drawRichText(SpriteBatch batch, RichText r, float t, float x0, float y0,
                              float lineH, float alpha) {
        List<RichText.Ch> cs = r.chars;
        for (int i = 0; i < cs.size(); i++) {
            RichText.Ch ch = cs.get(i);
            float age = t - ch.revealTime;
            if (age < 0f) break;
            if (Character.isWhitespace(ch.value)) continue;

            float pop = Math.min(1f, age / 0.14f);
            float x = x0 + ch.x;
            float y = y0 - ch.line * lineH + (1f - pop) * 5f;
            if (ch.shake) {
                x += (float) Math.sin(time * 60f + i * 12.9f) * 1.3f;
                y += (float) Math.cos(time * 53f + i * 7.1f) * 1.3f;
            }
            if (ch.wave) y += (float) Math.sin(time * 7f + ch.x * 0.05f) * 2.6f;
            dialogueFont.setColor(ch.color.r, ch.color.g, ch.color.b, pop * alpha);
            dialogueFont.draw(batch, str(ch.value), x, y);
        }
        dialogueFont.setColor(TEXT);
    }

    private void drawPortrait(SpriteBatch batch, float offY) {
        float v = ease(portraitVisibility);
        if (portraitTexture == null || v <= 0.01f) return;
        float s = 0.92f + 0.08f * v;
        float w = portW * s, h = portH * s;
        float x = portX + (portW - w) / 2f;
        float y = portY + (portH - h) / 2f + offY;
        float inset = 5f;
        batch.setColor(0f, 0f, 0f, v);
        batch.draw(pixel, x - 5f, y - 5f, w + 10f, h + 10f);
        float fear = dialogueMind() / (float) DialogueRunner.STAT_MAX;
        batch.setColor(1f, 1f - fear * 0.28f, 1f - fear * 0.4f, v);
        drawFit(batch, portraitTexture, x + inset, y + inset, w - inset * 2f, h - inset * 2f);
        drawFrame(batch, x - 5f, y - 5f, w + 10f, h + 10f, 1.5f, 0.9f * v);
        drawFrame(batch, x, y, w, h, 1f, 0.45f * v);
    }

    private void drawNameTag(SpriteBatch batch, float pY, float boxEase, float x0) {
        float v = ease(tagVisibility) * boxEase;
        if (v <= 0.01f || tagText.isEmpty()) return;
        glyph.setText(nameFont, tagText);
        float w = Math.max(90f, glyph.width + 44f);
        float h = 36f;
        float x = x0 - (1f - v) * 16f;
        float y = pY + panelH - h / 2f;
        batch.setColor(0.02f, 0.02f, 0.03f, 0.97f * v);
        batch.draw(pixel, x, y, w, h);
        drawFrame(batch, x, y, w, h, 1.5f, 0.9f * v);
        drawDiamond(batch, x + 10f, y + h / 2f, 6f, 0.85f * v);
        drawDiamond(batch, x + w - 10f, y + h / 2f, 6f, 0.85f * v);
        nameFont.setColor(TEXT.r, TEXT.g, TEXT.b, v);
        nameFont.draw(batch, tagText, x, y + h / 2f + nameFont.getCapHeight() / 2f, w, Align.center, false);
        String statSubject = dialogueStatSubject();
        String speakerName = dialoguePresentation == null
            ? "AUSTINE" : dialoguePresentation.speakerName;
        if (line != null && statSubject != null && speakerName.equalsIgnoreCase(line.speaker)) {
            int mind = runner.mind(statSubject);
            String state = DialogueRunner.mindLabel(mind);
            uiFont.setColor(0.9f, 0.55f + (1f - mind / 10f) * 0.35f, 0.4f, v * 0.9f);
            uiFont.draw(batch, state, x, y - 6f, w, Align.center, false);
            uiFont.setColor(TEXT);
        }
        nameFont.setColor(TEXT);
    }

    private void drawStateMeters(SpriteBatch batch, float alpha) {
        String subject = dialogueStatSubject();
        if (alpha <= 0.01f || subject == null) return;
        float x = sceneX + 14f;
        float y = sceneY + sceneH - 64f;
        drawMeter(batch, x, y + 28f, "TRUST", runner.trust(subject),
            DialogueRunner.trustLabel(runner.trust(subject)),
            0.72f, 0.18f, 0.16f, alpha);
        drawMeter(batch, x, y, "STATE", runner.mind(subject),
            DialogueRunner.mindLabel(runner.mind(subject)),
            0.55f, 0.12f, 0.14f, alpha);
    }

    private String dialogueStatSubject() {
        return dialoguePresentation == null ? "austine" : dialoguePresentation.statSubject;
    }

    private int dialogueMind() {
        String subject = dialogueStatSubject();
        return subject == null ? 0 : runner.mind(subject);
    }

    private void drawMeter(SpriteBatch batch, float x, float y, String name, int value,
                           String label, float r, float g, float b, float alpha) {
        float w = 168f, h = 22f;
        batch.setColor(0f, 0f, 0f, 0.62f * alpha);
        batch.draw(pixel, x, y, w, h);
        drawFrame(batch, x, y, w, h, 1f, 0.55f * alpha);
        float fill = w * value / (float) DialogueRunner.STAT_MAX;
        batch.setColor(r, g, b, 0.85f * alpha);
        if (fill > 0f) batch.draw(pixel, x, y, fill, h);
        uiFont.setColor(TEXT.r, TEXT.g, TEXT.b, alpha);
        uiFont.draw(batch, name + "  " + label, x + 8f, y + h / 2f + uiFont.getCapHeight() / 2f);
        uiFont.setColor(TEXT);
        batch.setColor(Color.WHITE);
    }

    private void drawPressure(SpriteBatch batch, DialogueScript.Node node) {
        float limit = node.timeLimit;
        if (limit <= 0f) return;
        float shown = MathUtils.clamp(pressureT / limit, 0f, 1f);
        float remain = 1f - shown;
        float w = Math.min(sceneW * 0.42f, 340f);
        float h = 10f;
        float x = visX + (visW - w) / 2f;
        float y = visY + visH - 34f;
        float urgent = remain < 0.34f ? 1f : 0.45f;
        float pulse = remain < 0.34f ? 0.65f + 0.35f * Math.abs((float) Math.sin(time * 14f)) : 1f;
        batch.setColor(0f, 0f, 0f, 0.72f);
        batch.draw(pixel, x - 4f, y - 18f, w + 8f, h + 28f);
        batch.setColor(0.2f, 0.05f, 0.05f, 0.9f);
        batch.draw(pixel, x, y, w, h);
        batch.setColor(1f, 0.18f + remain * 0.4f, 0.12f, pulse);
        batch.draw(pixel, x, y, w * remain, h);
        drawFrame(batch, x, y, w, h, 1f, 0.8f);
        uiFont.setColor(1f, 0.82f, 0.72f, urgent);
        uiFont.draw(batch, remain < 0.34f ? "NOW" : "DECIDE", x, y + h + 14f, w, Align.center, false);
        uiFont.setColor(TEXT);
    }

    private void drawArrow(SpriteBatch batch, float x, float y) {
        batch.setColor(TEXT.r, TEXT.g, TEXT.b, 0.9f);
        for (int i = 0; i < 5; i++) batch.draw(pixel, x + i, y + (4 - i) * 2, 10 - 2 * i, 2f);
    }

    private void drawQuickMenu(SpriteBatch batch, boolean skipping) {
        String[] labels = quickLabels();
        for (int i = 0; i < labels.length; i++) {
            float x = quickButtonX(i);
            float w = quickButtonWidth(i);
            boolean on = (i == 1 && auto) || (i == 2 && (skipMode || skipping));
            boolean hover = hit(x, qmY, w, QM_H);
            float thickness = on || hover ? 1.75f : 1.25f;
            batch.setColor(Color.BLACK);
            batch.draw(pixel, x, qmY, w, QM_H);
            drawWhiteFrame(batch, x, qmY, w, QM_H, thickness);
            uiFont.setColor(Color.WHITE);
            uiFont.draw(batch, labels[i], x, qmY + QM_H / 2f + uiFont.getCapHeight() / 2f,
                w, Align.center, false);
        }
        uiFont.setColor(TEXT);
    }

    private void drawChoiceCards(SpriteBatch batch, DialogueScript.Node node) {
        int n = node.choices.size();
        int top = choiceKeyboardFocused ? selectedChoice : hoveredChoice;
        for (int i = 0; i < n; i++) {
            if (i != top) drawChoiceCard(batch, node, i);
        }
        if (top >= 0) drawChoiceCard(batch, node, top);
        batch.setColor(Color.WHITE);
    }

    private void sub(SpriteBatch batch, float x, float y, float w, float h, float rotation,
                     float rx, float ry, float rw, float rh) {
        batch.draw(pixelRegion, x + rx, y + ry, w / 2f - rx, h / 2f - ry,
            rw, rh, 1f, 1f, rotation);
    }

    private void subFrame(SpriteBatch batch, float x, float y, float w, float h,
                          float rotation, float inset, float thickness) {
        sub(batch, x, y, w, h, rotation, inset, inset, w - 2f * inset, thickness);
        sub(batch, x, y, w, h, rotation, inset, h - inset - thickness, w - 2f * inset, thickness);
        sub(batch, x, y, w, h, rotation, inset, inset, thickness, h - 2f * inset);
        sub(batch, x, y, w, h, rotation, w - inset - thickness, inset, thickness, h - 2f * inset);
    }

    private void drawChoiceCard(SpriteBatch batch, DialogueScript.Node node, int i) {
        int n = node.choices.size();
        if (i < 0 || i >= n) return;
        float local = ease((choiceTime - i * 0.1f) / 0.3f);
        if (local <= 0.01f) return;
        float pop = choicePop[i];

        cardGeo(i, n);
        float w = choiceGeo[2], h = choiceGeo[3], rotation = choiceGeo[4];
        float cx = choiceGeo[0];
        float cy = choiceGeo[1] - (1f - local) * 90f;
        float x = cx - w / 2f, y = cy - h / 2f;

        float flip = MathUtils.clamp(pop, 0f, 1f);
        float flipScale = Math.max(0.04f, Math.abs(MathUtils.cos(flip * MathUtils.PI)));
        float revealProgress = MathUtils.clamp((flip - 0.72f) / 0.25f, 0f, 1f);
        float reveal = revealProgress * revealProgress * (3f - 2f * revealProgress);
        boolean showingFace = flip >= 0.5f;

        batch.setColor(0f, 0f, 0f, 0.7f * local);
        sub(batch, x, y, w, h, rotation, 8f, -8f, w, h);

        Texture art = showingFace ? cardTex.get(CHOICE_CARD_RANKS[i % CHOICE_CARD_RANKS.length]) : choiceCardBack;
        if (art != null) {
            float tint = showingFace ? MathUtils.lerp(0.5f, 1f, reveal) : 1f;
            batch.setColor(tint, tint, tint, local);
            batch.draw(art, x, y, w / 2f, h / 2f, w, h, flipScale, 1f, rotation,
                0, 0, art.getWidth(), art.getHeight(), false, false);
        }

        if (showingFace && reveal > 0.01f) {
            float bannerH = h * 0.54f;
            batch.setColor(0f, 0f, 0f, 0.9f * reveal * local);
            sub(batch, x, y, w, h, rotation, 1f, 1f, w - 2f, bannerH);

            tempColor.set(CHOICE_ON);
            tempColor.a = reveal * local;
            float textWidth = w - 24f;
            float textHeight = bannerH - 24f;
            float scaleX = choiceFont.getData().scaleX;
            float scaleY = choiceFont.getData().scaleY;
            glyph.setText(choiceFont, node.choices.get(i).text, tempColor, textWidth, Align.center, true);
            if (glyph.height > textHeight) {
                float fitScale = textHeight / glyph.height;
                choiceFont.getData().setScale(scaleX * fitScale, scaleY * fitScale);
                glyph.setText(choiceFont, node.choices.get(i).text, tempColor, textWidth, Align.center, true);
            }
            choiceFont.draw(batch, glyph, x + 12f, y + (bannerH + glyph.height) / 2f);
            choiceFont.getData().setScale(scaleX, scaleY);
            uiFont.setColor(TEXT);
            choiceFont.setColor(CHOICE_ON);
        }

        if (pop > 0.6f) {
            float iw = 48f;
            float ih = iw * choiceIndicator.getHeight() / choiceIndicator.getWidth();
            float bob = (float) Math.sin(time * 5f) * 8f;
            batch.setColor(1f, 1f, 1f, pop * local);
            batch.draw(choiceIndicator, cx - iw / 2f, y + h + 8f + bob, iw, ih);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawBattleMenu(SpriteBatch batch, float alpha) {
        int optionCount = battleOptionCount();
        for (int i = 0; i < optionCount; i++) {
            float cx = optionCenterX(i);
            boolean sel = i == menuSel;
            String label = "[ " + battleOptionLabel(i) + " ]";
            glyph.setText(nameFont, label);
            boolean enabled = isBattleOptionEnabled(i);
            if (phaseThree && !phaseEnding && enabled && optBroken[i]) {
                drawBrokenOption(batch, label, cx - glyph.width / 2f, panelY + 50f, optBreakT[i], i, alpha);
                continue;
            }
            float brightness = enabled ? (sel ? 0.93f : 0.55f) : 0.28f;
            nameFont.setColor(brightness, enabled ? (sel ? 0.90f : 0.53f) : 0.27f,
                enabled ? (sel ? 0.82f : 0.50f) : 0.26f, alpha);
            nameFont.draw(batch, label, cx - glyph.width / 2f, panelY + 50f);
            if (sel && enabled) {
                BattleArena.drawHeart(batch, pixel, cx - glyph.width / 2f - 24f, panelY + 41f, alpha);
            }
        }
        nameFont.setColor(TEXT);
        drawBattleChoiceTimer(batch, alpha, Math.max(0f, pickSeconds - phaseT), pickSeconds);
    }

    private void drawBattleChoiceTimer(SpriteBatch batch, float alpha, float remaining, float duration) {
        String prompt = "CHOOSE IN " + Math.max(0, MathUtils.ceil(remaining));
        glyph.setText(uiFont, prompt);
        uiFont.setColor(TEXT.r, TEXT.g, TEXT.b, alpha * 0.85f);
        uiFont.draw(batch, prompt, panelX + (panelW - glyph.width) / 2f, panelY + 91f);
        float barX = panelX + panelW * 0.2f;
        float barY = panelY + 74f;
        float barW = panelW * 0.6f;
        float barH = 4f;
        float left = MathUtils.clamp(remaining / Math.max(0.05f, duration), 0f, 1f);
        float urgent = left < 0.35f ? 0.7f + 0.3f * Math.abs((float) Math.sin(time * 16f)) : 1f;
        batch.setColor(0.12f, 0.02f, 0.04f, alpha);
        batch.draw(pixel, barX, barY, barW, barH);
        batch.setColor(0.78f * urgent, 0.09f, 0.14f, alpha);
        batch.draw(pixel, barX, barY, barW * left, barH);
        uiFont.setColor(TEXT);
        batch.setColor(Color.WHITE);
    }

    private float clampHudX(float x, float width) {
        float min = visX + 12f;
        float max = visX + visW - 12f - width;
        return max < min ? visX + (visW - width) / 2f : MathUtils.clamp(x, min, max);
    }

    private float clampHudY(float y, float height) {
        float min = visY + 8f;
        float max = visY + visH - 8f - height;
        return max < min ? visY + (visH - height) / 2f : MathUtils.clamp(y, min, max);
    }

    // battle square: black field, casing, decorations
    // Pixels removed from each side by the squeeze effect.
    private float arenaInset() {
        return arenaS * 0.26f * arena.squeeze();
    }

    // Center the arena on the playfield, including its squeeze offset.
    private void syncArena() {
        float ins = arenaInset();
        arena.setAssist(Math.min(2, deaths));
        arena.setArena(arenaX + 4f + ins, arenaY + 4f + ins,
            arenaS - 8f - 2f * ins, arenaS - 8f - 2f * ins);
    }

    private void drawBattleBox(SpriteBatch batch, float be, float boxEase,
                               float boxX, float boxY, float bw, float bh, float pulse) {
        batch.setColor(Color.BLACK);
        batch.draw(pixel, boxX, boxY, bw, bh);
        drawFrame(batch, boxX, boxY, bw, bh, 1.5f + be, (0.75f + 0.25f * pulse * be) * boxEase);

        float deco = boxEase * (1f - be);
        if (deco > 0.01f) {
            drawFrame(batch, boxX + 6f, boxY + 6f, bw - 12f, bh - 12f, 1f, 0.28f * deco);
            drawDiamond(batch, boxX, boxY, 9f, 0.9f * deco);
            drawDiamond(batch, boxX + bw, boxY, 9f, 0.9f * deco);
            drawDiamond(batch, boxX, boxY + bh, 9f, 0.9f * deco);
            drawDiamond(batch, boxX + bw, boxY + bh, 9f, 0.9f * deco);
            float lineW = Math.min(bw * 0.52f, 560f);
            float lineH = lineW * topLineRegion.getRegionHeight() / topLineRegion.getRegionWidth();
            batch.setColor(1f, 1f, 1f, 0.85f * deco);
            float lineY = boxY + bh - lineH * (6f / 47f) - 0.75f;
            batch.draw(topLineRegion, boxX + (bw - lineW) / 2f, lineY, lineW, lineH);
        }
    }

    private void drawBattleHud(SpriteBatch batch, float a) {
        if (a <= 0.01f) return;
        float cx = visX + visW / 2f;
        float top = clampHudY(visY + visH - 26f, nameFont.getLineHeight());

        String boss = "[ " + (phaseFour ? "LUNA" : ENEMY_NAME.toUpperCase(Locale.ROOT)) + " ]";
        glyph.setText(nameFont, boss);
        nameFont.setColor(TEXT.r, TEXT.g, TEXT.b, a);
        nameFont.draw(batch, boss, clampHudX(cx - glyph.width / 2f, glyph.width), top);
        float bw = Math.min(260f, Math.max(1f, visW - 24f)), bh = 10f;
        float bx = clampHudX(cx - bw / 2f, bw), by = clampHudY(top - 34f, bh);
        batch.setColor(0.08f, 0.02f, 0.03f, a);
        batch.draw(pixel, bx, by, bw, bh);
        float barProgress = phaseFour
            ? MathUtils.clamp(songPosition() / BattleChart.P4_SONG_LEN, 0f, 1f)
            : MathUtils.clamp(enemyHp / (float) enemyMax(), 0f, 1f);
        if (phaseFour) batch.setColor(0.35f, 0.76f, 0.92f, a);
        else batch.setColor(0.62f, 0.07f, 0.11f, a);
        batch.draw(pixel, bx, by, bw * barProgress, bh);
        drawFrame(batch, bx, by, bw, bh, 1f, 0.7f * a);

        String phaseName = phaseFour ? "LUNA'S SONG   "
            : phaseThree ? "PHASE 3 - HATOL   "
            : phaseTwo ? "PHASE 2 - SIGAW   " : "PHASE 1 - LIYAB   ";
        String phaseLabel = phaseName + (curSeq + 1) + " / " + arena.sequenceCount();
        glyph.setText(uiFont, phaseLabel);
        uiFont.setColor(TEXT.r, TEXT.g, TEXT.b, a * 0.8f);
        uiFont.draw(batch, phaseLabel, clampHudX(cx - glyph.width / 2f, glyph.width),
            clampHudY(by - 12f, uiFont.getLineHeight()));
        float trustY = clampHudY(by - 44f, 18f);
        if (!phaseThree && !phaseFour) for (int i = 0; i < TRUST_NEEDED; i++) {
            float px = cx - (TRUST_NEEDED - 1) * 9f + i * 18f;
            drawDiamond(batch, MathUtils.clamp(px, visX + 12f, visX + visW - 12f), trustY,
                9f, a * (i < trust ? 1f : 0.25f));
        }

        // Coordinates remain panel-relative; the caller applies the transform.
        float hx = clampHudX(panelX + 10f, 260f);
        float hy = clampHudY(panelY + panelH + 34f, nameFont.getLineHeight() + 16f);
        float hpBarY = hy - 16f;
        nameFont.setColor(TEXT.r, TEXT.g, TEXT.b, a);
        nameFont.draw(batch, "HP", hx, hy);
        batch.setColor(0.12f, 0.02f, 0.04f, a);
        batch.draw(pixel, hx + 40f, hpBarY, 120f, 14f);
        batch.setColor(0.86f, 0.83f, 0.74f, a);
        batch.draw(pixel, hx + 40f, hpBarY,
            120f * MathUtils.clamp(arena.hp() / (float) BattleArena.MAX_HP, 0f, 1f), 14f);
        drawFrame(batch, hx + 40f, hpBarY, 120f, 14f, 1f, 0.7f * a);
        nameFont.draw(batch, arena.hp() + " / " + BattleArena.MAX_HP, hx + 172f, hy);
        nameFont.setColor(TEXT);
        batch.setColor(Color.WHITE);
    }

    private void drawPhaseTwoIntro(SpriteBatch batch) {
        float t = phaseT;
        float a = Math.min(ease(t / 0.35f), ease((PHASE_INTRO_TIME - t) / 0.6f));
        if (a <= 0.01f) return;
        if (phaseFour) batch.setColor(0.015f, 0.045f, 0.075f, 0.58f * a);
        else batch.setColor(0.015f, 0.005f, 0.025f, 0.5f * a);
        batch.draw(pixel, visX, visY, visW, visH);
        String cardKey = phaseFour ? "HIGHPRIEST" : "DEATH";
        Texture card = cardTex.get(cardKey);
        float cardH = Math.min(visH * 0.52f, 350f);
        float cardW = card != null ? cardH * card.getWidth() / card.getHeight() : cardH * 0.62f;
        float textW = Math.min(visW * 0.55f, 690f);
        float gap = 44f;
        float groupW = cardW + gap + textW;
        float groupX = visX + (visW - groupW) / 2f;
        float cardY = visY + (visH - cardH) / 2f;
        if (card != null) {
            batch.setColor(1f, 1f, 1f, a);
            batch.draw(card, groupX, cardY, cardW, cardH);
        }

        String title = phaseThree ? "PHASE 3  -  HATOL"
            : phaseFour ? "ONE NOTE AT A TIME" : "PHASE 2  -  " + arena.sequenceName(0);
        glyph.setText(titleFont, title);
        titleFont.setColor(phaseFour ? 0.72f : phaseThree ? 0.95f : 0.92f,
            phaseFour ? 0.88f : phaseThree ? 0.76f : 0.80f, 1f, a);
        float textX = groupX + cardW + gap;
        float textCenter = textX + textW / 2f;
        float centerY = visY + visH / 2f;
        String cardLabel = "HIGHPRIEST".equals(cardKey) ? "HIGH PRIESTESS" : cardKey;
        uiFont.setColor(TEXT.r, TEXT.g, TEXT.b, a * 0.8f);
        uiFont.draw(batch, cardLabel, textX, centerY + titleFont.getCapHeight() * 1.15f,
            textW, Align.center, false);
        titleFont.draw(batch, title, textCenter - glyph.width / 2f,
            centerY + titleFont.getCapHeight() / 2f);
        if (phaseFour) {
            String cue = "MOVE WHEN HER EYES ARE COVERED  /  FREEZE WHEN THEY OPEN";
            glyph.setText(uiFont, cue);
            uiFont.setColor(0.68f, 0.86f, 0.92f, a * 0.9f);
            uiFont.draw(batch, cue, textCenter - glyph.width / 2f,
                centerY - titleFont.getCapHeight());
            uiFont.setColor(TEXT);
        }
        uiFont.setColor(TEXT);
        titleFont.setColor(TEXT);
        batch.setColor(Color.WHITE);
    }

    private static final float IMPACT_FRAME_LEN = 0.1f;

    // 2-3 frames na puti/itim, gaya ng manga impact
    private void triggerImpactFrame(float strength) {
        impactT = IMPACT_FRAME_LEN;
        impactStrength = Math.max(impactStrength, strength);
    }

    private void drawImpactFrames(SpriteBatch batch) {
        if (impactT <= 0f) return;
        int frame = (int) ((IMPACT_FRAME_LEN - impactT) * 34f);
        boolean white = (frame & 1) == 0;
        float a = MathUtils.clamp(impactT / IMPACT_FRAME_LEN, 0f, 1f) * (0.45f + 0.5f * impactStrength);
        batch.setColor(white ? 1f : 0f, white ? 1f : 0f, white ? 1f : 0f, a);
        batch.draw(pixel, visX, visY, visW, visH);
        if (white) {
            // Draw torn slabs to create a printed-paper effect.
            batch.setColor(0f, 0f, 0f, a * 0.55f);
            for (int i = 0; i < 3; i++) {
                batch.draw(pixel, visX, visY + visH * (0.18f + 0.3f * i), visW, visH * 0.02f);
            }
        }
        batch.setColor(Color.WHITE);
        if (impactT <= 0f) impactStrength = 0f;
    }

    // 0:10-0:20: cinematic bars, pataas at pababa
    private void drawMaydayCinema(SpriteBatch batch) {
        if (maydayCinema <= 0.01f) return;
        float h = visH * 0.115f * maydayCinema;
        batch.setColor(0f, 0f, 0f, 0.97f);
        batch.draw(pixel, visX, visY, visW, h);
        batch.draw(pixel, visX, visY + visH - h, visW, h);
        float line = 0.45f + 0.35f * (float) Math.sin(fxTime * 19f);
        batch.setColor(0.86f, 0.92f, 1f, line * maydayCinema);
        batch.draw(pixel, visX, visY + h, visW, 1.5f);
        batch.draw(pixel, visX, visY + visH - h - 1.5f, visW, 1.5f);
        batch.setColor(Color.WHITE);
    }

    private void drawGameOver(SpriteBatch batch) {
        float a = ease(phaseT / 0.6f);
        batch.setColor(0f, 0f, 0f, 0.65f * a);
        batch.draw(pixel, visX, visY, visW, visH);
        glyph.setText(titleFont, "ARAY KO");
        titleFont.setColor(0.85f, 0.2f, 0.2f, a);
        titleFont.draw(batch, "ARAY KO", visX + visW / 2f - glyph.width / 2f, visY + visH * 0.62f);
        titleFont.setColor(TEXT);
        if (phaseT > 0.8f) {
            String s = "R - SUBUKAN MULI        M - MENU";
            glyph.setText(nameFont, s);
            nameFont.setColor(TEXT.r, TEXT.g, TEXT.b, 0.6f + 0.4f * (float) Math.sin(time * 4f));
            nameFont.draw(batch, s, visX + visW / 2f - glyph.width / 2f, visY + visH * 0.5f);
            nameFont.setColor(TEXT);
        }
    }

    private void drawFakeDeath(SpriteBatch batch) {
        float a = ease(fakeT / 0.6f);
        batch.setColor(0f, 0f, 0f, 0.7f * a);
        batch.draw(pixel, visX, visY, visW, visH);
        float flick = fakeT > 4.3f ? ((((int) (time * 45f)) % 3 == 0) ? 0.35f : 1f) : 1f;
        glyph.setText(titleFont, "ARAY KO");
        titleFont.setColor(0.85f, 0.20f, 0.20f, a * flick);
        titleFont.draw(batch, "ARAY KO", visX + visW / 2f - glyph.width / 2f, visY + visH * 0.62f);
        titleFont.setColor(TEXT);
        if (fakeT > 0.8f) {
            String s = "R - SUBUKAN MULI        M - MENU";
            glyph.setText(nameFont, s);
            nameFont.setColor(TEXT.r, TEXT.g, TEXT.b, (0.6f + 0.4f * (float) Math.sin(time * 4f)) * flick);
            nameFont.draw(batch, s, visX + visW / 2f - glyph.width / 2f, visY + visH * 0.5f);
            nameFont.setColor(TEXT);
        }
    }

    private void drawShatter(SpriteBatch batch) {
        if (shatterShot == null || shatterT < 0f) return;
        Texture tex = shatterShot.getTexture();
        float t = shatterT;
        float a = t < 0.18f ? 1f : MathUtils.clamp(1f - (t - 0.18f) / (SHATTER_LEN - 0.18f), 0f, 1f);
        float tw = visW / SH_COLS, th = visH / SH_ROWS;
        int sw = tex.getWidth() / SH_COLS, sh = tex.getHeight() / SH_ROWS;
        batch.setColor(1f, 1f, 1f, a);
        for (int r = 0; r < SH_ROWS; r++) {
            for (int c = 0; c < SH_COLS; c++) {
                int i = r * SH_COLS + c;
                float cx = visX + (c + 0.5f) * tw + tileVx[i] * t;
                float cy = visY + (r + 0.5f) * th + tileVy[i] * t - 820f * t * t;
                batch.draw(tex, cx - tw / 2f, cy - th / 2f, tw / 2f, th / 2f, tw, th, 1f, 1f,
                    tileRot[i] * t, c * sw, r * sh, sw, sh, false, true);
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void drawColorHint(SpriteBatch batch) {
        if (hintT <= 0f || !phaseThree) return;
        float a = Math.min(1f, hintT / 0.5f) * Math.min(1f, (4.5f - hintT) / 0.4f) * battleUi;
        if (a <= 0.01f) return;
        String left = "BLUE - DON'T MOVE", right = "ORANGE - KEEP MOVING";
        glyph.setText(uiFont, left); float lw = glyph.width;
        glyph.setText(uiFont, right); float rw = glyph.width;
        float x = visX + (visW - (lw + 40f + rw)) / 2f, y = visY + 56f;
        uiFont.setColor(0.35f, 0.70f, 1f, a); uiFont.draw(batch, left, x, y);
        uiFont.setColor(1f, 0.62f, 0.12f, a); uiFont.draw(batch, right, x + lw + 40f, y);
        uiFont.setColor(TEXT);
    }

    private void drawChapter(SpriteBatch batch) {
        float a = chapterAlpha();
        if (a <= 0.01f) return;
        batch.setColor(0f, 0f, 0f, 0.97f * a);
        batch.draw(pixel, visX, visY, visW, visH);

        float cx = visX + visW * 0.34f, cy = visY + visH / 2f;
        float ch = visH * 0.56f;
        Texture art = cardTex.get(chapterArt);
        float cw = art != null ? ch * art.getWidth() / art.getHeight() : ch * 0.6f;
        float s = 0.94f + 0.06f * ease(chapterT / 1.2f);
        float w = cw * s, h = ch * s;
        if (art != null) {
            batch.setColor(1f, 1f, 1f, a);
            batch.draw(art, cx - w / 2f, cy - h / 2f, w, h);
        }
        float tx = cx + cw / 2f + 70f;
        uiFont.setColor(TEXT.r, TEXT.g, TEXT.b, 0.7f * a);
        String cardLabel = "HIGHPRIEST".equals(chapterArt) ? "HIGH PRIESTESS" : chapterArt;
        uiFont.draw(batch, cardLabel, tx, cy + 70f);
        batch.setColor(TEXT.r, TEXT.g, TEXT.b, 0.8f * a);
        batch.draw(pixel, tx, cy + 40f, 260f * ease(chapterT / 1.0f), 2f);
        tempColor.set(TEXT.r, TEXT.g, TEXT.b, a);
        glyph.setText(titleFont, chapterTitle, tempColor, Math.max(100f, visX + visW - tx - 60f), Align.left, true);
        titleFont.draw(batch, glyph, tx, cy + 22f);
        uiFont.setColor(TEXT);
        batch.setColor(Color.WHITE);
    }

    private void drawLog(SpriteBatch batch) {
        batch.setColor(0f, 0f, 0f, 0.9f);
        batch.draw(pixel, visX, visY, visW, visH);

        glyph.setText(titleFont, "LOG");
        titleFont.draw(batch, "LOG", visX + visW / 2f - glyph.width / 2f, visY + visH - 40f);
        batch.setColor(TEXT.r, TEXT.g, TEXT.b, 0.7f);
        batch.draw(pixel, panelX, visY + visH - 100f, panelW, 1.5f);
        uiFont.setColor(TEXT.r, TEXT.g, TEXT.b, 0.6f);
        uiFont.draw(batch, "SCROLL / W S - ITAAS AT IBABA        ESC - ISARA", panelX, visY + 40f);

        float top = visY + visH - 116f;
        float cursor = visY + 72f;
        float textW = panelW - 190f;
        for (int idx = logText.size() - 1 - logScroll; idx >= 0; idx--) {
            String speaker = logSpeaker.get(idx);
            String text = logText.get(idx);
            glyph.setText(dialogueFont, text, TEXT, textW, Align.left, true);
            float h = Math.max(glyph.height, 20f) + 16f;
            if (cursor + h > top) break;
            float topY = cursor + h - 8f;
            if (!speaker.isEmpty()) {
                uiFont.setColor(CHOICE_ON.r, CHOICE_ON.g, CHOICE_ON.b, 0.9f);
                uiFont.draw(batch, speaker, panelX, topY);
            }
            dialogueFont.setColor(speaker.isEmpty() ? NARRATION : TEXT);
            dialogueFont.draw(batch, glyph, panelX + 170f, topY);
            cursor += h;
        }
        uiFont.setColor(TEXT);
        dialogueFont.setColor(TEXT);
        titleFont.setColor(TEXT);
        batch.setColor(Color.WHITE);
    }

    private void drawConfirm(SpriteBatch batch) {
        batch.setColor(0f, 0f, 0f, 0.75f);
        batch.draw(pixel, visX, visY, visW, visH);

        float w = 520f, h = 190f;
        float x = visX + visW / 2f - w / 2f, y = visY + visH / 2f - h / 2f - 4f;
        batch.setColor(0.02f, 0.02f, 0.03f, 0.97f);
        batch.draw(pixel, x, y, w, h);
        drawFrame(batch, x, y, w, h, 1.5f, 0.9f);
        drawFrame(batch, x + 6f, y + 6f, w - 12f, h - 12f, 1f, 0.3f);

        String q = "RETURN TO MENU?";
        glyph.setText(nameFont, q);
        nameFont.draw(batch, q, visX + visW / 2f - glyph.width / 2f, y + h - 34f);

        boolean yesHover = hit(cqYesX, cqY, CQ_W, CQ_H);
        boolean noHover = hit(cqNoX, cqY, CQ_W, CQ_H);
        drawButton(batch, cqYesX, "YES", yesHover);
        drawButton(batch, cqNoX, "NO", noHover);
    }

    private void drawButton(SpriteBatch batch, float x, String label, boolean hover) {
        batch.setColor(0f, 0f, 0f, 0.6f);
        batch.draw(pixel, x, cqY, CQ_W, CQ_H);
        drawFrame(batch, x, cqY, CQ_W, CQ_H, 1.25f, hover ? 1f : 0.5f);
        nameFont.setColor(TEXT.r, TEXT.g, TEXT.b, hover ? 1f : 0.7f);
        nameFont.draw(batch, label, x, cqY + CQ_H / 2f + nameFont.getCapHeight() / 2f, CQ_W, Align.center, false);
        nameFont.setColor(TEXT);
    }

    private void drawCharacter(SpriteBatch batch, float alpha) {
        if ((phaseFour && !lunaBattleComplete)
            || "none".equals(shownExpression) || chapterActive()) return;
        Texture cur;
        boolean shadow = dialoguePresentation != null && PRESENTATION_SHADOW.equals(shownExpression);
        if (dialoguePresentation != null) {
            drawPresentationProp(batch, alpha);
            boolean talking = rich != null && textTime < rich.totalTime
                && line != null && !line.speaker.isEmpty();
            if ("laughing".equals(shownExpression)
                && sprites.containsKey(PRESENTATION_LAUGHING)) {
                cur = sprites.get(PRESENTATION_LAUGHING);
            } else {
                boolean idleOne = ((int) (time / 0.7f) & 1) == 0;
                String idleKey = dialoguePresentation.idleOnePath.equals(dialoguePresentation.idleTwoPath)
                    ? PRESENTATION_IDLE_ONE
                    : idleOne ? PRESENTATION_IDLE_ONE : PRESENTATION_IDLE_TWO;
                cur = sprites.get(talking ? PRESENTATION_TALKING : idleKey);
            }
        } else {
            cur = sprites.get(shownExpression);
            if (cur == null) cur = sprites.get("normal");
        }
        if (cur == null) return;

        float breath = 1f + (float) Math.sin(time * 1.7f) * 0.006f;
        float hop = talkHop > 0f ? (float) Math.sin((1f - talkHop) * Math.PI) * 5f : 0f;
        float rise = (1f - ease((intro - 0.3f) / 0.7f)) * 30f;
        float fear = dialogueMind() / (float) DialogueRunner.STAT_MAX;
        float shake = characterShakeTime > 0f
            ? (float) Math.sin((SHAKE_TIME - characterShakeTime) * 55f) * 8f * characterShakeTime / SHAKE_TIME
            : 0f;
        if (fear > 0.45f) {
            shake += (float) Math.sin(time * (9f + fear * 10f)) * (fear - 0.45f) * 7f;
        }
        if (charShakeAmp > 0.01f) {
            shake += (MathUtils.random() * 2f - 1f) * 22f * charShakeAmp
                + (float) Math.sin(time * 83f) * 12f * charShakeAmp;
        }
        float sway = (float) Math.sin(time * 0.9f) * 2f;
        float cx = sceneX + sceneW / 2f + shake + sway;
        float baseY = panelY + panelH * 0.9f + hop - rise;
        baseY += (MathUtils.random() * 2f - 1f) * 12f * charShakeAmp;

        if (previousSprite != null && crossFade < 1f) {
            drawSprite(batch, previousSprite, cx, baseY, breath, alpha * (1f - crossFade), fear, shadow);
        }
        drawSprite(batch, cur, cx, baseY, breath, alpha * (previousSprite != null ? crossFade : 1f), fear, shadow);
    }

    private void drawLunaBattleSprite(SpriteBatch batch, float alpha) {
        Texture luna = sprites.get(((int) (time / 0.7f) & 1) == 0
            ? PRESENTATION_IDLE_ONE : PRESENTATION_IDLE_TWO);
        if (luna == null) return;
        float height = Math.min(visH * 0.72f, visW * 0.48f);
        float width = height * luna.getWidth() / luna.getHeight();
        float maxWidth = visW * 0.34f;
        if (width > maxWidth) {
            width = maxWidth;
            height = width * luna.getHeight() / luna.getWidth();
        }
        float cast = arena.lunaCast(), energy = arena.lunaEnergy();
        float x = sceneX + sceneW / 2f - width / 2f;
        float y = panelY + panelH * 0.9f + (float) Math.sin(time * 1.7f) * 2f + cast * 10f;

        // Add a glow behind Luna while she sings or attacks.
        batch.setColor(0.55f, 0.82f, 1f, alpha * (0.10f + 0.28f * cast + 0.12f * energy));
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        float grow = 1f + 0.035f + 0.05f * cast;
        float gw = width * grow, gh = height * grow;
        batch.draw(luna, x - (gw - width) / 2f, y - (gh - height) / 2f, gw, gh);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(luna, x, y, width, height);
        batch.setColor(Color.WHITE);
    }

    private void drawLunaBreather(SpriteBatch batch, float alpha) {
        if (phaseEnding) {
            String prompt = "THE LAST NOTE";
            uiFont.setColor(0.68f, 0.86f, 0.92f, alpha * 0.85f);
            glyph.setText(uiFont, prompt);
            uiFont.draw(batch, prompt, panelX + (panelW - glyph.width) / 2f, panelY + 91f);
            uiFont.setColor(TEXT);
            return;
        }
        drawBattleChoiceTimer(batch, alpha, lunaChoiceRemaining(), lunaChoiceDuration);

        for (int i = 0; i < LUNA_ACTION_LABELS.length; i++) {
            float cx = optionCenterX(i);
            boolean selected = i == menuSel;
            String label = "[" + (i + 1) + "] " + LUNA_ACTION_LABELS[i];
            glyph.setText(nameFont, label);
            nameFont.setColor(selected ? 0.93f : 0.55f,
                selected ? 0.89f : 0.68f, selected ? 0.82f : 0.68f, alpha);
            nameFont.draw(batch, label, cx - glyph.width / 2f, panelY + 50f);
            if (selected) {
                BattleArena.drawHeart(batch, pixel, cx - glyph.width / 2f - 22f,
                    panelY + 41f, alpha);
            }
        }
        nameFont.setColor(TEXT);
    }

    private void drawPresentationProp(SpriteBatch batch, float alpha) {
        if (presentationProp == null) return;
        float h = Math.min(visH * 0.42f, sceneH * 0.7f);
        float w = h * presentationProp.getWidth() / presentationProp.getHeight();
        float cx = sceneX + sceneW * 0.80f;
        float y = panelY + panelH * 0.9f + (float) Math.sin(time * 1.3f) * 3f;
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(presentationProp, cx - w / 2f, y, w, h);

        float hh = h * 0.30f;
        if (presentationLeftHand != null) {
            float lw = hh * presentationLeftHand.getWidth() / presentationLeftHand.getHeight();
            batch.draw(presentationLeftHand,
                cx - w / 2f - lw * 0.6f + (float) Math.sin(time * 1.1f) * 5f,
                y + h * 0.30f + (float) Math.cos(time * 0.9f) * 4f, lw, hh);
        }
        if (presentationRightHand != null) {
            float rw = hh * presentationRightHand.getWidth() / presentationRightHand.getHeight();
            batch.draw(presentationRightHand,
                cx + w / 2f - rw * 0.4f + (float) Math.sin(time * 1.1f + 1.5f) * 5f,
                y + h * 0.30f + (float) Math.cos(time * 0.9f + 1.5f) * 4f, rw, hh);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawSprite(SpriteBatch batch, Texture t, float cx, float y, float breath, float alpha,
                            float fear, boolean shadow) {
        float h = Math.min(visH * 0.75f, visY + visH - y - 10f);
        float w = h * t.getWidth() / t.getHeight();
        float maxW = sceneW * 0.5f;
        if (w > maxW) {
            w = maxW;
            h = w * t.getHeight() / t.getWidth();
        }
        if (shadow) {
            // Keep the doorway figure as a silhouette until the reveal.
            batch.setColor(0.055f, 0.062f, 0.095f, alpha * 0.96f);
        } else {
            batch.setColor(1f, 1f - fear * 0.22f, 1f - fear * 0.38f, alpha);
        }
        batch.draw(t, cx - w / 2f, y, w, h * breath);
    }

    private void drawDiamond(SpriteBatch batch, float cx, float cy, float size, float alpha) {
        batch.setColor(TEXT.r, TEXT.g, TEXT.b, alpha);
        float s = size * 0.7f;
        batch.draw(pixelRegion, cx - s / 2f, cy - s / 2f, s / 2f, s / 2f, s, s, 1f, 1f, 45f);
    }

    private void drawCover(SpriteBatch batch, Texture t, float x, float y, float w, float h,
                           float zoom, float driftX, float driftY) {
        float scale = Math.max(w / t.getWidth(), h / t.getHeight()) * zoom;
        float srcW = w / scale, srcH = h / scale;
        float u = (t.getWidth() - srcW) / (2f * t.getWidth()) + driftX;
        float v = (t.getHeight() - srcH) / (2f * t.getHeight()) + driftY;
        u = MathUtils.clamp(u, 0f, 1f - srcW / t.getWidth());
        v = MathUtils.clamp(v, 0f, 1f - srcH / t.getHeight());
        batch.draw(t, x, y, w, h, u, v + srcH / t.getHeight(), u + srcW / t.getWidth(), v);
    }

    private void drawFit(SpriteBatch batch, Texture t, float x, float y, float w, float h) {
        float scale = Math.min(w / t.getWidth(), h / t.getHeight());
        float dw = t.getWidth() * scale, dh = t.getHeight() * scale;
        batch.draw(t, x + (w - dw) / 2f, y + (h - dh) / 2f, dw, dh);
    }

    private void drawFrame(SpriteBatch batch, float x, float y, float width, float height,
                           float thickness, float alpha) {
        batch.setColor(0.78f, 0.76f, 0.72f, alpha);
        batch.draw(pixel, x, y, width, thickness);
        batch.draw(pixel, x, y + height - thickness, width, thickness);
        batch.draw(pixel, x, y, thickness, height);
        batch.draw(pixel, x + width - thickness, y, thickness, height);
    }

    private void drawWhiteFrame(SpriteBatch batch, float x, float y, float width, float height,
                                float thickness) {
        batch.setColor(Color.WHITE);
        batch.draw(pixel, x, y, width, thickness);
        batch.draw(pixel, x, y + height - thickness, width, thickness);
        batch.draw(pixel, x, y, thickness, height);
        batch.draw(pixel, x + width - thickness, y, thickness, height);
    }

    // screen lifecycle

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, false);
        camera.position.set(Main.WORLD_WIDTH / 2f, Main.WORLD_HEIGHT / 2f, 0f);
        camera.update();
        updateVisibleArea();
        computeLayout();
        layoutWidth = -1f;
        bLayoutW = -1f;
    }

    // Pause battle music while the application loses focus.
    public void pauseMusic() {
        saveProgress();
        if (battleMusic != null) battleMusic.pause();
        if (phaseTwoMusic != null) phaseTwoMusic.pause();
        if (phaseThreeMusic != null) phaseThreeMusic.pause();
        if (phaseFourMusic != null) phaseFourMusic.pause();
    }

    // Resume battle music when the application regains focus.
    public void resumeMusic() {
        Music m = activeMusic();
        if (m != null && battleMusicStarted && !battleMusicEnded
            && !confirmQuit && !logOpen && !fakeHold) {
            m.play();
        }
    }

    @Override
    public void hide() {
        saveProgress();
        Gdx.input.setInputProcessor(null);
        Gdx.input.setCursorCatched(false);
        if (systemCursorHidden) {
            Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
            systemCursorHidden = false;
        }
        pauseMusic();
    }

    private void saveProgress() {
        if (saveSlot < 0 || chapterCard.isEmpty() || chapterTitle.isEmpty()) return;
        GameSaveSlots.updateProgress(saveSlot, chapterCard, chapterTitle, savedPlaySeconds);
    }

    @Override
    public void dispose() {
        if (systemCursorHidden) {
            Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
            systemCursorHidden = false;
        }
        if (hiddenCursor != null) hiddenCursor.dispose();
        if (battleMusic != null) battleMusic.dispose();
        if (phaseTwoMusic != null) phaseTwoMusic.dispose();
        if (phaseThreeMusic != null) phaseThreeMusic.dispose();
        if (phaseFourMusic != null) phaseFourMusic.dispose();
        disposeShatter();
        background.dispose();
        if (presentationBackground != null) presentationBackground.dispose();
        if (presentationProp != null) presentationProp.dispose();
        if (presentationLeftHand != null) presentationLeftHand.dispose();
        if (presentationRightHand != null) presentationRightHand.dispose();
        topLine.dispose();
        choiceIndicator.dispose();
        choiceCardBack.dispose();
        grain.dispose();
        vignette.dispose();
        pixel.dispose();
        for (Texture t : sprites.values()) t.dispose();
        for (Texture t : portraits.values()) t.dispose();
        for (Texture t : cardTex.values()) t.dispose();
        dialogueFont.dispose();
        nameFont.dispose();
        uiFont.dispose();
        choiceFont.dispose();
        titleFont.dispose();
        if (monoShader != null) monoShader.dispose();
        if (blip != null) blip.dispose();
        if (dialogueBlip != null) dialogueBlip.dispose();
        if (cardDrawSfx != null) cardDrawSfx.dispose();
        if (cardFlipSfx != null) cardFlipSfx.dispose();
        if (chosenSfx != null) chosenSfx.dispose();
        arena.dispose();
    }
}