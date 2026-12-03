package com.java.KALAPASTANGAN;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.java.KALAPASTANGAN.battle.BossBattleScreen;
import com.java.KALAPASTANGAN.ui.MenuScreen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SchoolMapScreen extends ScreenAdapter {
    private static final String MAP_PATH =
        "school_map_project/output/map_native_noplayer.png";
    private static final String MAP_META_PATH = "school_map_project/output/meta.json";
    private static final int TILE_SIZE = 16;
    private static final int GRID_WIDTH = 64;
    private static final int GRID_HEIGHT = 48;
    private static final float MAP_WIDTH = GRID_WIDTH * TILE_SIZE;
    private static final float MAP_HEIGHT = GRID_HEIGHT * TILE_SIZE;
    private static final float VIEW_WIDTH = 320f;
    private static final float VIEW_HEIGHT = 240f;
    private static final float MAP_GAMMA = 0.5f;
    private static final float PLAYER_SPEED = 66f;
    private static final float PLAYER_HEIGHT = 32f;
    private static final float FIGURE_X = 31f * TILE_SIZE + 8f;
    private static final float FIGURE_Y_FROM_TOP = 13f * TILE_SIZE + 14f;
    private static final float FIGURE_TRIGGER_DISTANCE = 26f;
    private static final float PLAYER_SPAWN_X = 31f * TILE_SIZE + 8f;
    private static final float PLAYER_SPAWN_Y_FROM_TOP = 43f * TILE_SIZE + 14f;
    private static final String[] PLAYER_ANIMATIONS = {
        "back_idle", "back_walk", "front_idle", "front_walk",
        "left_idle", "left_walk", "right_idle", "right_walk"
    };

    private final Main game;
    private final int saveSlot;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);
    private final Texture mapTexture;
    private final Texture figureTexture;
    private final String[] walkable;
    private final List<Texture> playerTextures = new ArrayList<>();
    private final Map<String, Animation<TextureRegion>> playerAnimations = new HashMap<>();

    private float playerX = PLAYER_SPAWN_X;
    private float playerYFromTop = PLAYER_SPAWN_Y_FROM_TOP;
    private float playSeconds;
    private float saveTimer;
    private float animationTime;
    private String facing = "back";
    private boolean moving;
    private boolean encountered;
    private boolean handedOff;
    private boolean skipPreloadFrame = true;

    public SchoolMapScreen(Main game, int saveSlot, float playSeconds) {
        this.game = game;
        this.saveSlot = saveSlot;
        this.playSeconds = Math.max(0f, playSeconds);

        FileHandle mapFile = Gdx.files.internal(MAP_PATH);
        if (!mapFile.exists()) {
            throw new GdxRuntimeException("School map image not found: " + mapFile.path());
        }
        mapTexture = loadMapTexture(mapFile);

        walkable = loadWalkableGrid();
        loadPlayerAnimations();
        figureTexture = createFigureTexture();
        saveProgress("SCHOOL", "The Abandoned School");
    }

    private Texture loadMapTexture(FileHandle mapFile) {
        Pixmap source = new Pixmap(mapFile);
        Pixmap visible = null;
        try {
            if (source.getWidth() != MAP_WIDTH || source.getHeight() != MAP_HEIGHT) {
                throw new GdxRuntimeException("School map must be 1024x768: " + mapFile.path());
            }

            visible = new Pixmap(source.getWidth(), source.getHeight(), Pixmap.Format.RGBA8888);
            int[] gamma = new int[256];
            for (int level = 0; level < gamma.length; level++) {
                gamma[level] = Math.round(255f
                    * (float) Math.pow(level / 255f, MAP_GAMMA));
            }

            for (int y = 0; y < source.getHeight(); y++) {
                for (int x = 0; x < source.getWidth(); x++) {
                    int color = source.getPixel(x, y);
                    int red = (color >>> 24) & 0xff;
                    int green = (color >>> 16) & 0xff;
                    int blue = (color >>> 8) & 0xff;
                    int alpha = color & 0xff;
                    visible.setColor(gamma[red] / 255f, gamma[green] / 255f,
                        gamma[blue] / 255f, alpha / 255f);
                    visible.drawPixel(x, y);
                }
            }

            Texture texture = new Texture(visible);
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return texture;
        } finally {
            source.dispose();
            if (visible != null) visible.dispose();
        }
    }

    private String[] loadWalkableGrid() {
        FileHandle metaFile = Gdx.files.internal(MAP_META_PATH);
        if (!metaFile.exists()) {
            throw new GdxRuntimeException("School map data not found: " + metaFile.path());
        }
        JsonValue rows = new JsonReader().parse(metaFile).get("grid");
        if (rows == null || rows.size != GRID_HEIGHT) {
            throw new GdxRuntimeException("School map collision grid must contain 48 rows.");
        }
        String[] result = new String[GRID_HEIGHT];
        for (int y = 0; y < GRID_HEIGHT; y++) {
            result[y] = rows.get(y).asString();
            if (result[y].length() != GRID_WIDTH) {
                throw new GdxRuntimeException("School map collision row " + y + " must contain 64 tiles.");
            }
        }
        return result;
    }

    private void loadPlayerAnimations() {
        for (String name : PLAYER_ANIMATIONS) {
            boolean sideIdle = name.equals("left_idle") || name.equals("right_idle");
            int frameCount = sideIdle ? 5 : 8;
            float frameDuration = name.endsWith("_walk") ? 0.1f : 0.16f;
            Texture texture = new Texture(Gdx.files.internal(
                "CharacterSprites/transparent/sheet_" + name + ".png"));
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
            playerTextures.add(texture);
            int frameWidth = texture.getWidth() / frameCount;
            TextureRegion[] frames = TextureRegion.split(texture,
                frameWidth, texture.getHeight())[0];
            playerAnimations.put(name, new Animation<>(frameDuration, frames));
        }
    }

    private Texture createFigureTexture() {
        Pixmap pixmap = new Pixmap(16, 21, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.SourceOver);
        pixmap.setColor(0f, 0f, 0f, 0f);
        pixmap.fill();
        pixmap.setColor(0.012f, 0.012f, 0.012f, 1f);
        pixmap.fillCircle(8, 4, 3);
        pixmap.fillRectangle(3, 7, 10, 10);
        pixmap.fillRectangle(4, 16, 3, 5);
        pixmap.fillRectangle(9, 16, 3, 5);
        pixmap.setColor(0.92f, 0.92f, 0.92f, 1f);
        pixmap.drawPixel(7, 3);
        pixmap.drawPixel(9, 3);
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    @Override
    public void show() {
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void render(float delta) {
        float frameDelta = Math.min(delta, 0.05f);
        update(frameDelta);

        ScreenUtils.clear(Color.BLACK);
        viewport.apply();
        float playerWorldY = MAP_HEIGHT - playerYFromTop;
        camera.position.set(
            MathUtils.clamp(playerX, VIEW_WIDTH / 2f, MAP_WIDTH - VIEW_WIDTH / 2f),
            MathUtils.clamp(playerWorldY, VIEW_HEIGHT / 2f, MAP_HEIGHT - VIEW_HEIGHT / 2f),
            0f);
        camera.update();
        game.batch.setProjectionMatrix(camera.combined);
        game.batch.begin();
        game.batch.setColor(Color.WHITE);
        game.batch.draw(mapTexture, 0f, 0f, MAP_WIDTH, MAP_HEIGHT);
        drawHiddenFigure();
        drawPlayer();
        game.batch.setColor(Color.WHITE);
        game.batch.end();
    }

    private void update(float delta) {
        if (handedOff) return;
        playSeconds += delta;
        animationTime += delta;
        saveTimer += delta;
        if (saveTimer >= 10f) {
            saveProgress("SCHOOL", "The Abandoned School");
            saveTimer %= 10f;
        }

        if (encountered) {
            moving = false;
            if (skipPreloadFrame) {
                skipPreloadFrame = false;
            } else if (BossBattleScreen.preloadStep()) {
                saveProgress("BASILYO", "The Magician");
                BossBattleScreen next = new BossBattleScreen(
                    game, saveSlot, "BASILYO", playSeconds);
                handedOff = true;
                game.transitionTo(next);
            }
            return;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.transitionTo(new MenuScreen(game));
            return;
        }

        float oldX = playerX;
        float oldY = playerYFromTop;
        float dx = 0f;
        float dy = 0f;
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) dx -= 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) dx += 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)) dy -= 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S)) dy += 1f;
        if (dx != 0f || dy != 0f) {
            if (Math.abs(dx) > Math.abs(dy)) {
                facing = dx < 0f ? "left" : "right";
            } else {
                facing = dy < 0f ? "back" : "front";
            }
            float length = (float) Math.sqrt(dx * dx + dy * dy);
            dx = dx / length * PLAYER_SPEED * delta;
            dy = dy / length * PLAYER_SPEED * delta;
            if (canOccupy(playerX + dx, playerYFromTop)) playerX += dx;
            if (canOccupy(playerX, playerYFromTop + dy)) playerYFromTop += dy;
        }
        moving = !MathUtils.isEqual(playerX, oldX, 0.01f)
            || !MathUtils.isEqual(playerYFromTop, oldY, 0.01f);

        float distance = distanceToFigure();
        if (distance <= FIGURE_TRIGGER_DISTANCE) {
            encountered = true;
        }
    }

    private boolean canOccupy(float x, float yFromTop) {
        return isWalkable(x - 4f, yFromTop - 2f)
            && isWalkable(x + 4f, yFromTop - 2f)
            && isWalkable(x - 4f, yFromTop + 2f)
            && isWalkable(x + 4f, yFromTop + 2f);
    }

    private boolean isWalkable(float x, float yFromTop) {
        int tileX = MathUtils.floor(x / TILE_SIZE);
        int tileY = MathUtils.floor(yFromTop / TILE_SIZE);
        return tileX >= 0 && tileX < GRID_WIDTH && tileY >= 0 && tileY < GRID_HEIGHT
            && walkable[tileY].charAt(tileX) == '1';
    }

    private float distanceToFigure() {
        float dx = playerX - FIGURE_X;
        float dy = playerYFromTop - FIGURE_Y_FROM_TOP;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private void drawHiddenFigure() {
        float feetY = MAP_HEIGHT - (FIGURE_Y_FROM_TOP + 5f);
        game.batch.draw(figureTexture, FIGURE_X - 8f, feetY, 16f, 21f);
    }

    private void drawPlayer() {
        String animationName = facing + (moving ? "_walk" : "_idle");
        Animation<TextureRegion> animation = playerAnimations.get(animationName);
        TextureRegion frame = animation.getKeyFrame(animationTime, true);
        float height = PLAYER_HEIGHT;
        float width = height * frame.getRegionWidth() / frame.getRegionHeight();
        float feetY = MAP_HEIGHT - (playerYFromTop + 2f);
        float bottomMargin = height * (18f / 348f);
        game.batch.draw(frame, MathUtils.round(playerX) - width / 2f,
            feetY - bottomMargin, width, height);
    }

    private void saveProgress(String chapter, String title) {
        if (saveSlot >= 0 && !handedOff) {
            GameSaveSlots.updateProgress(saveSlot, chapter, title, playSeconds);
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
        saveProgress("SCHOOL", "The Abandoned School");
    }

    @Override
    public void dispose() {
        saveProgress("SCHOOL", "The Abandoned School");
        if (!handedOff) BossBattleScreen.releasePreload();
        mapTexture.dispose();
        for (Texture texture : playerTextures) texture.dispose();
        figureTexture.dispose();
    }
}
