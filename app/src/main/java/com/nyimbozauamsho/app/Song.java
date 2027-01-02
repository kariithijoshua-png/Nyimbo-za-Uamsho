package com.nyimbozauamsho.app;

public class Song {
    public final int number;
    public final String title;
    public final String lyrics;
    public final String audioId;

    public Song(int number, String title, String lyrics, String audioId) {
        this.number = number;
        this.title = title;
        this.lyrics = lyrics;
        this.audioId = audioId;
    }

    public boolean hasAudio() {
        return audioId != null && !audioId.isEmpty();
    }

    public String displayTitle() {
        return number + "." + title;
    }

    public String searchText() {
        // Include number, title and full lyrics so search finds content matches
        // while UI still only shows displayTitle().
        String body = lyrics != null ? lyrics : "";
        return (number + " " + title + " " + body).toLowerCase();
    }
}
