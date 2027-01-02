package com.nyimbozauamsho.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import java.util.List;

public class MainActivity extends AppCompatActivity implements SongPagerAdapter.TouchListener {
    public static final String EXTRA_SONG_NUMBER = "song_number";

    private DrawerLayout drawerLayout;
    private ViewPager2 songPager;
    private ImageButton btnPrev;
    private ImageButton btnNext;
    private EditText searchInput;
    private RecyclerView searchResults;
    private SongPagerAdapter pagerAdapter;
    private SongListAdapter searchAdapter;
    private Prefs prefs;
    private SongRepository repository;
    private final Handler navHandler = new Handler(Looper.getMainLooper());
    private final Runnable hideNavRunnable = this::hideNavButtons;
    private boolean navVisible = true;
    private String lastTransition;
    private int pendingSongNumber = -1;
    private static final String STATE_SONG_INDEX = "song_index";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new Prefs(this);
        repository = SongRepository.get(this);
        pendingSongNumber = getIntent().getIntExtra(EXTRA_SONG_NUMBER, -1);

        drawerLayout = findViewById(R.id.drawerLayout);
        songPager = findViewById(R.id.songPager);
        btnPrev = findViewById(R.id.btnPrev);
        btnNext = findViewById(R.id.btnNext);
        searchInput = findViewById(R.id.searchInput);
        searchResults = findViewById(R.id.searchResults);

        AudioController audio = AudioController.get(this);
        pagerAdapter = new SongPagerAdapter(repository.all(), prefs.getFontSp(), audio);
        pagerAdapter.setTouchListener(this);
        audio.addListener(pagerAdapter);
        songPager.setAdapter(pagerAdapter);
        songPager.setOffscreenPageLimit(1);
        applyTransition(prefs.getTransition());
        lastTransition = prefs.getTransition();

        songPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateNavEnabled(position);
                showNavButtons();
                Song current = repository.get(position);
                if (current != null) {
                    audio.stopIfNotCurrent(current.number);
                }
            }

            @Override
            public void onPageScrollStateChanged(int state) {
                if (state == ViewPager2.SCROLL_STATE_DRAGGING) {
                    showNavButtons();
                }
            }
        });

        RecyclerView songList = findViewById(R.id.songList);
        songList.setLayoutManager(new LinearLayoutManager(this));
        SongListAdapter sidebarAdapter = new SongListAdapter(
                R.layout.item_sidebar_song,
                R.id.sidebarTitle,
                (index, song) -> {
                    goToSong(repository.indexOfNumber(song.number), false);
                    drawerLayout.closeDrawer(GravityCompat.START);
                }
        );
        sidebarAdapter.submit(repository.all());
        songList.setAdapter(sidebarAdapter);

        searchResults.setLayoutManager(new LinearLayoutManager(this));
        searchAdapter = new SongListAdapter(
                R.layout.item_search_result,
                R.id.searchTitle,
                (index, song) -> {
                    goToSong(repository.indexOfNumber(song.number), false);
                    hideSearchResults();
                    searchInput.setText("");
                    hideKeyboard();
                    searchInput.clearFocus();
                }
        );
        searchResults.setAdapter(searchAdapter);

        findViewById(R.id.btnMenu).setOnClickListener(v -> {
            hideKeyboard();
            drawerLayout.openDrawer(GravityCompat.START);
        });
        findViewById(R.id.btnSettings).setOnClickListener(v -> {
            drawerLayout.closeDrawer(GravityCompat.START);
            startActivity(new Intent(this, SettingsActivity.class));
        });

        btnPrev.setOnClickListener(v -> {
            showNavButtons();
            int current = songPager.getCurrentItem();
            if (current > 0) {
                songPager.setCurrentItem(current - 1, true);
            }
        });
        btnNext.setOnClickListener(v -> {
            showNavButtons();
            int current = songPager.getCurrentItem();
            if (current < repository.size() - 1) {
                songPager.setCurrentItem(current + 1, true);
            }
        });

        searchInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                searchInput.post(() -> {
                    searchInput.setCursorVisible(true);
                    InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT);
                    }
                });
            } else {
                searchInput.setCursorVisible(false);
            }
        });
        searchInput.setCursorVisible(false);
        searchInput.setOnClickListener(v -> {
            searchInput.setCursorVisible(true);
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT);
            }
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterSearch(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                List<Song> matches = repository.search(searchInput.getText().toString());
                if (!matches.isEmpty()) {
                    goToSong(repository.indexOfNumber(matches.get(0).number), false);
                    hideSearchResults();
                    hideKeyboard();
                    searchInput.clearFocus();
                }
                return true;
            }
            return false;
        });

        drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                hideKeyboard();
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                    return;
                }
                if (searchResults.getVisibility() == View.VISIBLE) {
                    hideSearchResults();
                    searchInput.clearFocus();
                    hideKeyboard();
                    return;
                }
                showExitDialog();
            }
        });

        updateNavEnabled(savedInstanceState != null ? savedInstanceState.getInt(STATE_SONG_INDEX, 0) : 0);
        showNavButtons();
        int startIndex = savedInstanceState != null ? savedInstanceState.getInt(STATE_SONG_INDEX, 0) : 0;
        songPager.setCurrentItem(startIndex, false);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        // Keeps the current song when the screen is re-created (e.g. after switching night mode).
        outState.putInt(STATE_SONG_INDEX, songPager.getCurrentItem());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        pendingSongNumber = intent.getIntExtra(EXTRA_SONG_NUMBER, -1);
    }

    @Override
    protected void onResume() {
        super.onResume();
        int font = prefs.getFontSp();
        pagerAdapter.setLyricsSp(font);
        String transition = prefs.getTransition();
        if (!transition.equals(lastTransition)) {
            applyTransition(transition);
            lastTransition = transition;
        }
        showNavButtons();
        if (pendingSongNumber > 0) {
            int number = pendingSongNumber;
            pendingSongNumber = -1;
            songPager.post(() -> goToSong(repository.indexOfNumber(number), false));
        }
    }

    private void applyTransition(String type) {
        songPager.setPageTransformer(PageTransformers.forType(type));
    }

    private void goToSong(int index, boolean smooth) {
        if (index < 0 || index >= repository.size()) {
            return;
        }
        songPager.setCurrentItem(index, smooth);
        showNavButtons();
    }

    private void filterSearch(String query) {
        List<Song> matches = repository.search(query);
        if (matches.isEmpty()) {
            hideSearchResults();
            return;
        }
        searchAdapter.submit(matches);
        android.widget.FrameLayout.LayoutParams params =
                (android.widget.FrameLayout.LayoutParams) searchResults.getLayoutParams();
        params.height = android.widget.FrameLayout.LayoutParams.WRAP_CONTENT;
        searchResults.setLayoutParams(params);
        searchResults.setVisibility(View.VISIBLE);
        int max = (int) (getResources().getDisplayMetrics().density * 264);
        searchResults.post(() -> {
            if (searchResults.getHeight() > max) {
                params.height = max;
                searchResults.setLayoutParams(params);
            }
        });
    }

    private void hideSearchResults() {
        searchResults.setVisibility(View.GONE);
    }

    private void hideKeyboard() {
        View view = getCurrentFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && view != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    private void updateNavEnabled(int position) {
        btnPrev.setAlpha(position == 0 ? 0.35f : 1f);
        btnNext.setAlpha(position >= repository.size() - 1 ? 0.35f : 1f);
        btnPrev.setEnabled(position > 0);
        btnNext.setEnabled(position < repository.size() - 1);
    }

    private void showNavButtons() {
        navVisible = true;
        btnPrev.animate().cancel();
        btnNext.animate().cancel();
        btnPrev.setVisibility(View.VISIBLE);
        btnNext.setVisibility(View.VISIBLE);
        btnPrev.setAlpha(songPager.getCurrentItem() == 0 ? 0.35f : 1f);
        btnNext.setAlpha(songPager.getCurrentItem() >= repository.size() - 1 ? 0.35f : 1f);
        navHandler.removeCallbacks(hideNavRunnable);
        navHandler.postDelayed(hideNavRunnable, 2000);
    }

    private void hideNavButtons() {
        navVisible = false;
        btnPrev.animate().alpha(0f).setDuration(200).withEndAction(() -> {
            if (!navVisible) {
                btnPrev.setVisibility(View.INVISIBLE);
            }
        }).start();
        btnNext.animate().alpha(0f).setDuration(200).withEndAction(() -> {
            if (!navVisible) {
                btnNext.setVisibility(View.INVISIBLE);
            }
        }).start();
    }

    @Override
    public void onContentTouched() {
        if (searchResults.getVisibility() == View.VISIBLE) {
            hideSearchResults();
            searchInput.clearFocus();
            hideKeyboard();
        }
        showNavButtons();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getAction() == MotionEvent.ACTION_DOWN) {
            if (isTouchInsideView(searchResults, ev) || isTouchInsideView(searchInput, ev)) {
                return super.dispatchTouchEvent(ev);
            }
            showNavButtons();
        }
        return super.dispatchTouchEvent(ev);
    }

    private boolean isTouchInsideView(View view, MotionEvent ev) {
        if (view.getVisibility() != View.VISIBLE) {
            return false;
        }
        int[] loc = new int[2];
        view.getLocationOnScreen(loc);
        float x = ev.getRawX();
        float y = ev.getRawY();
        return x >= loc[0] && x <= loc[0] + view.getWidth()
                && y >= loc[1] && y <= loc[1] + view.getHeight();
    }

    private void showExitDialog() {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setMessage(R.string.exit_question)
                .setNegativeButton(R.string.no, (d, which) -> d.dismiss())
                .setPositiveButton(R.string.yes, (d, which) -> finishAffinity())
                .create();
        dialog.show();
        View messageView = dialog.findViewById(android.R.id.message);
        if (messageView instanceof android.widget.TextView) {
            ((android.widget.TextView) messageView).setGravity(android.view.Gravity.CENTER);
            ((android.widget.TextView) messageView).setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(getResources().getColor(R.color.dialog_button, getTheme()));
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(getResources().getColor(R.color.dialog_button, getTheme()));
    }

    @Override
    protected void onDestroy() {
        navHandler.removeCallbacksAndMessages(null);
        AudioController.get(this).removeListener(pagerAdapter);
        AudioController.get(this).release();
        super.onDestroy();
    }
}
