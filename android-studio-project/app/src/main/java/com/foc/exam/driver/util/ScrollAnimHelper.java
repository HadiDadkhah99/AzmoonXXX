package com.foc.exam.driver.util;

import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;

/**
 * انیمیشن نرم و سبک برای ظاهر شدن آیتم‌های لیست هنگام اسکرول یا تعویض دسته‌بندی.
 */
public final class ScrollAnimHelper {
    private static final Interpolator INTERPOLATOR = new DecelerateInterpolator(1.6f);
    private int lastPosition = -1;
    private long lastResetTimeMs = System.currentTimeMillis();

    public void reset() {
        lastPosition = -1;
        lastResetTimeMs = System.currentTimeMillis();
    }

    public void animateOnBind(View itemView, int position) {
        itemView.animate().cancel();
        if (position > lastPosition) {
            lastPosition = position;
            long elapsed = System.currentTimeMillis() - lastResetTimeMs;
            long stagger = elapsed < 180 ? Math.min(position, 6) * 35L : 0L;

            itemView.setAlpha(0f);
            itemView.setTranslationX(0f);
            itemView.setTranslationY(36f);
            itemView.setScaleX(0.97f);
            itemView.setScaleY(0.97f);
            itemView.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .translationY(0f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setStartDelay(stagger)
                    .setDuration(250L)
                    .setInterpolator(INTERPOLATOR)
                    .start();
        } else {
            itemView.setAlpha(1f);
            itemView.setTranslationX(0f);
            itemView.setTranslationY(0f);
            itemView.setScaleX(1f);
            itemView.setScaleY(1f);
        }
    }

    public void clear(View itemView) {
        itemView.animate().cancel();
        itemView.setAlpha(1f);
        itemView.setTranslationX(0f);
        itemView.setTranslationY(0f);
        itemView.setScaleX(1f);
        itemView.setScaleY(1f);
    }
}
