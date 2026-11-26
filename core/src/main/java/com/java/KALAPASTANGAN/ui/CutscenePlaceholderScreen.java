package com.java.KALAPASTANGAN.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.java.KALAPASTANGAN.Main;

public final class CutscenePlaceholderScreen extends ScreenAdapter {
    private static final String LABEL = "KUNAYRE CUTSCENE";
    private static final float DISPLAY_DURATION = 4f;
    private static final float ROOM_FRAME_RATE = 8f;
    private static final int ROOM_FRAME_COUNT = 12;
    private static final float ROOM_DURATION = ROOM_FRAME_COUNT / ROOM_FRAME_RATE;

    private final Main game;
    private final Screen nextScreen;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new FitViewport(Main.WORLD_WIDTH, Main.WORLD_HEIGHT, camera);
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout layout = new GlyphLayout();
    private final Texture[] roomFrames = new Texture[ROOM_FRAME_COUNT];
    private float elapsed;
    private boolean transitionStarted;

    public CutscenePlaceholderScreen(Main game, Screen nextScreen) {
        this.game = game;
        this.nextScreen = nextScreen;
        font.getData().setScale(3f);
        layout.setText(font, LABEL);
        for (int i = 0; i < roomFrames.length; i++) {
            String frameName = String.format(java.util.Locale.ROOT, "GamePlace/bedroom_%02d.png", i);
            Texture frame = new Texture(Gdx.files.internal(frameName));
            frame.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            roomFrames[i] = frame;
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void render(float delta) {
        elapsed += Math.min(delta, 0.05f);
        ScreenUtils.clear(Color.BLACK);

        viewport.apply();
        game.batch.setProjectionMatrix(camera.combined);
        game.batch.begin();
        if (elapsed < DISPLAY_DURATION) {
            font.setColor(Color.WHITE);
            font.draw(game.batch, LABEL,
                (Main.WORLD_WIDTH - layout.width) * 0.5f,
                (Main.WORLD_HEIGHT + layout.height) * 0.5f);
        } else {
            float roomTime = elapsed - DISPLAY_DURATION;
            int frameIndex = Math.min(ROOM_FRAME_COUNT - 1,
                (int) (roomTime / ROOM_DURATION * ROOM_FRAME_COUNT));
            Texture frame = roomFrames[frameIndex];
            float scale = Math.min(Main.WORLD_WIDTH / frame.getWidth(),
                Main.WORLD_HEIGHT / frame.getHeight());
            float width = frame.getWidth() * scale;
            float height = frame.getHeight() * scale;
            float fadeIn = MathUtils.clamp(roomTime / 0.3f, 0f, 1f);
            game.batch.setColor(1f, 1f, 1f, fadeIn);
            game.batch.draw(frame, (Main.WORLD_WIDTH - width) / 2f,
                (Main.WORLD_HEIGHT - height) / 2f, width, height);
            game.batch.setColor(Color.WHITE);
        }
        game.batch.end();

        if (!transitionStarted && elapsed >= DISPLAY_DURATION + ROOM_DURATION) {
            transitionStarted = true;
            game.transitionTo(nextScreen);
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        font.dispose();
        for (Texture frame : roomFrames) frame.dispose();
    }
}
