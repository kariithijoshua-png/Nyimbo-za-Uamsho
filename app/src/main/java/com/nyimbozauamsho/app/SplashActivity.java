package com.nyimbozauamsho.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean launched;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        LinearLayout sloganBlock = findViewById(R.id.sloganBlock);
        sloganBlock.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                sloganBlock.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                View root = findViewById(android.R.id.content);
                int height = root.getHeight();
                int blockHeight = sloganBlock.getHeight();
                int bottom = height / 3 - blockHeight / 2;
                if (bottom < 24) {
                    bottom = 24;
                }
                sloganBlock.setPadding(
                        sloganBlock.getPaddingLeft(),
                        sloganBlock.getPaddingTop(),
                        sloganBlock.getPaddingRight(),
                        bottom
                );
            }
        });

        SongRepository.get(this);
        handler.postDelayed(this::openMain, 2000);
    }

    private void openMain() {
        if (launched) {
            return;
        }
        launched = true;
        startActivity(new Intent(this, MainActivity.class));
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
