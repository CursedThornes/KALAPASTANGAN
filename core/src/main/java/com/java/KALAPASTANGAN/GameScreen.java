package com.java.KALAPASTANGAN;
import com.java.KALAPASTANGAN.ui.MenuScreen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

// placeholder gameplay, wala pa
public class GameScreen extends ScreenAdapter {
    private static final String ROOM_FRAME_PREFIX = "GamePlace/frame_";
    private static final int ROOM_FRAME_COUNT = 216;
    private static final float ROOM_FRAME_RATE = 24f;
    private static final float PLAYER_SIZE = 64f;
    private static final float PLAYER_SPEED = 300f; // units per second

    private final Main game;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new FitViewport(Main.WORLD_WIDTH, Main.WORLD_HEIGHT, camera);
    private final Texture[] roomFrames = new Texture[ROOM_FRAME_COUNT];
    private final Texture playerTexture;

    private float roomAnimationTime;
    private float playerX = Main.WORLD_WIDTH / 2f - PLAYER_SIZE / 2f;
    private float playerY = Main.WORLD_HEIGHT / 2f - PLAYER_SIZE / 2f;

    public GameScreen(Main game) {
        this.game = game;
        for (int i = 0; i < roomFrames.length; i++) {
            String frameNumber = String.format(java.util.Locale.ROOT, "%03d", i);
            roomFrames[i] = new Texture(Gdx.files.internal(ROOM_FRAME_PREFIX + frameNumber + ".png"));
            roomFrames[i].setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }

        // placeholder player. TODO: palitan ng player.png
        Pixmap pixmap = new Pixmap(32, 32, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        playerTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) { // ESC = back to the menu
            game.transitionTo(new MenuScreen(game));
            return;
        }
        float frameDelta = Math.min(delta, 0.05f);
        roomAnimationTime = (roomAnimationTime + frameDelta) % (ROOM_FRAME_COUNT / ROOM_FRAME_RATE);
        handleInput(frameDelta);

        ScreenUtils.clear(0.1f, 0.1f, 0.15f, 1f);
        viewport.apply();
        game.batch.setProjectionMatrix(camera.combined);

        game.batch.begin();
        Texture roomFrame = roomFrames[(int) (roomAnimationTime * ROOM_FRAME_RATE)];
        float scale = Math.min(Main.WORLD_WIDTH / roomFrame.getWidth(),
            Main.WORLD_HEIGHT / roomFrame.getHeight());
        float backgroundWidth = roomFrame.getWidth() * scale;
        float backgroundHeight = roomFrame.getHeight() * scale;
        game.batch.draw(roomFrame, (Main.WORLD_WIDTH - backgroundWidth) / 2f,
            (Main.WORLD_HEIGHT - backgroundHeight) / 2f, backgroundWidth, backgroundHeight);
        game.batch.draw(playerTexture, playerX, playerY, PLAYER_SIZE, PLAYER_SIZE);
        game.batch.end();
    }

    private void handleInput(float delta) {
        // galaw: WASD o arrow
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) {
            playerX -= PLAYER_SPEED * delta;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) {
            playerX += PLAYER_SPEED * delta;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)) {
            playerY += PLAYER_SPEED * delta;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S)) {
            playerY -= PLAYER_SPEED * delta;
        }

        // wag lumabas sa mundo
        playerX = MathUtils.clamp(playerX, 0, Main.WORLD_WIDTH - PLAYER_SIZE);
        playerY = MathUtils.clamp(playerY, 0, Main.WORLD_HEIGHT - PLAYER_SIZE);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        for (Texture roomFrame : roomFrames) roomFrame.dispose();
        playerTexture.dispose();
    }
}