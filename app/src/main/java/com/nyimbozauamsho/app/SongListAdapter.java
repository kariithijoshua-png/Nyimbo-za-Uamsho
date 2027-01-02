package com.nyimbozauamsho.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class SongListAdapter extends RecyclerView.Adapter<SongListAdapter.Holder> {
    public interface OnSongClick {
        void onSongClick(int index, Song song);
    }

    private final List<Song> songs = new ArrayList<>();
    private final int layoutId;
    private final int titleViewId;
    private final OnSongClick listener;

    public SongListAdapter(int layoutId, int titleViewId, OnSongClick listener) {
        this.layoutId = layoutId;
        this.titleViewId = titleViewId;
        this.listener = listener;
    }

    public void submit(List<Song> items) {
        songs.clear();
        songs.addAll(items);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutId, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Song song = songs.get(position);
        holder.title.setText(song.displayTitle());
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSongClick(holder.getBindingAdapterPosition(), song);
            }
        });
    }

    @Override
    public int getItemCount() {
        return songs.size();
    }

    class Holder extends RecyclerView.ViewHolder {
        final TextView title;

        Holder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(titleViewId);
        }
    }
}
