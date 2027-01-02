package com.nyimbozauamsho.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** "Nyimbo pendwa": the songs the user marked with the heart icon. */
public class FavoritesActivity extends AppCompatActivity {
    private Prefs prefs;
    private SongRepository repository;
    private FavoritesAdapter adapter;
    private TextView emptyView;
    private RecyclerView listView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorites);

        prefs = new Prefs(this);
        repository = SongRepository.get(this);
        emptyView = findViewById(R.id.favoritesEmpty);
        listView = findViewById(R.id.favoritesList);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        adapter = new FavoritesAdapter();
        listView.setLayoutManager(new LinearLayoutManager(this));
        listView.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        List<Song> favorites = new ArrayList<>();
        List<Integer> numbers = prefs.getFavoriteNumbers();
        for (Song song : repository.all()) {
            if (numbers.contains(song.number)) {
                favorites.add(song);
            }
        }
        adapter.submit(favorites);
        updateEmptyState();
    }

    private void updateEmptyState() {
        boolean empty = adapter.getItemCount() == 0;
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        listView.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    /** Opens the song on the lyrics page; MainActivity is brought back to the front. */
    private void openSong(Song song) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_SONG_NUMBER, song.number);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
    }

    private class FavoritesAdapter extends RecyclerView.Adapter<FavoritesAdapter.Holder> {
        private final List<Song> items = new ArrayList<>();

        void submit(List<Song> songs) {
            items.clear();
            items.addAll(songs);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_favorite_song, parent, false);
            return new Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            Song song = items.get(position);
            holder.title.setText(song.displayTitle());
            holder.itemView.setOnClickListener(v -> openSong(song));
            holder.remove.setOnClickListener(v -> {
                int index = holder.getBindingAdapterPosition();
                if (index == RecyclerView.NO_POSITION) {
                    return;
                }
                prefs.toggleFavorite(song.number);
                items.remove(index);
                notifyItemRemoved(index);
                updateEmptyState();
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView title;
            final ImageButton remove;

            Holder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.favoriteTitle);
                remove = itemView.findViewById(R.id.btnRemoveFavorite);
            }
        }
    }
}
