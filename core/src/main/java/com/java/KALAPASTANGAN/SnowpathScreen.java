package com.java.KALAPASTANGAN;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.java.KALAPASTANGAN.battle.BossBattleScreen;
import com.java.KALAPASTANGAN.ui.MenuScreen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class SnowpathScreen extends ScreenAdapter {
    private static final float TILE_WIDTH = 160f;
    private static final float VIEW_WIDTH = 320f;
    private static final float VIEW_HEIGHT = 180f;
    private static final int REPEATING_TILES = 10;
    private static final float MAP_WIDTH = TILE_WIDTH * REPEATING_TILES;
    private static final float PLAYER_HEIGHT = 34f;
    private static final float PLAYER_SPEED = 78f;
    private static final float PLAYER_MIN_X = 10f;
    private static final float PLAYER_MIN_Y = 76f;
    private static final float PLAYER_MAX_Y = 104f;
    private static final float FIGURE_X = MAP_WIDTH - 130f;
    private static final float FIGURE_Y = 88f;
    private static final float FIGURE_STOP_GAP = 32f;
    private static final float ENCOUNTER_DISTANCE = 52f;
    private static final int SNOW_COUNT = 130;
    private static final float SNOW_CANVAS_WIDTH = 480f;
    private static final String HALLWAY_ASSET_PATH = "hallway_pack/assets/hallway/";
    private static final String SNOWPATH_MUSIC_PATH = "Audio/Music/Luna_Snow.mp3";
    private static final String[] PLAYER_ANIMATIONS = {
        "back_idle", "back_walk", "front_idle", "front_walk",
        "left_idle", "left_walk", "right_idle", "right_walk"
    };

    private final Main game;
    private final int saveSlot;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);
    private final Texture tileBack;
    private final Texture tileFront;
    private final Texture figure;
    private final Texture figureShadow;
    private final Texture snowPixel;
    private final Music snowpathMusic;
    private final List<Texture> playerTextures = new ArrayList<>();
    private final Map<String, Animation<TextureRegion>> playerAnimations = new HashMap<>();
    private final Vector2 movement = new Vector2();
    private final Vector2 pointer = new Vector2();
    private final float[] snowX = new float[SNOW_COUNT];
    private final float[] snowY = new float[SNOW_COUNT];
    private final float[] snowSpeed = new float[SNOW_COUNT];
    private final float[] snowDrift = new float[SNOW_COUNT];
    private final float[] snowPhase = new float[SNOW_COUNT];
    private final int[] snowFrequency = new int[SNOW_COUNT];
    private final int[] snowSize = new int[SNOW_COUNT];
    private final boolean[] snowBlue = new boolean[SNOW_COUNT];

    private BossBattleScreen lunaScreen;
    private float playerX = 30f;
    private float playerY = 92f;
    private float playSeconds;
    private float saveTimer;
    private float time;
    private String facing = "right";
    private boolean moving;
    private boolean encountered;
    private boolean lunaHandedOff;
    private boolean skipFirstPreloadFrame = true;
    private boolean musicPausedForLifecycle;

    public SnowpathScreen(Main game, int saveSlot, float playSeconds) {
        this.game = game;
        this.saveSlot = saveSlot;
        this.playSeconds = playSeconds;
        tileBack = loadTexture("tile_back_160x180_TINTED.png");
        tileFront = loadTexture("tile_front_160x180_TINTED.png");
        figure = loadHallwayTexture("figure.png");
        figureShadow = loadHallwayTexture("shadow.png");
        snowpathMusic = Gdx.audio.newMusic(Gdx.files.internal(SNOWPATH_MUSIC_PATH));
        snowpathMusic.setLooping(true);
        loadPlayerAnimations();
        snowPixel = createSnowPixel();
        initializeSnow();
    }

    @Override
    public void show() {
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        snowpathMusic.setVolume(GameSettings.musicVolume());
        snowpathMusic.play();
    }

    @Override
    public void render(float delta) {
        float frameDelta = Math.min(delta, 0.05f);
        update(frameDelta);

        ScreenUtils.clear(0f, 0f, 0f, 1f);
        viewport.apply();
        float cameraX = MathUtils.clamp(playerX, VIEW_WIDTH / 2f, MAP_WIDTH - VIEW_WIDTH / 2f);
        camera.position.set(MathUtils.round(cameraX), VIEW_HEIGHT / 2f, 0f);
        camera.update();
        game.batch.setProjectionMatrix(camera.combined);

        float viewLeft = camera.position.x - VIEW_WIDTH / 2f;
        int firstTile = Math.max(0, MathUtils.floor(viewLeft / TILE_WIDTH));
        int lastTile = Math.min(REPEATING_TILES - 1,
            MathUtils.floor((viewLeft + VIEW_WIDTH) / TILE_WIDTH));

        game.batch.setColor(Color.WHITE);
        game.batch.begin();
        for (int tile = firstTile; tile <= lastTile; tile++) {
            game.batch.draw(tileBack, tile * TILE_WIDTH, 0f);
        }
        drawFigure();
        drawPlayer();
        for (int tile = firstTile; tile <= lastTile; tile++) {
            game.batch.draw(tileFront, tile * TILE_WIDTH, 0f);
        }
        drawSnow(viewLeft);
        game.batch.setColor(Color.WHITE);
        game.batch.end();
    }

    private void update(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.transitionTo(new MenuScreen(game));
            return;
        }

        time += delta;
        playSeconds += delta;
        snowpathMusic.setVolume(GameSettings.musicVolume());
        saveTimer += delta;
        if (saveTimer >= 10f) {
            saveProgress();
            saveTimer %= 10f;
        }

        if (skipFirstPreloadFrame) {
            skipFirstPreloadFrame = false;
        } else if (lunaScreen == null && BossBattleScreen.preloadStep()) {
            lunaScreen = new BossBattleScreen(game, saveSlot, "LUNA", playSeconds);
        }

        if (encountered) {
            moving = false;
            startLunaChapterWhenReady();
            return;
        }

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
        if (Gdx.input.isTouched()) {
            pointer.set(Gdx.input.getX(), Gdx.input.getY());
            viewport.unproject(pointer);
            if (Math.abs(pointer.x - playerX) > 6f) {
                movement.x = Math.signum(pointer.x - playerX);
            }
            if (Math.abs(pointer.y - playerY) > 6f) {
                movement.y = Math.signum(pointer.y - playerY);
            }
        }
        if (!movement.isZero()) {
            movement.nor();
            float maxPlayerX = FIGURE_X - FIGURE_STOP_GAP;
            playerX = MathUtils.clamp(playerX + movement.x * PLAYER_SPEED * delta,
                PLAYER_MIN_X, maxPlayerX);
            playerY = MathUtils.clamp(playerY + movement.y * PLAYER_SPEED * delta,
                PLAYER_MIN_Y, PLAYER_MAX_Y);
            if (Math.abs(movement.x) > Math.abs(movement.y)) {
                facing = movement.x < 0f ? "left" : "right";
            } else {
                facing = movement.y > 0f ? "back" : "front";
            }
        }
        moving = !MathUtils.isEqual(oldX, playerX, 0.01f)
            || !MathUtils.isEqual(oldY, playerY, 0.01f);
        if (FIGURE_X - playerX <= ENCOUNTER_DISTANCE) encountered = true;
    }

    private void startLunaChapterWhenReady() {
        if (lunaScreen == null) return;
        lunaScreen.setSavedPlaySeconds(playSeconds);
        if (saveSlot >= 0) {
            GameSaveSlots.updateProgress(saveSlot, "LUNA",
                "Chapter 2 - The Girl at the Door", playSeconds);
        }
        BossBattleScreen nextScreen = lunaScreen;
        lunaScreen = null;
        lunaHandedOff = true;
        game.transitionTo(nextScreen);
    }

    private void drawFigure() {
        float width = getPlayerSpriteWidth();
        game.batch.draw(figureShadow, FIGURE_X - figureShadow.getWidth() / 2f,
            FIGURE_Y - 2f);
        game.batch.draw(figure, FIGURE_X - width / 2f, FIGURE_Y, width, PLAYER_HEIGHT);
    }

    private void drawPlayer() {
        String animationName = facing + (moving ? "_walk" : "_idle");
        Animation<TextureRegion> animation = playerAnimations.get(animationName);
        TextureRegion frame = animation.getKeyFrame(time, true);
        float height = PLAYER_HEIGHT;
        float width = height * frame.getRegionWidth() / frame.getRegionHeight();
        float bottomMargin = height * (18f / 348f);
        game.batch.draw(frame, MathUtils.round(playerX) - width / 2f,
            MathUtils.round(playerY) - bottomMargin, width, height);
    }

    private float getPlayerSpriteWidth() {
        TextureRegion frame = playerAnimations.get("front_idle").getKeyFrame(0f);
        return PLAYER_HEIGHT * frame.getRegionWidth() / frame.getRegionHeight();
    }

    private void drawSnow(float viewLeft) {
        float snowOffsetX = viewLeft - (SNOW_CANVAS_WIDTH - VIEW_WIDTH) / 2f;
        for (int i = 0; i < SNOW_COUNT; i++) {
            float x = snowX[i] + snowDrift[i]
                * (float) Math.sin(MathUtils.PI2 * snowFrequency[i] * time / 4f + snowPhase[i]);
            float y = wrap(snowY[i] + snowSpeed[i] * time, VIEW_HEIGHT);
            float size = snowSize[i];
            float r = snowBlue[i] ? 0.78f : 1f;
            float g = snowBlue[i] ? 0.87f : 1f;
            game.batch.setColor(r, g, 1f, 0.92f);
            game.batch.draw(snowPixel, snowOffsetX + x, VIEW_HEIGHT - y - size, size, size);
        }
    }

    private void initializeSnow() {
        Random random = new Random(99L);
        for (int i = 0; i < SNOW_COUNT; i++) {
            snowX[i] = random.nextFloat() * SNOW_CANVAS_WIDTH;
            snowY[i] = random.nextFloat() * VIEW_HEIGHT;
            snowSpeed[i] = random.nextFloat() < 0.35f ? 90f : 45f;
            snowDrift[i] = 2f + random.nextFloat() * 5f;
            snowPhase[i] = random.nextFloat() * MathUtils.PI2;
            snowFrequency[i] = random.nextBoolean() ? 1 : 2;
            snowSize[i] = snowSpeed[i] > 45f ? 2 : 1;
            snowBlue[i] = random.nextFloat() >= 0.8f;
        }
    }

    private void loadPlayerAnimations() {
        for (String name : PLAYER_ANIMATIONS) {
            boolean sideIdle = name.equals("left_idle") || name.equals("right_idle");
            int frameCount = sideIdle ? 5 : 8;
            float frameDuration = name.endsWith("_walk") ? 0.1f : 0.16f;
            String path = "CharacterSprites/transparent/sheet_" + name + ".png";
            Texture texture = new Texture(Gdx.files.internal(path));
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
            playerTextures.add(texture);
            int frameWidth = texture.getWidth() / frameCount;
            TextureRegion[] frames = TextureRegion.split(texture,
                frameWidth, texture.getHeight())[0];
            playerAnimations.put(name, new Animation<>(frameDuration, frames));
        }
    }

    private Texture loadTexture(String name) {
        Texture texture = new Texture(Gdx.files.internal("SnowPath/" + name));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        return texture;
    }

    private Texture loadHallwayTexture(String name) {
        Texture texture = new Texture(Gdx.files.internal(HALLWAY_ASSET_PATH + name));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        return texture;
    }

    private Texture createSnowPixel() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private float wrap(float value, float limit) {
        float wrapped = value % limit;
        return wrapped < 0f ? wrapped + limit : wrapped;
    }

    private void saveProgress() {
        if (saveSlot >= 0 && !lunaHandedOff) {
            GameSaveSlots.updateProgress(saveSlot, "SNOWPATH", "The Snowpath", playSeconds);
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, false);
    }

    @Override
    public void hide() {
        snowpathMusic.stop();
        musicPausedForLifecycle = false;
        saveProgress();
    }

    @Override
    public void pause() {
        musicPausedForLifecycle = snowpathMusic.isPlaying();
        if (musicPausedForLifecycle) snowpathMusic.pause();
    }

    @Override
    public void resume() {
        if (musicPausedForLifecycle) {
            snowpathMusic.setVolume(GameSettings.musicVolume());
            snowpathMusic.play();
        }
        musicPausedForLifecycle = false;
    }

    @Override
    public void dispose() {
        saveProgress();
        snowpathMusic.dispose();
        tileBack.dispose();
        tileFront.dispose();
        figure.dispose();
        figureShadow.dispose();
        for (Texture texture : playerTextures) texture.dispose();
        snowPixel.dispose();
        if (lunaScreen != null) {
            lunaScreen.dispose();
        } else if (!lunaHandedOff) {
            BossBattleScreen.releasePreload();
        }
    }
}
