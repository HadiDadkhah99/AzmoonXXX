package com.foc.exam.driver.data;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.foc.exam.driver.BuildConfig;
import com.foc.exam.driver.R;
import com.foc.exam.driver.util.PersianFormat;

import java.util.Locale;

/**
 * مدیریت دوره آزمایشی رایگان و اشتراک برنامه (مقاوم در برابر دستکاری تاریخ گوشی).
 *
 * برای اتصال به درگاه پرداخت واقعی (کافه‌بازار، مایکت، زرین‌پال و ...)،
 * کافیست متد {@link #purchaseSubscription(Activity, SubscriptionType, OnSubscriptionResultListener)} را
 * به کد پرداخت خود متصل کرده و پس از تایید خرید، {@link #activateSubscription(SubscriptionType)} را فراخوانی کنید.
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
    private static final String KEY_SUBSCRIPTION_TYPE = "subscription_type";
    private static final String KEY_SUBSCRIPTION_EXPIRES_AT = "subscription_expires_at_ms";
    private static final String KEY_WELCOME_SHOWN = "welcome_trial_shown";

    private static final long DAY_MS = 24L * 60L * 60L * 1000L;
    public static final long TRIAL_DURATION_MS = Math.max(0L, (long) BuildConfig.TRIAL_DURATION_SECONDS) * 1000L;
    private static final long CLOCK_ROLLBACK_TOLERANCE_MS = 2L * 60L * 1000L; // ۲ دقیقه تلرانس
    public static final int FREE_SIGNS_PREVIEW_LIMIT = 10; // حداکثر تعداد تابلوهای نمایش‌داده‌شده در هر بخش پس از پایان مهلت رایگان

    public enum SubscriptionType {
        WEEKLY("weekly", 7L * DAY_MS, 35_000L),
        MONTHLY("monthly", 30L * DAY_MS, 99_000L),
        LIFETIME("lifetime", -1L, 200_000L);

        private final String key;
        private final long durationMs;
        private final long priceToman;

        SubscriptionType(String key, long durationMs, long priceToman) {
            this.key = key;
            this.durationMs = durationMs;
            this.priceToman = priceToman;
        }

        public String getKey() {
            return key;
        }

        public long getDurationMs() {
            return durationMs;
        }

        public long getPriceToman() {
            return priceToman;
        }

        public boolean isLifetime() {
            return durationMs < 0L;
        }

        @NonNull
        public static SubscriptionType fromKey(@Nullable String raw) {
            if (raw == null) return LIFETIME;
            String normalized = raw.trim().toLowerCase(Locale.US);
            if ("weekly".equals(normalized) || "week".equals(normalized) || "هفتگی".equals(normalized)) {
                return WEEKLY;
            }
            if ("monthly".equals(normalized) || "month".equals(normalized) || "ماهانه".equals(normalized)) {
                return MONTHLY;
            }
            if ("lifetime".equals(normalized) || "permanent".equals(normalized)
                    || "دائمی".equals(normalized) || "دامی".equals(normalized)) {
                return LIFETIME;
            }
            return LIFETIME;
        }
    }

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

    public synchronized boolean isSubscribed() {
        if (!prefs.getBoolean(KEY_SUBSCRIBED, false)) {
            return false;
        }
        SubscriptionType activeType = getActiveSubscriptionType();
        if (activeType.isLifetime()) {
            return true;
        }
        long expiresAt = prefs.getLong(KEY_SUBSCRIPTION_EXPIRES_AT, -1L);
        if (expiresAt <= 0L) {
            return true;
        }
        long nowWall = System.currentTimeMillis();
        long subscribedAt = prefs.getLong(KEY_SUBSCRIBED_AT, 0L);
        if (subscribedAt > 0L && nowWall + CLOCK_ROLLBACK_TOLERANCE_MS < subscribedAt) {
            return false;
        }
        if (nowWall >= expiresAt) {
            prefs.edit()
                    .putBoolean(KEY_SUBSCRIBED, false)
                    .remove(KEY_SUBSCRIBED_AT)
                    .remove(KEY_SUBSCRIPTION_TYPE)
                    .remove(KEY_SUBSCRIPTION_EXPIRES_AT)
                    .apply();
            return false;
        }
        return true;
    }

    @NonNull
    public SubscriptionType getActiveSubscriptionType() {
        String raw = prefs.getString(KEY_SUBSCRIPTION_TYPE, SubscriptionType.LIFETIME.getKey());
        return SubscriptionType.fromKey(raw);
    }

    public long getRemainingSubscriptionMillis() {
        if (!isSubscribed()) {
            return 0L;
        }
        SubscriptionType type = getActiveSubscriptionType();
        if (type.isLifetime()) {
            return -1L;
        }
        long expiresAt = prefs.getLong(KEY_SUBSCRIPTION_EXPIRES_AT, -1L);
        if (expiresAt <= 0L) {
            return -1L;
        }
        return Math.max(0L, expiresAt - System.currentTimeMillis());
    }

    public String getPlanTitle(@NonNull SubscriptionType type) {
        switch (type) {
            case WEEKLY:
                return appContext.getString(R.string.sub_plan_weekly_title);
            case MONTHLY:
                return appContext.getString(R.string.sub_plan_monthly_title);
            case LIFETIME:
            default:
                return appContext.getString(R.string.sub_plan_lifetime_title);
        }
    }

    public String getFormattedRemainingSubscription() {
        SubscriptionType type = getActiveSubscriptionType();
        if (type.isLifetime()) {
            return appContext.getString(R.string.sub_card_desc_active);
        }
        long remainingMs = getRemainingSubscriptionMillis();
        if (remainingMs <= 0L) {
            return appContext.getString(R.string.sub_card_desc_active);
        }
        long days = remainingMs / DAY_MS;
        if (days >= 1L) {
            int displayDays = (int) Math.ceil(remainingMs / (double) DAY_MS);
            return appContext.getString(R.string.sub_remaining_days_fmt, PersianFormat.toFa(displayDays));
        }
        long hours = remainingMs / (60L * 60L * 1000L);
        if (hours >= 1L) {
            return appContext.getString(R.string.sub_remaining_hours_fmt, PersianFormat.toFa((int) hours));
        }
        long minutes = Math.max(1L, (remainingMs + 59_999L) / 60_000L);
        return appContext.getString(R.string.sub_remaining_minutes_fmt, PersianFormat.toFa((int) minutes));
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
     * متد اصلی شروع فرآیند خرید اشتراک بر اساس نوع اشتراک انتخاب‌شده.
     * در نسخه انتشار نهایی، کد پرداخت درون‌برنامه‌ای یا درگاه خود را اینجا متصل کرده
     * و پس از موفقیت پرداخت، متد activateSubscription(subscriptionType) را صدا بزنید.
     */
    public void purchaseSubscription(
            Activity activity,
            @Nullable SubscriptionType subscriptionType,
            @Nullable OnSubscriptionResultListener listener
    ) {
        // TODO: کد اتصال به پرداخت (کافه‌بازار / مایکت / زرین‌پال) را اینجا متصل کنید.
        SubscriptionType resolvedType = subscriptionType != null ? subscriptionType : SubscriptionType.LIFETIME;
        activateSubscription(resolvedType);
        if (listener != null) {
            listener.onPurchaseSuccess();
        }
    }

    public void purchaseSubscription(Activity activity, @Nullable OnSubscriptionResultListener listener) {
        purchaseSubscription(activity, SubscriptionType.LIFETIME, listener);
    }

    /**
     * فعال‌سازی اشتراک با دریافت نوع اشتراک به‌عنوان ورودی (هفتگی، ماهانه یا دائمی).
     */
    public synchronized void activateSubscription(@Nullable SubscriptionType subscriptionType) {
        SubscriptionType resolvedType = subscriptionType != null ? subscriptionType : SubscriptionType.LIFETIME;
        long nowWall = System.currentTimeMillis();
        long expiresAt = resolvedType.isLifetime() ? -1L : (nowWall + resolvedType.getDurationMs());

        prefs.edit()
                .putBoolean(KEY_SUBSCRIBED, true)
                .putLong(KEY_SUBSCRIBED_AT, nowWall)
                .putString(KEY_SUBSCRIPTION_TYPE, resolvedType.getKey())
                .putLong(KEY_SUBSCRIPTION_EXPIRES_AT, expiresAt)
                .putBoolean(KEY_WELCOME_SHOWN, true)
                .apply();
    }

    /**
     * فعال‌سازی اشتراک با دریافت کلید متنی نوع اشتراک ("weekly" | "monthly" | "lifetime").
     */
    public synchronized void activateSubscription(@Nullable String subscriptionTypeKey) {
        activateSubscription(SubscriptionType.fromKey(subscriptionTypeKey));
    }

    /**
     * فعال‌سازی و ذخیره دائمی وضعیت اشتراک کاربر (پیش‌فرض: دائمی).
     */
    public void activateSubscription() {
        activateSubscription(SubscriptionType.LIFETIME);
    }

    /**
     * متد کمکی برای تست (بازگردانی به حالت بدون اشتراک).
     */
    public void clearSubscriptionForTesting() {
        prefs.edit()
                .putBoolean(KEY_SUBSCRIBED, false)
                .remove(KEY_SUBSCRIBED_AT)
                .remove(KEY_SUBSCRIPTION_TYPE)
                .remove(KEY_SUBSCRIPTION_EXPIRES_AT)
                .apply();
    }
}
