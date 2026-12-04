package com.java.KALAPASTANGAN;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.OrthographicCamera;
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

public final class HallwayScreen extends ScreenAdapter {
    private static final float TILE_WIDTH = 180f;
    private static final float VIEW_WIDTH = 162f;
    private static final float VIEW_HEIGHT = 288f;
    private static final float TILE_HEIGHT = 320f;
    private static final int REPEATING_TILES = 10;
    private static final float PLAYER_HEIGHT = 34f;
    private static final float PLAYER_SPEED = 55f;
    private static final float FLOOR_MIN_X = 42f;
    private static final float FLOOR_MAX_X = 138f;
    private static final float FIGURE_FROM_TOP = 145f;
    private static final float STOP_GAP = 10f;
    private static final float ENCOUNTER_DISTANCE = 40f;
    private static final String HALLWAY_ASSET_PATH = "hallway_pack/assets/hallway/";
    private static final String HALLWAY_MUSIC_PATH = "Audio/Music/Basilyo_Hall.mp3";
    private static final String[] PLAYER_ANIMATIONS = {
        "back_idle", "back_walk", "front_idle", "front_walk",
        "left_idle", "left_walk", "right_idle", "right_walk"
    };

    private final Main game;
    private final int saveSlot;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);
    private final Texture[] hallwayTiles = new Texture[3];
    private final Texture[] endCaps = new Texture[3];
    private final Texture figure;
    private final Texture shadow;
    private final Music hallwayMusic;
    private final List<Texture> playerTextures = new ArrayList<>();
    private final Map<String, Animation<TextureRegion>> playerAnimations = new HashMap<>();
    private final Vector2 movement = new Vector2();
    private final Vector2 pointer = new Vector2();

    private BossBattleScreen battleScreen;
    private float playerX = TILE_WIDTH / 2f;
    private float playerY = 12f;
    private float figureY;
    private float playSeconds;
    private float animationTime;
    private float flickerTimer;
    private float nextFlicker = 0.6f;
    private int flickerFrame;
    private String facing = "front";
    private boolean moving;
    private boolean encountered;
    private boolean battleHandedOff;
    private boolean musicPausedForLifecycle;

    public HallwayScreen(Main game, int saveSlot, float playSeconds,
        BossBattleScreen battleScreen) {
        this.game = game;
        this.saveSlot = saveSlot;
        this.playSeconds = playSeconds;
        this.battleScreen = battleScreen;

        String[] hallwayFiles = {
            "hallway.png", "hallway_flicker1.png", "hallway_flicker2.png"
        };
        String[] endCapFiles = {
            "end_cap.png", "end_cap_flicker1.png", "end_cap_flicker2.png"
        };
        for (int i = 0; i < hallwayTiles.length; i++) {
            hallwayTiles[i] = loadTexture(hallwayFiles[i]);
            endCaps[i] = loadTexture(endCapFiles[i]);
        }
        figure = loadTexture("figure.png");
        shadow = loadTexture("shadow.png");
        hallwayMusic = Gdx.audio.newMusic(Gdx.files.internal(HALLWAY_MUSIC_PATH));
        hallwayMusic.setLooping(true);
        loadPlayerAnimations();
        figureY = REPEATING_TILES * TILE_HEIGHT + TILE_HEIGHT - FIGURE_FROM_TOP
            - PLAYER_HEIGHT;
    }

    @Override
    public void show() {
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        hallwayMusic.setVolume(GameSettings.musicVolume());
        hallwayMusic.play();
    }

    @Override
    public void render(float delta) {
        float frameDelta = Math.min(delta, 0.05f);
        update(frameDelta);

        ScreenUtils.clear(0f, 0f, 0f, 1f);
        viewport.apply();
        float totalHeight = (REPEATING_TILES + 1) * TILE_HEIGHT;
        float cameraY = MathUtils.clamp(playerY + 50f, VIEW_HEIGHT / 2f,
            totalHeight - VIEW_HEIGHT / 2f);
        camera.position.set(TILE_WIDTH / 2f, MathUtils.round(cameraY), 0f);
        camera.update();
        game.batch.setProjectionMatrix(camera.combined);

        float viewBottom = camera.position.y - VIEW_HEIGHT / 2f;
        int firstTile = Math.max(0, MathUtils.floor(viewBottom / TILE_HEIGHT));
        int lastTile = Math.min(REPEATING_TILES,
            MathUtils.floor((viewBottom + VIEW_HEIGHT) / TILE_HEIGHT));

        game.batch.begin();
        for (int tile = firstTile; tile <= lastTile; tile++) {
            Texture texture = tile < REPEATING_TILES
                ? hallwayTiles[flickerFrame] : endCaps[flickerFrame];
            game.batch.draw(texture, 0f, tile * TILE_HEIGHT);
        }
        drawFigure();
        game.batch.draw(shadow, MathUtils.round(playerX) - shadow.getWidth() / 2f,
            MathUtils.round(playerY) - 2f);
        drawPlayer();
        game.batch.end();
    }

    private void update(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.transitionTo(new MenuScreen(game));
            return;
        }

        playSeconds += delta;
        animationTime += delta;
        hallwayMusic.setVolume(GameSettings.musicVolume());
        updateFlicker(delta);
        if (battleScreen == null && BossBattleScreen.preloadStep()) {
            battleScreen = new BossBattleScreen(game, saveSlot, "FOOL", playSeconds);
        }
        if (encountered) {
            moving = false;
            startAustineChapterWhenReady();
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
            if (Math.abs(pointer.y - (playerY + PLAYER_HEIGHT / 2f)) > 6f) {
                movement.y = Math.signum(pointer.y - (playerY + PLAYER_HEIGHT / 2f));
            }
        }
        if (!movement.isZero()) {
            movement.nor();
            playerX = MathUtils.clamp(playerX + movement.x * PLAYER_SPEED * delta,
                FLOOR_MIN_X, FLOOR_MAX_X);
            playerY = MathUtils.clamp(playerY + movement.y * PLAYER_SPEED * delta,
                4f, figureY - STOP_GAP);
            if (Math.abs(movement.x) > Math.abs(movement.y)) {
                facing = movement.x < 0f ? "left" : "right";
            } else {
                facing = movement.y > 0f ? "back" : "front";
            }
        }
        moving = !MathUtils.isEqual(oldX, playerX, 0.01f)
            || !MathUtils.isEqual(oldY, playerY, 0.01f);
        if (figureY - playerY <= ENCOUNTER_DISTANCE) encountered = true;
    }

    private void updateFlicker(float delta) {
        flickerTimer += delta;
        if (flickerTimer <= nextFlicker) return;
        flickerTimer = 0f;
        flickerFrame = MathUtils.randomBoolean(0.35f) ? MathUtils.random(1, 2) : 0;
        nextFlicker = flickerFrame != 0
            ? MathUtils.random(0.04f, 0.13f) : MathUtils.random(0.3f, 1.8f);
    }

    private void startAustineChapterWhenReady() {
        if (battleScreen == null) return;
        battleScreen.setSavedPlaySeconds(playSeconds);
        BossBattleScreen nextBattle = battleScreen;
        battleScreen = null;
        battleHandedOff = true;
        game.transitionTo(nextBattle);
    }

    private void drawPlayer() {
        String animationName = facing + (moving ? "_walk" : "_idle");
        Animation<TextureRegion> animation = playerAnimations.get(animationName);
        TextureRegion frame = animation.getKeyFrame(animationTime, true);
        float height = PLAYER_HEIGHT;
        float width = height * frame.getRegionWidth() / frame.getRegionHeight();
        float bottomMargin = height * (18f / 348f);
        game.batch.draw(frame, playerX - width / 2f, playerY - bottomMargin, width, height);
    }

    private void drawFigure() {
        float width = getPlayerSpriteWidth();
        float x = TILE_WIDTH / 2f - width / 2f;
        game.batch.draw(shadow, TILE_WIDTH / 2f - shadow.getWidth() / 2f, figureY - 2f);
        game.batch.draw(figure, x, figureY, width, PLAYER_HEIGHT);
    }

    private float getPlayerSpriteWidth() {
        TextureRegion frame = playerAnimations.get("front_idle").getKeyFrame(0f);
        return PLAYER_HEIGHT * frame.getRegionWidth() / frame.getRegionHeight();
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

    private Texture loadTexture(String fileName) {
        Texture texture = new Texture(Gdx.files.internal(HALLWAY_ASSET_PATH + fileName));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        return texture;
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, false);
    }

    @Override
    public void hide() {
        hallwayMusic.stop();
        musicPausedForLifecycle = false;
    }

    @Override
    public void pause() {
        musicPausedForLifecycle = hallwayMusic.isPlaying();
        if (musicPausedForLifecycle) hallwayMusic.pause();
    }

    @Override
    public void resume() {
        if (musicPausedForLifecycle) {
            hallwayMusic.setVolume(GameSettings.musicVolume());
            hallwayMusic.play();
        }
        musicPausedForLifecycle = false;
    }

    @Override
    public void dispose() {
        for (Texture texture : hallwayTiles) texture.dispose();
        for (Texture texture : endCaps) texture.dispose();
        for (Texture texture : playerTextures) texture.dispose();
        figure.dispose();
        shadow.dispose();
        hallwayMusic.dispose();
        if (battleScreen != null) {
            battleScreen.dispose();
        } else if (!battleHandedOff) {
            BossBattleScreen.releasePreload();
        }
    }
}
