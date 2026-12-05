package com.foc.exam.driver.data;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.os.SystemClock;

import com.foc.exam.driver.BuildConfig;
import com.foc.exam.driver.R;
import com.foc.exam.driver.util.PersianFormat;

/**
 * مدیریت دوره آزمایشی رایگان و اشتراک برنامه (مقاوم در برابر دستکاری تاریخ گوشی).
 *
 * برای اتصال به درگاه پرداخت واقعی (کافه‌بازار، مایکت، زرین‌پال و ...)،
 * کافیست متد {@link #purchaseSubscription(Activity, OnSubscriptionResultListener)} را
 * به کد پرداخت خود متصل کرده و پس از تایید خرید، {@link #activateSubscription()} را فراخوانی کنید.
 */
public class SubscriptionManager {
    private static final String PREFS_NAME = "aeenran_sub_prefs_v1";
    private static final String KEY_FIRST_INSTALL_TIME = "first_install_time_ms";
    private static final String KEY_LAST_WALL_MS = "last_seen_wall_ms";
    private static final String KEY_LAST_REALTIME_MS = "last_seen_realtime_ms";
    private static final String KEY_ACCUMULATED_ELAPSED_MS = "accumulated_elapsed_ms";
    private static final String KEY_CLOCK_TAMPERED = "trial_clock_tampered";
    private static final String KEY_SUBSCRIBED = "is_subscribed";
    private static final String KEY_SUBSCRIBED_AT = "subscribed_at_ms";
    private static final String KEY_WELCOME_SHOWN = "welcome_trial_shown";

    public static final long TRIAL_DURATION_MS = Math.max(0L, (long) BuildConfig.TRIAL_DURATION_SECONDS) * 1000L;
    private static final long CLOCK_ROLLBACK_TOLERANCE_MS = 2L * 60L * 1000L; // ۲ دقیقه تلرانس
    public static final int FREE_SIGNS_PREVIEW_LIMIT = 10; // حداکثر تعداد تابلوهای نمایش‌داده‌شده در هر بخش پس از پایان مهلت رایگان

    public interface OnSubscriptionResultListener {
        void onPurchaseSuccess();
        void onPurchaseCancelledOrFailed(String reason);
    }

    private static volatile SubscriptionManager instance;
    private final Context appContext;
    private final SharedPreferences prefs;

    private SubscriptionManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = this.appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        syncTrialClock();
    }

    public static SubscriptionManager getInstance(Context context) {
        if (instance == null) {
            synchronized (SubscriptionManager.class) {
                if (instance == null) {
                    instance = new SubscriptionManager(context);
                }
            }
        }
        return instance;
    }

    private long getPackageFirstInstallTime(long fallbackWallMs) {
        try {
            PackageInfo info = appContext.getPackageManager()
                    .getPackageInfo(appContext.getPackageName(), 0);
            if (info != null && info.firstInstallTime > 0L) {
                return info.firstInstallTime;
            }
        } catch (Exception ignored) {
        }
        return fallbackWallMs;
    }

    private synchronized void syncTrialClock() {
        long nowWall = System.currentTimeMillis();
        long nowRealtime = SystemClock.elapsedRealtime();

        long firstInstall = prefs.getLong(KEY_FIRST_INSTALL_TIME, 0L);
        if (firstInstall <= 0L) {
            long pkgInstall = getPackageFirstInstallTime(nowWall);
            long initialInstall = Math.min(nowWall, pkgInstall);
            long initialElapsed = Math.max(0L, nowWall - initialInstall);
            prefs.edit()
                    .putLong(KEY_FIRST_INSTALL_TIME, initialInstall)
                    .putLong(KEY_LAST_WALL_MS, nowWall)
                    .putLong(KEY_LAST_REALTIME_MS, nowRealtime)
                    .putLong(KEY_ACCUMULATED_ELAPSED_MS, initialElapsed)
                    .putBoolean(KEY_CLOCK_TAMPERED, false)
                    .apply();
            return;
        }

        if (isSubscribed() || prefs.getBoolean(KEY_CLOCK_TAMPERED, false)) {
            return;
        }

        long lastWall = prefs.getLong(KEY_LAST_WALL_MS, firstInstall);
        long lastRealtime = prefs.getLong(KEY_LAST_REALTIME_MS, nowRealtime);
        long accumulated = prefs.getLong(KEY_ACCUMULATED_ELAPSED_MS, 0L);

        // تشخیص عقب بردن تاریخ/ساعت گوشی
        if (nowWall + CLOCK_ROLLBACK_TOLERANCE_MS < lastWall
                || nowWall + CLOCK_ROLLBACK_TOLERANCE_MS < firstInstall) {
            prefs.edit()
                    .putBoolean(KEY_CLOCK_TAMPERED, true)
                    .apply();
            return;
        }

        long wallDelta = Math.max(0L, nowWall - lastWall);
        long realtimeDelta = (nowRealtime >= lastRealtime)
                ? (nowRealtime - lastRealtime)
                : wallDelta; // در صورت ری‌استارت گوشی از اختلاف ساعت استفاده می‌شود

        long stepDelta = Math.max(wallDelta, realtimeDelta);
        long newAccumulated = Math.max(accumulated + stepDelta, Math.max(0L, nowWall - firstInstall));
        long maxWall = Math.max(lastWall, nowWall);

        prefs.edit()
                .putLong(KEY_LAST_WALL_MS, maxWall)
                .putLong(KEY_LAST_REALTIME_MS, nowRealtime)
                .putLong(KEY_ACCUMULATED_ELAPSED_MS, newAccumulated)
                .apply();
    }

    public long getFirstInstallTimeMs() {
        syncTrialClock();
        return prefs.getLong(KEY_FIRST_INSTALL_TIME, System.currentTimeMillis());
    }

    public boolean isSubscribed() {
        return prefs.getBoolean(KEY_SUBSCRIBED, false);
    }

    public long getRemainingTrialMillis() {
        if (isSubscribed() || TRIAL_DURATION_MS <= 0L) {
            return 0L;
        }
        syncTrialClock();
        if (prefs.getBoolean(KEY_CLOCK_TAMPERED, false)) {
            return 0L;
        }
        long accumulated = prefs.getLong(KEY_ACCUMULATED_ELAPSED_MS, 0L);
        return Math.max(0L, TRIAL_DURATION_MS - accumulated);
    }

    public boolean isTrialActive() {
        return !isSubscribed() && getRemainingTrialMillis() > 0L;
    }

    public boolean hasFullAccess() {
        return isSubscribed() || isTrialActive();
    }

    public boolean shouldShowFirstInstallDialog() {
        return !prefs.getBoolean(KEY_WELCOME_SHOWN, false) && isTrialActive();
    }

    public void markFirstInstallDialogShown() {
        prefs.edit().putBoolean(KEY_WELCOME_SHOWN, true).apply();
    }

    public String getFormattedRemainingTrial() {
        long remainingMs = getRemainingTrialMillis();
        if (remainingMs <= 0L) {
            return appContext.getString(R.string.sub_trial_expired_short);
        }
        if (remainingMs < 60_000L) {
            long seconds = Math.max(1L, (remainingMs + 999L) / 1000L);
            return appContext.getString(
                    R.string.sub_trial_remaining_s_fmt,
                    PersianFormat.toFa((int) seconds)
            );
        }
        long totalMinutes = (remainingMs + 59_999L) / 60_000L;
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        if (hours > 0L && minutes > 0L) {
            return appContext.getString(
                    R.string.sub_trial_remaining_hm_fmt,
                    PersianFormat.toFa((int) hours),
                    PersianFormat.toFa((int) minutes)
            );
        } else if (hours > 0L) {
            return appContext.getString(
                    R.string.sub_trial_remaining_h_fmt,
                    PersianFormat.toFa((int) hours)
            );
        } else {
            return appContext.getString(
                    R.string.sub_trial_remaining_m_fmt,
                    PersianFormat.toFa((int) Math.max(1L, minutes))
            );
        }
    }

    /**
     * متد اصلی شروع فرآیند خرید اشتراک.
     * فعلاً به صورت ساده با فراخوانی این متد، اشتراک فعال می‌شود.
     * در نسخه انتشار نهایی، کد پرداخت درون‌برنامه‌ای یا درگاه خود را اینجا قرار دهید
     * و فقط در صورت موفقیت پرداخت، متد activateSubscription() را صدا بزنید.
     */
    public void purchaseSubscription(Activity activity, OnSubscriptionResultListener listener) {
        // TODO: کد اتصال به پرداخت (کافه‌بازار / مایکت / زرین‌پال) را اینجا متصل کنید.
        // پس از موفقیت پرداخت:
        activateSubscription();
        if (listener != null) {
            listener.onPurchaseSuccess();
        }
    }

    /**
     * فعال‌سازی و ذخیره دائمی وضعیت اشتراک کاربر.
     */
    public void activateSubscription() {
        prefs.edit()
                .putBoolean(KEY_SUBSCRIBED, true)
                .putLong(KEY_SUBSCRIBED_AT, System.currentTimeMillis())
                .putBoolean(KEY_WELCOME_SHOWN, true)
                .apply();
    }

    /**
     * متد کمکی برای تست (بازگردانی به حالت بدون اشتراک).
     */
    public void clearSubscriptionForTesting() {
        prefs.edit()
                .putBoolean(KEY_SUBSCRIBED, false)
                .remove(KEY_SUBSCRIBED_AT)
                .apply();
    }
}
