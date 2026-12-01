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
 * Background na pag-decode ng mga larawan, paisa-isang upload sa GPU kada frame.
 *
 * Dati kasi, bawat texture na binubuo sa render thread ay humihinto ng 20-250 ms
 * (ang background nga lang ay ~255 ms), kaya lumalabas na "pauses" sa kusina,
 * sa kwarto, at kahit sa wake-up video. Dito, ang mabigat na PNG/JPEG decode ay
 * nasa sariling thread, at tanging maliit na GL upload lang ang natitira sa
 * render thread.
 */
public final class TextureStream {
    // isang upload kada frame para hindi mabigat sa GPU sa iisang frame
    private static final int UPLOADS_PER_FRAME = 1;

    private static final Deque<Request> queue = new ArrayDeque<>();
    private static final Map<String, Pixmap> decoded = new HashMap<>();
    private static final Map<String, Boolean> decodedMipmaps = new HashMap<>();
    private static final Map<String, Texture> uploaded = new HashMap<>();
    private static final Set<String> tracked = new HashSet<>();
    // O(1) na pagtingin kung may naka-queue pa: dati sinusuri paisa-isa ang buong
    // queue kada path, kada frame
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

    /** Isang beses lang bawat path; hindi na ito inuulit kahit tawagin kada frame. */
    public static synchronized void request(String path, boolean mipmaps) {
        if (path == null || !tracked.add(path)) return;
        pending.add(path);
        queue.addLast(new Request(path, mipmaps));
        startWorker();
        TextureStream.class.notifyAll();
    }

    /** Tawagin kada frame sa render thread: dito lang nangyayari ang GL upload. */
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

    /** Kunin ang na-upload nang texture (wala na ito sa pangangalaga ng stream). */
    public static Texture take(String path) {
        if (path == null) return null;
        synchronized (TextureStream.class) {
            return uploaded.remove(path);
        }
    }

    /** May naka-queue pa o naka-decode pa lang, hindi pa na-upload. */
    public static synchronized boolean isPending(String path) {
        return pending.contains(path);
    }

    public static synchronized int pendingCount() {
        return queue.size() + decoded.size();
    }

    /** Pakawalan ang lahat ng hindi pa nagamit (tuwing lumalabas ng gameplay). */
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
