package com.nyimbozauamsho.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SongRepository {
    private static SongRepository instance;
    private final List<Song> songs = new ArrayList<>();

    public static synchronized SongRepository get(Context context) {
        if (instance == null) {
            instance = new SongRepository(context.getApplicationContext());
        }
        return instance;
    }

    private SongRepository(Context context) {
        load(context);
    }

    private void load(Context context) {
        Map<Integer, String> audioIds = loadAudioIds(context);
        try (InputStream is = context.getAssets().open("songs.json");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            JSONArray array = new JSONArray(sb.toString());
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                int number = obj.getInt("number");
                songs.add(new Song(
                        number,
                        obj.getString("title"),
                        obj.optString("lyrics", ""),
                        audioIds.get(number)
                ));
            }
        } catch (Exception e) {
            songs.clear();
        }
    }

    private Map<Integer, String> loadAudioIds(Context context) {
        Map<Integer, String> ids = new HashMap<>();
        try (InputStream is = context.getAssets().open("audio.json");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            JSONObject obj = new JSONObject(sb.toString());
            JSONArray names = obj.names();
            if (names == null) {
                return ids;
            }
            for (int i = 0; i < names.length(); i++) {
                String key = names.getString(i);
                ids.put(Integer.parseInt(key), obj.getString(key));
            }
        } catch (Exception ignored) {
        }
        return ids;
    }

    public List<Song> all() {
        return Collections.unmodifiableList(songs);
    }

    public int size() {
        return songs.size();
    }

    public Song get(int index) {
        if (index < 0 || index >= songs.size()) {
            return null;
        }
        return songs.get(index);
    }

    public int indexOfNumber(int number) {
        for (int i = 0; i < songs.size(); i++) {
            if (songs.get(i).number == number) {
                return i;
            }
        }
        return 0;
    }

    public List<Song> search(String query) {
        List<Song> result = new ArrayList<>();
        if (query == null) {
            return result;
        }
        String q = query.trim().toLowerCase();
        if (q.isEmpty()) {
            return result;
        }
        for (Song song : songs) {
            String num = String.valueOf(song.number);
            String title = song.title != null ? song.title.toLowerCase() : "";
            String lyrics = song.lyrics != null ? song.lyrics.toLowerCase() : "";
            // Match number, title, or any lyric content; results still show only titles.
            if (num.startsWith(q) || title.contains(q) || lyrics.contains(q)) {
                result.add(song);
            }
        }
        return result;
    }
}
