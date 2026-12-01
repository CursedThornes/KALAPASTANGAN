package com.java.KALAPASTANGAN.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.badlogic.gdx.video.VideoPlayer;
import com.badlogic.gdx.video.VideoPlayerCreator;
import com.java.KALAPASTANGAN.GameScreen;
import com.java.KALAPASTANGAN.GameSettings;
import com.java.KALAPASTANGAN.Main;

import java.io.FileNotFoundException;

public final class CutscenePlaceholderScreen extends ScreenAdapter {
    private static final String VIDEO_PATH = "CutScene/FULLCUTSCENE.webm";
    private static final String AUDIO_PATH = "CutScene/FULLCUTSCENE_AUDIO.ogg";
    private static final String WAKE_ANIMATION_PATH = "WakeUpAnim/WakeUpAnimation.webm";
    private static final String WAKE_ALARM_SFX_PATH = "Audio/SFX/Menu/clock-tick.wav";
    private static final float ROOM_SCALE = 0.88f;
    private static final float WAKE_ANIMATION_MAX_DURATION = 16f;
    private static final float WAKE_ALARM_DELAY = 1.25f;
    private static final int PRELOAD_FRAME_INTERVAL = 2;
    // oras bago pakawalan ang video player ng cutscene, para hindi na ito buhatin pagpasok sa gameplay
    private static final float VIDEO_RELEASE_TIME = 0.4f;

    private final Main game;
    private final Screen nextScreen;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport cutsceneViewport = new ScreenViewport(camera);
    private final Viewport wakeViewport = new FitViewport(Main.WORLD_WIDTH, Main.WORLD_HEIGHT, camera);
    private VideoPlayer videoPlayer;
    private final VideoPlayer wakeAnimationPlayer;
    private final Music cutsceneAudio;
    private final Sound wakeAlarmSfx;
    private volatile boolean videoCompleted;
    private volatile boolean wakeAnimationCompleted;
    private Texture wakeTransitionFallback;
    private float wakeElapsed;
    private int preloadFrame;
    private boolean showingWakeAnimation;
    private boolean transitionStarted;
    private boolean cutsceneAudioPausedForLifecycle;
    private boolean wakeAlarmPlayed;

    public CutscenePlaceholderScreen(Main game, Screen nextScreen) {
        this.game = game;
        this.nextScreen = nextScreen;
        videoPlayer = loadCutsceneVideo();
        wakeAnimationPlayer = loadWakeAnimationVideo();
        cutsceneAudio = loadCutsceneAudio();
        wakeAlarmSfx = loadWakeAlarmSfx();
        wakeAnimationPlayer.setLooping(false);
        wakeAnimationPlayer.setOnCompletionListener(completedFile -> wakeAnimationCompleted = true);
        wakeAnimationPlayer.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(null);
        if (videoPlayer == null) {
            startWakeAnimation();
        } else {
            videoPlayer.play();
            if (cutsceneAudio != null) cutsceneAudio.play();
        }
    }

    @Override
    public void render(float delta) {
        float frameDelta = Math.max(0f, Math.min(delta, 0.05f));
        boolean spacePressed = Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        if (!showingWakeAnimation && spacePressed) {
            startWakeAnimation();
        }

        if (showingWakeAnimation) {
            wakeAnimationPlayer.update();
            wakeElapsed += frameDelta;
            if (!wakeAlarmPlayed && wakeElapsed >= WAKE_ALARM_DELAY) {
                wakeAlarmPlayed = true;
                if (wakeAlarmSfx != null) {
                    wakeAlarmSfx.play(GameSettings.sfxVolume() * 0.5f);
                }
            }
            releaseCutsceneVideo();
        } else {
            videoPlayer.update();
            if (videoCompleted) {
                startWakeAnimation();
            }
        }
        preloadNextScreenTextures();
        ScreenUtils.clear(Color.BLACK);

        Viewport activeViewport = showingWakeAnimation ? wakeViewport : cutsceneViewport;
        activeViewport.apply();
        game.batch.setProjectionMatrix(camera.combined);
        game.batch.begin();
        VideoPlayer activePlayer = showingWakeAnimation ? wakeAnimationPlayer : videoPlayer;
        Texture videoTexture = activePlayer.getTexture();
        if (showingWakeAnimation) {
            if (videoTexture == null) videoTexture = wakeTransitionFallback;
            else wakeTransitionFallback = null;
        }
        if (videoTexture != null) {
            float screenWidth = activeViewport.getWorldWidth();
            float screenHeight = activeViewport.getWorldHeight();
            float scale = Math.min(screenWidth / videoTexture.getWidth(),
                screenHeight / videoTexture.getHeight());
            if (showingWakeAnimation) scale *= ROOM_SCALE;
            float width = videoTexture.getWidth() * scale;
            float height = videoTexture.getHeight() * scale;
            game.batch.draw(videoTexture, (screenWidth - width) / 2f,
                (screenHeight - height) / 2f, width, height);
        }
        game.batch.end();

        if (!transitionStarted && showingWakeAnimation
            && (wakeAnimationCompleted || wakeElapsed >= WAKE_ANIMATION_MAX_DURATION)) {
            transitionStarted = true;
            game.transitionTo(nextScreen);
        }
    }

    @Override
    public void pause() {
        if (wakeAlarmSfx != null) wakeAlarmSfx.pause();
        if (showingWakeAnimation) {
            wakeAnimationPlayer.pause();
        } else if (videoPlayer != null) {
            videoPlayer.pause();
            cutsceneAudioPausedForLifecycle = cutsceneAudio != null && cutsceneAudio.isPlaying();
            if (cutsceneAudioPausedForLifecycle) cutsceneAudio.pause();
        }
    }

    @Override
    public void resume() {
        if (wakeAlarmSfx != null) wakeAlarmSfx.resume();
        if (showingWakeAnimation) {
            wakeAnimationPlayer.resume();
        } else if (videoPlayer != null) {
            videoPlayer.resume();
            if (cutsceneAudioPausedForLifecycle) cutsceneAudio.play();
            cutsceneAudioPausedForLifecycle = false;
        }
    }

    // habang may video pa, dito na dinedecode sa background ang mga texture ng
    // kwarto/kusina at ng laban, para walang hintuan pagpasok sa gameplay
    private void preloadNextScreenTextures() {
        if (nextScreen instanceof GameScreen) {
            if (preloadFrame++ % PRELOAD_FRAME_INTERVAL == 0) {
                ((GameScreen) nextScreen).preloadBattleScreen();
            }
        }
    }

    // tapos na ang cutscene video, wala nang silbi: pakawalan agad para wala nang
    // buhatin pang mabigat sa sandaling lumipat na sa gameplay
    private void releaseCutsceneVideo() {
        if (videoPlayer == null || wakeElapsed < VIDEO_RELEASE_TIME) return;
        VideoPlayer player = videoPlayer;
        videoPlayer = null;
        wakeTransitionFallback = null;
        player.dispose();
    }

    private void startWakeAnimation() {
        if (showingWakeAnimation) return;
        wakeTransitionFallback = videoPlayer == null ? null : videoPlayer.getTexture();
        showingWakeAnimation = true;
        wakeElapsed = 0f;
        wakeAlarmPlayed = false;
        if (videoPlayer != null) videoPlayer.pause();
        if (cutsceneAudio != null) cutsceneAudio.pause();
        cutsceneAudioPausedForLifecycle = false;
        wakeAnimationPlayer.play();
    }

    private Sound loadWakeAlarmSfx() {
        FileHandle file = Gdx.files.internal(WAKE_ALARM_SFX_PATH);
        if (!file.exists()) {
            Gdx.app.error("Cutscene", "Wake-up alarm sound missing: " + file.path());
            return null;
        }
        return Gdx.audio.newSound(file);
    }

    private Music loadCutsceneAudio() {
        FileHandle file = Gdx.files.internal(AUDIO_PATH);
        if (!file.exists()) {
            Gdx.app.error("Cutscene", "Unable to find cutscene audio: " + file.path());
            return null;
        }
        Music music = Gdx.audio.newMusic(file);
        music.setLooping(false);
        music.setVolume(GameSettings.music);
        return music;
    }

    private VideoPlayer loadWakeAnimationVideo() {
        FileHandle file = Gdx.files.internal(WAKE_ANIMATION_PATH);
        VideoPlayer player = VideoPlayerCreator.createVideoPlayer();
        if (player == null) {
            throw new IllegalStateException("Unable to create the wake animation video player");
        }
        try {
            if (!player.load(file)) {
                player.dispose();
                throw new IllegalStateException("Unable to load wake animation video: " + file.path());
            }
        } catch (FileNotFoundException exception) {
            player.dispose();
            throw new IllegalStateException("Unable to load wake animation video: " + file.path(), exception);
        }
        return player;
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
                    + "; skipping the video and continuing to the wake-up sequence.");
                return null;
            }
        } catch (FileNotFoundException exception) {
            player.dispose();
            Gdx.app.error("Cutscene", "Unable to find " + file.path()
                + "; continuing to the wake-up sequence.", exception);
            return null;
        }
        player.setVolume(GameSettings.music);
        return player;
    }

    @Override
    public void resize(int width, int height) {
        cutsceneViewport.update(width, height, true);
        wakeViewport.update(width, height, true);
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
        if (videoPlayer != null) videoPlayer.pause();
        if (wakeAnimationPlayer != null) wakeAnimationPlayer.pause();
        if (cutsceneAudio != null) cutsceneAudio.pause();
        if (wakeAlarmSfx != null) wakeAlarmSfx.stop();
        cutsceneAudioPausedForLifecycle = false;
    }

    @Override
    public void dispose() {
        if (videoPlayer != null) videoPlayer.dispose();
        if (wakeAnimationPlayer != null) wakeAnimationPlayer.dispose();
        if (cutsceneAudio != null) cutsceneAudio.dispose();
        if (wakeAlarmSfx != null) wakeAlarmSfx.dispose();
    }
}
