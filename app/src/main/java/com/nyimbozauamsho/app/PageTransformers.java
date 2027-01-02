package com.nyimbozauamsho.app;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.viewpager2.widget.ViewPager2;

public final class PageTransformers {
    private PageTransformers() {
    }

    public static ViewPager2.PageTransformer forType(String type) {
        if (Prefs.TRANSITION_FLIP.equals(type)) {
            return new FlipTransformer();
        }
        if (Prefs.TRANSITION_FADE.equals(type)) {
            return new FadeTransformer();
        }
        return new SlideTransformer();
    }

    private static void prepare(@NonNull View page) {
        page.setVisibility(View.VISIBLE);
        page.setAlpha(1f);
        page.setTranslationX(0f);
        page.setTranslationY(0f);
        page.setTranslationZ(0f);
        page.setRotation(0f);
        page.setRotationX(0f);
        page.setRotationY(0f);
        page.setScaleX(1f);
        page.setScaleY(1f);
        page.setPivotX(page.getWidth() * 0.5f);
        page.setPivotY(page.getHeight() * 0.5f);
        float density = page.getResources().getDisplayMetrics().density;
        page.setCameraDistance(Math.max(page.getWidth(), 1) * 12f * Math.max(density, 1f));
    }

    public static class SlideTransformer implements ViewPager2.PageTransformer {
        @Override
        public void transformPage(@NonNull View page, float position) {
            prepare(page);
        }
    }

    public static class FadeTransformer implements ViewPager2.PageTransformer {
        @Override
        public void transformPage(@NonNull View page, float position) {
            prepare(page);
            int width = page.getWidth();
            page.setTranslationX(-position * width);
            if (position <= -1f || position >= 1f) {
                page.setAlpha(0f);
            } else {
                page.setAlpha(Math.max(0.15f, 1f - Math.abs(position)));
            }
        }
    }

    public static class FlipTransformer implements ViewPager2.PageTransformer {
        @Override
        public void transformPage(@NonNull View page, float position) {
            prepare(page);
            int width = Math.max(page.getWidth(), 1);
            int height = Math.max(page.getHeight(), 1);
            page.setCameraDistance(width * 25f);
            page.setTranslationX(-position * width);
            if (position < 0f) {
                page.setPivotX(width);
            } else {
                page.setPivotX(0f);
            }
            page.setPivotY(height / 2f);
            page.setRotationY(90f * position);
            if (Math.abs(position) >= 1f) {
                page.setAlpha(0f);
            } else if (Math.abs(position) > 0.5f) {
                page.setAlpha(0.2f);
            } else {
                page.setAlpha(1f);
            }
        }
    }
}
