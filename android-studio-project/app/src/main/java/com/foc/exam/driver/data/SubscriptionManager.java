package com.foc.exam.driver.data;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import com.foc.exam.driver.R;
import com.foc.exam.driver.util.PersianFormat;

/**
 * مدیریت دوره آزمایشی رایگان ۲۴ ساعته و اشتراک برنامه.
 *
 * برای اتصال به درگاه پرداخت واقعی (کافه‌بازار، مایکت، زرین‌پال و ...)،
 * کافیست متد {@link #purchaseSubscription(Activity, OnSubscriptionResultListener)} را
 * به کد پرداخت خود متصل کرده و پس از تایید خرید، {@link #activateSubscription()} را فراخوانی کنید.
 */
public class SubscriptionManager {
    private static final String PREFS_NAME = "aeenran_sub_prefs_v1";
    private static final String KEY_FIRST_INSTALL_TIME = "first_install_time_ms";
    private static final String KEY_SUBSCRIBED = "is_subscribed";
    private static final String KEY_SUBSCRIBED_AT = "subscribed_at_ms";
    private static final String KEY_WELCOME_SHOWN = "welcome_trial_shown";

    public static final long TRIAL_DURATION_MS = 24L * 60L * 60L * 1000L; // ۲۴ ساعت
    public static final int FREE_SIGNS_PREVIEW_LIMIT = 6; // تعداد تابلوهای نمایش‌داده‌شده پس از پایان مهلت رایگان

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
        ensureInstallTimestampRecorded();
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

    private void ensureInstallTimestampRecorded() {
        long stored = prefs.getLong(KEY_FIRST_INSTALL_TIME, 0L);
        if (stored <= 0L) {
            prefs.edit().putLong(KEY_FIRST_INSTALL_TIME, System.currentTimeMillis()).apply();
        }
    }

    public long getFirstInstallTimeMs() {
        ensureInstallTimestampRecorded();
        return prefs.getLong(KEY_FIRST_INSTALL_TIME, System.currentTimeMillis());
    }

    public boolean isSubscribed() {
        return prefs.getBoolean(KEY_SUBSCRIBED, false);
    }

    public long getRemainingTrialMillis() {
        if (isSubscribed()) {
            return 0L;
        }
        long elapsed = Math.max(0L, System.currentTimeMillis() - getFirstInstallTimeMs());
        return Math.max(0L, TRIAL_DURATION_MS - elapsed);
    }

    public boolean isTrialActive() {
        return !isSubscribed() && getRemainingTrialMillis() > 0L;
    }

    public boolean hasFullAccess() {
        return isSubscribed() || isTrialActive();
    }

    public boolean shouldShowFirstInstallDialog() {
        return !prefs.getBoolean(KEY_WELCOME_SHOWN, false) && !isSubscribed();
    }

    public void markFirstInstallDialogShown() {
        prefs.edit().putBoolean(KEY_WELCOME_SHOWN, true).apply();
    }

    public String getFormattedRemainingTrial() {
        long remainingMs = getRemainingTrialMillis();
        if (remainingMs <= 0L) {
            return appContext.getString(R.string.sub_trial_expired_short);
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
