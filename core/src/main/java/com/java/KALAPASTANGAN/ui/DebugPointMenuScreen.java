package com.java.KALAPASTANGAN.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.ScreenUtils;
import com.java.KALAPASTANGAN.Main;

public final class DebugPointMenuScreen extends ScreenAdapter {
    private static final String[] POINTS = {
        "Opening cutscene + wake-up",
        "Bedroom",
        "Kitchen",
        "Hallway pixel map",
        "Austine - Phase I",
        "Austine - Phase II",
        "Austine - Phase III",
        "Snowpath pixel map",
        "Luna - Dialogue",
        "Luna - Battle",
        "Basilyo - School map"
    };
    private static final float ROW_HEIGHT = 34f;
    private static final float PANEL_WIDTH = 660f;
    private static final float HEADER_HEIGHT = 100f;
    private static final float FOOTER_HEIGHT = 44f;

    private final Main game;
    private final BitmapFont font = new BitmapFont();
    private final Texture pixel;
    private final Matrix4 projection = new Matrix4();
    private int selected;
    private float panelX, panelY, panelWidth, panelHeight;

    public DebugPointMenuScreen(Main game) {
        this.game = game;
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        pixel = new Texture(pixmap);
        pixmap.dispose();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.ESCAPE) {
                    game.transitionTo(new MenuScreen(game));
                    return true;
                }
                if (keycode == Input.Keys.UP || keycode == Input.Keys.W) {
                    selected = (selected + POINTS.length - 1) % POINTS.length;
                    return true;
                }
                if (keycode == Input.Keys.DOWN || keycode == Input.Keys.S) {
                    selected = (selected + 1) % POINTS.length;
                    return true;
                }
                if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                    choose(selected);
                    return true;
                }
                if (keycode == Input.Keys.B) {
                    choose(10);
                    return true;
                }
                int point = keycode >= Input.Keys.NUM_1 && keycode <= Input.Keys.NUM_9
                    ? keycode - Input.Keys.NUM_1
                    : keycode == Input.Keys.NUM_0 ? 9 : -1;
                if (point >= 0) {
                    choose(point);
                    return true;
                }
                return true;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                float x = screenX;
                float y = Gdx.graphics.getHeight() - screenY;
                float rowsTop = panelY + panelHeight - HEADER_HEIGHT;
                int row = (int) ((rowsTop - y) / ROW_HEIGHT);
                if (x >= panelX && x <= panelX + panelWidth && row >= 0 && row < POINTS.length) {
                    selected = row;
                    choose(row);
                }
                return true;
            }
        });
    }

    @Override
    public void render(float delta) {
        int width = Gdx.graphics.getWidth();
        int height = Gdx.graphics.getHeight();
        panelWidth = Math.min(PANEL_WIDTH, width - 32f);
        panelHeight = HEADER_HEIGHT + POINTS.length * ROW_HEIGHT + FOOTER_HEIGHT;
        panelX = (width - panelWidth) / 2f;
        panelY = (height - panelHeight) / 2f;

        ScreenUtils.clear(0.025f, 0.035f, 0.065f, 1f);
        game.batch.setProjectionMatrix(projection.setToOrtho2D(0f, 0f, width, height));
        game.batch.begin();
        game.batch.setColor(0.025f, 0.04f, 0.075f, 0.97f);
        game.batch.draw(pixel, panelX, panelY, panelWidth, panelHeight);
        game.batch.setColor(0.55f, 0.72f, 1f, 1f);
        game.batch.draw(pixel, panelX, panelY + panelHeight - 3f, panelWidth, 3f);

        font.setColor(0.88f, 0.93f, 1f, 1f);
        font.getData().setScale(1.45f);
        font.draw(game.batch, "DEBUG - JUMP TO POINT", panelX + 28f,
            panelY + panelHeight - 34f);
        font.setColor(0.62f, 0.71f, 0.85f, 1f);
        font.getData().setScale(0.92f);
        font.draw(game.batch, "Choose a location or battle phase", panelX + 28f,
            panelY + panelHeight - 65f);

        float rowsTop = panelY + panelHeight - HEADER_HEIGHT;
        for (int i = 0; i < POINTS.length; i++) {
            float rowY = rowsTop - (i + 1) * ROW_HEIGHT;
            if (i == selected) {
                game.batch.setColor(0.16f, 0.27f, 0.43f, 1f);
                game.batch.draw(pixel, panelX + 10f, rowY + 2f, panelWidth - 20f,
                    ROW_HEIGHT - 3f);
                font.setColor(Color.WHITE);
            } else {
                font.setColor(0.74f, 0.79f, 0.87f, 1f);
            }
            font.getData().setScale(1f);
            font.draw(game.batch, numberLabel(i) + "  " + POINTS[i],
                panelX + 28f, rowY + 22f);
        }

        font.setColor(0.62f, 0.71f, 0.85f, 1f);
        font.getData().setScale(0.88f);
        font.draw(game.batch, "UP/DOWN + ENTER, 1-9/0, B, or click  |  ESC: menu",
            panelX + 20f, panelY + 20f);
        game.batch.setColor(Color.WHITE);
        game.batch.end();
    }

    private String numberLabel(int index) {
        if (index == 10) return "B";
        return index == 9 ? "0" : Integer.toString(index + 1);
    }

    private void choose(int index) {
        game.openDebugPoint(index);
    }

    @Override
    public void dispose() {
        font.dispose();
        pixel.dispose();
    }
}
