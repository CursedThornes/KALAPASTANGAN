package com.example.hallway;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

/**
 * Vertical, top-down hallway: NORMAL_TILES repeats of the hallway tile, then ONE end-cap tile
 * (dead-end wall) with the black figure standing in the middle of it.
 * Copy assets/hallway/* into your LibGDX "assets" folder.
 */
public class HallwayGame extends ApplicationAdapter {

    // ---- layout (all in the art's native pixels) ----
    static final float VIEW_W = 180f, VIEW_H = 320f;      // virtual screen = one tile
    static final float TILE_H = 320f;
    static final int   NORMAL_TILES = 9;                  // + 1 end tile = 10 sections. Change freely.
    static final float FLOOR_MIN_X = 42f, FLOOR_MAX_X = 138f; // player CENTRE x limits (floor is x 34..145)
    static final float PLAYER_W = 20f, PLAYER_H = 29f;
    static final float FIGURE_X = 80f;                    // sprite left edge -> centred at x = 90
    static final float FIGURE_FROM_TOP = 145f;            // sprite top is 145px below the top of the end tile
    static final float STOP_GAP = 10f;                    // how close the player may get to the figure's feet
    static final float TRIGGER_DIST = 40f;                // "you found it" distance
    static final float SPEED = 55f;                       // px per second

    OrthographicCamera camera;
    FitViewport viewport;
    SpriteBatch batch;
    Texture[] hall = new Texture[3], endCap = new Texture[3];
    Texture figure, player, shadow;

    float px = 90f, py = 12f;          // player: centre x, feet y (world coords, y goes UP)
    float endTileBottom, figureY;      // figureY = bottom of the figure sprite
    int frame = 0;                     // 0 normal, 1-2 flicker
    float flickerTimer = 0f, nextFlicker = 0.6f;
    boolean encounter = false;

    @Override public void create() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(VIEW_W, VIEW_H, camera);
        batch = new SpriteBatch();

        String[] h = { "hallway.png", "hallway_flicker1.png", "hallway_flicker2.png" };
        String[] e = { "end_cap.png", "end_cap_flicker1.png", "end_cap_flicker2.png" };
        for (int i = 0; i < 3; i++) { hall[i] = load("hallway/" + h[i]); endCap[i] = load("hallway/" + e[i]); }
        figure = load("hallway/figure.png");
        player = load("hallway/player.png");   // swap for your own player sprite
        shadow = load("hallway/shadow.png");

        endTileBottom = NORMAL_TILES * TILE_H;
        figureY = endTileBottom + TILE_H - FIGURE_FROM_TOP - PLAYER_H;   // sprite is 29px tall
    }

    /** Nearest filter + ClampToEdge. Do NOT use Repeat: the tile is not power-of-two and glitches. */
    private Texture load(String path) {
        Texture t = new Texture(Gdx.files.internal(path));
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        t.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        return t;
    }

    @Override public void resize(int w, int h) {
        viewport.update(w, h, false);
        // integer scaling so every art pixel is the same size on screen (no uneven rows / seam lines)
        int k = Math.max(1, Math.min(w / (int) VIEW_W, h / (int) VIEW_H));
        int sw = (int) VIEW_W * k, sh = (int) VIEW_H * k;
        viewport.setScreenBounds((w - sw) / 2, (h - sh) / 2, sw, sh);
    }

    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
        update(dt);

        ScreenUtils.clear(0, 0, 0, 1);
        viewport.apply();
        float totalTop = (NORMAL_TILES + 1) * TILE_H;
        float camY = MathUtils.clamp(py + 50f, VIEW_H / 2f, totalTop - VIEW_H / 2f);
        camera.position.set(VIEW_W / 2f, MathUtils.round(camY), 0);   // whole pixels only
        camera.update();
        batch.setProjectionMatrix(camera.combined);

        float bottom = camera.position.y - VIEW_H / 2f;
        int first = Math.max(0, MathUtils.floor(bottom / TILE_H));
        int last  = Math.min(NORMAL_TILES, MathUtils.floor((bottom + VIEW_H) / TILE_H));

        batch.begin();
        for (int i = first; i <= last; i++) {
            Texture t = (i < NORMAL_TILES) ? hall[frame] : endCap[frame];
            batch.draw(t, 0, i * TILE_H);                 // always whole tiles, whole-pixel positions
        }
        batch.draw(shadow, FIGURE_X + 3, figureY - 2);
        batch.draw(figure, FIGURE_X, figureY);
        batch.draw(shadow, MathUtils.round(px) - 7, MathUtils.round(py) - 2);
        batch.draw(player, MathUtils.round(px) - PLAYER_W / 2f, MathUtils.round(py));
        batch.end();
    }

    private void update(float dt) {
        // light flicker: every tile uses the same frame
        flickerTimer += dt;
        if (flickerTimer > nextFlicker) {
            flickerTimer = 0;
            frame = MathUtils.randomBoolean(0.35f) ? MathUtils.random(1, 2) : 0;
            nextFlicker = frame != 0 ? MathUtils.random(0.04f, 0.13f) : MathUtils.random(0.3f, 1.8f);
        }

        float dx = 0, dy = 0;
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT)  || Gdx.input.isKeyPressed(Input.Keys.A)) dx -= 1;
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) dx += 1;
        if (Gdx.input.isKeyPressed(Input.Keys.UP)    || Gdx.input.isKeyPressed(Input.Keys.W)) dy += 1;
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN)  || Gdx.input.isKeyPressed(Input.Keys.S)) dy -= 1;
        if (Gdx.input.isTouched()) {                       // touch: walk toward the finger
            Vector2 t = viewport.unproject(new Vector2(Gdx.input.getX(), Gdx.input.getY()));
            if (Math.abs(t.x - px) > 6) dx = Math.signum(t.x - px);
            if (Math.abs(t.y - (py + 14)) > 6) dy = Math.signum(t.y - (py + 14));
        }
        px = MathUtils.clamp(px + dx * SPEED * dt, FLOOR_MIN_X, FLOOR_MAX_X);
        py = MathUtils.clamp(py + dy * SPEED * dt, 4f, figureY - STOP_GAP);   // can't walk through the figure

        if (!encounter && figureY - py <= TRIGGER_DIST) {
            encounter = true;
            onEncounter();
        }
    }

    /** Called once when the player reaches the figure. Put your dialogue / cutscene here. */
    protected void onEncounter() {
        Gdx.app.log("Hallway", "Player reached the figure");
    }

    @Override public void dispose() {
        batch.dispose();
        for (Texture t : hall) t.dispose();
        for (Texture t : endCap) t.dispose();
        figure.dispose(); player.dispose(); shadow.dispose();
    }
}
