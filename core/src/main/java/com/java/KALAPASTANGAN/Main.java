package com.java.KALAPASTANGAN;
import com.java.KALAPASTANGAN.battle.BossBattleScreen;
import com.java.KALAPASTANGAN.ui.WarningScreen;
import com.java.KALAPASTANGAN.ui.MenuScreen;
import com.java.KALAPASTANGAN.ui.CutscenePlaceholderScreen;
import com.java.KALAPASTANGAN.ui.DebugPointMenuScreen;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;

// Application entry point and screen-transition coordinator.
public class Main extends Game {
    // Keep transitions brief so they do not interrupt the pacing.
    private static final float SCREEN_FADE_OUT = 0.14f;
    private static final float SCREEN_FADE_IN = 0.22f;

    // All screens use this virtual resolution for consistent layout.
    public static final float WORLD_WIDTH = 1280f;
    public static final float WORLD_HEIGHT = 720f;

    public SpriteBatch batch;
    private Texture transitionPixel;
    private final Matrix4 transitionProjection = new Matrix4();
    private Screen transitionTarget;
    // Dispose the previous screen on the next frame to avoid delaying the new screen.
    private Screen retiringScreen;
    private float transitionTime;
    private float transitionOut;
    private boolean transitionSwitched;
    private boolean maximized;
    private boolean windowActive = true;
    private Runnable maximizeWindowAction;

    @Override
    public void create() {
        batch = new SpriteBatch(4000);   // A larger batch reduces flushes during dense projectile patterns.
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        transitionPixel = new Texture(pm);
        pm.dispose();
        maximized = Gdx.app.getPreferences("kalapastangan-settings").getBoolean("maximized", true);
        setScreen(new WarningScreen(this));
    }

    @Override
    public void pause() {
        windowActive = false;
        Screen current = getScreen();
        if (current != null) current.pause();
        // Pause screen-specific audio while the window is inactive.
        if (current instanceof MenuScreen) {
            ((MenuScreen) current).pauseMusic();
        } else if (current instanceof BossBattleScreen) {
            ((BossBattleScreen) current).pauseMusic();
        }
    }

    @Override
    public void resume() {
        windowActive = true;
        Screen current = getScreen();
        if (current != null) current.resume();
        // Resume screen-specific audio when the window becomes active again.
        if (current instanceof MenuScreen) {
            ((MenuScreen) current).resumeMusic();
        } else if (current instanceof BossBattleScreen) {
            ((BossBattleScreen) current).resumeMusic();
        }
    }

    public boolean isWindowActive() {
        return windowActive;
    }

    public void setMaximizeWindowAction(Runnable action) {
        if (action == null) throw new IllegalArgumentException("action cannot be null");
        maximizeWindowAction = action;
    }

    private void setMaximized(boolean enabled) {
        boolean changed = Gdx.graphics.setWindowedMode(1280, 720);
        if (!changed) {
            Gdx.app.error("Main", "Unable to switch to " + (enabled ? "maximized" : "windowed") + " mode");
            return;
        }
        if (enabled) {
            if (maximizeWindowAction == null) {
                throw new IllegalStateException("Maximize window action was not configured");
            }
            maximizeWindowAction.run();
        }
        maximized = enabled;
        Gdx.app.getPreferences("kalapastangan-settings").putBoolean("maximized", enabled).flush();
    }

    public void transitionTo(Screen next) {
        beginTransition(next, SCREEN_FADE_OUT);
    }

    // Use this when the current screen is already black to avoid a second fade-out.
    public void transitionFromBlack(Screen next) {
        beginTransition(next, 0f);
    }

    private void beginTransition(Screen next, float outDuration) {
        if (next == null) throw new IllegalArgumentException("next screen cannot be null");
        if (transitionTarget != null) {
            throw new IllegalStateException("A screen transition is already in progress");
        }
        transitionTarget = next;
        transitionOut = outDuration;
        transitionTime = outDuration;
        transitionSwitched = false;
    }

    public void transitionToImmediately(Screen next) {
        if (next == null) throw new IllegalArgumentException("next screen cannot be null");
        if (transitionTarget != null) {
            throw new IllegalStateException("A screen transition is already in progress");
        }
        Screen previous = getScreen();
        setScreen(next);
        if (previous != null && previous != next) retire(previous);
    }

    private void retire(Screen screen) {
        if (retiringScreen != null) retiringScreen.dispose();
        retiringScreen = screen;
    }

    @Override
    public void render() {
        // Pump all queued texture uploads here so requests from any screen progress,
        // while limiting GPU uploads to one texture per frame.
        TextureStream.pump();

        if (retiringScreen != null) {
            Screen retired = retiringScreen;
            retiringScreen = null;
            retired.dispose();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) {
            setMaximized(!maximized);
        }
        if (GameSettings.DEBUG && Gdx.input.isKeyJustPressed(Input.Keys.U)
            && transitionTarget == null && !(getScreen() instanceof DebugPointMenuScreen)) {
            transitionTo(new DebugPointMenuScreen(this));
        }

        if (transitionTarget != null) {
            transitionTime += Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
            if (!transitionSwitched && transitionTime >= transitionOut) {
                Screen previous = getScreen();
                setScreen(transitionTarget);
                if (previous != null) retire(previous);
                transitionSwitched = true;
                transitionTime = 0f;
            }
        }

        super.render(); // renders the current screen

        if (transitionTarget != null) {
            float alpha = transitionSwitched
                ? 1f - MathUtils.clamp(transitionTime / SCREEN_FADE_IN, 0f, 1f)
                : MathUtils.clamp(transitionTime / Math.max(transitionOut, 0.0001f), 0f, 1f);
            if (alpha > 0f) {
                int width = Gdx.graphics.getWidth();
                int height = Gdx.graphics.getHeight();
                batch.setProjectionMatrix(transitionProjection.setToOrtho2D(0f, 0f, width, height));
                batch.begin();
                batch.setColor(0f, 0f, 0f, alpha);
                batch.draw(transitionPixel, 0f, 0f, width, height);
                batch.setColor(Color.WHITE);
                batch.end();
            }
            if (transitionSwitched && transitionTime >= SCREEN_FADE_IN) {
                transitionTarget = null;
                transitionSwitched = false;
            }
        }
    }

    public void openDebugPoint(int point) {
        if (!GameSettings.DEBUG) return;
        Screen next;
        switch (point) {
            case 0:
                next = new CutscenePlaceholderScreen(this,
                    new GameScreen(this, -1, 0f, false, true));
                break;
            case 1:
                next = new GameScreen(this, -1, 0f, false);
                break;
            case 2:
                next = new GameScreen(this, -1, 0f, true);
                break;
            case 3:
                next = new HallwayScreen(this, -1, 0f, null);
                break;
            case 4:
            case 5:
            case 6:
                BossBattleScreen austine = new BossBattleScreen(this, -1, "FOOL", 0f);
                austine.debugStartPhase(point - 3);
                next = austine;
                break;
            case 7:
                next = new SnowpathScreen(this, -1, 0f);
                break;
            case 8:
                next = new BossBattleScreen(this, -1, "LUNA", 0f);
                break;
            case 9:
                BossBattleScreen lunaBattle = new BossBattleScreen(this, -1, "FOOL", 0f);
                lunaBattle.debugStartPhase(4);
                next = lunaBattle;
                break;
            case 10:
                next = new SchoolMapScreen(this, -1, 0f);
                break;
            default:
                throw new IllegalArgumentException("Unknown debug point: " + point);
        }
        transitionTo(next);
    }

    @Override
    public void dispose() {
        Screen current = getScreen();
        if (current != null) current.dispose();
        if (transitionTarget != null && transitionTarget != current) transitionTarget.dispose();
        if (retiringScreen != null && retiringScreen != current) retiringScreen.dispose();
        transitionPixel.dispose();
        batch.dispose();
    }
}