package com.java.KALAPASTANGAN;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.java.KALAPASTANGAN.battle.AustineBossBattle;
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
    // sandali munang hintayin bago simulan ang load ng laban, para tapos na ang fade
    private static final float AUSTINE_LOAD_DELAY = 0.6f;
    private static final float PHONE_RING_DELAY = 20f;
    private static final float PHONE_SIZE = 220f;
    private static final String PHONE_ANSWERED_TEXT = "ANSWERED";
    private static final String KITCHEN_PROMPT = "PRESS SPACE TO START AUSTINE";
    private static final String PHONE_PROMPT = "CLICK TO ANSWER";
    private static final String PHONE_SPRITESHEET_PATH = "PhoneRinging/ringing-phone-strip.png";
    private static final String TYPEWRITER_FONT_PATH = "Fonts/Type Machine.ttf";
    private static final String[] WAKE_DIALOGUE = {
        "Ugh... what a nightmare.",
        "Huh? That's my alarm?",
        "Shit, I'm gonna be late!",
        "I should grab something to eat..."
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
    private final Texture phoneRingingTexture;
    private final Animation<TextureRegion> phoneRingingAnimation;
    private final BitmapFont promptFont = new BitmapFont();
    private final GlyphLayout promptLayout = new GlyphLayout();
    private final BitmapFont dialogueFont;
    private final GlyphLayout dialogueLayout = new GlyphLayout();
    private final Map<String, Animation<TextureRegion>> playerAnimations = new HashMap<>();
    private final List<Texture> playerTextures = new ArrayList<>();
    private final List<Rectangle> roomObstacles = new ArrayList<>();
    private final Vector2 movement = new Vector2();
    private final Vector2 phoneClickPosition = new Vector2();
    private final Texture playerShadow;
    private final Texture transitionPixel;
    private AustineBossBattle austineBattle;

    private float playerX;
    private float playerY;
    private float animationTime;
    private float roomAnimationTime;
    private float playSeconds;
    private float saveTimer;
    private float kitchenTime;
    private float phoneRingTime;
    private float dialogueElapsed;
    private float transitionTime;
    private float roomLoadedTime;
    private float roomX;
    private float roomY;
    private float roomWidth;
    private float roomHeight;
    private float roomScale;
    private String facing = "front";
    private String currentAnimation = "";
    private boolean inKitchen;
    private boolean transitionToKitchen;
    private boolean transitioning;
    private boolean transitionSwitched;
    private boolean battleTransitionStarted;
    private boolean moving;
    private boolean phoneAnswered;
    private int wakeDialogueIndex = -1;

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
        promptFont.getData().setScale(1.6f);
        promptLayout.setText(promptFont, KITCHEN_PROMPT);
        loadRoomFrames("bedroom", bedroomFrames);
        loadRoomFrames("kitchen", kitchenFrames);
        loadPlayerAnimations();
        phoneRingingTexture = new Texture(Gdx.files.internal(PHONE_SPRITESHEET_PATH));
        phoneRingingTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        TextureRegion[] phoneFrames = TextureRegion.split(phoneRingingTexture, 256, 256)[0];
        phoneRingingAnimation = new Animation<>(0.08f, phoneFrames);
        phoneRingingAnimation.setPlayMode(Animation.PlayMode.LOOP);

        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        transitionPixel = new Texture(pixel);
        pixel.dispose();

        inKitchen = startInKitchen;
        playerShadow = createPlayerShadow();
        updateRoomBounds();
        placePlayerAtRoomStart();
        if (this.startBesideBed) wakeDialogueIndex = 0;
    }

    private BitmapFont loadTypewriterFont() {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
            Gdx.files.internal(TYPEWRITER_FONT_PATH));
        try {
            FreeTypeFontGenerator.FreeTypeFontParameter parameter =
                new FreeTypeFontGenerator.FreeTypeFontParameter();
            parameter.size = 28;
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

    private void loadRoomFrames(String room, Texture[] frames) {
        for (int i = 0; i < frames.length; i++) {
            String path = String.format(Locale.ROOT, "GamePlace/%s_%02d.png", room, i);
            frames[i] = new Texture(Gdx.files.internal(path));
            frames[i].setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
    }

    private void loadPlayerAnimations() {
        loadPlayerAnimation("back_idle", 8, 0.16f);
        loadPlayerAnimation("back_walk", 8, 0.1f);
        loadPlayerAnimation("front_idle", 8, 0.16f);
        loadPlayerAnimation("front_walk", 8, 0.1f);
        loadPlayerAnimation("left_idle", 5, 0.16f);
        loadPlayerAnimation("left_walk", 8, 0.1f);
        loadPlayerAnimation("right_idle", 5, 0.16f);
        loadPlayerAnimation("right_walk", 8, 0.1f);
    }

    private void loadPlayerAnimation(String name, int frameCount, float frameDuration) {
        String path = "CharacterSprites/transparent/sheet_" + name + ".png";
        Texture texture = new Texture(Gdx.files.internal(path));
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
            animationTime = 0f;
        }
        Animation<TextureRegion> animation = playerAnimations.get(currentAnimation);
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

        if (inKitchen) {
            promptFont.setColor(Color.WHITE);
            promptFont.draw(game.batch, KITCHEN_PROMPT,
                (Main.WORLD_WIDTH - promptLayout.width) / 2f, 46f);
            drawKitchenPhone();
        }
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
                roomLoadedTime = 0f;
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

        // paisa-isang texture kada frame ang laban, kaya hindi na humihinto ang kusina
        roomLoadedTime += delta;
        if (inKitchen && austineBattle == null && roomLoadedTime >= AUSTINE_LOAD_DELAY
            && AustineBossBattle.preloadStep()) {
            prepareAustineBattle();
        }

        updateWakeDialogue(delta);

        if (inKitchen) {
            kitchenTime += delta;
            if (kitchenTime >= PHONE_RING_DELAY && !phoneAnswered) {
                phoneRingTime += delta;
                if (tryAnswerPhone()) return;
            }
        }

        if (inKitchen && !battleTransitionStarted
            && Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            battleTransitionStarted = true;
            prepareAustineBattle();
            austineBattle.setSavedPlaySeconds(playSeconds);
            AustineBossBattle nextBattle = austineBattle;
            austineBattle = null;
            game.transitionToImmediately(nextBattle);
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
        float panelWidth = Math.min(Main.WORLD_WIDTH - 64f, roomWidth + 180f);
        float panelX = roomX + (roomWidth - panelWidth) / 2f;
        float panelY = Math.max(24f, roomY - 18f);
        float panelHeight = 150f;
        float border = 4f;

        game.batch.setColor(Color.WHITE);
        game.batch.draw(transitionPixel, panelX, panelY, panelWidth, panelHeight);
        game.batch.setColor(0.12f, 0.10f, 0.14f, 1f);
        game.batch.draw(transitionPixel, panelX + border, panelY + border,
            panelWidth - border * 2f, panelHeight - border * 2f);
        game.batch.setColor(0.035f, 0.035f, 0.055f, 0.97f);
        game.batch.draw(transitionPixel, panelX + border * 2f, panelY + border * 2f,
            panelWidth - border * 4f, panelHeight - border * 4f);
        game.batch.setColor(Color.WHITE);

        dialogueFont.getData().setScale(roomScale);
        dialogueFont.setColor(0.96f, 0.94f, 0.88f, 1f);
        String message = WAKE_DIALOGUE[wakeDialogueIndex];
        int visibleCharacters = Math.min(message.length(),
            (int) (dialogueElapsed * DIALOGUE_CHARACTERS_PER_SECOND));
        dialogueFont.draw(game.batch, message.substring(0, visibleCharacters),
            panelX + 24f, panelY + panelHeight - 42f);

        String prompt = "SPACE / ENTER / CLICK";
        dialogueFont.getData().setScale(0.5f * roomScale);
        dialogueLayout.setText(dialogueFont, prompt);
        dialogueFont.draw(game.batch, prompt,
            panelX + panelWidth - dialogueLayout.width - 20f,
            panelY + 22f);
        dialogueFont.setColor(Color.WHITE);
        dialogueFont.getData().setScale(1f);
        game.batch.setColor(Color.WHITE);
    }

    private void drawKitchenPhone() {
        boolean ringing = kitchenTime >= PHONE_RING_DELAY && !phoneAnswered;
        if (!ringing && !phoneAnswered) return;

        float phoneX = Main.WORLD_WIDTH - PHONE_SIZE - 24f;
        float phoneY = 24f;
        TextureRegion frame = phoneRingingAnimation.getKeyFrame(phoneRingTime, true);
        if (phoneAnswered) frame = phoneRingingAnimation.getKeyFrame(0f);
        game.batch.draw(frame, phoneX, phoneY, PHONE_SIZE, PHONE_SIZE);

        String label = ringing ? PHONE_PROMPT : PHONE_ANSWERED_TEXT;
        promptFont.getData().setScale(0.8f);
        promptLayout.setText(promptFont, label);
        promptFont.draw(game.batch, label,
            phoneX + (PHONE_SIZE - promptLayout.width) / 2f, phoneY + PHONE_SIZE + 12f);
        promptFont.getData().setScale(1.6f);
        promptLayout.setText(promptFont, KITCHEN_PROMPT);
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
        return true;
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
        if (austineBattle == null) {
            austineBattle = new AustineBossBattle(game, saveSlot, "FOOL", playSeconds);
        }
    }

    private void saveProgress() {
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
    }

    @Override
    public void dispose() {
        for (Texture frame : bedroomFrames) frame.dispose();
        for (Texture frame : kitchenFrames) frame.dispose();
        phoneRingingTexture.dispose();
        for (Texture texture : playerTextures) texture.dispose();
        if (austineBattle != null) austineBattle.dispose();
        promptFont.dispose();
        dialogueFont.dispose();
        playerShadow.dispose();
        transitionPixel.dispose();
        AustineBossBattle.releasePreload();
    }
}
