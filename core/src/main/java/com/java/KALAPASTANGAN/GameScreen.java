package com.java.KALAPASTANGAN;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.java.KALAPASTANGAN.battle.BossBattleScreen;
import com.java.KALAPASTANGAN.ui.MenuScreen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class GameScreen extends ScreenAdapter {
    private static final int ROOM_FRAME_COUNT = 12;
    private static final float ROOM_FRAME_RATE = 8f;
    private static final float ROOM_SCALE = 0.88f;
    private static final float PLAYER_WIDTH = 118f;
    private static final float PLAYER_HEIGHT = 145f;
    private static final float BEDROOM_PLAYER_WIDTH = 89f;
    private static final float BEDROOM_PLAYER_HEIGHT = 106f;
    private static final float KITCHEN_PLAYER_SCALE = 1.2f;
    private static final float PLAYER_SPEED = 190f;
    private static final float TRANSITION_HALF_TIME = 0.16f;
    private static final float SAVE_INTERVAL = 10f;
    private static final float ROOM_MUSIC_DELAY = 1.25f;
    private static final float ROOM_MUSIC_FADE_IN = 3f;
    private static final String ROOM_MUSIC_PATH = "Audio/Music/LIVING ROOM TO KITCHEN.mp3";
    private static final float WAKE_PANEL_WIDTH = 0.86f;
    private static final float WAKE_PANEL_HEIGHT = 0.215f;
    private static final float WAKE_PANEL_Y = 0.035f;
    private static final float PHONE_RING_DELAY = 20f;
    private static final float PHONE_SIZE = 220f;
    private static final float PHONE_GLITCH_DURATION = 1.8f;
    private static final String PHONE_RING_TEXT = "RING... RING...";
    private static final String PHONE_ANSWER_PROMPT = "CLICK TO ANSWER";
    private static final String MARIA_SAD_PATH = "Images/Characters/MARIA/Sprites/Maria_sad.png";
    private static final String MARIA_TALKING_PATH =
        "Images/Characters/MARIA/Sprites/Maria_talking.png";
    private static final String MARIA_EXTRA_SAD_PATH =
        "Images/Characters/MARIA/Sprites/Maria_extra_sad.png";
    private static final String PHONE_SPRITESHEET_PATH = "PhoneRinging/ringing-phone-strip.png";
    private static final String[] PLAYER_ANIMATIONS = {
        "back_idle", "back_walk", "front_idle", "front_walk",
        "left_idle", "left_walk", "right_idle", "right_walk"
    };
    // pixel art lahat, kaya walang mipmaps: mura lang ang upload, kaya kayang
    // ipasa sa background bago pa mabuo ang screen
    private static final String[] STREAMED_TEXTURES = buildStreamedTextures();

    private static String[] buildStreamedTextures() {
        List<String> paths = new ArrayList<>();
        for (int i = 0; i < ROOM_FRAME_COUNT; i++) {
            paths.add(String.format(Locale.ROOT, "GamePlace/bedroom_%02d.png", i));
            paths.add(String.format(Locale.ROOT, "GamePlace/kitchen_%02d.png", i));
        }
        for (String name : PLAYER_ANIMATIONS) {
            paths.add("CharacterSprites/transparent/sheet_" + name + ".png");
        }
        paths.add(PHONE_SPRITESHEET_PATH);
        return paths.toArray(new String[0]);
    }

    /**
     * I-queue na ang mga texture ng kwarto/kusina bago pa buuin ang screen:
     * sa background na dinedecode, at isa-isa lang na upload kada frame.
     */
    public static void requestTextures() {
        for (String path : STREAMED_TEXTURES) TextureStream.request(path, false);
    }
    private static final String TYPEWRITER_FONT_PATH = "Fonts/Type Machine.ttf";
    private static final String[] WAKE_DIALOGUE = {
        "Ugh... what a nightmare.",
        "Huh? That's my alarm?",
        "Shit, I'm gonna be late!",
        "I should grab something to eat..."
    };
    private static final String[] PHONE_CALL_SPEAKERS = {
        "MARK", "MARIA", "MARK", "MARIA", "MARK", "MARIA", "MARK", "MARIA"
    };
    private static final String[] PHONE_CALL_DIALOGUE = {
        "Hello?",
        "Mark? Please, you have to come to school!",
        "Maria? What's going on? Are you hurt?",
        "I-I don't know. Everyone's screaming!",
        "Where are you? Can you get somewhere safe?",
        "I'm in class. Someone's outside the door!",
        "Stay away from the door. I'm coming!",
        "Mark, please hurry—"
    };
    private static final float DIALOGUE_CHARACTERS_PER_SECOND = 34f;
    private static final float[][] BEDROOM_OBSTACLES = {
        { 0f, 0f, 640f, 286f },
        { 18f, 164f, 168f, 207f },
        { 182f, 174f, 68f, 88f },
        { 462f, 372f, 57f, 83f },
        { 405f, 425f, 225f, 227f },
        { 395f, 474f, 70f, 230f }
    };
    private static final float[][] KITCHEN_OBSTACLES = {
        { 0f, 0f, 640f, 104f },
        { 0f, 0f, 110f, 259f },
        { 0f, 259f, 11f, 41f },
        { 420f, 48f, 220f, 282f },
        { 168f, 184f, 76f, 30f },
        { 240f, 208f, 190f, 66f },
        { 230f, 252f, 190f, 14f },
        { 20f, 375f, 210f, 15f },
        { 24f, 390f, 201f, 18f },
        { 35f, 408f, 175f, 17f },
        { 210f, 370f, 116f, 72f },
        { 224f, 430f, 20f, 90f },
        { 296f, 430f, 20f, 90f },
        { 326f, 400f, 79f, 64f },
        { 405f, 245f, 235f, 218f }
    };

    private final Main game;
    private final int saveSlot;
    private final boolean startBesideBed;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new FitViewport(Main.WORLD_WIDTH, Main.WORLD_HEIGHT, camera);
    private final Texture[] bedroomFrames = new Texture[ROOM_FRAME_COUNT];
    private final Texture[] kitchenFrames = new Texture[ROOM_FRAME_COUNT];
    private final Texture mariaSad;
    private final Texture mariaTalking;
    private final Texture mariaExtraSad;
    private final Texture phoneRingingTexture;
    private final Animation<TextureRegion> phoneRingingAnimation;
    private final BitmapFont promptFont = new BitmapFont();
    private final GlyphLayout promptLayout = new GlyphLayout();
    private final BitmapFont dialogueFont;
    private final BitmapFont dialogueNameFont;
    private final GlyphLayout dialogueLayout = new GlyphLayout();
    private final Map<String, Animation<TextureRegion>> playerAnimations = new HashMap<>();
    private Animation<TextureRegion> currentPlayerAnimation;
    private final List<Texture> playerTextures = new ArrayList<>();
    private final List<Rectangle> roomObstacles = new ArrayList<>();
    private final Vector2 movement = new Vector2();
    private final Vector2 phoneClickPosition = new Vector2();
    private final Texture playerShadow;
    private final Texture transitionPixel;
    private final TextureRegion transitionPixelRegion;
    private final Music roomMusic;
    private BossBattleScreen battleScreen;

    private float playerX;
    private float playerY;
    private float animationTime;
    private float roomAnimationTime;
    private float playSeconds;
    private float saveTimer;
    private float kitchenTime;
    private float phoneRingTime;
    private float dialogueElapsed;
    private float phoneGlitchElapsed;
    private float transitionTime;
    private float roomX;
    private float roomY;
    private float roomWidth;
    private float roomHeight;
    private float roomScale;
    private float roomMusicDelay;
    private float roomMusicFade;
    private String facing = "front";
    private String currentAnimation = "";
    private boolean inKitchen;
    private boolean transitionToKitchen;
    private boolean transitioning;
    private boolean transitionSwitched;
    private boolean battleTransitionStarted;
    private boolean battleResourcesTransferred;
    private boolean moving;
    private boolean phoneAnswered;
    private boolean phoneCallActive;
    private boolean phoneCallGlitching;
    private boolean roomMusicPausedForLifecycle;
    private int wakeDialogueIndex = -1;
    private int phoneCallIndex;

    public GameScreen(Main game, int saveSlot, float playSeconds, boolean startInKitchen) {
        this(game, saveSlot, playSeconds, startInKitchen, false);
    }

    public GameScreen(Main game, int saveSlot, float playSeconds, boolean startInKitchen,
        boolean startBesideBed) {
        this.game = game;
        this.saveSlot = saveSlot;
        this.playSeconds = playSeconds;
        this.startBesideBed = startBesideBed && !startInKitchen;
        dialogueFont = loadTypewriterFont();
        dialogueNameFont = loadDialogueNameFont();
        promptFont.getData().setScale(1.6f);
        loadRoomFrames("bedroom", bedroomFrames);
        loadRoomFrames("kitchen", kitchenFrames);
        loadPlayerAnimations();
        mariaSad = loadMariaSprite(MARIA_SAD_PATH);
        mariaTalking = loadMariaSprite(MARIA_TALKING_PATH);
        mariaExtraSad = loadMariaSprite(MARIA_EXTRA_SAD_PATH);
        Texture phoneTexture = TextureStream.take(PHONE_SPRITESHEET_PATH);
        phoneRingingTexture = phoneTexture != null
            ? phoneTexture : new Texture(Gdx.files.internal(PHONE_SPRITESHEET_PATH));
        phoneRingingTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        TextureRegion[] phoneFrames = TextureRegion.split(phoneRingingTexture, 256, 256)[0];
        phoneRingingAnimation = new Animation<>(0.08f, phoneFrames);
        phoneRingingAnimation.setPlayMode(Animation.PlayMode.LOOP);
        roomMusic = loadRoomMusic();

        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        transitionPixel = new Texture(pixel);
        transitionPixelRegion = new TextureRegion(transitionPixel);
        pixel.dispose();

        inKitchen = startInKitchen;
        playerShadow = createPlayerShadow();
        updateRoomBounds();
        placePlayerAtRoomStart();
        if (this.startBesideBed) wakeDialogueIndex = 0;
    }

    private Music loadRoomMusic() {
        FileHandle file = Gdx.files.internal(ROOM_MUSIC_PATH);
        if (!file.exists()) {
            Gdx.app.error("GameScreen", "Room music missing: " + file.path());
            return null;
        }
        Music music = Gdx.audio.newMusic(file);
        music.setLooping(true);
        music.setVolume(0f);
        return music;
    }

    private BitmapFont loadTypewriterFont() {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
            Gdx.files.internal(TYPEWRITER_FONT_PATH));
        try {
            FreeTypeFontGenerator.FreeTypeFontParameter parameter =
                new FreeTypeFontGenerator.FreeTypeFontParameter();
            parameter.size = 26;
            parameter.characters = FreeTypeFontGenerator.DEFAULT_CHARS;
            parameter.minFilter = Texture.TextureFilter.Linear;
            parameter.magFilter = Texture.TextureFilter.Linear;
            BitmapFont font = generator.generateFont(parameter);
            font.setUseIntegerPositions(false);
            return font;
        } finally {
            generator.dispose();
        }
    }

    private BitmapFont loadDialogueNameFont() {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
            Gdx.files.internal("Fonts/Trajan Pro Regular.ttf"));
        try {
            FreeTypeFontGenerator.FreeTypeFontParameter parameter =
                new FreeTypeFontGenerator.FreeTypeFontParameter();
            parameter.size = 44;
            parameter.minFilter = Texture.TextureFilter.Linear;
            parameter.magFilter = Texture.TextureFilter.Linear;
            BitmapFont font = generator.generateFont(parameter);
            font.getData().setScale(0.5f);
            font.setUseIntegerPositions(false);
            return font;
        } finally {
            generator.dispose();
        }
    }

    public void preloadBattleScreen() {
        if (battleScreen == null && BossBattleScreen.preloadStep()) {
            prepareAustineBattle();
        }
    }

    private void loadRoomFrames(String room, Texture[] frames) {
        for (int i = 0; i < frames.length; i++) {
            String path = String.format(Locale.ROOT, "GamePlace/%s_%02d.png", room, i);
            Texture texture = TextureStream.take(path);
            if (texture == null) texture = new Texture(Gdx.files.internal(path));
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            frames[i] = texture;
        }
    }

    private Texture loadMariaSprite(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    private void loadPlayerAnimations() {
        for (String name : PLAYER_ANIMATIONS) {
            boolean sideIdle = name.equals("left_idle") || name.equals("right_idle");
            loadPlayerAnimation(name, sideIdle ? 5 : 8, name.endsWith("_walk") ? 0.1f : 0.16f);
        }
    }

    private void loadPlayerAnimation(String name, int frameCount, float frameDuration) {
        String path = "CharacterSprites/transparent/sheet_" + name + ".png";
        Texture texture = TextureStream.take(path);
        if (texture == null) texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        playerTextures.add(texture);
        int frameWidth = texture.getWidth() / frameCount;
        TextureRegion[] frames = TextureRegion.split(texture, frameWidth, texture.getHeight())[0];
        playerAnimations.put(name, new Animation<>(frameDuration, frames));
    }

    private Texture createPlayerShadow() {
        Pixmap pixmap = new Pixmap(24, 8, Pixmap.Format.RGBA8888);
        for (int y = 0; y < pixmap.getHeight(); y++) {
            for (int x = 0; x < pixmap.getWidth(); x++) {
                float nx = (x + 0.5f) / (pixmap.getWidth() / 2f) - 1f;
                float ny = (y + 0.5f) / (pixmap.getHeight() / 2f) - 1f;
                float distance = nx * nx + ny * ny;
                if (distance <= 1f) {
                    float alpha = 0.28f * (1f - distance * 0.65f);
                    pixmap.setColor(0.015f, 0.01f, 0.01f, alpha);
                    pixmap.drawPixel(x, y);
                }
            }
        }
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pixmap.dispose();
        return texture;
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(null);
        saveProgress();
        if (roomMusic != null) {
            roomMusicDelay = ROOM_MUSIC_DELAY;
            roomMusicFade = 0f;
            roomMusic.setLooping(true);
            roomMusic.setVolume(0f);
            roomMusic.setPosition(0f);
            roomMusic.play();
        }
    }

    @Override
    public void render(float delta) {
        if (!battleTransitionStarted && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.transitionTo(new MenuScreen(game));
            return;
        }
        float frameDelta = Math.min(delta, 0.05f);
        update(frameDelta);
        if (game.getScreen() != this) return;

        ScreenUtils.clear(0.04f, 0.04f, 0.05f, 1f);
        viewport.apply();
        game.batch.setProjectionMatrix(camera.combined);
        game.batch.begin();

        Texture[] frames = inKitchen ? kitchenFrames : bedroomFrames;
        int frameIndex = (int) (roomAnimationTime * ROOM_FRAME_RATE) % ROOM_FRAME_COUNT;
        game.batch.draw(frames[frameIndex], roomX, roomY, roomWidth, roomHeight);

        String animationName = facing + (moving ? "_walk" : "_idle");
        if (!animationName.equals(currentAnimation)) {
            currentAnimation = animationName;
            currentPlayerAnimation = playerAnimations.get(animationName);
            animationTime = 0f;
        }
        Animation<TextureRegion> animation = currentPlayerAnimation;
        TextureRegion playerFrame = animation.getKeyFrame(animationTime, true);
        float playerWidth = getPlayerWidth();
        float playerHeight = getPlayerHeight();
        float shadowWidth = playerWidth * 0.56f;
        float shadowHeight = playerHeight * 0.11f;
        game.batch.draw(playerShadow, playerX - shadowWidth / 2f, playerY - 3f,
            shadowWidth, shadowHeight);
        float spriteBottomMargin = playerHeight * (18f / 348f);
        game.batch.draw(playerFrame, playerX - playerWidth / 2f,
            playerY - spriteBottomMargin, playerWidth, playerHeight);

        if (inKitchen) drawKitchenPhone();
        if (phoneCallActive) drawPhoneCallDialogue();
        if (isWakeDialogueVisible()) drawWakeDialogue();

        if (transitioning) {
            float alpha = transitionTime <= TRANSITION_HALF_TIME
                ? transitionTime / TRANSITION_HALF_TIME
                : (TRANSITION_HALF_TIME * 2f - transitionTime) / TRANSITION_HALF_TIME;
            game.batch.setColor(0f, 0f, 0f, MathUtils.clamp(alpha, 0f, 1f));
            game.batch.draw(transitionPixel, 0f, 0f, Main.WORLD_WIDTH, Main.WORLD_HEIGHT);
            game.batch.setColor(Color.WHITE);
        }

        game.batch.end();
    }

    private void update(float delta) {
        updateRoomMusic(delta);
        roomAnimationTime = (roomAnimationTime + delta)
            % (ROOM_FRAME_COUNT / ROOM_FRAME_RATE);
        animationTime += delta;
        playSeconds += delta;
        saveTimer += delta;
        if (saveTimer >= SAVE_INTERVAL) {
            saveProgress();
            saveTimer %= SAVE_INTERVAL;
        }

        if (transitioning) {
            transitionTime += delta;
            if (!transitionSwitched && transitionTime >= TRANSITION_HALF_TIME) {
                transitionSwitched = true;
                inKitchen = transitionToKitchen;
                roomAnimationTime = 0f;
                updateRoomBounds();
                if (inKitchen) {
                    placePlayerAtRoomStart();
                } else {
                    placePlayerNearBedroomExit();
                }
                saveProgress();
            }
            if (transitionTime >= TRANSITION_HALF_TIME * 2f) {
                transitioning = false;
                transitionSwitched = false;
                transitionTime = 0f;
            }
            return;
        }

        preloadBattleScreen();

        updateWakeDialogue(delta);

        if (inKitchen && !phoneCallActive) {
            kitchenTime += delta;
            if (kitchenTime >= PHONE_RING_DELAY && !phoneAnswered) {
                phoneRingTime += delta;
                if (tryAnswerPhone()) return;
            }
        }

        if (phoneCallActive) {
            updatePhoneCall(delta);
            return;
        }

        handleInput(delta);
        if (!inKitchen && playerX <= roomX + roomWidth * 0.18f
            && playerY <= roomY + roomHeight * 0.14f) {
            beginRoomTransition(true);
        } else if (inKitchen && isAtKitchenHallway()) {
            beginRoomTransition(false);
        }
    }

    private void updateRoomMusic(float delta) {
        if (roomMusic == null || !roomMusic.isPlaying()) return;
        if (roomMusicDelay > 0f) {
            roomMusicDelay = Math.max(0f, roomMusicDelay - delta);
            return;
        }
        roomMusicFade = Math.min(1f, roomMusicFade + delta / ROOM_MUSIC_FADE_IN);
        roomMusic.setVolume(GameSettings.musicVolume() * roomMusicFade);
    }

    private boolean isWakeDialogueVisible() {
        return startBesideBed && !inKitchen && wakeDialogueIndex >= 0
            && wakeDialogueIndex < WAKE_DIALOGUE.length;
    }

    private void updateWakeDialogue(float delta) {
        if (!isWakeDialogueVisible()) return;

        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
            || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
            || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            advanceWakeDialogue();
        }
        if (isWakeDialogueVisible()) dialogueElapsed += delta;
    }

    private void advanceWakeDialogue() {
        String message = WAKE_DIALOGUE[wakeDialogueIndex];
        int visibleCharacters = Math.min(message.length(),
            (int) (dialogueElapsed * DIALOGUE_CHARACTERS_PER_SECOND));
        if (visibleCharacters < message.length()) {
            dialogueElapsed = message.length() / DIALOGUE_CHARACTERS_PER_SECOND;
        } else {
            wakeDialogueIndex++;
            dialogueElapsed = 0f;
        }
    }

    private void drawWakeDialogue() {
        float panelWidth = Math.min(Main.WORLD_WIDTH * WAKE_PANEL_WIDTH, 1160f);
        float panelHeight = Main.WORLD_HEIGHT * WAKE_PANEL_HEIGHT;
        float panelX = (Main.WORLD_WIDTH - panelWidth) / 2f;
        float panelY = Main.WORLD_HEIGHT * WAKE_PANEL_Y;
        drawWakeDialogueFrame(panelX, panelY, panelWidth, panelHeight);
        drawWakeNameTag(panelX + 40f, panelY + panelHeight - 18f);

        dialogueFont.setColor(0.96f, 0.94f, 0.88f, 1f);
        String message = WAKE_DIALOGUE[wakeDialogueIndex];
        int visibleCharacters = Math.min(message.length(),
            (int) (dialogueElapsed * DIALOGUE_CHARACTERS_PER_SECOND));
        // walang bagong String kada frame: hanggang sa na-type na karakter lang
        dialogueFont.draw(game.batch, message, panelX + 44f, panelY + panelHeight - 58f,
            0, visibleCharacters, 0f, Align.left, false);

        if (visibleCharacters >= message.length()) {
            float bob = (float) Math.sin(playSeconds * 5f) * 3f;
            drawWakeDialogueArrow(panelX + panelWidth - 40f, panelY + 24f + bob);
        }
        dialogueFont.setColor(Color.WHITE);
        game.batch.setColor(Color.WHITE);
    }

    private void drawPhoneCallDialogue() {
        float panelWidth = Math.min(Main.WORLD_WIDTH * WAKE_PANEL_WIDTH, 1160f);
        float panelHeight = Main.WORLD_HEIGHT * WAKE_PANEL_HEIGHT;
        float panelX = (Main.WORLD_WIDTH - panelWidth) / 2f;
        float panelY = Main.WORLD_HEIGHT * WAKE_PANEL_Y;
        float portraitHeight = Math.min(520f, Main.WORLD_HEIGHT * 0.76f);
        float portraitWidth = portraitHeight * mariaSad.getWidth() / mariaSad.getHeight();
        float portraitX = panelX + 28f;
        float portraitY = panelY + panelHeight - 22f;

        String speaker = phoneCallGlitching ? "MARK" : PHONE_CALL_SPEAKERS[phoneCallIndex];
        Texture portrait = phoneCallGlitching ? mariaExtraSad
            : "MARIA".equals(speaker) ? mariaTalking : mariaSad;
        drawMariaPortrait(portrait, portraitX, portraitY, portraitWidth, portraitHeight);
        drawWakeDialogueFrame(panelX, panelY, panelWidth, panelHeight);

        float textX = panelX + 300f;
        float tagY = panelY + panelHeight - 18f;
        drawDialogueNameTag(speaker, textX, tagY);

        String message = phoneCallGlitching ? "Maria?!" : PHONE_CALL_DIALOGUE[phoneCallIndex];
        int visibleCharacters = Math.min(message.length(),
            (int) (dialogueElapsed * DIALOGUE_CHARACTERS_PER_SECOND));
        dialogueFont.setColor(0.96f, 0.94f, 0.88f, 1f);
        dialogueFont.draw(game.batch, message, textX + 4f, panelY + panelHeight - 58f,
            0, visibleCharacters, 0f, Align.left, false);

        if (phoneCallGlitching && phoneGlitchElapsed > 0.45f) {
            dialogueNameFont.setColor(0.85f, 0.16f, 0.2f,
                MathUtils.clamp((phoneGlitchElapsed - 0.45f) * 2f, 0f, 0.85f));
            dialogueNameFont.draw(game.batch, "CALL LOST", textX + 4f, panelY + 30f);
        } else if (!phoneCallGlitching && visibleCharacters >= message.length()) {
            float bob = (float) Math.sin(playSeconds * 5f) * 3f;
            drawWakeDialogueArrow(panelX + panelWidth - 40f, panelY + 24f + bob);
        }
        dialogueFont.setColor(Color.WHITE);
        dialogueNameFont.setColor(Color.WHITE);
        game.batch.setColor(Color.WHITE);
    }

    private void drawMariaPortrait(Texture portrait, float x, float y, float width, float height) {
        if (!phoneCallGlitching) {
            game.batch.draw(portrait, x, y, width, height);
            return;
        }

        float fade = MathUtils.clamp(1f - phoneGlitchElapsed / PHONE_GLITCH_DURATION, 0.15f, 1f);
        float jitter = 8f + 12f * Math.abs((float) Math.sin(phoneGlitchElapsed * 41f));
        game.batch.setColor(1f, 0.12f, 0.2f, 0.35f * fade);
        game.batch.draw(portrait, x - jitter, y, width, height);
        game.batch.setColor(0.15f, 0.82f, 1f, 0.4f * fade);
        game.batch.draw(portrait, x + jitter, y, width, height);
        game.batch.setColor(1f, 1f, 1f, fade);
        game.batch.draw(portrait, x, y, width, height);

        int bands = 20;
        int sourceBandHeight = portrait.getHeight() / bands;
        for (int band = 0; band < bands; band++) {
            if ((band + (int) (phoneGlitchElapsed * 24f)) % 7 == 0) continue;
            int sourceY = band * sourceBandHeight;
            int sourceHeight = band == bands - 1
                ? portrait.getHeight() - sourceY : sourceBandHeight;
            float offset = (float) Math.sin(phoneGlitchElapsed * 53f + band * 2.7f) * jitter;
            float destinationY = y + height * sourceY / portrait.getHeight();
            float destinationHeight = height * sourceHeight / portrait.getHeight();
            game.batch.draw(portrait, x + offset, destinationY, width, destinationHeight,
                0, sourceY, portrait.getWidth(), sourceHeight, false, false);
        }
        game.batch.setColor(Color.WHITE);
    }

    private void drawWakeDialogueFrame(float x, float y, float width, float height) {
        game.batch.setColor(Color.BLACK);
        game.batch.draw(transitionPixel, x, y, width, height);
        drawWakeFrame(x, y, width, height, 1.5f, 0.9f);
        drawWakeFrame(x + 6f, y + 6f, width - 12f, height - 12f, 1f, 0.28f);

        float centerX = x + width / 2f;
        float decorationY = y + height - 7f;
        game.batch.setColor(0.88f, 0.86f, 0.8f, 0.85f);
        game.batch.draw(transitionPixel, centerX - 100f, decorationY, 200f, 1.5f);
        drawWakeDiamond(centerX, decorationY + 0.75f, 8f, 0.9f);
        drawWakeDiamond(x, y, 9f, 0.9f);
        drawWakeDiamond(x + width, y, 9f, 0.9f);
        drawWakeDiamond(x, y + height, 9f, 0.9f);
        drawWakeDiamond(x + width, y + height, 9f, 0.9f);
        game.batch.setColor(Color.WHITE);
    }

    private void drawWakeNameTag(float x, float y) {
        drawDialogueNameTag("MARK", x, y);
    }

    private void drawDialogueNameTag(String speaker, float x, float y) {
        dialogueLayout.setText(dialogueNameFont, speaker);
        float width = Math.max(90f, dialogueLayout.width + 44f);
        float height = 36f;
        game.batch.setColor(0.02f, 0.02f, 0.03f, 0.97f);
        game.batch.draw(transitionPixel, x, y, width, height);
        drawWakeFrame(x, y, width, height, 1.5f, 0.9f);
        drawWakeDiamond(x + 10f, y + height / 2f, 6f, 0.85f);
        drawWakeDiamond(x + width - 10f, y + height / 2f, 6f, 0.85f);
        dialogueNameFont.setColor(0.88f, 0.86f, 0.8f, 1f);
        dialogueNameFont.draw(game.batch, speaker, x, y + height / 2f
            + dialogueNameFont.getCapHeight() / 2f, width, Align.center, false);
        dialogueNameFont.setColor(Color.WHITE);
        game.batch.setColor(Color.WHITE);
    }

    private void drawWakeFrame(float x, float y, float width, float height,
                               float thickness, float alpha) {
        game.batch.setColor(0.78f, 0.76f, 0.72f, alpha);
        game.batch.draw(transitionPixel, x, y, width, thickness);
        game.batch.draw(transitionPixel, x, y + height - thickness, width, thickness);
        game.batch.draw(transitionPixel, x, y, thickness, height);
        game.batch.draw(transitionPixel, x + width - thickness, y, thickness, height);
    }

    private void drawWakeDiamond(float cx, float cy, float size, float alpha) {
        game.batch.setColor(0.88f, 0.86f, 0.8f, alpha);
        game.batch.draw(transitionPixelRegion, cx - size / 2f, cy - size / 2f,
            size / 2f, size / 2f, size, size, 1f, 1f, 45f);
    }

    private void drawWakeDialogueArrow(float x, float y) {
        game.batch.setColor(0.88f, 0.86f, 0.8f, 0.9f);
        for (int i = 0; i < 5; i++) {
            game.batch.draw(transitionPixel, x + i, y + (4 - i) * 2f, 10 - 2 * i, 2f);
        }
    }

    private void drawKitchenPhone() {
        boolean ringing = kitchenTime >= PHONE_RING_DELAY && !phoneAnswered;
        if (!ringing && !phoneAnswered) return;

        float phoneX = Main.WORLD_WIDTH - PHONE_SIZE - 24f;
        float phoneY = 24f;
        TextureRegion frame = phoneRingingAnimation.getKeyFrame(phoneRingTime, true);
        if (phoneAnswered) frame = phoneRingingAnimation.getKeyFrame(0f);
        game.batch.draw(frame, phoneX, phoneY, PHONE_SIZE, PHONE_SIZE);

        if (ringing) {
            promptFont.getData().setScale(0.8f);
            promptLayout.setText(promptFont, PHONE_RING_TEXT);
            promptFont.draw(game.batch, PHONE_RING_TEXT,
                phoneX + (PHONE_SIZE - promptLayout.width) / 2f, phoneY + PHONE_SIZE + 30f);
            promptFont.getData().setScale(0.55f);
            promptLayout.setText(promptFont, PHONE_ANSWER_PROMPT);
            promptFont.draw(game.batch, PHONE_ANSWER_PROMPT,
                phoneX + (PHONE_SIZE - promptLayout.width) / 2f, phoneY + PHONE_SIZE + 12f);
        }
        promptFont.getData().setScale(1.6f);
    }

    private boolean tryAnswerPhone() {
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return false;

        phoneClickPosition.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(phoneClickPosition);
        float phoneX = Main.WORLD_WIDTH - PHONE_SIZE - 24f;
        float phoneY = 24f;
        Rectangle phoneBounds = new Rectangle(phoneX + PHONE_SIZE * 0.1f,
            phoneY + PHONE_SIZE * 0.16f, PHONE_SIZE * 0.8f, PHONE_SIZE * 0.72f);
        if (!phoneBounds.contains(phoneClickPosition)) return false;

        phoneAnswered = true;
        phoneCallActive = true;
        phoneCallIndex = 0;
        dialogueElapsed = 0f;
        moving = false;
        return true;
    }

    private void updatePhoneCall(float delta) {
        if (phoneCallGlitching) {
            phoneGlitchElapsed += delta;
            if (phoneGlitchElapsed >= PHONE_GLITCH_DURATION) transitionToHallway();
            return;
        }

        String message = PHONE_CALL_DIALOGUE[phoneCallIndex];
        if (isDialogueAdvancePressed()) {
            int visibleCharacters = Math.min(message.length(),
                (int) (dialogueElapsed * DIALOGUE_CHARACTERS_PER_SECOND));
            if (visibleCharacters < message.length()) {
                dialogueElapsed = message.length() / DIALOGUE_CHARACTERS_PER_SECOND;
            } else {
                phoneCallIndex++;
                dialogueElapsed = 0f;
                if (phoneCallIndex >= PHONE_CALL_DIALOGUE.length) {
                    phoneCallGlitching = true;
                    phoneGlitchElapsed = 0f;
                }
            }
        }
        if (!phoneCallGlitching) dialogueElapsed += delta;
    }

    private boolean isDialogueAdvancePressed() {
        return Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
            || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
            || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
    }

    private void transitionToHallway() {
        if (battleTransitionStarted) return;
        HallwayScreen hallway = new HallwayScreen(game, saveSlot, playSeconds, battleScreen);
        battleScreen = null;
        battleResourcesTransferred = true;
        battleTransitionStarted = true;
        game.transitionToImmediately(hallway);
    }

    private void handleInput(float delta) {
        float oldX = playerX;
        float oldY = playerY;
        movement.setZero();
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) {
            movement.x -= 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) {
            movement.x += 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)) {
            movement.y += 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S)) {
            movement.y -= 1f;
        }

        if (!movement.isZero()) {
            movement.nor();
            float playerWidth = getPlayerWidth();
            float playerHeight = getPlayerHeight();
            float nextX = MathUtils.clamp(playerX + movement.x * PLAYER_SPEED * delta,
                roomX + playerWidth / 2f, roomX + roomWidth - playerWidth / 2f);
            if (!collidesAt(nextX, playerY)) playerX = nextX;
            float nextY = MathUtils.clamp(playerY + movement.y * PLAYER_SPEED * delta,
                roomY + 8f, roomY + roomHeight - playerHeight);
            if (!collidesAt(playerX, nextY)) playerY = nextY;
            if (Math.abs(movement.x) > Math.abs(movement.y)) {
                facing = movement.x < 0f ? "left" : "right";
            } else {
                facing = movement.y > 0f ? "back" : "front";
            }
        }

        moving = !MathUtils.isEqual(oldX, playerX, 0.01f)
            || !MathUtils.isEqual(oldY, playerY, 0.01f);
    }

    private void updateRoomBounds() {
        Texture frame = (inKitchen ? kitchenFrames : bedroomFrames)[0];
        roomScale = Math.min(Main.WORLD_WIDTH / frame.getWidth(),
            Main.WORLD_HEIGHT / frame.getHeight()) * ROOM_SCALE;
        roomWidth = frame.getWidth() * roomScale;
        roomHeight = frame.getHeight() * roomScale;
        roomX = (Main.WORLD_WIDTH - roomWidth) / 2f;
        roomY = (Main.WORLD_HEIGHT - roomHeight) / 2f;
        roomObstacles.clear();
        float[][] bounds = inKitchen ? KITCHEN_OBSTACLES : BEDROOM_OBSTACLES;
        for (float[] obstacle : bounds) {
            float x = roomX + obstacle[0] * roomScale;
            float y = roomY + (frame.getHeight() - obstacle[1] - obstacle[3]) * roomScale;
            roomObstacles.add(new Rectangle(x, y, obstacle[2] * roomScale,
                obstacle[3] * roomScale));
        }
    }

    private void placePlayerAtRoomStart() {
        if (inKitchen) {
            Texture frame = kitchenFrames[0];
            playerX = roomX + 185f * roomScale;
            playerY = roomY + (frame.getHeight() - 280f) * roomScale;
        } else if (startBesideBed) {
            Texture frame = bedroomFrames[0];
            playerX = roomX + 219f * roomScale;
            playerY = roomY + (frame.getHeight() - 338f) * roomScale;
        } else {
            playerX = roomX + roomWidth * 0.5f;
            playerY = roomY + roomHeight * 0.27f;
        }
        facing = "front";
        currentAnimation = "";
        currentPlayerAnimation = null;
        moving = false;
    }

    private boolean isAtKitchenHallway() {
        float mapX = (playerX - roomX) / roomScale;
        float mapY = kitchenFrames[0].getHeight() - (playerY - roomY) / roomScale;
        return mapX >= 125f && mapX <= 270f && mapY <= 245f;
    }

    private void placePlayerNearBedroomExit() {
        playerX = roomX + roomWidth * 0.22f;
        playerY = roomY + roomHeight * 0.10f;
        facing = "left";
        currentAnimation = "";
        currentPlayerAnimation = null;
        moving = false;
    }

    private boolean collidesAt(float x, float y) {
        float halfWidth = getPlayerWidth() * 0.2f;
        float depth = getPlayerHeight() * 0.18f;
        float left = x - halfWidth;
        float right = x + halfWidth;
        float bottom = y + 3f;
        float top = y + depth;
        for (Rectangle obstacle : roomObstacles) {
            if (left < obstacle.x + obstacle.width && right > obstacle.x
                && bottom < obstacle.y + obstacle.height && top > obstacle.y) {
                return true;
            }
        }
        return false;
    }

    private float getPlayerWidth() {
        return inKitchen ? PLAYER_WIDTH * KITCHEN_PLAYER_SCALE : BEDROOM_PLAYER_WIDTH;
    }

    private float getPlayerHeight() {
        return inKitchen ? PLAYER_HEIGHT * KITCHEN_PLAYER_SCALE : BEDROOM_PLAYER_HEIGHT;
    }

    private void beginRoomTransition(boolean toKitchen) {
        transitionToKitchen = toKitchen;
        transitioning = true;
        transitionTime = 0f;
    }

    private void prepareAustineBattle() {
        if (battleScreen == null) {
            battleScreen = new BossBattleScreen(game, saveSlot, "FOOL", playSeconds);
        }
    }

    private void saveProgress() {
        if (saveSlot < 0) return;
        String chapter = inKitchen ? "KITCHEN" : "BEDROOM";
        String title = inKitchen ? "The Kitchen" : "The Bedroom";
        GameSaveSlots.updateProgress(saveSlot, chapter, title, playSeconds);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        updateRoomBounds();
    }

    @Override
    public void hide() {
        saveProgress();
        if (roomMusic != null) roomMusic.stop();
        roomMusicPausedForLifecycle = false;
    }

    @Override
    public void pause() {
        roomMusicPausedForLifecycle = roomMusic != null && roomMusic.isPlaying();
        if (roomMusicPausedForLifecycle) roomMusic.pause();
    }

    @Override
    public void resume() {
        if (roomMusicPausedForLifecycle && roomMusic != null) roomMusic.play();
        roomMusicPausedForLifecycle = false;
    }

    @Override
    public void dispose() {
        for (Texture frame : bedroomFrames) frame.dispose();
        for (Texture frame : kitchenFrames) frame.dispose();
        mariaSad.dispose();
        mariaTalking.dispose();
        mariaExtraSad.dispose();
        phoneRingingTexture.dispose();
        for (Texture texture : playerTextures) texture.dispose();
        if (battleScreen != null) battleScreen.dispose();
        if (roomMusic != null) roomMusic.dispose();
        promptFont.dispose();
        dialogueFont.dispose();
        dialogueNameFont.dispose();
        playerShadow.dispose();
        transitionPixel.dispose();
        if (!battleResourcesTransferred) BossBattleScreen.releasePreload();
    }
}
