package com.foc.exam.driver.util;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.Window;

import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * مدیریت یکپارچه Edge-to-Edge و فاصله ایمن نوار وضعیت (Status Bar) و نوار ناوبری پایین
 * برای سازگاری کامل با اندروید ۱۵، ۱۶ و معماری Single-Activity.
 */
public final class EdgeToEdgeHelper {
    private EdgeToEdgeHelper() {
    }

    @SuppressWarnings("deprecation")
    public static void initWindow(
            Activity activity,
            boolean lightStatusBarIcons,
            boolean lightNavBarIcons
    ) {
        Window window = activity.getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false);
        }
        setAppearance(activity, lightStatusBarIcons, lightNavBarIcons);
    }

    public static void setAppearance(
            Activity activity,
            boolean lightStatusBarIcons,
            boolean lightNavBarIcons
    ) {
        Window window = activity.getWindow();
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(lightStatusBarIcons);
            controller.setAppearanceLightNavigationBars(lightNavBarIcons);
        }
    }

    public static void setup(
            Activity activity,
            View rootView,
            @Nullable View topInsetView,
            @Nullable View bottomInsetView,
            boolean lightStatusBarIcons,
            boolean lightNavBarIcons
    ) {
        initWindow(activity, lightStatusBarIcons, lightNavBarIcons);
        applyInsets(rootView, topInsetView, bottomInsetView);
    }

    public static void applyInsets(
            View rootView,
            @Nullable View topInsetView,
            @Nullable View bottomInsetView
    ) {
        final int topBaseLeft = topInsetView != null ? topInsetView.getPaddingLeft() : 0;
        final int topBaseTop = topInsetView != null ? topInsetView.getPaddingTop() : 0;
        final int topBaseRight = topInsetView != null ? topInsetView.getPaddingRight() : 0;
        final int topBaseBottom = topInsetView != null ? topInsetView.getPaddingBottom() : 0;

        final int botBaseLeft = bottomInsetView != null ? bottomInsetView.getPaddingLeft() : 0;
        final int botBaseTop = bottomInsetView != null ? bottomInsetView.getPaddingTop() : 0;
        final int botBaseRight = bottomInsetView != null ? bottomInsetView.getPaddingRight() : 0;
        final int botBaseBottom = bottomInsetView != null ? bottomInsetView.getPaddingBottom() : 0;

        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets sysBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );

            if (topInsetView != null && bottomInsetView == topInsetView) {
                topInsetView.setPadding(
                        topBaseLeft + sysBars.left,
                        topBaseTop + sysBars.top,
                        topBaseRight + sysBars.right,
                        topBaseBottom + sysBars.bottom
                );
            } else {
                if (topInsetView != null) {
                    topInsetView.setPadding(
                            topBaseLeft + sysBars.left,
                            topBaseTop + sysBars.top,
                            topBaseRight + sysBars.right,
                            topBaseBottom
                    );
                }
                if (bottomInsetView != null) {
                    bottomInsetView.setPadding(
                            botBaseLeft + sysBars.left,
                            botBaseTop,
                            botBaseRight + sysBars.right,
                            botBaseBottom + sysBars.bottom
                    );
                }
            }
            return insets;
        });

        ViewCompat.requestApplyInsets(rootView);
    }
}
