package com.java.KALAPASTANGAN.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.java.KALAPASTANGAN.Main;

public final class ToBeContinuedScreen extends ScreenAdapter {
    private static final float TITLE_DURATION = 3.2f;
    private static final float SCROLL_SPEED = 48f;
    private static final float LINE_SPACING = 46f;
    private static final String[] CREDIT_LINES = {
        "KALAPASTANGAN",
        "",
        "CODING",
        "Andrei",
        "",
        "STORY AND DOCUMENTATION",
        "Irish",
        "",
        "ART",
        "Bezalel",
        "X3LVIRAA",
        "",
        "MUSIC",
        "FORSAKEN (Austine battle soundtrack)",
        "",
        "INSPIRED BY",
        "UNDERTALE and Z.A.T.O.",
        "",
        "THANK YOU, SIR GLENN",
        "Thank you for guiding our unfinished project.",
        "We hope we get to continue the story.",
        "",
        "THANK YOU FOR PLAYING"
    };

    private final Main game;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new FitViewport(
        Main.WORLD_WIDTH, Main.WORLD_HEIGHT, camera);
    private final BitmapFont titleFont;
    private final BitmapFont headingFont;
    private final BitmapFont bodyFont;
    private final GlyphLayout glyph = new GlyphLayout();

    private float time;
    private float creditsTime;
    private boolean returningToMenu;

    public ToBeContinuedScreen(Main game) {
        this.game = game;
        titleFont = createFont("Fonts/Trajan Pro Bold.ttf", 52);
        headingFont = createFont("Fonts/Trajan Pro Regular.ttf", 28);
        bodyFont = createFont("Fonts/Type Machine.ttf", 22);
    }

    private BitmapFont createFont(String path, int size) {
        FileHandle file = Gdx.files.internal(path);
        if (!file.exists()) {
            throw new GdxRuntimeException("Credits font not found: " + file.path());
        }
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(file);
        try {
            FreeTypeFontGenerator.FreeTypeFontParameter parameter =
                new FreeTypeFontGenerator.FreeTypeFontParameter();
            parameter.size = size;
            parameter.minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
            parameter.magFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
            BitmapFont font = generator.generateFont(parameter);
            font.setUseIntegerPositions(false);
            return font;
        } finally {
            generator.dispose();
        }
    }

    @Override
    public void show() {
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void render(float delta) {
        float frameDelta = Math.min(delta, 0.05f);
        time += frameDelta;
        if (time >= TITLE_DURATION) {
            float speed = Gdx.input.isKeyPressed(Input.Keys.SPACE)
                || Gdx.input.isKeyPressed(Input.Keys.ENTER) ? 3f : 1f;
            creditsTime += frameDelta * speed;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            returnToMenu();
        }

        ScreenUtils.clear(Color.BLACK);
        viewport.apply();
        camera.update();
        game.batch.setProjectionMatrix(camera.combined);
        game.batch.begin();
        if (time < TITLE_DURATION) {
            drawTitle();
        } else {
            drawCredits();
        }
        game.batch.end();

        float creditsEnd = (CREDIT_LINES.length * LINE_SPACING
            + Main.WORLD_HEIGHT + 100f) / SCROLL_SPEED;
        if (creditsTime >= creditsEnd) returnToMenu();
    }

    private void drawTitle() {
        float alpha = Math.min(
            MathUtils.clamp(time / 0.7f, 0f, 1f),
            MathUtils.clamp((TITLE_DURATION - time) / 0.7f, 0f, 1f));
        drawCentered(titleFont, "TO BE CONTINUED", Main.WORLD_HEIGHT / 2f, alpha);
    }

    private void drawCredits() {
        float scroll = creditsTime * SCROLL_SPEED;
        for (int i = 0; i < CREDIT_LINES.length; i++) {
            String text = CREDIT_LINES[i];
            if (text.isEmpty()) continue;
            float y = -80f + scroll - i * LINE_SPACING;
            if (y < -40f || y > Main.WORLD_HEIGHT + 40f) continue;
            BitmapFont font = isHeading(text) ? headingFont : bodyFont;
            drawCentered(font, text, y, 1f);
        }
        bodyFont.setColor(0.65f, 0.65f, 0.65f, 0.8f);
        bodyFont.draw(game.batch, "SPACE: SPEED UP     ESC: MENU", 18f, 24f);
        bodyFont.setColor(Color.WHITE);
    }

    private boolean isHeading(String text) {
        return text.equals(text.toUpperCase(java.util.Locale.ROOT));
    }

    private void drawCentered(BitmapFont font, String text, float y, float alpha) {
        font.setColor(1f, 1f, 1f, alpha);
        glyph.setText(font, text);
        font.draw(game.batch, text, (Main.WORLD_WIDTH - glyph.width) / 2f, y);
        font.setColor(Color.WHITE);
    }

    private void returnToMenu() {
        if (returningToMenu) return;
        returningToMenu = true;
        game.transitionTo(new MenuScreen(game));
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        titleFont.dispose();
        headingFont.dispose();
        bodyFont.dispose();
    }
}
