package com.java.KALAPASTANGAN.battle;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.java.KALAPASTANGAN.GameSaveSlots;
import com.java.KALAPASTANGAN.GameSettings;
import com.java.KALAPASTANGAN.Main;
import com.java.KALAPASTANGAN.ui.MenuTextures;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class LunaBossBattle extends ScreenAdapter {
    private static final String MUSIC_FILE = "Audio/Music/Luna Phase 1.mp3";
    private static final String CHART_FILE = "Charts/luna_phase1.csv";
    private static final String BACKGROUND_FILE = "Images/Backgrounds/Gameplay/LunasBackground.png";
    private static final String LUNA_STILL_1 = "Images/Characters/LUNA/Sprites/Luna_expressionless1.png";
    private static final String LUNA_STILL_2 = "Images/Characters/LUNA/Sprites/Luna_expressionless2.png";
    private static final String LUNA_TALKING = "Images/Characters/LUNA/Sprites/Luna_talking (3).png";
    private static final String TYPEWRITER_FONT = "Fonts/Type Machine.ttf";
    private static final String NAME_FONT = "Fonts/Trajan Pro Regular.ttf";
    private static final String TOPLINE_FILE = "Images/UI/Menu/TOPLINE1.png";
    private static final String CARD_BACK_FILE = "Images/Cards/Choice/BackCards.png";
    private static final String CHOICE_INDICATOR_FILE = "Images/UI/ChoiceIndicator/TarotCardIndicator.png";
    private static final String INTRO_CARD_FILE = "Images/Cards/Tarot/HIGHPRIEST.jpg";
    private static final String CARD_DRAW_SOUND = "Audio/SFX/Cards/CardDraw.MP3";
    private static final String CARD_FLIP_SOUND = "Audio/SFX/Cards/CardFlip.MP3";
    private static final String CHOSEN_SOUND = "Audio/SFX/Menu/CHOSEN.MP3";
    private static final String[] CHOICE_CARD_RANKS = { "JACK", "KING", "QUEEN" };
    private static final String[] QUICK_LABELS_DEBUG = {
        "LOG", "AUTO", "SKIP", "RESTART", "MENU"
    };
    private static final String[] QUICK_LABELS_RELEASE = { "LOG", "AUTO", "SKIP", "MENU" };
    private static final int DEBUG_RESTART = 3;
    private static final float DEBUG_BUTTON_WIDTH = 96f;
    private static final float QUICK_BUTTON_WIDTH = 72f;
    private static final float QUICK_BUTTON_HEIGHT = 26f;
    private static final float QUICK_GAP = 6f;
    private static final float CONFIRM_BUTTON_WIDTH = 150f;
    private static final float CONFIRM_BUTTON_HEIGHT = 44f;

    private static final float WIDTH = Main.WORLD_WIDTH;
    private static final float HEIGHT = Main.WORLD_HEIGHT;
    private static final float INTRO_TIME = 2.8f;
    private static final float LEAD_IN = 3f;
    // pulse ng kanta para sa beat lines sa highway (8th note grid sa chart)
    private static final float LUNA_BPM = 110f;
    // kapareho ng AustineBossBattle: auto-advance at skip pacing
    private static final float AUTO_DELAY = 1.1f;
    private static final float SKIP_INTERVAL = 0.07f;
    private static final float RESULTS_HOLD = 7f;
    private static final int ENEMY_MAX = 90;
    private static final int GRAIN_SIZE = 256;
    private static final int S_INTRO = 0, S_STORY = 1, S_DIALOGUE = 2, S_DIALOGUE_REPLY = 3,
        S_COUNTDOWN = 4, S_PLAY = 5, S_DEAD = 6, S_RESULT = 7;
    private static final String[] DIALOGUE_CHOICES = {
        "ASK WHY SHE IS HERE", "ASK ABOUT THE KNIFE", "SAY NOTHING"
    };
    private static final String[] DIALOGUE_HINTS = {
        "Mark asks Luna why she came.",
        "Mark asks about the knife.",
        "Wait for Luna to speak."
    };
    private static final String[] DIALOGUE_REPLIES = {
        "* Luna gives no answer. Her expression does not change.",
        "* Luna glances at the knife, then back at Mark, still emotionless.",
        "* You fall silent. Luna watches without expression."
    };
    private static final String[] STORY_SPEAKERS = { "", "MARK", "", "MARK", "" };
    private static final String[] STORY_LINES = {
        "* Luna stands motionless, holding a knife in both hands. Her expression is blank.",
        "Who are you?",
        "* She gives no answer. Her expression stays empty, the knife still in her hands.",
        "I'm not here to hurt you. Put the knife down.",
        "* Luna does not move. The silence stretches between you."
    };
    private static final Color TEXT = new Color(0.88f, 0.86f, 0.8f, 1f);
    private static final Color CHOICE_ON = new Color(0.98f, 0.95f, 0.88f, 1f);

    private final Main game;
    private final Runnable onFinish;
    private final int saveSlot;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new ExtendViewport(WIDTH, HEIGHT, camera);
    private final Vector2 mouse = new Vector2();
    private final Color tempColor = new Color();
    private final GlyphLayout glyph = new GlyphLayout();
    private final RhythmChart chart;
    private final RhythmBattle rhythm = new RhythmBattle();
    private final Texture pixel;
    private final TextureRegion pixelRegion;
    private final Texture vignette;
    private final Texture grain;
    private final Texture background;
    private final Texture topLine;
    private final TextureRegion topLineRegion;
    private final Texture choiceCardBack;
    private final Texture choiceIndicator;
    private final Texture introCard;
    private final Texture lunaStill1;
    private final Texture lunaStill2;
    private final Texture lunaTalking;
    private final BitmapFont dialogueFont;
    private final BitmapFont nameFont;
    private final BitmapFont uiFont;
    private final BitmapFont choiceFont;
    private final BitmapFont titleFont;
    private final Music music;
    private final Sound cardDrawSfx;
    private final Sound cardFlipSfx;
    private final Sound chosenSfx;
    private final List<String> logSpeaker = new ArrayList<String>();
    private final List<String> logText = new ArrayList<String>();
    private final Map<String, Texture> cardTextures = new HashMap<String, Texture>();
    private final float[] choiceGeo = new float[5];
    private final float[] choicePop = new float[DIALOGUE_CHOICES.length];
    private final float[] choiceFlipProgress = new float[DIALOGUE_CHOICES.length];
    private final boolean[] choiceDrawPlayed = new boolean[DIALOGUE_CHOICES.length];

    private int state = S_INTRO;
    private int selectedDialogue;
    private int enemyHp = ENEMY_MAX;
    private float stateTime;
    private float elapsed;
    private float songPosition = -LEAD_IN;
    private float playFade;
    private float missFlash;
    private float hitPulse;
    private float talkingTime;
    private float fade;
    private float visX, visY, visW = WIDTH, visH = HEIGHT;
    private float panelX, panelY, panelW, panelH;
    private float sceneX, sceneY, sceneW, sceneH;
    private float arenaX, arenaY, arenaW, arenaH;
    // huling rect ng rhythm board (lumiliit pa habang pumapasok), para doon naka-align
    // ang judgement, combo at countdown
    private float boardX, boardY, boardW, boardH;
    private float battleMix;
    private float battleTextTime;
    private float savedPlaySeconds;
    private float saveTimer;
    private float confirmYesX, confirmNoX, confirmY;
    private float selectionAnimation = -1f;
    private float autoTimer, skipTimer;
    private float lastMouseX, lastMouseY;
    private String battleText = "* Choose how to face the next memory.";
    private float choiceTime;
    private int hoveredDialogue = -1;
    private int logScroll;
    private boolean musicStarted;
    private volatile boolean musicEnded;
    private boolean paused;
    private boolean leaving;
    private boolean confirmQuit;
    private boolean logOpen;
    private boolean auto;
    private boolean skipMode;
    private boolean choiceKeyboardFocused;
    private boolean debugButtonsOpen;
    private boolean haveMousePosition;
    private int storyLine;
    private String dialogueSpeaker = "";
    private String outcome;
    private volatile boolean completionSignal;

    public LunaBossBattle(Main game, Runnable onFinish) {
        this(game, onFinish, -1, 0f);
    }

    public LunaBossBattle(Main game, Runnable onFinish, int saveSlot, float playSeconds) {
        if (game == null) throw new IllegalArgumentException("game cannot be null");
        if (onFinish == null) throw new IllegalArgumentException("onFinish cannot be null");
        this.game = game;
        this.onFinish = onFinish;
        this.saveSlot = saveSlot;
        this.savedPlaySeconds = Math.max(0f, playSeconds);

        chart = RhythmChart.load(Gdx.files.internal(CHART_FILE));
        rhythm.load(chart);
        rhythm.setBpm(LUNA_BPM);
        pixel = createPixel();
        pixelRegion = new TextureRegion(pixel);
        vignette = MenuTextures.vignette();
        grain = MenuTextures.grain(GRAIN_SIZE);
        background = loadTexture(BACKGROUND_FILE);
        topLine = loadTexture(TOPLINE_FILE);
        topLineRegion = new TextureRegion(topLine, 8, 151, 650, 47);
        choiceCardBack = loadTexture(CARD_BACK_FILE);
        choiceIndicator = loadTexture(CHOICE_INDICATOR_FILE);
        introCard = loadTexture(INTRO_CARD_FILE);
        lunaStill1 = loadTexture(LUNA_STILL_1);
        lunaStill2 = loadTexture(LUNA_STILL_2);
        lunaTalking = loadTexture(LUNA_TALKING);
        for (String rank : CHOICE_CARD_RANKS) {
            cardTextures.put(rank, loadTexture("Images/Cards/Choice/" + rank + ".png"));
        }
        cardDrawSfx = loadSound(CARD_DRAW_SOUND);
        cardFlipSfx = loadSound(CARD_FLIP_SOUND);
        chosenSfx = loadSound(CHOSEN_SOUND);

        FileHandle musicFile = Gdx.files.internal(MUSIC_FILE);
        if (!musicFile.exists()) throw new IllegalStateException("Luna rhythm song not found: " + musicFile.path());
        music = Gdx.audio.newMusic(musicFile);
        music.setLooping(false);
        music.setOnCompletionListener(new Music.OnCompletionListener() {
            @Override
            public void onCompletion(Music completedMusic) {
                musicEnded = true;
            }
        });
        FreeTypeFontGenerator typeGen = new FreeTypeFontGenerator(Gdx.files.internal(TYPEWRITER_FONT));
        dialogueFont = makeFont(typeGen, 26);
        typeGen.dispose();
        FreeTypeFontGenerator nameGen = new FreeTypeFontGenerator(Gdx.files.internal(NAME_FONT));
        nameFont = makeFont(nameGen, 22);
        uiFont = makeFont(nameGen, 16);
        choiceFont = makeFont(nameGen, 17);
        titleFont = makeFont(nameGen, 44);
        nameGen.dispose();
        updateVisibleArea();
        saveProgress();
    }

    private BitmapFont makeFont(FreeTypeFontGenerator generator, int size) {
        FreeTypeFontGenerator.FreeTypeFontParameter parameter =
            new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = size * 2;
        parameter.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "\u201C\u201D\u2019\u2014\u2026";
        parameter.genMipMaps = true;
        parameter.minFilter = Texture.TextureFilter.MipMapLinearLinear;
        parameter.magFilter = Texture.TextureFilter.Linear;
        BitmapFont font = generator.generateFont(parameter);
        font.getData().setScale(0.5f);
        font.setUseIntegerPositions(false);
        font.setColor(TEXT);
        return font;
    }

    private static Texture createPixel() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    private static Texture loadTexture(String path) {
        FileHandle file = Gdx.files.internal(path);
        if (!file.exists()) throw new IllegalStateException("Luna battle texture not found: " + file.path());
        Texture texture = new Texture(file);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    private static Sound loadSound(String path) {
        FileHandle file = Gdx.files.internal(path);
        return file.exists() ? Gdx.audio.newSound(file) : null;
    }

    private static void playCardSound(Sound sound, float volume) {
        if (sound != null) sound.play(volume * GameSettings.sfxVolume());
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (leaving) return true;
                if (confirmQuit) {
                    if (keycode == Input.Keys.Y || keycode == Input.Keys.ENTER) leave();
                    else if (keycode == Input.Keys.N || keycode == Input.Keys.ESCAPE) setConfirmQuit(false);
                    return true;
                }
                if (logOpen) {
                    if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.L) setLogOpen(false);
                    else if (keycode == Input.Keys.UP || keycode == Input.Keys.W) scrollLog(1);
                    else if (keycode == Input.Keys.DOWN || keycode == Input.Keys.S) scrollLog(-1);
                    return true;
                }
                if (keycode == Input.Keys.ESCAPE) {
                    setConfirmQuit(true);
                    return true;
                }
                if (GameSettings.DEBUG && keycode == Input.Keys.U) {
                    debugButtonsOpen = !debugButtonsOpen;
                    return true;
                }
                if (keycode == Input.Keys.P) {
                    setPaused(!paused);
                    return true;
                }
                if (paused) {
                    return true;
                }
                if (keycode == Input.Keys.L) {
                    openLog();
                    return true;
                }
                if (keycode == Input.Keys.A && state != S_DIALOGUE) {
                    auto = !auto;
                    return true;
                }
                if (keycode == Input.Keys.M) {
                    setConfirmQuit(true);
                    return true;
                }
                // Q - auto play (tulad ng god mode ni Austine). Hindi ito lane key,
                // kaya pwede itong i-tap kahit kailan sa laban
                if (GameSettings.DEBUG && keycode == Input.Keys.Q
                    && (state == S_COUNTDOWN || state == S_PLAY || rhythm.autoPlay())) {
                    setAutoPlay(!rhythm.autoPlay());
                    return true;
                }
                if (state == S_INTRO && (keycode == Input.Keys.S || keycode == Input.Keys.ENTER
                    || keycode == Input.Keys.SPACE)) {
                    enterStory();
                    return true;
                }
                if (state == S_STORY && (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE)) {
                    advanceStory();
                    return true;
                }
                if (state == S_DIALOGUE) {
                    if (keycode == Input.Keys.LEFT || keycode == Input.Keys.A) {
                        selectedDialogue = (selectedDialogue + DIALOGUE_CHOICES.length - 1)
                            % DIALOGUE_CHOICES.length;
                        choiceKeyboardFocused = true;
                    } else if (keycode == Input.Keys.RIGHT || keycode == Input.Keys.D) {
                        selectedDialogue = (selectedDialogue + 1) % DIALOGUE_CHOICES.length;
                        choiceKeyboardFocused = true;
                    } else if (keycode >= Input.Keys.NUM_1 && keycode <= Input.Keys.NUM_3) {
                        chooseDialogueOption(keycode - Input.Keys.NUM_1);
                    } else if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                        chooseDialogueOption(selectedDialogue);
                    }
                    return true;
                }
                if (state == S_DIALOGUE_REPLY && (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE)) {
                    if (!textComplete()) revealText();
                    else beginFullSong();
                    return true;
                }
                if (state == S_PLAY || state == S_COUNTDOWN) {
                    int lane = RhythmBattle.laneForKey(keycode);
                    if (lane >= 0) {
                        rhythm.press(lane);
                        if (state == S_PLAY) recordTap(lane);
                    }
                    return lane >= 0;
                }
                if (state == S_DEAD && stateTime >= 0.8f
                    && (keycode == Input.Keys.R || keycode == Input.Keys.ENTER)) {
                    retry();
                    return true;
                }
                if (state == S_RESULT && stateTime >= 0.8f
                    && (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE)) {
                    leave();
                    return true;
                }
                return true;
            }

            @Override
            public boolean keyUp(int keycode) {
                rhythm.release(RhythmBattle.laneForKey(keycode));
                return true;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (leaving) return true;
                toWorld(screenX, screenY);
                if (confirmQuit) {
                    if (hit(confirmYesX, confirmY, CONFIRM_BUTTON_WIDTH, CONFIRM_BUTTON_HEIGHT)) leave();
                    else if (hit(confirmNoX, confirmY, CONFIRM_BUTTON_WIDTH, CONFIRM_BUTTON_HEIGHT)) {
                        setConfirmQuit(false);
                    }
                    return true;
                }
                if (logOpen) {
                    setLogOpen(false);
                    return true;
                }
                int quick = quickButtonAt();
                if (quick >= 0) {
                    quickAction(quick);
                    return true;
                }
                if (state == S_DIALOGUE) {
                    int choice = dialogueChoiceAt();
                    if (choice >= 0) {
                        selectedDialogue = choice;
                        chooseDialogueOption(choice);
                    }
                } else if (state == S_INTRO) {
                    enterStory();
                } else if (state == S_STORY) {
                    advanceStory();
                } else if (state == S_DIALOGUE_REPLY) {
                    if (!textComplete()) revealText();
                    else beginFullSong();
                } else if (state == S_RESULT) {
                    if (stateTime >= 0.8f) leave();
                } else if (state == S_DEAD) {
                    if (stateTime >= 0.8f) retry();
                }
                return true;
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                if (logOpen) scrollLog(amountY < 0f ? 1 : -1);
                return true;
            }
        });
    }

    private void setPaused(boolean value) {
        paused = value;
        autoTimer = 0f;
        skipTimer = 0f;
        if (paused) music.pause();
        else if (!logOpen && !confirmQuit && musicStarted && !musicEnded
            && state != S_RESULT && state != S_DEAD) music.play();
    }

    private void setLogOpen(boolean open) {
        logOpen = open;
        if (open) music.pause();
        else if (!paused && !confirmQuit && musicStarted && !musicEnded
            && state != S_RESULT && state != S_DEAD) music.play();
    }

    private void setConfirmQuit(boolean open) {
        confirmQuit = open;
        if (open) music.pause();
        else if (!paused && !logOpen && musicStarted && !musicEnded
            && state != S_RESULT && state != S_DEAD) music.play();
    }

    private void openLog() {
        logScroll = 0;
        setLogOpen(true);
    }

    private void scrollLog(int direction) {
        logScroll = MathUtils.clamp(logScroll + direction, 0, Math.max(0, logText.size() - 1));
    }

    private boolean pointerAvailable() {
        int x = Gdx.input.getX(), y = Gdx.input.getY();
        return game.isWindowActive() && x >= 0 && y >= 0
            && x < Gdx.graphics.getWidth() && y < Gdx.graphics.getHeight();
    }

    private boolean updatePointer() {
        if (!pointerAvailable()) return false;
        int x = Gdx.input.getX(), y = Gdx.input.getY();
        boolean moved = !haveMousePosition || x != lastMouseX || y != lastMouseY;
        lastMouseX = x;
        lastMouseY = y;
        haveMousePosition = true;
        mouse.set(x, y);
        viewport.unproject(mouse);
        return moved;
    }

    private void enterStory() {
        state = S_STORY;
        stateTime = 0f;
        battleMix = 0f;
        storyLine = 0;
        showStoryLine();
    }

    private void showStoryLine() {
        dialogueSpeaker = STORY_SPEAKERS[storyLine];
        battleText = STORY_LINES[storyLine];
        battleTextTime = 0f;
        autoTimer = 0f;
        addHistory(dialogueSpeaker, battleText);
    }

    private boolean textComplete() {
        return battleTextTime >= battleText.length();
    }

    private void revealText() {
        battleTextTime = battleText.length();
    }

    // AUTO / SKIP: parehong galaw ng dialogue box sa AustineBossBattle
    private void updateTextFlow(float delta) {
        if (delta <= 0f) return;
        if (state != S_STORY && state != S_DIALOGUE_REPLY) {
            autoTimer = 0f;
            skipTimer = 0f;
            return;
        }
        // bukas ang bibig ni Luna habang nagta-type ang text
        if (!textComplete()) talkingTime = Math.max(talkingTime, 0.12f);
        boolean ctrl = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
        boolean skipping = ctrl || skipMode;
        if (skipping) {
            autoTimer = 0f;
            if (!textComplete()) {
                revealText();
                return;
            }
            skipTimer += delta;
            if (skipTimer >= SKIP_INTERVAL) {
                skipTimer = 0f;
                advanceText();
            }
        } else if (auto && textComplete()) {
            skipTimer = 0f;
            autoTimer += delta;
            if (autoTimer >= AUTO_DELAY + battleText.length() * 0.02f) {
                autoTimer = 0f;
                advanceText();
            }
        }
    }

    private void advanceText() {
        if (state == S_STORY) advanceStory();
        else if (state == S_DIALOGUE_REPLY) beginFullSong();
    }

    private void advanceStory() {
        if (state != S_STORY) return;
        if (battleTextTime < battleText.length()) {
            battleTextTime = battleText.length();
            return;
        }
        if (++storyLine < STORY_LINES.length) {
            showStoryLine();
        } else {
            enterDialogue();
        }
    }

    private void enterDialogue() {
        state = S_DIALOGUE;
        stateTime = 0f;
        choiceTime = 0f;
        selectedDialogue = 0;
        hoveredDialogue = -1;
        choiceKeyboardFocused = false;
        dialogueSpeaker = "";
        battleText = "* Luna watches Mark in silence. What does he say?";
        battleTextTime = 0f;
        resetChoiceCards();
    }

    private void chooseDialogueOption(int choice) {
        if (state != S_DIALOGUE || choice < 0 || choice >= DIALOGUE_CHOICES.length) return;
        playCardSound(chosenSfx, 1f);
        addHistory("", "> " + DIALOGUE_CHOICES[choice]);
        addHistory("", DIALOGUE_REPLIES[choice]);
        battleText = DIALOGUE_REPLIES[choice];
        dialogueSpeaker = "";
        battleTextTime = 0f;
        state = S_DIALOGUE_REPLY;
        stateTime = 0f;
        choiceTime = 0f;
        hoveredDialogue = -1;
        choiceKeyboardFocused = false;
    }

    private void resetChoiceCards() {
        for (int i = 0; i < choicePop.length; i++) {
            choicePop[i] = 0f;
            choiceFlipProgress[i] = 0f;
            choiceDrawPlayed[i] = false;
        }
    }

    private void beginFullSong() {
        rhythm.beginFullSong(chart, 1f, 1f);
        songPosition = -LEAD_IN;
        musicStarted = false;
        musicEnded = false;
        enemyHp = ENEMY_MAX;
        outcome = null;
        state = S_COUNTDOWN;
        stateTime = 0f;
        playFade = 0f;
        dialogueSpeaker = "";
    }

    private void beginSectionPlay() {
        rhythm.update(0f, currentSongPosition());
        state = S_PLAY;
        stateTime = 0f;
        playFade = 1f;
        talkingTime = 0.35f;
    }

    private void startMusic() {
        music.setVolume(GameSettings.musicVolume());
        music.setPosition(0f);
        music.play();
        musicStarted = true;
        musicEnded = false;
        songPosition = 0f;
    }

    private void recordTap(int lane) {
        if (!GameSettings.DEBUG || !musicStarted) return;
        int timeMs = Math.max(0, Math.round(songPosition * 1000f));
        Gdx.app.log("REC", timeMs + "," + lane + ",-1");
    }

    private float currentSongPosition() {
        return songPosition;
    }

    private void updateSongClock(float delta) {
        if (!musicStarted || paused) return;
        if (music.isPlaying()) songPosition = music.getPosition();
        else songPosition += delta;
    }

    private void finishSong() {
        float accuracy = rhythm.overallAccuracy();
        enemyHp = Math.max(0, Math.round(ENEMY_MAX * (1f - accuracy)));
        outcome = enemyHp == 0 ? "killed" : "spared";
        addHistory("", "Song complete: " + Math.round(accuracy * 100f) + "% accuracy.");
        music.stop();
        state = S_RESULT;
        stateTime = 0f;
        battleText = "* THE SONG HAS ENDED.";
        battleTextTime = 0f;
    }

    private void retry() {
        music.stop();
        music.setPosition(0f);
        rhythm.reset();
        enemyHp = ENEMY_MAX;
        state = S_INTRO;
        stateTime = elapsed = 0f;
        storyLine = 0;
        dialogueSpeaker = "";
        selectedDialogue = 0;
        hoveredDialogue = -1;
        choiceKeyboardFocused = false;
        resetChoiceCards();
        songPosition = -LEAD_IN;
        playFade = 0f;
        missFlash = hitPulse = talkingTime = 0f;
        battleMix = 0f;
        battleTextTime = choiceTime = 0f;
        autoTimer = skipTimer = 0f;
        musicStarted = musicEnded = paused = confirmQuit = logOpen = false;
        leaving = false;
        fade = 0f;
        debugButtonsOpen = false;
        auto = skipMode = false;
        outcome = null;
        logSpeaker.clear();
        logText.clear();
        logScroll = 0;
        completionSignal = false;
    }

    private void leave() {
        leaving = true;
        music.stop();
    }

    private void addHistory(String speaker, String text) {
        logSpeaker.add(speaker == null ? "" : speaker.toUpperCase(Locale.ROOT));
        logText.add(text);
        if (logText.size() > 60) {
            logSpeaker.remove(0);
            logText.remove(0);
        }
    }

    private void quickAction(int button) {
        if (GameSettings.DEBUG && debugButtonsOpen && button == DEBUG_RESTART) {
            retry();
            return;
        }
        if (button == 0) openLog();
        else if (button == 1) auto = !auto;
        else if (button == 2) {
            skipMode = !skipMode;
            skipTimer = 0f;
        } else setConfirmQuit(true);
    }

    private int quickButtonAt() {
        if (state == S_INTRO || state == S_DEAD || state == S_RESULT) return -1;
        String[] labels = quickLabels();
        for (int i = 0; i < labels.length; i++) {
            if (hit(quickButtonX(i), visY + visH - 34f,
                quickButtonWidth(i), QUICK_BUTTON_HEIGHT)) return i;
        }
        return -1;
    }

    private String[] quickLabels() {
        return GameSettings.DEBUG && debugButtonsOpen ? QUICK_LABELS_DEBUG : QUICK_LABELS_RELEASE;
    }

    private float quickButtonWidth(int index) {
        if (GameSettings.DEBUG && debugButtonsOpen && index == DEBUG_RESTART) return DEBUG_BUTTON_WIDTH;
        return QUICK_BUTTON_WIDTH;
    }

    private float quickMenuWidth() {
        String[] labels = quickLabels();
        float width = (labels.length - 1) * QUICK_GAP;
        for (int i = 0; i < labels.length; i++) width += quickButtonWidth(i);
        return width;
    }

    private float quickButtonX(int index) {
        float x = visX + visW - 28f - quickMenuWidth();
        for (int i = 0; i < index; i++) x += quickButtonWidth(i) + QUICK_GAP;
        return x;
    }

    private void toWorld(int screenX, int screenY) {
        mouse.set(screenX, screenY);
        viewport.unproject(mouse);
    }

    private boolean hit(float x, float y, float width, float height) {
        return mouse.x >= x && mouse.x <= x + width && mouse.y >= y && mouse.y <= y + height;
    }

    private void cardGeo(int index) {
        float maxW = visW * 0.78f / (1f + (DIALOGUE_CHOICES.length - 1) * 0.5f);
        float baseW = Math.min(196f, maxW);
        float baseH = baseW * 1.5f;
        float pop = choicePop[index];
        float mid = (DIALOGUE_CHOICES.length - 1) / 2f;
        float theta = (index - mid) * 15f;
        float radius = baseH * 1.5f;
        float restCenterY = panelY + panelH + 34f + baseH / 2f;
        float pivotX = visX + visW / 2f;
        float pivotY = restCenterY - radius;
        float distance = radius + pop * 60f;
        float radians = theta * MathUtils.degreesToRadians;
        float scale = 1f + 0.14f * pop;
        choiceGeo[0] = pivotX + MathUtils.sin(radians) * distance;
        choiceGeo[1] = pivotY + MathUtils.cos(radians) * distance;
        choiceGeo[2] = baseW * scale;
        choiceGeo[3] = baseH * scale;
        choiceGeo[4] = -theta * (1f - pop);
    }

    private boolean hitDialogueCard(int index) {
        cardGeo(index);
        float dx = mouse.x - choiceGeo[0], dy = mouse.y - choiceGeo[1];
        float cos = MathUtils.cosDeg(choiceGeo[4]), sin = MathUtils.sinDeg(choiceGeo[4]);
        float localX = dx * cos + dy * sin;
        float localY = -dx * sin + dy * cos;
        return Math.abs(localX) <= choiceGeo[2] / 2f && Math.abs(localY) <= choiceGeo[3] / 2f;
    }

    private int dialogueChoiceAt() {
        int focus = choiceKeyboardFocused ? selectedDialogue : hoveredDialogue;
        if (focus >= 0 && focus < DIALOGUE_CHOICES.length && hitDialogueCard(focus)) return focus;
        for (int i = DIALOGUE_CHOICES.length - 1; i >= 0; i--) {
            if (i != focus && hitDialogueCard(i)) return i;
        }
        return -1;
    }

    @Override
    public void render(float delta) {
        float d = Math.min(Math.max(delta, 0f), 0.05f);
        float gd = paused || logOpen || confirmQuit ? 0f : d;
        if (saveSlot >= 0 && gd > 0f) {
            savedPlaySeconds += gd;
            saveTimer += gd;
            if (saveTimer >= 10f) {
                saveProgress();
                saveTimer = 0f;
            }
        }
        elapsed += gd;
        stateTime += gd;
        battleTextTime += gd * 42f * GameSettings.textSpeed;
        talkingTime = Math.max(0f, talkingTime - gd);
        missFlash = Math.max(0f, missFlash - gd * 3f);
        hitPulse = Math.max(0f, hitPulse - gd * 5f);
        updateVisibleArea();
        boolean pointerMoved = updatePointer();

        if (leaving) {
            fade = Math.min(1f, fade + d / 0.35f);
            if (fade >= 1f && !completionSignal) {
                completionSignal = true;
                onFinish.run();
                return;
            }
        } else {
            fade = Math.max(0f, fade - d / 0.6f);
        }

        updateChoiceFocus(pointerMoved);
        if (!paused && !confirmQuit) {
            updateTextFlow(gd);
            updateState(gd);
        }
        updateBattleBox(gd);
        draw();
    }

    private boolean skippingNow() {
        if (state != S_STORY && state != S_DIALOGUE_REPLY) return false;
        return skipMode || Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
    }

    private void setAutoPlay(boolean on) {
        rhythm.setAutoPlay(on);
    }

    private void updateBattleBox(float delta) {
        if (state == S_COUNTDOWN || state == S_PLAY) {
            battleMix = Math.min(1f, battleMix + delta / 0.9f);
        } else {
            battleMix = Math.max(0f, battleMix - delta / 0.45f);
        }
        boolean showingChoices = state == S_DIALOGUE;
        if (showingChoices) {
            choiceTime += delta;
            for (int i = 0; i < choiceDrawPlayed.length; i++) {
                if (!choiceDrawPlayed[i] && choiceTime >= i * 0.1f) {
                    playCardSound(cardDrawSfx, 0.65f);
                    choiceDrawPlayed[i] = true;
                }
            }
        } else {
            choiceTime = 0f;
        }
        float target = choiceKeyboardFocused ? selectedDialogue : hoveredDialogue;
        selectionAnimation += (target - selectionAnimation) * Math.min(1f, delta * 14f);
        int popFocus = choiceKeyboardFocused ? selectedDialogue : hoveredDialogue;
        for (int i = 0; i < choicePop.length; i++) {
            float targetPop = showingChoices && i == popFocus ? 1f : 0f;
            choicePop[i] += (targetPop - choicePop[i]) * Math.min(1f, delta * 12f);
            float flip = MathUtils.clamp(choicePop[i], 0f, 1f);
            float previousFlip = choiceFlipProgress[i];
            if (showingChoices && ((previousFlip < 0.5f && flip >= 0.5f)
                || (previousFlip >= 0.5f && flip < 0.5f))) {
                playCardSound(cardFlipSfx, 0.55f);
            }
            choiceFlipProgress[i] = flip;
        }
    }

    private void updateChoiceFocus(boolean pointerMoved) {
        if (state == S_DIALOGUE && !confirmQuit && !logOpen) {
            if (pointerMoved) choiceKeyboardFocused = false;
            if (!choiceKeyboardFocused) {
                hoveredDialogue = pointerAvailable() ? dialogueChoiceAt() : -1;
                if (hoveredDialogue >= 0) selectedDialogue = hoveredDialogue;
            }
        } else {
            hoveredDialogue = -1;
            choiceKeyboardFocused = false;
        }
    }

    private void updateState(float delta) {
        if (state == S_INTRO) {
            if (stateTime >= INTRO_TIME) enterStory();
            return;
        }

        if (state == S_STORY) return;

        if (state == S_DIALOGUE_REPLY) return;

        if (state == S_COUNTDOWN) {
            songPosition = Math.min(0f, songPosition + delta);
            if (songPosition >= 0f) startMusic();
            RhythmBattle.Result countdownResult = rhythm.update(delta, songPosition);
            if (rhythm.consumeMiss()) missFlash = 1f;
            if (rhythm.consumeHit()) hitPulse = 1f;
            if (countdownResult == RhythmBattle.Result.DEAD) {
                state = S_DEAD;
                stateTime = 0f;
            } else if (musicStarted) {
                beginSectionPlay();
            }
            return;
        }

        if (state == S_PLAY) {
            updateSongClock(delta);
            playFade = Math.min(1f, playFade + delta / 0.35f);
            music.setVolume(GameSettings.musicVolume());
            RhythmBattle.Result result = rhythm.update(delta, currentSongPosition());
            if (rhythm.consumeMiss()) missFlash = 1f;
            if (rhythm.consumeHit()) hitPulse = 1f;
            enemyHp = Math.max(0,
                Math.round(ENEMY_MAX * (1f - rhythm.overallAccuracy())));
            if (result == RhythmBattle.Result.DEAD) {
                state = S_DEAD;
                stateTime = 0f;
                music.pause();
            } else if (musicEnded || result == RhythmBattle.Result.DONE) {
                finishSong();
            }
            return;
        }

        if (state == S_RESULT && stateTime >= RESULTS_HOLD) leave();
    }

    private void updateVisibleArea() {
        visW = viewport.getWorldWidth();
        visH = viewport.getWorldHeight();
        visX = WIDTH / 2f - visW / 2f;
        visY = HEIGHT / 2f - visH / 2f;
        panelW = Math.min(visW * 0.86f, 1160f);
        panelH = visH * 0.215f;
        panelX = visX + (visW - panelW) / 2f;
        panelY = visY + visH * 0.035f;
        sceneX = panelX;
        sceneY = panelY + panelH + visH * 0.065f;
        sceneW = panelW;
        sceneH = visH * 0.56f;
        // malawak na stage: halos buong lapad, nakapatong sa dialogue panel para
        // doon ito lumalaki at lumalawak habang pumapasok ang kanta
        arenaW = Math.min(visW * 0.94f, 1520f);
        arenaH = Math.min(visH * 0.63f, 780f);
        arenaX = visX + (visW - arenaW) / 2f;
        arenaY = panelY;
        confirmYesX = visX + visW / 2f - 190f;
        confirmNoX = visX + visW / 2f + 40f;
        confirmY = visY + visH / 2f - 50f;
    }

    private void draw() {
        camera.position.set(WIDTH / 2f, HEIGHT / 2f, 0f);
        camera.update();
        viewport.apply(false);
        ScreenUtils.clear(0f, 0f, 0f, 1f);

        SpriteBatch batch = game.batch;
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        float mix = ease(battleMix);
        drawBackground(batch, mix);
        drawVisualizer(batch, mix);
        drawSceneFrame(batch, mix);
        drawLuna(batch, mix);
        if (state == S_DIALOGUE) {
            batch.setColor(0f, 0f, 0f, 0.4f);
            batch.draw(pixel, visX, visY, visW, visH);
            batch.setColor(Color.WHITE);
        }
        float boxX = MathUtils.lerp(panelX, arenaX, mix);
        float boxY = MathUtils.lerp(panelY, arenaY, mix);
        float boxW = MathUtils.lerp(panelW, arenaW, mix);
        float boxH = MathUtils.lerp(panelH, arenaH, mix);
        if (mix < 0.99f) drawBattleBox(batch, mix, boxX, boxY, boxW, boxH);

        if (state == S_COUNTDOWN || state == S_PLAY) {
            boardW = Math.min(visW * 0.58f, visH * 1.1f);
            boardH = visH * 0.94f;
            boardX = visX + (visW - boardW) / 2f;
            boardY = visY + visH * 0.03f;
            rhythm.setArea(boardX, boardY, boardW, boardH);
            float boardAlpha = MathUtils.clamp((mix - 0.3f) / 0.7f, 0f, 1f);
            rhythm.draw(batch, pixel, state == S_COUNTDOWN ? boardAlpha : playFade * boardAlpha);
            drawLaneLabels(batch, boardAlpha);
            drawJudgement(batch);
            if (state == S_COUNTDOWN && boardAlpha > 0.5f) drawCountdown(batch);
        }

        if (state != S_INTRO && state != S_STORY && state != S_DIALOGUE
            && state != S_DIALOGUE_REPLY) drawHud(batch, 1f);
        if (state == S_INTRO) drawIntro(batch);
        else if (state == S_STORY) {
            drawBattleMessage(batch, 1f);
            if (battleTextTime >= battleText.length()) drawContinueArrow(batch);
        } else if (state == S_DIALOGUE) {
            drawBattleMessage(batch, 1f - mix);
            drawDialogueCards(batch);
        } else if (state == S_DIALOGUE_REPLY) {
            drawBattleMessage(batch, 1f - mix);
            if (battleTextTime >= battleText.length()) drawContinueArrow(batch);
        } else if (state == S_DEAD) drawDead(batch);
        else if (state == S_RESULT) {
            drawBattleMessage(batch, 1f - mix);
            drawResults(batch);
        }
        if (state != S_INTRO && state != S_DEAD && state != S_RESULT) drawQuickMenu(batch);

        batch.setColor(1f, 1f, 1f, 0.32f);
        batch.draw(grain, visX, visY, visW, visH,
            0f, 0f, visW / GRAIN_SIZE, visH / GRAIN_SIZE);
        batch.setColor(Color.WHITE);
        batch.draw(vignette, visX, visY, visW, visH);
        if (paused) drawPause(batch);
        if (logOpen) drawLog(batch);
        if (confirmQuit) drawConfirm(batch);
        if (fade > 0.01f) {
            batch.setColor(0f, 0f, 0f, fade);
            batch.draw(pixel, visX, visY, visW, visH);
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    // music visualizer: pumapalit sa Luna at dialogue habang tumutugtog.
    // walang FFT ang libGDX Music, kaya ang beat (BPM) at mga tinamaang nota ang nagpapagalaw
    private void drawVisualizer(SpriteBatch batch, float mix) {
        if (mix <= 0.01f) return;
        boolean playing = state == S_PLAY && musicStarted;
        float t = Math.max(0f, songPosition);
        float beatLen = 60f / LUNA_BPM;
        float phase = (t / beatLen) % 1f;
        float beat = playing ? (1f - phase) * (1f - phase) * (1f - phase) : 0f;
        float energy = Math.min(1f, rhythm.energy() + hitPulse * 0.5f);
        float cx = visX + visW / 2f;
        float visualizerBoardW = Math.min(visW * 0.58f, visH * 1.1f);
        float visualizerBoardX = visX + (visW - visualizerBoardW) / 2f;

        // 1) glow sa likod ng highway, pumipintig sa beat
        for (int i = 0; i < 6; i++) {
            float w = visualizerBoardW * (1f + i * 0.45f);
            float a = (0.05f + beat * 0.06f + energy * 0.05f) / (i + 1f);
            batch.setColor(0.42f, 0.62f, 1f, a * mix);
            batch.draw(pixel, cx - w / 2f, visY, w, visH);
        }

        // 2) equalizer bars sa magkabilang gilid, galing sa ibaba at itaas
        float side = visualizerBoardX - visX - 24f;
        if (side > 60f) {
            int n = 14;
            float area = Math.min(side, 320f);
            float slot = area / n;
            float barW = slot * 0.62f;
            float maxH = visH * 0.5f;
            for (int i = 0; i < n; i++) {
                float wobble = Math.abs(MathUtils.sin(t * (1.7f + 0.23f * i) + i * 1.3f));
                float band = MathUtils.clamp(i * RhythmBattle.LANES / (float) n, 0f,
                    RhythmBattle.LANES - 1);
                float lvl = 0.06f
                    + 0.30f * wobble * (0.45f + 0.55f * (playing ? 1f : 0f))
                    + beat * 0.22f * (1f - i / (float) n * 0.5f)
                    + rhythm.laneGlow((int) band) * 0.45f;
                float h = maxH * MathUtils.clamp(lvl, 0f, 1f);
                float lx = visualizerBoardX - 24f - area + i * slot;
                float rx = visualizerBoardX + visualizerBoardW + 24f + (n - 1 - i) * slot;
                float shade = 0.55f + 0.45f * (h / maxH);
                batch.setColor(0.55f * shade, 0.78f * shade, 1f, 0.55f * mix);
                batch.draw(pixel, lx, visY, barW, h);
                batch.draw(pixel, rx, visY, barW, h);
                batch.setColor(0.7f, 0.88f, 1f, 0.22f * mix);
                batch.draw(pixel, lx, visY + visH - h * 0.6f, barW, h * 0.6f);
                batch.draw(pixel, rx, visY + visH - h * 0.6f, barW, h * 0.6f);
            }
        }

        // 3) lumulutang na liwanag, dahan-dahang pataas
        for (int i = 0; i < 42; i++) {
            float seed = i * 0.6180339f;
            float x = visX + (seed % 1f) * visW;
            float speed = 0.02f + (i % 5) * 0.012f + energy * 0.02f;
            float y = visY + ((elapsed * speed + seed * 3.7f) % 1f) * visH;
            float tw = 0.5f + 0.5f * MathUtils.sin(elapsed * 1.6f + i);
            float size = 1.5f + (i % 3);
            batch.setColor(0.8f, 0.92f, 1f, (0.08f + 0.2f * tw) * mix);
            batch.draw(pixel, x, y, size, size);
        }

        // 4) mahinang flash sa buong screen kada beat
        if (beat > 0.01f) {
            batch.setColor(0.55f, 0.72f, 1f, beat * 0.07f * mix);
            batch.draw(pixel, visX, visY, visW, visH);
        }

        // 5) song progress sa pinakababa
        float lastNote = chart.notes.get(chart.notes.size() - 1).time;
        float progress = MathUtils.clamp(t / Math.max(1f, lastNote), 0f, 1f);
        batch.setColor(1f, 1f, 1f, 0.12f * mix);
        batch.draw(pixel, visX, visY, visW, 3f);
        batch.setColor(0.7f, 0.88f, 1f, 0.8f * mix);
        batch.draw(pixel, visX, visY, visW * progress, 3f);
        batch.setColor(Color.WHITE);
    }

    // habang pumapasok ang kanta, lumalawak ang background art hanggang buong screen
    private void drawBackground(SpriteBatch batch, float mix) {
        float x = MathUtils.lerp(sceneX, visX, mix);
        float y = MathUtils.lerp(sceneY, visY, mix);
        float w = MathUtils.lerp(sceneW, visW, mix);
        float h = MathUtils.lerp(sceneH, visH, mix);
        float zoom = 1.04f + 0.015f * MathUtils.sin(elapsed * 0.22f);
        drawCover(batch, background, x, y, w, h, zoom,
            MathUtils.sin(elapsed * 0.11f) * 0.0035f,
            MathUtils.cos(elapsed * 0.09f) * 0.0025f);
        // diliman ang art sa play para mabasa pa rin ang mga nota
        batch.setColor(0.025f, 0.02f, 0.06f, 0.16f + 0.36f * mix + missFlash * 0.15f);
        batch.draw(pixel, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    private void drawSceneFrame(SpriteBatch batch, float mix) {
        if (mix > 0.98f) return;
        drawFrame(batch, sceneX, sceneY, sceneW, sceneH, 1.5f, 0.82f * (1f - mix));
    }

    private void drawLuna(SpriteBatch batch, float mix) {
        if (mix >= 0.99f) return;
        Texture sprite = talkingTime > 0f ? lunaTalking : rhythm.combo() >= 4 ? lunaStill2 : lunaStill1;
        float intro = ease(elapsed / 0.8f);
        float hop = talkingTime > 0f ? MathUtils.sin((0.35f - talkingTime) / 0.35f * MathUtils.PI) * 5f : 0f;
        float baseY = panelY + panelH * 0.9f + hop - (1f - intro) * 30f;
        float height = Math.min(visH * 0.75f, visY + visH - baseY - 10f);
        float width = height * sprite.getWidth() / sprite.getHeight();
        float maxWidth = sceneW * 0.5f;
        if (width > maxWidth) {
            width = maxWidth;
            height = width * sprite.getHeight() / sprite.getWidth();
        }
        float centerX = sceneX + sceneW / 2f + MathUtils.sin(elapsed * 0.9f) * 2f;
        float breath = 1f + MathUtils.sin(elapsed * 1.7f) * 0.006f;
        batch.setColor(0.91f, 0.94f, 1f, intro * (1f - mix));
        batch.draw(sprite, centerX - width / 2f, baseY, width, height * breath);
        batch.setColor(Color.WHITE);
    }

    private void drawHud(SpriteBatch batch, float alpha) {
        if (alpha <= 0.01f) return;
        float centerX = visX + visW / 2f;
        float top = visY + visH - 26f;
        String boss = "[ LUNA ]";
        drawCentered(nameFont, batch, boss, centerX, top, TEXT, alpha);
        float barWidth = Math.min(260f, Math.max(1f, visW - 24f));
        float barX = centerX - barWidth / 2f;
        float barY = top - 34f;
        batch.setColor(0.08f, 0.02f, 0.03f, alpha);
        batch.draw(pixel, barX, barY, barWidth, 10f);
        batch.setColor(0.55f, 0.72f, 0.92f, alpha);
        batch.draw(pixel, barX, barY,
            barWidth * MathUtils.clamp(enemyHp / (float) ENEMY_MAX, 0f, 1f), 10f);
        drawFrame(batch, barX, barY, barWidth, 10f, 1f, 0.7f * alpha);

        float hpX = MathUtils.clamp(panelX + 10f, visX + 12f, visX + visW - 260f);
        float hpY = MathUtils.clamp(panelY + panelH + 34f, visY + 8f, visY + visH - 30f);
        nameFont.setColor(TEXT.r, TEXT.g, TEXT.b, alpha);
        nameFont.draw(batch, "HP", hpX, hpY);
        batch.setColor(0.12f, 0.02f, 0.04f, alpha);
        batch.draw(pixel, hpX + 40f, hpY - 16f, 120f, 14f);
        batch.setColor(0.78f, 0.81f, 0.9f, alpha);
        batch.draw(pixel, hpX + 40f, hpY - 16f,
            120f * MathUtils.clamp(rhythm.hp() / (float) RhythmBattle.MAX_HP, 0f, 1f), 14f);
        drawFrame(batch, hpX + 40f, hpY - 16f, 120f, 14f, 1f, 0.7f * alpha);
        nameFont.draw(batch, rhythm.hp() + " / " + RhythmBattle.MAX_HP, hpX + 172f, hpY);
        nameFont.setColor(TEXT);
        if (rhythm.autoPlay()) {
            drawCentered(uiFont, batch, "AUTO PLAY   Q - OFF", hpX + 140f,
                hpY - 40f, CHOICE_ON, alpha);
        }
        batch.setColor(Color.WHITE);
    }

    // sinusundan ng key labels ang perspective para pantay sa key pads
    private void drawLaneLabels(SpriteBatch batch, float alpha) {
        for (int lane = 0; lane < RhythmBattle.LANES; lane++) {
            drawCentered(nameFont, batch, RhythmBattle.KEY_LABELS[lane],
                rhythm.laneCenterX(lane), boardY + 18f, TEXT, alpha);
        }
    }

    private void drawBattleBox(SpriteBatch batch, float mix, float x, float y,
                               float width, float height) {
        // ang itim na kahon ay unti-unting nawawala, hindi lumalaki
        batch.setColor(0f, 0f, 0f, 1f - mix);
        batch.draw(pixel, x, y, width, height);
        drawFrame(batch, x, y, width, height, 1.5f, 0.75f * (1f - mix));
        float decoration = 1f - mix;
        if (decoration <= 0.01f) return;
        drawFrame(batch, x + 6f, y + 6f, width - 12f, height - 12f, 1f, 0.28f * decoration);
        drawDiamond(batch, x, y, 9f, 0.9f * decoration);
        drawDiamond(batch, x + width, y, 9f, 0.9f * decoration);
        drawDiamond(batch, x, y + height, 9f, 0.9f * decoration);
        drawDiamond(batch, x + width, y + height, 9f, 0.9f * decoration);
        float lineWidth = Math.min(width * 0.52f, 560f);
        float lineHeight = lineWidth * topLineRegion.getRegionHeight() / topLineRegion.getRegionWidth();
        batch.setColor(1f, 1f, 1f, 0.85f * decoration);
        float lineY = y + height - lineHeight * (6f / 47f) - 0.75f;
        batch.draw(topLineRegion, x + (width - lineWidth) / 2f, lineY, lineWidth, lineHeight);
        batch.setColor(Color.WHITE);
    }

    private void drawBattleMessage(SpriteBatch batch, float alpha) {
        if (alpha <= 0.01f) return;
        float textX = panelX + 40f;
        float y = panelY + panelH - 62f;
        if (!dialogueSpeaker.isEmpty()) drawNameTag(batch, textX, panelY + panelH, dialogueSpeaker);
        int reveal = Math.min(battleText.length(), (int) battleTextTime);
        if (reveal <= 0) return;
        dialogueFont.setColor(TEXT.r, TEXT.g, TEXT.b, alpha);
        dialogueFont.draw(batch, battleText.substring(0, reveal), textX, y,
            panelW - 88f, Align.left, true);
        dialogueFont.setColor(TEXT);
    }

    private void drawNameTag(SpriteBatch batch, float x, float panelTop, String text) {
        glyph.setText(nameFont, text);
        float width = Math.max(90f, glyph.width + 44f);
        float height = 36f;
        float y = panelTop - height / 2f;
        batch.setColor(0.02f, 0.02f, 0.03f, 0.97f);
        batch.draw(pixel, x, y, width, height);
        drawFrame(batch, x, y, width, height, 1.5f, 0.9f);
        drawDiamond(batch, x + 10f, y + height / 2f, 6f, 0.85f);
        drawDiamond(batch, x + width - 10f, y + height / 2f, 6f, 0.85f);
        drawCentered(nameFont, batch, text, x + width / 2f,
            y + height / 2f + nameFont.getCapHeight() / 2f, TEXT, 1f);
    }

    private void drawDialogueCards(SpriteBatch batch) {
        drawCentered(nameFont, batch, "SPEAK TO LUNA",
            visX + visW / 2f, visY + visH * 0.82f, TEXT, 1f);
        int top = choiceKeyboardFocused ? selectedDialogue : hoveredDialogue;
        for (int i = 0; i < DIALOGUE_CHOICES.length; i++) {
            if (i != top) drawChoiceCard(batch, i);
        }
        if (top >= 0) drawChoiceCard(batch, top);
    }

    private void drawContinueArrow(SpriteBatch batch) {
        float bob = MathUtils.sin(elapsed * 5f) * 3f;
        float x = panelX + panelW - 40f;
        float y = panelY + 22f + bob;
        batch.setColor(TEXT.r, TEXT.g, TEXT.b, 0.9f);
        for (int i = 0; i < 5; i++) {
            batch.draw(pixel, x + i, y + (4 - i) * 2f, 10f - 2f * i, 2f);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawChoiceCard(SpriteBatch batch, int index) {
        float local = ease((choiceTime - index * 0.1f) / 0.3f);
        if (local <= 0.01f) return;
        cardGeo(index);
        float width = choiceGeo[2], height = choiceGeo[3], rotation = choiceGeo[4];
        float centerX = choiceGeo[0];
        float centerY = choiceGeo[1] - (1f - local) * 90f;
        float x = centerX - width / 2f, y = centerY - height / 2f;
        float flip = MathUtils.clamp(choicePop[index], 0f, 1f);
        float flipScale = Math.max(0.04f, Math.abs(MathUtils.cos(flip * MathUtils.PI)));
        float reveal = ease((flip - 0.72f) / 0.25f);
        boolean showingFace = flip >= 0.5f;

        batch.setColor(0f, 0f, 0f, 0.7f * local);
        sub(batch, x, y, width, height, rotation, 8f, -8f, width, height);
        Texture art = showingFace ? cardTextures.get(CHOICE_CARD_RANKS[index]) : choiceCardBack;
        if (art != null) {
            float tint = showingFace ? MathUtils.lerp(0.5f, 1f, reveal) : 1f;
            batch.setColor(tint, tint, tint, local);
            batch.draw(art, x, y, width / 2f, height / 2f, width, height,
                flipScale, 1f, rotation, 0, 0, art.getWidth(), art.getHeight(), false, false);
        }
        if (showingFace && reveal > 0.01f) {
            float bannerHeight = height * 0.54f;
            batch.setColor(0f, 0f, 0f, 0.9f * reveal * local);
            sub(batch, x, y, width, height, rotation, 1f, 1f, width - 2f, bannerHeight);
            tempColor.set(CHOICE_ON);
            tempColor.a = reveal * local;
            float textWidth = width - 24f;
            float textHeight = bannerHeight - 24f;
            float scaleX = choiceFont.getData().scaleX;
            float scaleY = choiceFont.getData().scaleY;
            String label = DIALOGUE_CHOICES[index];
            String hint = DIALOGUE_HINTS[index];
            String optionText = (index + 1) + "  " + label + "\n" + hint;
            glyph.setText(choiceFont, optionText, tempColor, textWidth, Align.center, true);
            if (glyph.height > textHeight) {
                float fitScale = textHeight / glyph.height;
                choiceFont.getData().setScale(scaleX * fitScale, scaleY * fitScale);
                glyph.setText(choiceFont, optionText, tempColor, textWidth, Align.center, true);
            }
            batch.setColor(Color.WHITE);
            choiceFont.draw(batch, glyph, x + 12f, y + (bannerHeight + glyph.height) / 2f);
            choiceFont.getData().setScale(scaleX, scaleY);
            choiceFont.setColor(CHOICE_ON);
            uiFont.setColor(TEXT);
        }
        if (choicePop[index] > 0.6f) {
            float indicatorWidth = 48f;
            float indicatorHeight = indicatorWidth * choiceIndicator.getHeight() / choiceIndicator.getWidth();
            float bob = MathUtils.sin(elapsed * 5f) * 8f;
            batch.setColor(1f, 1f, 1f, choicePop[index] * local);
            batch.draw(choiceIndicator, centerX - indicatorWidth / 2f,
                y + height + 8f + bob, indicatorWidth, indicatorHeight);
        }
        batch.setColor(Color.WHITE);
    }

    private void sub(SpriteBatch batch, float x, float y, float width, float height, float rotation,
                     float rx, float ry, float rw, float rh) {
        batch.draw(pixelRegion, x + rx, y + ry, width / 2f - rx, height / 2f - ry,
            rw, rh, 1f, 1f, rotation);
    }

    private void drawJudgement(SpriteBatch batch) {
        int judgement = rhythm.lastJudge();
        if (judgement < 0) return;
        float centerX = boardX + boardW / 2f;
        drawCentered(nameFont, batch, RhythmBattle.JUDGE_NAMES[judgement], centerX,
            boardY + boardH * 0.52f, CHOICE_ON, rhythm.lastJudgeAlpha());
        if (rhythm.combo() >= 2) {
            drawCentered(uiFont, batch, rhythm.combo() + " COMBO", centerX,
                boardY + boardH * 0.46f, TEXT, 0.9f);
        }
    }

    private void drawIntro(SpriteBatch batch) {
        float alpha = Math.min(ease(stateTime / 0.45f), ease((INTRO_TIME - stateTime) / 0.55f));
        batch.setColor(0f, 0f, 0f, 0.96f * alpha);
        batch.draw(pixel, visX, visY, visW, visH);
        float centerX = visX + visW * 0.34f;
        float centerY = visY + visH / 2f;
        float cardHeight = visH * 0.56f;
        float cardWidth = cardHeight * introCard.getWidth() / introCard.getHeight();
        float cardScale = 0.94f + 0.06f * ease(stateTime / 1.2f);
        float drawWidth = cardWidth * cardScale;
        float drawHeight = cardHeight * cardScale;
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(introCard, centerX - drawWidth / 2f, centerY - drawHeight / 2f,
            drawWidth, drawHeight);
        float textX = centerX + cardWidth / 2f + 70f;
        uiFont.setColor(TEXT.r, TEXT.g, TEXT.b, 0.7f * alpha);
        uiFont.draw(batch, "HIGHPRIEST", textX, centerY + 70f);
        batch.setColor(TEXT.r, TEXT.g, TEXT.b, 0.8f * alpha);
        batch.draw(pixel, textX, centerY + 40f, 260f * ease(stateTime / 1.0f), 2f);
        titleFont.setColor(TEXT.r, TEXT.g, TEXT.b, alpha);
        titleFont.draw(batch, "IN THE POOL", textX, centerY + 22f);
        uiFont.setColor(TEXT);
        titleFont.setColor(TEXT);
        batch.setColor(Color.WHITE);
    }

    private void drawCountdown(SpriteBatch batch) {
        int count = Math.max(1, (int) Math.ceil(-songPosition));
        String text = songPosition < 0f ? String.valueOf(count) : "GO";
        drawCentered(titleFont, batch, text, boardX + boardW / 2f,
            boardY + boardH * 0.57f, CHOICE_ON, 0.95f);
    }

    private void drawDead(SpriteBatch batch) {
        batch.setColor(0f, 0f, 0.02f, 0.78f);
        batch.draw(pixel, visX, visY, visW, visH);
        drawCentered(titleFont, batch, "YOU FAINTED", visX + visW / 2f,
            visY + visH * 0.62f, CHOICE_ON, 1f);
        drawCentered(uiFont, batch, "R - RETRY     M - MENU", visX + visW / 2f,
            visY + visH * 0.47f, TEXT, 0.9f);
    }

    private void drawResults(SpriteBatch batch) {
        float width = Math.min(sceneW * 0.72f, 700f);
        float height = 150f;
        float x = visX + (visW - width) / 2f;
        float y = sceneY + sceneH * 0.28f;
        batch.setColor(0.01f, 0.01f, 0.02f, 0.86f);
        batch.draw(pixel, x, y, width, height);
        drawFrame(batch, x, y, width, height, 1.5f, 0.85f);
        String result = "spared".equals(outcome) ? "LUNA SPARED" : "LUNA DEFEATED";
        float accuracy = rhythm.overallAccuracy();
        String grade = accuracy >= 0.97f ? "S" : accuracy >= 0.90f ? "A"
            : accuracy >= 0.80f ? "B" : accuracy >= 0.65f ? "C" : "D";
        drawCentered(nameFont, batch, result, visX + visW / 2f,
            y + height - 28f, TEXT, 1f);
        drawCentered(titleFont, batch, grade, visX + visW / 2f, y + 71f, CHOICE_ON, 1f);
        drawCentered(uiFont, batch, String.format(Locale.ROOT, "ACCURACY %.1f%%   MAX COMBO %d",
            accuracy * 100f, rhythm.maxCombo()), visX + visW / 2f, y + 40f, TEXT, 1f);
        drawCentered(uiFont, batch, "PERFECT " + rhythm.overallCount(RhythmBattle.PERFECT)
            + "   GREAT " + rhythm.overallCount(RhythmBattle.GREAT)
            + "   GOOD " + rhythm.overallCount(RhythmBattle.GOOD)
            + "   MISS " + rhythm.overallCount(RhythmBattle.MISS), visX + visW / 2f,
            y + 18f, TEXT, 0.9f);
        if (stateTime > 0.8f) {
            drawCentered(uiFont, batch, "ENTER - CONTINUE", visX + visW / 2f,
                sceneY + 28f, TEXT, 0.9f);
        }
    }

    private void drawPause(SpriteBatch batch) {
        batch.setColor(0f, 0f, 0.02f, 0.78f);
        batch.draw(pixel, visX, visY, visW, visH);
        drawCentered(nameFont, batch, "PAUSED", visX + visW / 2f,
            visY + visH * 0.54f, TEXT, 1f);
        drawCentered(uiFont, batch, "P - RESUME     ESC - MENU CONFIRM", visX + visW / 2f,
            visY + visH * 0.44f, TEXT, 0.9f);
    }

    private void drawLog(SpriteBatch batch) {
        batch.setColor(0f, 0f, 0f, 0.9f);
        batch.draw(pixel, visX, visY, visW, visH);
        drawCentered(titleFont, batch, "LOG", visX + visW / 2f,
            visY + visH - 40f, TEXT, 1f);
        batch.setColor(TEXT.r, TEXT.g, TEXT.b, 0.7f);
        batch.draw(pixel, panelX, visY + visH - 100f, panelW, 1.5f);
        uiFont.setColor(TEXT.r, TEXT.g, TEXT.b, 0.6f);
        uiFont.draw(batch, "SCROLL / W S - ITAAS AT IBABA        ESC - ISARA", panelX, visY + 40f);

        float top = visY + visH - 116f;
        float cursorY = visY + 72f;
        float textWidth = panelW - 190f;
        for (int i = logText.size() - 1 - logScroll; i >= 0; i--) {
            String speaker = logSpeaker.get(i);
            String text = logText.get(i);
            glyph.setText(dialogueFont, text, TEXT, textWidth, Align.left, true);
            float height = Math.max(glyph.height, 20f) + 16f;
            if (cursorY + height > top) break;
            float topY = cursorY + height - 8f;
            if (!speaker.isEmpty()) {
                uiFont.setColor(CHOICE_ON.r, CHOICE_ON.g, CHOICE_ON.b, 0.9f);
                uiFont.draw(batch, speaker, panelX, topY);
            }
            dialogueFont.setColor(TEXT);
            dialogueFont.draw(batch, glyph, panelX + 170f, topY);
            cursorY += height;
        }
        uiFont.setColor(TEXT);
        dialogueFont.setColor(TEXT);
        batch.setColor(Color.WHITE);
    }

    private void drawQuickMenu(SpriteBatch batch) {
        String[] labels = quickLabels();
        for (int i = 0; i < labels.length; i++) {
            float width = quickButtonWidth(i);
            float x = quickButtonX(i);
            float y = visY + visH - 34f;
            boolean on = (i == 1 && auto) || (i == 2 && (skipMode || skippingNow()));
            boolean hover = hit(x, y, width, QUICK_BUTTON_HEIGHT);
            batch.setColor(Color.BLACK);
            batch.draw(pixel, x, y, width, QUICK_BUTTON_HEIGHT);
            drawWhiteFrame(batch, x, y, width, QUICK_BUTTON_HEIGHT,
                on || hover ? 1.75f : 1.25f);
            uiFont.setColor(Color.WHITE);
            uiFont.draw(batch, labels[i], x, y + QUICK_BUTTON_HEIGHT / 2f + uiFont.getCapHeight() / 2f,
                width, Align.center, false);
        }
        uiFont.setColor(TEXT);
    }

    private void drawConfirm(SpriteBatch batch) {
        batch.setColor(0f, 0f, 0f, 0.75f);
        batch.draw(pixel, visX, visY, visW, visH);
        float width = 520f, height = 190f;
        float x = visX + visW / 2f - width / 2f;
        float y = visY + visH / 2f - height / 2f - 4f;
        batch.setColor(0.02f, 0.02f, 0.03f, 0.97f);
        batch.draw(pixel, x, y, width, height);
        drawFrame(batch, x, y, width, height, 1.5f, 0.9f);
        drawFrame(batch, x + 6f, y + 6f, width - 12f, height - 12f, 1f, 0.3f);
        drawCentered(nameFont, batch, "RETURN TO MENU?",
            visX + visW / 2f, y + height - 34f, TEXT, 1f);
        drawConfirmButton(batch, confirmYesX, "YES",
            hit(confirmYesX, confirmY, CONFIRM_BUTTON_WIDTH, CONFIRM_BUTTON_HEIGHT));
        drawConfirmButton(batch, confirmNoX, "NO",
            hit(confirmNoX, confirmY, CONFIRM_BUTTON_WIDTH, CONFIRM_BUTTON_HEIGHT));
    }

    private void drawConfirmButton(SpriteBatch batch, float x, String label, boolean hovered) {
        batch.setColor(0f, 0f, 0f, 0.6f);
        batch.draw(pixel, x, confirmY, CONFIRM_BUTTON_WIDTH, CONFIRM_BUTTON_HEIGHT);
        drawFrame(batch, x, confirmY, CONFIRM_BUTTON_WIDTH, CONFIRM_BUTTON_HEIGHT,
            1.25f, hovered ? 1f : 0.5f);
        nameFont.setColor(TEXT.r, TEXT.g, TEXT.b, hovered ? 1f : 0.7f);
        nameFont.draw(batch, label, x, confirmY + CONFIRM_BUTTON_HEIGHT / 2f
            + nameFont.getCapHeight() / 2f, CONFIRM_BUTTON_WIDTH, Align.center, false);
        nameFont.setColor(TEXT);
    }

    private void drawFrame(SpriteBatch batch, float x, float y, float width, float height,
                           float thickness, float alpha) {
        batch.setColor(0.78f, 0.76f, 0.72f, alpha);
        batch.draw(pixel, x, y, width, thickness);
        batch.draw(pixel, x, y + height - thickness, width, thickness);
        batch.draw(pixel, x, y, thickness, height);
        batch.draw(pixel, x + width - thickness, y, thickness, height);
        batch.setColor(Color.WHITE);
    }

    private void drawWhiteFrame(SpriteBatch batch, float x, float y, float width, float height,
                                float thickness) {
        batch.setColor(Color.WHITE);
        batch.draw(pixel, x, y, width, thickness);
        batch.draw(pixel, x, y + height - thickness, width, thickness);
        batch.draw(pixel, x, y, thickness, height);
        batch.draw(pixel, x + width - thickness, y, thickness, height);
    }

    private void drawCentered(BitmapFont target, SpriteBatch batch, String text, float centerX,
                              float y, Color tint, float alpha) {
        batch.setColor(Color.WHITE);
        target.setColor(tint.r, tint.g, tint.b, alpha);
        glyph.setText(target, text);
        target.draw(batch, text, centerX - glyph.width / 2f, y);
        target.setColor(TEXT);
        batch.setColor(Color.WHITE);
    }

    private void drawDiamond(SpriteBatch batch, float centerX, float centerY, float size, float alpha) {
        float side = size * 0.7f;
        batch.setColor(TEXT.r, TEXT.g, TEXT.b, alpha);
        batch.draw(pixelRegion, centerX - side / 2f, centerY - side / 2f,
            side / 2f, side / 2f, side, side, 1f, 1f, 45f);
        batch.setColor(Color.WHITE);
    }

    private void drawCover(SpriteBatch batch, Texture texture, float x, float y, float width,
                           float height, float zoom, float driftX, float driftY) {
        float scale = Math.max(width / texture.getWidth(), height / texture.getHeight()) * zoom;
        float sourceWidth = width / scale, sourceHeight = height / scale;
        float u = (texture.getWidth() - sourceWidth) / (2f * texture.getWidth()) + driftX;
        float v = (texture.getHeight() - sourceHeight) / (2f * texture.getHeight()) + driftY;
        u = MathUtils.clamp(u, 0f, 1f - sourceWidth / texture.getWidth());
        v = MathUtils.clamp(v, 0f, 1f - sourceHeight / texture.getHeight());
        batch.setColor(Color.WHITE);
        batch.draw(texture, x, y, width, height, u, v + sourceHeight / texture.getHeight(),
            u + sourceWidth / texture.getWidth(), v);
    }

    private void drawFit(SpriteBatch batch, Texture texture, float x, float y, float width, float height) {
        float scale = Math.min(width / texture.getWidth(), height / texture.getHeight());
        float drawWidth = texture.getWidth() * scale;
        float drawHeight = texture.getHeight() * scale;
        batch.draw(texture, x + (width - drawWidth) / 2f, y + (height - drawHeight) / 2f,
            drawWidth, drawHeight);
    }

    private static float ease(float value) {
        float clamped = MathUtils.clamp(value, 0f, 1f);
        float inverse = 1f - clamped;
        return 1f - inverse * inverse * inverse;
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, false);
        updateVisibleArea();
    }

    @Override
    public void pause() {
        pauseMusic();
    }

    @Override
    public void resume() {
        resumeMusic();
    }

    public void pauseMusic() {
        paused = true;
        saveProgress();
        music.pause();
    }

    public void resumeMusic() {
        paused = false;
        if (!logOpen && !confirmQuit && musicStarted && !musicEnded
            && state != S_RESULT && state != S_DEAD) music.play();
    }

    @Override
    public void hide() {
        saveProgress();
        Gdx.input.setInputProcessor(null);
        music.pause();
    }

    private void saveProgress() {
        if (saveSlot >= 0) {
            GameSaveSlots.updateProgress(saveSlot, "LUNA", "Luna's Memory", savedPlaySeconds);
        }
    }

    @Override
    public void dispose() {
        music.dispose();
        if (cardDrawSfx != null) cardDrawSfx.dispose();
        if (cardFlipSfx != null) cardFlipSfx.dispose();
        if (chosenSfx != null) chosenSfx.dispose();
        pixel.dispose();
        vignette.dispose();
        grain.dispose();
        background.dispose();
        topLine.dispose();
        choiceCardBack.dispose();
        choiceIndicator.dispose();
        introCard.dispose();
        lunaStill1.dispose();
        lunaStill2.dispose();
        lunaTalking.dispose();
        for (Texture texture : cardTextures.values()) texture.dispose();
        dialogueFont.dispose();
        nameFont.dispose();
        uiFont.dispose();
        choiceFont.dispose();
        titleFont.dispose();
    }
}
