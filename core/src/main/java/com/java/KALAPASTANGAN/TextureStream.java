package com.java.KALAPASTANGAN;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Decodes images on a worker thread and uploads at most one texture to the GPU per frame.
 *
 * Creating textures directly on the render thread caused noticeable pauses during
 * scene transitions. This stream moves PNG/JPEG decoding to a worker thread and
 * leaves OpenGL texture creation on the render thread.
 */
public final class TextureStream {
    // Limit uploads to reduce per-frame GPU and render-thread spikes.
    private static final int UPLOADS_PER_FRAME = 1;

    private static final Deque<Request> queue = new ArrayDeque<>();
    private static final Map<String, Pixmap> decoded = new HashMap<>();
    private static final Map<String, Boolean> decodedMipmaps = new HashMap<>();
    private static final Map<String, Texture> uploaded = new HashMap<>();
    private static final Set<String> tracked = new HashSet<>();
    // Track queued and decoded paths for constant-time pending checks.
    private static final Set<String> pending = new HashSet<>();
    private static Thread worker;

    private static final class Request {
        final String path;
        final boolean mipmaps;

        Request(String path, boolean mipmaps) {
            this.path = path;
            this.mipmaps = mipmaps;
        }
    }

    private TextureStream() {
    }

    public static void request(String path) {
        request(path, true);
    }

    /** Queue each asset path at most once until all queued work is released. */
    public static synchronized void request(String path, boolean mipmaps) {
        if (path == null || !tracked.add(path)) return;
        pending.add(path);
        queue.addLast(new Request(path, mipmaps));
        startWorker();
        TextureStream.class.notifyAll();
    }

    /** Call once per frame on the render thread; OpenGL uploads happen here. */
    public static void pump() {
        for (int i = 0; i < UPLOADS_PER_FRAME; i++) {
            String path;
            Pixmap pixmap;
            boolean mipmaps;
            synchronized (TextureStream.class) {
                if (decoded.isEmpty()) return;
                path = decoded.keySet().iterator().next();
                pixmap = decoded.remove(path);
                mipmaps = Boolean.TRUE.equals(decodedMipmaps.remove(path));
            }
            if (pixmap == null) continue;
            Texture texture = new Texture(pixmap, mipmaps);
            pixmap.dispose();
            synchronized (TextureStream.class) {
                uploaded.put(path, texture);
                pending.remove(path);
            }
        }
    }

    /** Remove and return an uploaded texture; ownership transfers to the caller. */
    public static Texture take(String path) {
        if (path == null) return null;
        synchronized (TextureStream.class) {
            return uploaded.remove(path);
        }
    }

    /** Return whether the path is queued or decoded but not yet uploaded. */
    public static synchronized boolean isPending(String path) {
        return pending.contains(path);
    }

    public static synchronized int pendingCount() {
        return queue.size() + decoded.size();
    }

    /** Dispose unused textures and clear pending work when leaving gameplay. */
    public static synchronized void releaseAll() {
        for (Texture texture : uploaded.values()) texture.dispose();
        uploaded.clear();
        for (Pixmap pixmap : decoded.values()) pixmap.dispose();
        decoded.clear();
        decodedMipmaps.clear();
        queue.clear();
        tracked.clear();
        pending.clear();
    }

    private static void startWorker() {
        if (worker != null) return;
        worker = new Thread(new Runnable() {
            @Override
            public void run() {
                while (true) {
                    Request request;
                    synchronized (TextureStream.class) {
                        while (queue.isEmpty()) {
                            try {
                                TextureStream.class.wait();
                            } catch (InterruptedException interrupted) {
                                return;
                            }
                        }
                        request = queue.pollFirst();
                    }
                    Pixmap pixmap = null;
                    try {
                        pixmap = new Pixmap(Gdx.files.internal(request.path));
                    } catch (Throwable failure) {
                        Gdx.app.error("TextureStream", "Unable to decode " + request.path, failure);
                    }
                    synchronized (TextureStream.class) {
                        if (pixmap != null) {
                            decoded.put(request.path, pixmap);
                            decodedMipmaps.put(request.path, request.mipmaps);
                        } else {
                            tracked.remove(request.path);
                            pending.remove(request.path);
                        }
                    }
                }
            }
        }, "texture-stream");
        worker.setDaemon(true);
        worker.start();
    }
}
