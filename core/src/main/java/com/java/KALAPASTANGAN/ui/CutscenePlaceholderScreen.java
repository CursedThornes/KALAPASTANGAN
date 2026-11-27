package com.java.KALAPASTANGAN.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.badlogic.gdx.video.VideoPlayer;
import com.badlogic.gdx.video.VideoPlayerCreator;
import com.java.KALAPASTANGAN.GameSettings;
import com.java.KALAPASTANGAN.Main;

import java.io.FileNotFoundException;

public final class CutscenePlaceholderScreen extends ScreenAdapter {
    private static final String VIDEO_PATH = "CutScene/Placeholder.mp4";
    private static final float ROOM_FRAME_RATE = 8f;
    private static final int ROOM_FRAME_COUNT = 12;
    private static final float ROOM_DURATION = 5f;
    private static final float SLEEP_DURATION = 1.8f;
    private static final float WAKE_DURATION = 1.2f;
    private static final float BED_CHARACTER_X = 105f;
    private static final float BED_CHARACTER_Y = 270f;

    private final Main game;
    private final Screen nextScreen;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new ScreenViewport(camera);
    private final VideoPlayer videoPlayer;
    private final Texture[] roomFrames = new Texture[ROOM_FRAME_COUNT];
    private final Texture playerSpriteSheet;
    private final Animation<TextureRegion> wakeAnimation;
    private float roomElapsed;
    private volatile boolean videoCompleted;
    private boolean showingRoom;
    private boolean transitionStarted;

    public CutscenePlaceholderScreen(Main game, Screen nextScreen) {
        this.game = game;
        this.nextScreen = nextScreen;
        videoPlayer = loadCutsceneVideo();
        for (int i = 0; i < roomFrames.length; i++) {
            String frameName = String.format(java.util.Locale.ROOT, "GamePlace/bedroom_%02d.png", i);
            Texture frame = new Texture(Gdx.files.internal(frameName));
            frame.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            roomFrames[i] = frame;
        }
        playerSpriteSheet = new Texture(
            Gdx.files.internal("CharacterSprites/transparent/sheet_front_idle.png"));
        playerSpriteSheet.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        int frameWidth = playerSpriteSheet.getWidth() / 8;
        TextureRegion[] playerFrames = TextureRegion.split(
            playerSpriteSheet, frameWidth, playerSpriteSheet.getHeight())[0];
        wakeAnimation = new Animation<>(WAKE_DURATION / playerFrames.length, playerFrames);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(null);
        if (videoPlayer == null) {
            showingRoom = true;
        } else {
            videoPlayer.play();
        }
    }

    @Override
    public void render(float delta) {
        if (!transitionStarted && Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            transitionStarted = true;
            game.transitionTo(nextScreen);
            return;
        }

        float frameDelta = Math.min(delta, 0.05f);
        if (!showingRoom) {
            videoPlayer.update();
            if (videoCompleted) {
                showingRoom = true;
            }
        } else {
            roomElapsed += frameDelta;
        }
        ScreenUtils.clear(Color.BLACK);

        viewport.apply();
        game.batch.setProjectionMatrix(camera.combined);
        game.batch.begin();
        if (!showingRoom) {
            Texture videoTexture = videoPlayer.getTexture();
            if (videoTexture != null) {
                float screenWidth = viewport.getWorldWidth();
                float screenHeight = viewport.getWorldHeight();
                float scale = Math.min(screenWidth / videoTexture.getWidth(),
                    screenHeight / videoTexture.getHeight());
                float width = videoTexture.getWidth() * scale;
                float height = videoTexture.getHeight() * scale;
                game.batch.draw(videoTexture, (screenWidth - width) / 2f,
                    (screenHeight - height) / 2f, width, height);
            }
        } else {
            int frameIndex = (int) (roomElapsed * ROOM_FRAME_RATE) % ROOM_FRAME_COUNT;
            Texture frame = roomFrames[frameIndex];
            float screenWidth = viewport.getWorldWidth();
            float screenHeight = viewport.getWorldHeight();
            float scale = Math.min(screenWidth / frame.getWidth(),
                screenHeight / frame.getHeight());
            float width = frame.getWidth() * scale;
            float height = frame.getHeight() * scale;
            float fadeIn = MathUtils.clamp(roomElapsed / 0.3f, 0f, 1f);
            game.batch.setColor(1f, 1f, 1f, fadeIn);
            game.batch.draw(frame, (screenWidth - width) / 2f,
                (screenHeight - height) / 2f, width, height);
            drawWakingCharacter(frame);
            game.batch.setColor(Color.WHITE);
        }
        game.batch.end();

        if (!transitionStarted && showingRoom && roomElapsed >= ROOM_DURATION) {
            transitionStarted = true;
            game.transitionTo(nextScreen);
        }
    }

    private void drawWakingCharacter(Texture roomFrame) {
        float wakeElapsed = roomElapsed - SLEEP_DURATION;
        TextureRegion characterFrame = wakeElapsed <= 0f
            ? wakeAnimation.getKeyFrame(0f)
            : wakeAnimation.getKeyFrame(wakeElapsed, false);
        float wakeProgress = MathUtils.clamp(wakeElapsed / WAKE_DURATION, 0f, 1f);
        float roomScale = Math.min(viewport.getWorldWidth() / roomFrame.getWidth(),
            viewport.getWorldHeight() / roomFrame.getHeight());
        float characterWidth = 118f * roomScale;
        float characterHeight = 145f * roomScale;
        float centerX = (viewport.getWorldWidth() - roomFrame.getWidth() * roomScale) / 2f
            + BED_CHARACTER_X * roomScale;
        float centerY = (viewport.getWorldHeight() - roomFrame.getHeight() * roomScale) / 2f
            + (roomFrame.getHeight() - BED_CHARACTER_Y) * roomScale;
        float rotation = 90f * (1f - wakeProgress);
        game.batch.draw(characterFrame, centerX - characterWidth / 2f,
            centerY - characterHeight / 2f, characterWidth / 2f, characterHeight / 2f,
            characterWidth, characterHeight, 1f, 1f, rotation);
    }

    private VideoPlayer loadCutsceneVideo() {
        FileHandle file = Gdx.files.internal(VIDEO_PATH);
        VideoPlayer player = VideoPlayerCreator.createVideoPlayer();
        if (player == null) {
            Gdx.app.error("Cutscene", "Unable to create the video player; skipping " + file.path());
            return null;
        }

        player.setLooping(false);
        player.setOnCompletionListener(completedFile -> videoCompleted = true);
        player.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        try {
            if (!player.load(file)) {
                player.dispose();
                Gdx.app.error("Cutscene", "Unable to decode " + file.path()
                    + "; skipping the video and continuing to the bedroom sequence.");
                return null;
            }
        } catch (FileNotFoundException exception) {
            player.dispose();
            Gdx.app.error("Cutscene", "Unable to find " + file.path()
                + "; continuing to the bedroom sequence.", exception);
            return null;
        }
        player.setVolume(GameSettings.music);
        return player;
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
        if (videoPlayer != null) videoPlayer.pause();
    }

    @Override
    public void dispose() {
        if (videoPlayer != null) videoPlayer.dispose();
        for (Texture frame : roomFrames) frame.dispose();
        playerSpriteSheet.dispose();
    }
}
