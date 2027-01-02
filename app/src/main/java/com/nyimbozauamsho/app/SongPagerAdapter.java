package com.nyimbozauamsho.app;

import android.content.Context;
import android.text.Spanned;
import android.util.SparseArray;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.text.HtmlCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class SongPagerAdapter extends RecyclerView.Adapter<SongPagerAdapter.Holder>
        implements AudioController.Listener {
    public interface TouchListener {
        void onContentTouched();
    }

    private static final int SEEK_MAX = 1000;

    private final List<Song> songs;
    private final AudioController audio;
    private final SparseArray<Holder> holders = new SparseArray<>();
    private int lyricsSp;
    private TouchListener touchListener;
    private Prefs prefs;

    public SongPagerAdapter(List<Song> songs, int lyricsSp, AudioController audio) {
        this.songs = songs;
        this.lyricsSp = lyricsSp;
        this.audio = audio;
        setHasStableIds(true);
    }

    public void setTouchListener(TouchListener listener) {
        this.touchListener = listener;
    }

    public void setLyricsSp(int size) {
        this.lyricsSp = size;
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return songs.get(position).number;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (prefs == null) {
            prefs = new Prefs(parent.getContext().getApplicationContext());
        }
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_song_page, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Song song = songs.get(position);
        holder.boundNumber = song.number;
        holders.put(song.number, holder);
        holder.title.setText(song.displayTitle());
        bindFavorite(holder, song);
        holder.lyrics.setText(formatLyrics(song.lyrics), TextView.BufferType.SPANNABLE);
        holder.lyrics.setTextSize(TypedValue.COMPLEX_UNIT_SP, lyricsSp);
        holder.lyrics.setLineSpacing(0f, 1.0f);
        holder.scroll.scrollTo(0, 0);
        View.OnTouchListener listener = (v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN && touchListener != null) {
                touchListener.onContentTouched();
            }
            return false;
        };
        holder.itemView.setOnTouchListener(listener);
        holder.scroll.setOnTouchListener(listener);
        holder.lyrics.setOnTouchListener(listener);
        holder.title.setOnTouchListener(listener);

        if (!song.hasAudio()) {
            holder.audioBar.setVisibility(View.GONE);
            holder.audioDivider.setVisibility(View.GONE);
            holder.btnDownload.setOnClickListener(null);
            holder.btnPlay.setOnClickListener(null);
            holder.audioSeek.setOnSeekBarChangeListener(null);
            return;
        }

        holder.audioBar.setVisibility(View.VISIBLE);
        holder.audioDivider.setVisibility(View.VISIBLE);
        applyState(holder, audio.stateFor(song.number, true));
        holder.btnDownload.setOnClickListener(v -> {
            if (touchListener != null) {
                touchListener.onContentTouched();
            }
            AudioController.State state = audio.stateFor(song.number, true);
            if (state == AudioController.State.IDLE || state == AudioController.State.FAILED) {
                audio.download(song.number, song.audioId);
            }
        });
        holder.btnPlay.setOnClickListener(v -> {
            if (touchListener != null) {
                touchListener.onContentTouched();
            }
            AudioController.State state = audio.stateFor(song.number, true);
            if (state == AudioController.State.READY
                    || state == AudioController.State.PLAYING
                    || state == AudioController.State.PAUSED) {
                audio.togglePlay(song.number);
            }
        });
        holder.audioSeek.setOnTouchListener((v, event) -> {
            v.getParent().requestDisallowInterceptTouchEvent(true);
            if (event.getAction() == MotionEvent.ACTION_DOWN && touchListener != null) {
                touchListener.onContentTouched();
            }
            return false;
        });
        holder.audioSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) {
                    return;
                }
                int duration = audio.durationMs(holder.boundNumber);
                holder.audioPosition.setText(formatTime((int) (progress / (float) SEEK_MAX * duration)));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                holder.seeking = true;
                if (touchListener != null) {
                    touchListener.onContentTouched();
                }
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                int duration = audio.durationMs(holder.boundNumber);
                int target = (int) (seekBar.getProgress() / (float) SEEK_MAX * duration);
                audio.seekTo(holder.boundNumber, target);
                holder.seeking = false;
            }
        });
    }

    private void bindFavorite(Holder holder, Song song) {
        showFavoriteState(holder, prefs.isFavorite(song.number), false);
        holder.btnFavorite.setOnClickListener(v -> {
            if (touchListener != null) {
                touchListener.onContentTouched();
            }
            boolean nowFavorite = prefs.toggleFavorite(song.number);
            showFavoriteState(holder, nowFavorite, true);
        });
    }

    private void showFavoriteState(Holder holder, boolean favorite, boolean animate) {
        Context context = holder.itemView.getContext();
        holder.btnFavorite.setImageResource(favorite ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
        holder.btnFavorite.setContentDescription(context.getString(
                favorite ? R.string.favorite_remove : R.string.favorite_add));
        if (animate) {
            holder.btnFavorite.setScaleX(0.7f);
            holder.btnFavorite.setScaleY(0.7f);
            holder.btnFavorite.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
        }
    }

    @Override
    public void onViewRecycled(@NonNull Holder holder) {
        if (holders.get(holder.boundNumber) == holder) {
            holders.remove(holder.boundNumber);
        }
        super.onViewRecycled(holder);
    }

    @Override
    public int getItemCount() {
        return songs.size();
    }

    @Override
    public void onStateChanged(int songNumber, AudioController.State state) {
        Holder holder = holders.get(songNumber);
        if (holder != null && holder.boundNumber == songNumber) {
            applyState(holder, state);
        }
    }

    @Override
    public void onProgress(int songNumber, int positionMs, int durationMs) {
        Holder holder = holders.get(songNumber);
        if (holder == null || holder.boundNumber != songNumber || holder.seeking) {
            return;
        }
        updateSeek(holder, positionMs, durationMs);
    }

    @Override
    public void onDownloadProgress(int songNumber, int percent) {
        Holder holder = holders.get(songNumber);
        if (holder == null || holder.boundNumber != songNumber) {
            return;
        }
        holder.btnDownload.setText(holder.itemView.getContext()
                .getString(R.string.audio_downloading_percent, percent));
    }

    private void applyState(Holder holder, AudioController.State state) {
        holder.btnDownload.setEnabled(true);
        holder.btnPlay.setEnabled(false);
        holder.btnDownload.setAlpha(1f);
        holder.btnPlay.setAlpha(0.45f);
        holder.btnDownload.setText(R.string.audio_download);
        holder.btnPlay.setText(R.string.audio_play);
        holder.btnPlay.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_play, 0, 0, 0);
        holder.seekRow.setVisibility(View.GONE);
        holder.audioSeek.setEnabled(false);

        switch (state) {
            case DOWNLOADING:
                holder.btnDownload.setEnabled(false);
                holder.btnDownload.setAlpha(0.7f);
                holder.btnDownload.setText(holder.itemView.getContext()
                        .getString(R.string.audio_downloading_percent, audio.downloadPercent(holder.boundNumber)));
                break;
            case READY:
                holder.btnDownload.setEnabled(false);
                holder.btnDownload.setAlpha(0.7f);
                holder.btnDownload.setText(R.string.audio_downloaded);
                holder.btnPlay.setEnabled(true);
                holder.btnPlay.setAlpha(1f);
                holder.seekRow.setVisibility(View.VISIBLE);
                updateSeek(holder, 0, audio.durationMs(holder.boundNumber));
                break;
            case PLAYING:
                holder.btnDownload.setEnabled(false);
                holder.btnDownload.setAlpha(0.7f);
                holder.btnDownload.setText(R.string.audio_downloaded);
                holder.btnPlay.setEnabled(true);
                holder.btnPlay.setAlpha(1f);
                holder.btnPlay.setText(R.string.audio_pause);
                holder.btnPlay.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_pause, 0, 0, 0);
                holder.seekRow.setVisibility(View.VISIBLE);
                holder.audioSeek.setEnabled(true);
                updateSeek(holder, audio.positionMs(holder.boundNumber), audio.durationMs(holder.boundNumber));
                break;
            case PAUSED:
                holder.btnDownload.setEnabled(false);
                holder.btnDownload.setAlpha(0.7f);
                holder.btnDownload.setText(R.string.audio_downloaded);
                holder.btnPlay.setEnabled(true);
                holder.btnPlay.setAlpha(1f);
                holder.btnPlay.setText(R.string.audio_play);
                holder.seekRow.setVisibility(View.VISIBLE);
                holder.audioSeek.setEnabled(true);
                updateSeek(holder, audio.positionMs(holder.boundNumber), audio.durationMs(holder.boundNumber));
                break;
            case FAILED:
                holder.btnDownload.setEnabled(true);
                holder.btnDownload.setText(R.string.audio_failed);
                break;
            default:
                break;
        }
    }

    private void updateSeek(Holder holder, int positionMs, int durationMs) {
        int safeDuration = Math.max(durationMs, 0);
        int safePosition = Math.max(0, Math.min(positionMs, safeDuration));
        holder.audioDuration.setText(formatTime(safeDuration));
        holder.audioPosition.setText(formatTime(safePosition));
        if (!holder.seeking) {
            int progress = safeDuration <= 0 ? 0 : (int) (safePosition * (long) SEEK_MAX / safeDuration);
            holder.audioSeek.setProgress(progress);
        }
    }

    private static Spanned formatLyrics(String lyrics) {
        if (lyrics == null || lyrics.isEmpty()) {
            return HtmlCompat.fromHtml("", HtmlCompat.FROM_HTML_MODE_LEGACY);
        }
        String[] lines = lyrics.split("\n", -1);
        StringBuilder html = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                html.append("<br>");
            }
            String line = lines[i];
            String escaped = line.replace("&", "&amp;")
                    .replace("<i>", "\u0001")
                    .replace("</i>", "\u0002")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\u0001", "<i>")
                    .replace("\u0002", "</i>");
            if (line.trim().startsWith("KIITIKIO")) {
                html.append("<b>").append(escaped).append("</b>");
            } else {
                html.append(escaped);
            }
        }
        return HtmlCompat.fromHtml(html.toString(), HtmlCompat.FROM_HTML_MODE_LEGACY);
    }

    private static String formatTime(int millis) {
        int totalSeconds = Math.max(millis, 0) / 1000;
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format(Locale.US, "%d:%02d", minutes, seconds);
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final ImageButton btnFavorite;
        final TextView lyrics;
        final NestedScrollView scroll;
        final View audioBar;
        final View audioDivider;
        final View seekRow;
        final Button btnDownload;
        final Button btnPlay;
        final SeekBar audioSeek;
        final TextView audioPosition;
        final TextView audioDuration;
        int boundNumber;
        boolean seeking;

        Holder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.songTitle);
            btnFavorite = itemView.findViewById(R.id.btnFavorite);
            lyrics = itemView.findViewById(R.id.songLyrics);
            scroll = itemView.findViewById(R.id.lyricsScroll);
            audioBar = itemView.findViewById(R.id.audioBar);
            audioDivider = itemView.findViewById(R.id.audioDivider);
            seekRow = itemView.findViewById(R.id.seekRow);
            btnDownload = itemView.findViewById(R.id.btnDownload);
            btnPlay = itemView.findViewById(R.id.btnPlay);
            audioSeek = itemView.findViewById(R.id.audioSeek);
            audioPosition = itemView.findViewById(R.id.audioPosition);
            audioDuration = itemView.findViewById(R.id.audioDuration);
        }
    }
}
