package com.nyimbozauamsho.app;

import android.content.Context;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.util.SparseIntArray;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AudioController {
    public enum State {
        HIDDEN,
        IDLE,
        DOWNLOADING,
        READY,
        PLAYING,
        PAUSED,
        FAILED
    }

    public interface Listener {
        void onStateChanged(int songNumber, State state);

        default void onProgress(int songNumber, int positionMs, int durationMs) {
        }

        default void onDownloadProgress(int songNumber, int percent) {
        }
    }

    private static final Pattern CONFIRM = Pattern.compile("confirm=([0-9A-Za-z_-]+)");
    private static final Pattern UUID = Pattern.compile("name=\"uuid\"\\s+value=\"([^\"]+)\"");
    private static volatile AudioController instance;

    private final Context app;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<Listener> listeners = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final Set<Integer> downloading = Collections.synchronizedSet(new HashSet<>());
    private final SparseIntArray durationCache = new SparseIntArray();
    private final SparseIntArray downloadPercents = new SparseIntArray();
    private MediaPlayer player;
    private int playingNumber = -1;
    private boolean paused;
    private final Runnable progressTick = new Runnable() {
        @Override
        public void run() {
            if (player != null && playingNumber > 0 && !paused) {
                try {
                    notifyProgress(playingNumber, player.getCurrentPosition(), player.getDuration());
                } catch (Exception ignored) {
                }
                main.postDelayed(this, 250);
            }
        }
    };

    public static AudioController get(Context context) {
        if (instance == null) {
            synchronized (AudioController.class) {
                if (instance == null) {
                    instance = new AudioController(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private AudioController(Context app) {
        this.app = app;
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    public File fileFor(int songNumber) {
        File dir = app.getExternalFilesDir(null);
        if (dir == null) {
            dir = app.getFilesDir();
        }
        File audioDir = new File(dir, "audio");
        if (!audioDir.exists()) {
            audioDir.mkdirs();
        }
        return new File(audioDir, "wimbo_" + songNumber + ".mp3");
    }

    public boolean isDownloaded(int songNumber) {
        File file = fileFor(songNumber);
        return file.exists() && file.length() > 1024;
    }

    public State stateFor(int songNumber, boolean hasAudio) {
        if (!hasAudio) {
            return State.HIDDEN;
        }
        if (downloading.contains(songNumber)) {
            return State.DOWNLOADING;
        }
        if (playingNumber == songNumber && player != null) {
            return paused ? State.PAUSED : State.PLAYING;
        }
        if (isDownloaded(songNumber)) {
            return State.READY;
        }
        return State.IDLE;
    }

    public void download(int songNumber, String fileId) {
        if (fileId == null || fileId.isEmpty() || downloading.contains(songNumber)) {
            return;
        }
        downloading.add(songNumber);
        downloadPercents.put(songNumber, 0);
        notifyDownloadProgress(songNumber, 0);
        notifyState(songNumber, State.DOWNLOADING);
        executor.execute(() -> {
            File dest = fileFor(songNumber);
            File temp = new File(dest.getParentFile(), dest.getName() + ".part");
            try {
                downloadDrive(fileId, temp, songNumber);
                if (temp.length() < 1024 || !looksLikeAudio(temp)) {
                    throw new IOException("empty");
                }
                if (dest.exists()) {
                    dest.delete();
                }
                if (!temp.renameTo(dest)) {
                    throw new IOException("rename");
                }
                downloading.remove(songNumber);
                downloadPercents.delete(songNumber);
                notifyState(songNumber, State.READY);
            } catch (Exception e) {
                if (temp.exists()) {
                    temp.delete();
                }
                downloading.remove(songNumber);
                downloadPercents.delete(songNumber);
                notifyState(songNumber, State.FAILED);
            }
        });
    }

    public int downloadPercent(int songNumber) {
        return downloadPercents.get(songNumber, 0);
    }

    public int durationMs(int songNumber) {
        if (playingNumber == songNumber && player != null) {
            try {
                int duration = player.getDuration();
                if (duration > 0) {
                    durationCache.put(songNumber, duration);
                    return duration;
                }
            } catch (Exception ignored) {
            }
        }
        int cached = durationCache.get(songNumber, -1);
        if (cached > 0) {
            return cached;
        }
        if (!isDownloaded(songNumber)) {
            return 0;
        }
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(fileFor(songNumber).getAbsolutePath());
            String value = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            int duration = value == null ? 0 : Integer.parseInt(value);
            if (duration > 0) {
                durationCache.put(songNumber, duration);
            }
            return Math.max(duration, 0);
        } catch (Exception e) {
            return 0;
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {
            }
        }
    }

    public int positionMs(int songNumber) {
        if (playingNumber == songNumber && player != null) {
            try {
                return Math.max(player.getCurrentPosition(), 0);
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    public void seekTo(int songNumber, int positionMs) {
        if (playingNumber != songNumber || player == null) {
            return;
        }
        try {
            int duration = player.getDuration();
            int clamped = Math.max(0, Math.min(positionMs, Math.max(duration, 0)));
            player.seekTo(clamped);
            notifyProgress(songNumber, clamped, duration);
        } catch (Exception ignored) {
        }
    }

    public void togglePlay(int songNumber) {
        if (!isDownloaded(songNumber)) {
            return;
        }
        if (playingNumber == songNumber && player != null) {
            if (paused) {
                player.start();
                paused = false;
                notifyState(songNumber, State.PLAYING);
                startProgress();
            } else {
                player.pause();
                paused = true;
                stopProgress();
                notifyState(songNumber, State.PAUSED);
                try {
                    notifyProgress(songNumber, player.getCurrentPosition(), player.getDuration());
                } catch (Exception ignored) {
                }
            }
            return;
        }
        stopInternal();
        try {
            player = new MediaPlayer();
            player.setDataSource(fileFor(songNumber).getAbsolutePath());
            player.setOnCompletionListener(mp -> {
                int finished = playingNumber;
                int duration = durationMs(finished);
                stopInternal();
                notifyProgress(finished, duration, duration);
                notifyState(finished, isDownloaded(finished) ? State.READY : State.IDLE);
            });
            player.prepare();
            player.start();
            playingNumber = songNumber;
            paused = false;
            durationCache.put(songNumber, player.getDuration());
            notifyState(songNumber, State.PLAYING);
            startProgress();
        } catch (Exception e) {
            stopInternal();
            notifyState(songNumber, State.FAILED);
        }
    }

    public void stopIfNotCurrent(int songNumber) {
        if (playingNumber > 0 && playingNumber != songNumber) {
            stopInternal();
        }
    }

    public void release() {
        stopInternal();
        listeners.clear();
    }

    private void stopInternal() {
        int previous = playingNumber;
        stopProgress();
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            try {
                player.release();
            } catch (Exception ignored) {
            }
            player = null;
        }
        playingNumber = -1;
        paused = false;
        if (previous > 0) {
            notifyState(previous, isDownloaded(previous) ? State.READY : State.IDLE);
        }
    }

    private void startProgress() {
        main.removeCallbacks(progressTick);
        main.post(progressTick);
    }

    private void stopProgress() {
        main.removeCallbacks(progressTick);
    }

    private void notifyState(int songNumber, State state) {
        main.post(() -> {
            for (Listener listener : listeners) {
                listener.onStateChanged(songNumber, state);
            }
        });
    }

    private void notifyProgress(int songNumber, int positionMs, int durationMs) {
        main.post(() -> {
            for (Listener listener : listeners) {
                listener.onProgress(songNumber, positionMs, durationMs);
            }
        });
    }

    private void notifyDownloadProgress(int songNumber, int percent) {
        int clamped = Math.max(0, Math.min(percent, 100));
        main.post(() -> {
            for (Listener listener : listeners) {
                listener.onDownloadProgress(songNumber, clamped);
            }
        });
    }

    private void downloadDrive(String fileId, File dest, int songNumber) throws IOException {
        String url = "https://drive.usercontent.google.com/download?id=" + fileId
                + "&export=download&confirm=t";
        String cookies = "";
        for (int attempt = 0; attempt < 3; attempt++) {
            HttpURLConnection conn = open(url, cookies);
            int code = conn.getResponseCode();
            if (code >= 300 && code < 400) {
                String location = conn.getHeaderField("Location");
                cookies = mergeCookies(cookies, conn.getHeaderField("Set-Cookie"));
                conn.disconnect();
                if (location == null) {
                    throw new IOException("redirect");
                }
                url = location;
                continue;
            }
            if (code != 200) {
                conn.disconnect();
                throw new IOException("http " + code);
            }
            String contentType = conn.getContentType();
            cookies = mergeCookies(cookies, conn.getHeaderField("Set-Cookie"));
            if (contentType != null && contentType.toLowerCase().contains("text/html")) {
                String html = readLimited(conn.getInputStream(), 256_000);
                conn.disconnect();
                String next = nextDriveUrl(html, fileId);
                if (next == null) {
                    throw new IOException("html");
                }
                url = next;
                continue;
            }
            long contentLength = conn.getContentLengthLong();
            if (contentLength <= 0) {
                try {
                    contentLength = Long.parseLong(conn.getHeaderField("Content-Length"));
                } catch (Exception ignored) {
                    contentLength = -1;
                }
            }
            try (InputStream in = conn.getInputStream();
                 FileOutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[8192];
                long copied = 0;
                int lastPercent = -1;
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    copied += n;
                    int percent = contentLength > 0
                            ? (int) Math.min(99, copied * 100L / contentLength)
                            : Math.min(99, (int) (copied / 32768));
                    if (percent != lastPercent) {
                        lastPercent = percent;
                        downloadPercents.put(songNumber, percent);
                        notifyDownloadProgress(songNumber, percent);
                    }
                }
                downloadPercents.put(songNumber, 100);
                notifyDownloadProgress(songNumber, 100);
            } finally {
                conn.disconnect();
            }
            return;
        }
        throw new IOException("retries");
    }

    private HttpURLConnection open(String urlStr, String cookies) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(60000);
        conn.setRequestProperty("User-Agent", "Mozilla/5.0");
        if (cookies != null && !cookies.isEmpty()) {
            conn.setRequestProperty("Cookie", cookies);
        }
        return conn;
    }

    private String nextDriveUrl(String html, String fileId) {
        Matcher confirm = CONFIRM.matcher(html);
        Matcher uuid = UUID.matcher(html);
        String confirmToken = confirm.find() ? confirm.group(1) : "t";
        if (uuid.find()) {
            return "https://drive.usercontent.google.com/download?id=" + fileId
                    + "&export=download&confirm=" + confirmToken
                    + "&uuid=" + uuid.group(1);
        }
        if (html.contains("uc-download-link") || html.contains("confirm=")) {
            return "https://drive.google.com/uc?export=download&confirm=" + confirmToken
                    + "&id=" + fileId;
        }
        return null;
    }

    private String readLimited(InputStream in, int max) throws IOException {
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[4096];
        int total = 0;
        int n;
        while (total < max && (n = in.read(buf)) != -1) {
            sb.append(new String(buf, 0, n));
            total += n;
        }
        return sb.toString();
    }

    private boolean looksLikeAudio(File file) {
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] head = new byte[24];
            int n = in.read(head);
            if (n < 3) {
                return false;
            }
            String text = new String(head, 0, n, StandardCharsets.ISO_8859_1).toLowerCase();
            return !text.contains("<html") && !text.contains("<!doctype");
        } catch (Exception e) {
            return false;
        }
    }

    private String mergeCookies(String existing, String setCookie) {
        if (setCookie == null || setCookie.isEmpty()) {
            return existing;
        }
        String value = setCookie.split(";", 2)[0];
        if (existing == null || existing.isEmpty()) {
            return value;
        }
        return existing + "; " + value;
    }
}
