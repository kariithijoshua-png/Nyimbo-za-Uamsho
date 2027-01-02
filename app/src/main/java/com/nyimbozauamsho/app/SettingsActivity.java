package com.nyimbozauamsho.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

public class SettingsActivity extends AppCompatActivity {
    private Prefs prefs;
    private TextView fontSizeValue;
    private ImageView checkFlip;
    private ImageView checkSlide;
    private ImageView checkFade;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = new Prefs(this);
        fontSizeValue = findViewById(R.id.fontSizeValue);
        checkFlip = findViewById(R.id.checkFlip);
        checkSlide = findViewById(R.id.checkSlide);
        checkFade = findViewById(R.id.checkFade);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.optionFavorites).setOnClickListener(
                v -> startActivity(new Intent(this, FavoritesActivity.class)));
        SwitchCompat nightSwitch = findViewById(R.id.switchNightMode);
        nightSwitch.setChecked(prefs.isNightMode());
        nightSwitch.setOnCheckedChangeListener((button, checked) -> {
            prefs.setNightMode(checked);
            NyimboApp.applyNightMode(checked);   // AppCompat re-creates the screens with the new colours
        });
        findViewById(R.id.optionNightMode).setOnClickListener(v -> nightSwitch.toggle());
        findViewById(R.id.btnFontMinus).setOnClickListener(v -> changeFont(-1));
        findViewById(R.id.btnFontPlus).setOnClickListener(v -> changeFont(1));
        findViewById(R.id.optionFlip).setOnClickListener(v -> setTransition(Prefs.TRANSITION_FLIP));
        findViewById(R.id.optionSlide).setOnClickListener(v -> setTransition(Prefs.TRANSITION_SLIDE));
        findViewById(R.id.optionFade).setOnClickListener(v -> setTransition(Prefs.TRANSITION_FADE));

        refreshFont();
        refreshTransition();
    }

    private void changeFont(int delta) {
        prefs.setFontSp(prefs.getFontSp() + delta);
        refreshFont();
    }

    private void setTransition(String type) {
        prefs.setTransition(type);
        refreshTransition();
    }

    private void refreshFont() {
        fontSizeValue.setText(prefs.getFontSp() + "sp");
    }

    private void refreshTransition() {
        String type = prefs.getTransition();
        checkFlip.setVisibility(Prefs.TRANSITION_FLIP.equals(type) ? View.VISIBLE : View.INVISIBLE);
        checkSlide.setVisibility(Prefs.TRANSITION_SLIDE.equals(type) ? View.VISIBLE : View.INVISIBLE);
        checkFade.setVisibility(Prefs.TRANSITION_FADE.equals(type) ? View.VISIBLE : View.INVISIBLE);
    }
}
