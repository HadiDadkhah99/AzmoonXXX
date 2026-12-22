package com.foc.exam.driver.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.foc.exam.driver.BuildConfig;
import com.foc.exam.driver.R;
import com.foc.exam.driver.util.DeviceSecurityHelper;
import com.foc.exam.driver.util.PersianFormat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * مدیریت وضعیت اشتراک (استعلام‌شده از سرور در اسپلش) و دوره آزمایشی رایگان مدت‌دار
 * (مقاوم در برابر دستکاری تاریخ گوشی).
 *
 * بررسی نوع و انقضای اشتراک‌های پولی (هفتگی، ماهانه، دائمی و ...) صرفاً سمت سرور انجام می‌شود؛
 * در این کلاس فقط وضعیت فعال/غیرفعال بودن اشتراک و زمان‌سنج دوره رایگان نگهداری می‌شود.
 */
public class SubscriptionManager {
    /**
     * آدرس وب‌سرویس استعلام وضعیت اشتراک و مجاز بودن دوره رایگان (پیشنهاد می‌شود https:// باشد).
     * شناسه هش‌شده دستگاه در پارامتر deviceId و هدر X-Device-Id ارسال می‌شود.
     *
     * نمونه پاسخ JSON:
     * {"active": true, "subscriptionTitle": "اشتراک ماهانه", "trialAllowed": false, "trialDurationSeconds": 259200}
     * یا در حالت بدون اشتراک:
     * {"active": false, "trialAllowed": true, "trialDurationSeconds": 259200}
     * (به‌جای trialAllowed می‌توان trialUsed هم ارسال کرد؛ trialDurationSeconds مدت دوره رایگان به ثانیه است.)
     */
    public static final String SUBSCRIPTION_STATUS_URL = "";

    /**
     * آدرس وب‌سرویس دریافت لیست طرح‌های اشتراک به‌صورت آرایه JSON.
     * تا زمانی که خالی باشد، از {@link #getSimulatedSubscriptionPlansJson()} به‌صورت شبیه‌سازی‌شده خوانده می‌شود.
     */
    public static final String SUBSCRIPTION_PLANS_URL = "";

    /**
     * مدت دوره رایگان شبیه‌سازی‌شده (به ثانیه) برای تست تا زمانی که {@link #SUBSCRIPTION_STATUS_URL} خالی است.
     * نمونه‌ها: 60 (۱ دقیقه)، 3600 (۱ ساعت)، 86400 (۱ روز)، 172800 (۲ روز)، 259200 (۳ روز).
     */
    public static final long SIMULATED_TRIAL_DURATION_SECONDS = 3L * 24L * 60L * 60L;

    private static final long DEFAULT_TRIAL_DURATION_SECONDS = Math.max(0L, (long) BuildConfig.TRIAL_DURATION_SECONDS);
    private static final long MAX_TRIAL_DURATION_SECONDS = 3650L * 24L * 60L * 60L;
    public static final int FREE_SIGNS_PREVIEW_LIMIT = 10;

    private static final int NETWORK_TIMEOUT_MS = 8_000;
    private static final long SIMULATED_NETWORK_DELAY_MS = 250L;
    private static final int MAX_RESPONSE_CHARS = 65_536;
    private static final long CLOCK_ROLLBACK_TOLERANCE_MS = 2L * 60L * 1000L;

    // فقط اطلاعات زمان‌سنج دوره رایگان در SharedPreferences نگهداری می‌شود؛ هیچ خریدی ذخیره نمی‌شود.
    private static final String PREFS_NAME = "aeenran_sub_prefs_v1";
    private static final String KEY_TRIAL_ALLOWED = "trial_allowed";
    private static final String KEY_TRIAL_DURATION_SECONDS = "trial_duration_seconds";
    private static final String KEY_FIRST_INSTALL_TIME = "first_install_time_ms";
    private static final String KEY_LAST_WALL_MS = "last_seen_wall_ms";
    private static final String KEY_LAST_REALTIME_MS = "last_seen_realtime_ms";
    private static final String KEY_ACCUMULATED_ELAPSED_MS = "accumulated_elapsed_ms";
    private static final String KEY_CLOCK_TAMPERED = "trial_clock_tampered";
    private static final String KEY_WELCOME_SHOWN = "welcome_trial_shown";

    public interface OnRemoteStatusCheckListener {
        void onStatusChecked(boolean isSubscribed, boolean isTrialActive);
        void onCheckFailed(@NonNull String errorMessage);
    }

    public interface OnSubscriptionPlansListener {
        void onPlansLoaded(@NonNull List<SubscriptionPlan> plans);
        void onPlansLoadFailed(@NonNull String errorMessage);
    }

    public static final class SubscriptionPlan {
        private final String id;
        private final String title;
        private final String description;
        private final String priceText;
        private final long priceToman;
        private final boolean bestValue;

        public SubscriptionPlan(
                @NonNull String id,
                @NonNull String title,
                @NonNull String description,
                @NonNull String priceText,
                long priceToman,
                boolean bestValue
        ) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.priceText = priceText;
            this.priceToman = priceToman;
            this.bestValue = bestValue;
        }

        @NonNull
        public String getId() {
            return id;
        }

        @NonNull
        public String getTitle() {
            return title;
        }

        @NonNull
        public String getDescription() {
            return description;
        }

        @NonNull
        public String getPriceText() {
            return priceText;
        }

        public long getPriceToman() {
            return priceToman;
        }

        public boolean isBestValue() {
            return bestValue;
        }
    }

    private static volatile SubscriptionManager instance;
    private final Context appContext;
    private final SharedPreferences prefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "aeenran-sub-check");
        thread.setDaemon(true);
        return thread;
    });
    // وضعیت اشتراک پولی و اعتبار زمانی سرور صرفاً در حافظه موقت (RAM) نگه داشته می‌شود.
    private boolean subscribed = false;
    private boolean serverStatusLoaded = false;
    private boolean serverTrialActive = false;
    private boolean serverTrialUnlimited = false;
    private long serverCreditSeconds = 0L;
    private long serverCreditAnchorElapsedMs = 0L;
    @NonNull
    private String activeSubscriptionName = "";
    private List<SubscriptionPlan> cachedPlans = Collections.emptyList();
    private long trialDurationSeconds = DEFAULT_TRIAL_DURATION_SECONDS;

    private SubscriptionManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = this.appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        clearLegacyPurchaseKeys();
        long savedDuration = prefs.getLong(KEY_TRIAL_DURATION_SECONDS, -1L);
        if (savedDuration >= 0L) {
            this.trialDurationSeconds = clampTrialDurationSeconds(savedDuration);
        }
        if (isTrialAllowed()) {
            syncTrialClock();
        }
    }

    private void clearLegacyPurchaseKeys() {
        if (prefs.contains("is_subscribed")
                || prefs.contains("subscribed_at_ms")
                || prefs.contains("subscription_type")
                || prefs.contains("subscription_expires_at_ms")
                || prefs.contains("cached_subscription_plans_json")) {
            prefs.edit()
                    .remove("is_subscribed")
                    .remove("subscribed_at_ms")
                    .remove("subscription_type")
                    .remove("subscription_expires_at_ms")
                    .remove("cached_subscription_plans_json")
                    .apply();
        }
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

    // -------------------------------------------------------------------------
    // وضعیت اشتراک پولی (صرفاً در حافظه موقت؛ هرگز ذخیره نمی‌شود)
    // -------------------------------------------------------------------------

    public synchronized boolean isSubscribed() {
        if (!subscribed) {
            return false;
        }
        if (serverStatusLoaded && serverCreditSeconds > 0L) {
            return getRemainingServerCreditMillis() > 0L;
        }
        return true;
    }

    /**
     * عنوان/نوع اشتراک فعالی که از سمت سرور دریافت شده است (مثلاً «اشتراک هفتگی»، «اشتراک ماهانه» و ...).
     */
    @NonNull
    public synchronized String getActiveSubscriptionName() {
        return isSubscribed() ? activeSubscriptionName : "";
    }

    public synchronized void activateSubscription() {
        activateSubscription(null);
    }

    public synchronized void activateSubscription(@Nullable String subscriptionName) {
        this.subscribed = true;
        this.serverStatusLoaded = false;
        this.serverTrialActive = false;
        this.serverTrialUnlimited = false;
        this.serverCreditSeconds = 0L;
        this.serverCreditAnchorElapsedMs = 0L;
        this.activeSubscriptionName = subscriptionName != null ? subscriptionName.trim() : "";
    }

    public synchronized void clearSubscription() {
        this.subscribed = false;
        this.serverStatusLoaded = false;
        this.serverTrialActive = false;
        this.serverTrialUnlimited = false;
        this.serverCreditSeconds = 0L;
        this.serverCreditAnchorElapsedMs = 0L;
        this.activeSubscriptionName = "";
    }

    /**
     * اعمال پاسخ دریافتی از سرور در اسپلش (فقط در حافظه موقت RAM):
     * @param isTrialActive          آیا حالت تست برنامه فعال است؟ (اگر true باشد کاربر به کل برنامه دسترسی دارد)
     * @param remainingCreditSeconds زمان باقی‌مانده از اعتبار/اشتراک یا تست بر حسب ثانیه
     */
    public synchronized void applyServerUserStatus(boolean isTrialActive, long remainingCreditSeconds) {
        long safeSeconds = Math.max(0L, remainingCreditSeconds);
        this.serverStatusLoaded = true;
        this.serverCreditSeconds = safeSeconds;
        this.serverCreditAnchorElapsedMs = SystemClock.elapsedRealtime();

        if (isTrialActive) {
            this.subscribed = false;
            this.activeSubscriptionName = "";
            this.serverTrialActive = true;
            this.serverTrialUnlimited = (safeSeconds == 0L);
            if (safeSeconds > 0L) {
                long clamped = clampTrialDurationSeconds(safeSeconds);
                this.trialDurationSeconds = clamped;
                prefs.edit()
                        .putBoolean(KEY_TRIAL_ALLOWED, true)
                        .putLong(KEY_TRIAL_DURATION_SECONDS, clamped)
                        .apply();
            } else {
                prefs.edit().putBoolean(KEY_TRIAL_ALLOWED, true).apply();
            }
        } else {
            this.serverTrialActive = false;
            this.serverTrialUnlimited = false;
            this.subscribed = (safeSeconds > 0L);
            if (!this.subscribed) {
                this.activeSubscriptionName = "";
            }
            prefs.edit().putBoolean(KEY_TRIAL_ALLOWED, false).apply();
        }
    }

    private long getRemainingServerCreditMillis() {
        if (!serverStatusLoaded || serverCreditSeconds <= 0L) {
            return 0L;
        }
        long elapsedMs = Math.max(0L, SystemClock.elapsedRealtime() - serverCreditAnchorElapsedMs);
        long totalMs = serverCreditSeconds * 1000L;
        return Math.max(0L, totalMs - elapsedMs);
    }

    public synchronized long getRemainingSubscriptionMillis() {
        if (!isSubscribed() || !serverStatusLoaded || serverCreditSeconds <= 0L) {
            return 0L;
        }
        return getRemainingServerCreditMillis();
    }

    public synchronized boolean isServerTrialUnlimited() {
        return serverStatusLoaded && serverTrialActive && serverTrialUnlimited && !isSubscribed();
    }

    public synchronized boolean hasTimedCountdown() {
        if (serverStatusLoaded) {
            return serverCreditSeconds > 0L && getRemainingServerCreditMillis() > 0L;
        }
        return !isSubscribed() && hasFullAccess();
    }

    // -------------------------------------------------------------------------
    // دوره آزمایشی رایگان مدت‌دار (قابل فعال/غیرفعال‌سازی بر اساس پاسخ سرور)
    // -------------------------------------------------------------------------

    public synchronized boolean isTrialAllowed() {
        return prefs.getBoolean(KEY_TRIAL_ALLOWED, true);
    }

    /**
     * مشخص می‌کند آیا کاربر مجاز به استفاده از دوره رایگان هست یا قبلاً از آن استفاده کرده است.
     * در صورت ارسال false، دسترسی رایگان بلافاصله غیرفعال می‌شود.
     */
    public synchronized void setTrialAllowed(boolean allowed) {
        prefs.edit().putBoolean(KEY_TRIAL_ALLOWED, allowed).apply();
        if (allowed && !isSubscribed()) {
            syncTrialClock();
        }
    }

    private static long clampTrialDurationSeconds(long seconds) {
        return Math.max(0L, Math.min(seconds, MAX_TRIAL_DURATION_SECONDS));
    }

    /**
     * مدت‌زمان کل دوره رایگان دریافت‌شده از سرور (به ثانیه).
     */
    public synchronized long getTrialDurationSeconds() {
        return trialDurationSeconds;
    }

    public synchronized long getTrialDurationMillis() {
        return trialDurationSeconds * 1000L;
    }

    /**
     * تنظیم مدت‌زمان دوره رایگان (به ثانیه)؛ هنگام دریافت پاسخ از سرور در اسپلش فراخوانی می‌شود.
     */
    public synchronized void setTrialDurationSeconds(long durationSeconds) {
        long clamped = clampTrialDurationSeconds(durationSeconds);
        this.trialDurationSeconds = clamped;
        prefs.edit().putLong(KEY_TRIAL_DURATION_SECONDS, clamped).apply();
        if (clamped > 0L && isTrialAllowed() && !isSubscribed()) {
            syncTrialClock();
        }
    }

    public synchronized long getRemainingTrialMillis() {
        if (isSubscribed()) {
            return 0L;
        }
        if (serverStatusLoaded) {
            if (!serverTrialActive || serverTrialUnlimited) {
                return 0L;
            }
            return getRemainingServerCreditMillis();
        }
        long durationMs = getTrialDurationMillis();
        if (!isTrialAllowed() || durationMs <= 0L) {
            return 0L;
        }
        syncTrialClock();
        if (prefs.getBoolean(KEY_CLOCK_TAMPERED, false)) {
            return 0L;
        }
        long accumulated = prefs.getLong(KEY_ACCUMULATED_ELAPSED_MS, 0L);
        return Math.max(0L, durationMs - accumulated);
    }

    public synchronized boolean isTrialActive() {
        if (isSubscribed()) {
            return false;
        }
        if (serverStatusLoaded) {
            if (!serverTrialActive) {
                return false;
            }
            return serverTrialUnlimited || getRemainingServerCreditMillis() > 0L;
        }
        return getRemainingTrialMillis() > 0L;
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

    /**
     * نمایش خوانای مدت کل دوره رایگان (مثلاً «۱ روز»، «۳ روز»، «۱۲ ساعت»، «۳۰ دقیقه»).
     */
    @NonNull
    public String getFormattedTrialDuration() {
        if (isServerTrialUnlimited()) {
            return "";
        }
        return formatDuration(appContext, getTrialDurationSeconds());
    }

    /**
     * حالت صفتی مدت کل دوره رایگان برای استفاده طبیعی در جملات فارسی
     * (مثلاً «۱ روزه»، «۳ روزه»، «۱۲ ساعته»، «۳۰ دقیقه‌ای»، «۴۵ ثانیه‌ای»).
     */
    @NonNull
    public String getFormattedTrialDurationAdjective() {
        String label = getFormattedTrialDuration();
        if (label.isEmpty()) {
            return "";
        }
        return label.endsWith("ه") ? (label + "\u200cای") : (label + "ه");
    }

    @NonNull
    public static String formatDuration(@NonNull Context context, long durationSeconds) {
        if (durationSeconds <= 0L) {
            return "";
        }
        long days = durationSeconds / 86_400L;
        long remAfterDays = durationSeconds % 86_400L;
        long hours = remAfterDays / 3_600L;
        long remAfterHours = remAfterDays % 3_600L;
        long minutes = remAfterHours / 60L;
        long seconds = remAfterHours % 60L;

        if (days > 0L) {
            if (hours > 0L) {
                return context.getString(
                        R.string.duration_days_hours_fmt,
                        PersianFormat.toFa(days),
                        PersianFormat.toFa(hours)
                );
            }
            return context.getString(R.string.duration_days_fmt, PersianFormat.toFa(days));
        }
        if (hours > 0L) {
            if (minutes > 0L) {
                return context.getString(
                        R.string.duration_hours_minutes_fmt,
                        PersianFormat.toFa(hours),
                        PersianFormat.toFa(minutes)
                );
            }
            return context.getString(R.string.duration_hours_fmt, PersianFormat.toFa(hours));
        }
        if (minutes > 0L) {
            if (seconds > 0L) {
                return context.getString(
                        R.string.duration_minutes_seconds_fmt,
                        PersianFormat.toFa(minutes),
                        PersianFormat.toFa(seconds)
                );
            }
            return context.getString(R.string.duration_minutes_fmt, PersianFormat.toFa(minutes));
        }
        return context.getString(R.string.duration_seconds_fmt, PersianFormat.toFa(seconds));
    }

    public String getFormattedRemainingTrial() {
        if (isServerTrialUnlimited()) {
            return appContext.getString(R.string.sub_trial_unlimited_active);
        }
        long remainingMs = getRemainingTrialMillis();
        if (remainingMs <= 0L) {
            String durationAdj = getFormattedTrialDurationAdjective();
            if (!durationAdj.isEmpty()) {
                return appContext.getString(R.string.sub_trial_expired_short_fmt, durationAdj);
            }
            return appContext.getString(R.string.sub_trial_expired_short);
        }
        return formatRemainingText(
                remainingMs,
                R.string.sub_trial_remaining_dh_fmt,
                R.string.sub_trial_remaining_d_fmt,
                R.string.sub_trial_remaining_hm_fmt,
                R.string.sub_trial_remaining_h_fmt,
                R.string.sub_trial_remaining_m_fmt,
                R.string.sub_trial_remaining_s_fmt
        );
    }

    @NonNull
    public String getFormattedRemainingSubscription() {
        long remainingMs = getRemainingSubscriptionMillis();
        if (remainingMs <= 0L) {
            return appContext.getString(R.string.sub_card_desc_active);
        }
        return formatRemainingText(
                remainingMs,
                R.string.sub_active_remaining_dh_fmt,
                R.string.sub_active_remaining_d_fmt,
                R.string.sub_active_remaining_hm_fmt,
                R.string.sub_active_remaining_h_fmt,
                R.string.sub_active_remaining_m_fmt,
                R.string.sub_active_remaining_s_fmt
        );
    }

    @NonNull
    private String formatRemainingText(
            long remainingMs,
            int dhRes,
            int dRes,
            int hmRes,
            int hRes,
            int mRes,
            int sRes
    ) {
        if (remainingMs < 60_000L) {
            long seconds = Math.max(1L, (remainingMs + 999L) / 1000L);
            return appContext.getString(sRes, PersianFormat.toFa(seconds));
        }
        long totalMinutes = (remainingMs + 59_999L) / 60_000L;
        long days = totalMinutes / (24L * 60L);
        long remMinutesAfterDays = totalMinutes % (24L * 60L);
        long hours = remMinutesAfterDays / 60L;
        long minutes = remMinutesAfterDays % 60L;

        if (days > 0L) {
            if (hours > 0L) {
                return appContext.getString(dhRes, PersianFormat.toFa(days), PersianFormat.toFa(hours));
            }
            return appContext.getString(dRes, PersianFormat.toFa(days));
        }
        if (hours > 0L && minutes > 0L) {
            return appContext.getString(hmRes, PersianFormat.toFa(hours), PersianFormat.toFa(minutes));
        }
        if (hours > 0L) {
            return appContext.getString(hRes, PersianFormat.toFa(hours));
        }
        return appContext.getString(mRes, PersianFormat.toFa(Math.max(1L, minutes)));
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

        if (isSubscribed() || !isTrialAllowed() || prefs.getBoolean(KEY_CLOCK_TAMPERED, false)) {
            return;
        }

        long lastWall = prefs.getLong(KEY_LAST_WALL_MS, firstInstall);
        long lastRealtime = prefs.getLong(KEY_LAST_REALTIME_MS, nowRealtime);
        long accumulated = prefs.getLong(KEY_ACCUMULATED_ELAPSED_MS, 0L);

        // تشخیص عقب بردن تاریخ/ساعت گوشی
        if (nowWall + CLOCK_ROLLBACK_TOLERANCE_MS < lastWall
                || nowWall + CLOCK_ROLLBACK_TOLERANCE_MS < firstInstall) {
            prefs.edit().putBoolean(KEY_CLOCK_TAMPERED, true).apply();
            return;
        }

        long wallDelta = Math.max(0L, nowWall - lastWall);
        long realtimeDelta = (nowRealtime >= lastRealtime)
                ? (nowRealtime - lastRealtime)
                : wallDelta;

        long stepDelta = Math.max(wallDelta, realtimeDelta);
        long newAccumulated = Math.max(accumulated + stepDelta, Math.max(0L, nowWall - firstInstall));
        long maxWall = Math.max(lastWall, nowWall);

        prefs.edit()
                .putLong(KEY_LAST_WALL_MS, maxWall)
                .putLong(KEY_LAST_REALTIME_MS, nowRealtime)
                .putLong(KEY_ACCUMULATED_ELAPSED_MS, newAccumulated)
                .apply();
    }

    // -------------------------------------------------------------------------
    // خرید اشتراک و همگام‌سازی اولیه در اسپلش
    // -------------------------------------------------------------------------


    /**
     * استعلام وضعیت اشتراک، مجاز بودن دوره رایگان و مدت‌زمان دوره رایگان (به ثانیه) در ابتدای اجرای برنامه.
     * تا زمانی که آدرس {@link #SUBSCRIPTION_STATUS_URL} تنظیم نشده باشد، پاسخ شبیه‌سازی‌شده
     * {@link #getSimulatedSubscriptionStatusJson()} خوانده می‌شود تا برای تست مانند دریافت از سرور عمل کند.
     */
    public void fetchRemoteSubscriptionStatus(@Nullable OnRemoteStatusCheckListener listener) {
        final String endpoint = SUBSCRIPTION_STATUS_URL != null ? SUBSCRIPTION_STATUS_URL.trim() : "";
        networkExecutor.execute(() -> {
            try {
                String rawJson;
                if (endpoint.isEmpty()) {
                    // TODO: آدرس API سرور خود را در SUBSCRIPTION_STATUS_URL وارد کنید.
                    try {
                        Thread.sleep(SIMULATED_NETWORK_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                    rawJson = getSimulatedSubscriptionStatusJson();
                } else {
                    String deviceId = DeviceSecurityHelper.getDeviceFingerprint(appContext);
                    rawJson = fetchJsonString(endpoint, deviceId);
                }

                applyRemoteSubscriptionStatusJson(rawJson);
                final boolean finalSubscribed = isSubscribed();
                final boolean finalTrialActive = !finalSubscribed && isTrialActive();
                postStatusChecked(listener, finalSubscribed, finalTrialActive);
            } catch (Exception e) {
                postStatusFailed(listener, appContext.getString(R.string.splash_error_network));
            }
        });
    }

    /**
     * پاسخ شبیه‌سازی‌شده سرور برای وضعیت اشتراک و مدت دوره رایگان (به ثانیه).
     * برای تست مدت‌های مختلف کافی است {@link #SIMULATED_TRIAL_DURATION_SECONDS} را تغییر دهید.
     */
    @NonNull
    public static String getSimulatedSubscriptionStatusJson() {
        return "{\n"
                + "  \"active\": false,\n"
                + "  \"subscriptionTitle\": \"\",\n"
                + "  \"trialAllowed\": true,\n"
                + "  \"trialDurationSeconds\": " + SIMULATED_TRIAL_DURATION_SECONDS + "\n"
                + "}";
    }

    /**
     * پارس و اعمال مستقیم JSON دریافتی از سرور (مثلاً اگر در اسپلش با Retrofit/Volley دریافت شود).
     */
    public synchronized void applyRemoteSubscriptionStatusJson(@NonNull String rawJson) throws Exception {
        JSONObject root = new JSONObject(rawJson);
        JSONObject data = root.optJSONObject("data");
        JSONObject payload = data != null ? data : root;

        boolean isActive = optBooleanFirst(payload, false, "active", "isActive", "isSubscribed", "subscribed");
        String planName = optStringFirst(
                payload,
                "subscriptionTitle",
                "subscription_title",
                "subscriptionName",
                "subscription_name",
                "planTitle",
                "plan_title",
                "planName",
                "plan_name",
                "title",
                "name",
                "type",
                "label"
        );
        boolean trialAllowed;
        if (hasAnyKey(payload, "trialAllowed", "trial_allowed", "canUseTrial", "can_use_trial")) {
            trialAllowed = optBooleanFirst(payload, true, "trialAllowed", "trial_allowed", "canUseTrial", "can_use_trial");
        } else if (hasAnyKey(payload, "trialUsed", "trial_used", "hasUsedTrial", "has_used_trial")) {
            trialAllowed = !optBooleanFirst(payload, false, "trialUsed", "trial_used", "hasUsedTrial", "has_used_trial");
        } else {
            trialAllowed = true;
        }

        long parsedTrialSeconds = optLongFirst(
                payload,
                -1L,
                "trialDurationSeconds",
                "trial_duration_seconds",
                "trialSeconds",
                "trial_seconds",
                "freeTrialSeconds",
                "free_trial_seconds",
                "trialDuration",
                "trial_duration"
        );

        applyRemoteSubscriptionStatus(isActive, planName, trialAllowed, parsedTrialSeconds);
    }

    public void applyRemoteSubscriptionStatus(boolean subscribed, boolean trialAllowed) {
        applyRemoteSubscriptionStatus(subscribed, null, trialAllowed, -1L);
    }

    public void applyRemoteSubscriptionStatus(
            boolean subscribed,
            @Nullable String activeSubscriptionName,
            boolean trialAllowed
    ) {
        applyRemoteSubscriptionStatus(subscribed, activeSubscriptionName, trialAllowed, -1L);
    }

    /**
     * اعمال نتیجه دریافتی از سرور (بدون ذخیره وضعیت خرید روی حافظه گوشی):
     * @param subscribed             آیا کاربر اشتراک فعال دارد؟
     * @param activeSubscriptionName نام/نوع اشتراک ارسال‌شده از سرور (مثلاً «اشتراک هفتگی»)
     * @param trialAllowed           آیا کاربر مجاز به استفاده از دوره رایگان هست؟ (اگر قبلاً استفاده کرده false ارسال شود)
     * @param trialDurationSeconds   مدت دوره رایگان به ثانیه (اگر مقدار منفی ارسال شود، مقدار فعلی حفظ می‌شود)
     */
    public synchronized void applyRemoteSubscriptionStatus(
            boolean subscribed,
            @Nullable String activeSubscriptionName,
            boolean trialAllowed,
            long trialDurationSeconds
    ) {
        this.subscribed = subscribed;
        this.activeSubscriptionName = (subscribed && activeSubscriptionName != null)
                ? activeSubscriptionName.trim()
                : "";
        SharedPreferences.Editor editor = prefs.edit()
                .putBoolean(KEY_TRIAL_ALLOWED, trialAllowed);
        if (trialDurationSeconds >= 0L) {
            long clamped = clampTrialDurationSeconds(trialDurationSeconds);
            this.trialDurationSeconds = clamped;
            editor.putLong(KEY_TRIAL_DURATION_SECONDS, clamped);
        }
        editor.apply();
        if (!subscribed && trialAllowed && this.trialDurationSeconds > 0L) {
            syncTrialClock();
        }
    }

    // -------------------------------------------------------------------------
    // دریافت و پارس لیست طرح‌های نمایش‌داده‌شده در باتم‌شیت (آرایه JSON)
    // -------------------------------------------------------------------------

    public void fetchSubscriptionPlans(@Nullable OnSubscriptionPlansListener listener) {
        final String endpoint = SUBSCRIPTION_PLANS_URL != null ? SUBSCRIPTION_PLANS_URL.trim() : "";
        networkExecutor.execute(() -> {
            try {
                String rawJson;
                if (endpoint.isEmpty()) {
                    try {
                        Thread.sleep(SIMULATED_NETWORK_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                    rawJson = getSimulatedSubscriptionPlansJson();
                } else {
                    String deviceId = DeviceSecurityHelper.getDeviceFingerprint(appContext);
                    rawJson = fetchJsonString(endpoint, deviceId);
                }

                List<SubscriptionPlan> plans = applySubscriptionPlansJson(rawJson);
                postPlansLoaded(listener, plans);
            } catch (Exception e) {
                postPlansLoadFailed(listener, appContext.getString(R.string.splash_error_network));
            }
        });
    }

    /**
     * پاسخ شبیه‌سازی‌شده سرور برای لیست طرح‌های اشتراک (آرایه JSON).
     * هر آیتمی که isBestValue آن true باشد (حتی اگر همه true باشند) برچسب «به‌صرفه‌ترین» می‌گیرد.
     */
    @NonNull
    public static String getSimulatedSubscriptionPlansJson() {
        return "[\n"
                + "  {\n"
                + "    \"id\": \"week1\",\n"
                + "    \"title\": \"اشتراک هفتگی\",\n"
                + "    \"description\": \"۷ روز دسترسی کامل به تمام امکانات برنامه\",\n"
                + "    \"price\": 35000,\n"
                + "    \"isBestValue\": false\n"
                + "  },\n"
                + "  {\n"
                + "    \"id\": \"week4\",\n"
                + "    \"title\": \"اشتراک ماهانه\",\n"
                + "    \"description\": \"۳۰ روز دسترسی کامل و بدون محدودیت\",\n"
                + "    \"price\": 99000,\n"
                + "    \"isBestValue\": false\n"
                + "  },\n"
                + "  {\n"
                + "    \"id\": \"week3000\",\n"
                + "    \"title\": \"اشتراک دائمی\",\n"
                + "    \"description\": \"دسترسی همیشگی و بدون نیاز به تمدید\",\n"
                + "    \"price\": 200000,\n"
                + "    \"isBestValue\": true\n"
                + "  }\n"
                + "]";
    }

    @NonNull
    public synchronized List<SubscriptionPlan> applySubscriptionPlansJson(@NonNull String rawJson)
            throws Exception {
        List<SubscriptionPlan> parsed = parseSubscriptionPlansJson(rawJson);
        cachedPlans = parsed;
        return parsed;
    }

    @NonNull
    public synchronized List<SubscriptionPlan> getSubscriptionPlans() {
        if (cachedPlans != null && !cachedPlans.isEmpty()) {
            return cachedPlans;
        }
        try {
            List<SubscriptionPlan> fallback = parseSubscriptionPlansJson(getSimulatedSubscriptionPlansJson());
            cachedPlans = fallback;
            return fallback;
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private List<SubscriptionPlan> parseSubscriptionPlansJson(@NonNull String rawJson) throws Exception {
        String trimmed = rawJson.trim();
        JSONArray array;
        if (trimmed.startsWith("[")) {
            array = new JSONArray(trimmed);
        } else {
            JSONObject root = new JSONObject(trimmed);
            array = root.optJSONArray("plans");
            if (array == null) array = root.optJSONArray("data");
            if (array == null) array = root.optJSONArray("items");
            if (array == null) {
                throw new IllegalArgumentException("Subscription plans JSON must be an array");
            }
        }

        List<SubscriptionPlan> plans = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item == null) continue;

            String title = optStringFirst(item, "title", "name");
            if (title == null) continue;

            String description = optStringFirst(item, "description", "desc", "subtitle");
            String id = optStringFirst(item, "id", "sku", "type");
            if (id == null) {
                id = "plan_" + i;
            }
            boolean bestValue = optBooleanFirst(
                    item,
                    false,
                    "isBestValue",
                    "bestValue",
                    "is_best_value",
                    "isRecommended",
                    "recommended"
            );

            Object priceRaw = optRawFirst(item, "price", "priceToman", "price_toman", "amount");
            long priceToman = extractPriceToman(priceRaw);
            String priceText = formatPlanPrice(priceRaw, priceToman);

            plans.add(new SubscriptionPlan(
                    id.trim(),
                    title.trim(),
                    description != null ? description.trim() : "",
                    priceText,
                    priceToman,
                    bestValue
            ));
        }
        return Collections.unmodifiableList(plans);
    }

    private String fetchJsonString(@NonNull String endpointUrl, @NonNull String deviceId) throws Exception {
        if (!endpointUrl.startsWith("https://") && !endpointUrl.startsWith("http://")) {
            throw new IllegalArgumentException("Invalid endpoint scheme");
        }
        String separator = endpointUrl.contains("?") ? "&" : "?";
        String requestUrl = endpointUrl + separator + "deviceId="
                + URLEncoder.encode(deviceId, StandardCharsets.UTF_8.name());

        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(requestUrl).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(NETWORK_TIMEOUT_MS);
            connection.setReadTimeout(NETWORK_TIMEOUT_MS);
            connection.setUseCaches(false);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("X-Device-Id", deviceId);

            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code);
            }
            return readBoundedResponse(connection.getInputStream());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String readBoundedResponse(@Nullable InputStream stream) throws IOException {
        if (stream == null) {
            throw new IOException("Empty response stream");
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            char[] buffer = new char[2048];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                if (sb.length() + read > MAX_RESPONSE_CHARS) {
                    throw new IOException("Response body too large");
                }
                sb.append(buffer, 0, read);
            }
        }
        return sb.toString();
    }

    private static boolean hasAnyKey(JSONObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                return true;
            }
        }
        return false;
    }

    private static boolean optBooleanFirst(JSONObject obj, boolean fallback, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                Object value = obj.opt(key);
                if (value instanceof Boolean) return (Boolean) value;
                if (value instanceof Number) return ((Number) value).intValue() == 1;
                if (value instanceof String) {
                    String normalized = ((String) value).trim().toLowerCase(Locale.US);
                    return "true".equals(normalized) || "1".equals(normalized);
                }
            }
        }
        return fallback;
    }

    @Nullable
    private static String optStringFirst(JSONObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                String value = obj.optString(key, null);
                if (value != null && !value.trim().isEmpty()) {
                    return value;
                }
            }
        }
        return null;
    }

    @Nullable
    private static Object optRawFirst(JSONObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                return obj.opt(key);
            }
        }
        return null;
    }

    private static long optLongFirst(JSONObject obj, long fallback, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                Object value = obj.opt(key);
                if (value instanceof Number) {
                    return ((Number) value).longValue();
                }
                if (value instanceof String) {
                    String normalized = ((String) value).trim();
                    if (!normalized.isEmpty()) {
                        try {
                            return Long.parseLong(normalized);
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        }
        return fallback;
    }

    private static long extractPriceToman(@Nullable Object raw) {
        if (raw instanceof Number) {
            return Math.max(0L, ((Number) raw).longValue());
        }
        if (raw instanceof String) {
            String str = (String) raw;
            StringBuilder digits = new StringBuilder();
            for (int i = 0; i < str.length(); i++) {
                char c = str.charAt(i);
                if (c >= '0' && c <= '9') {
                    digits.append(c);
                } else if (c >= '۰' && c <= '۹') {
                    digits.append((char) ('0' + (c - '۰')));
                } else if (c >= '٠' && c <= '٩') {
                    digits.append((char) ('0' + (c - '٠')));
                }
            }
            if (digits.length() > 0) {
                try {
                    return Long.parseLong(digits.toString());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return 0L;
    }

    private String formatPlanPrice(@Nullable Object raw, long priceToman) {
        if (raw instanceof String) {
            String trimmed = ((String) raw).trim();
            if (!trimmed.isEmpty() && !isNumericPriceString(trimmed)) {
                return PersianFormat.toFa(trimmed);
            }
        }
        String formatted = String.format(Locale.US, "%,d", Math.max(0L, priceToman)).replace(',', '٬');
        return appContext.getString(R.string.sub_plan_price_toman_fmt, PersianFormat.toFa(formatted));
    }

    private static boolean isNumericPriceString(@NonNull String value) {
        boolean hasDigit = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if ((c >= '0' && c <= '9') || (c >= '۰' && c <= '۹') || (c >= '٠' && c <= '٩')) {
                hasDigit = true;
            } else if (c != ',' && c != '٬' && c != '،' && c != '.' && !Character.isWhitespace(c)) {
                return false;
            }
        }
        return hasDigit;
    }

    private void postStatusChecked(
            @Nullable OnRemoteStatusCheckListener listener,
            boolean isSubscribed,
            boolean isTrialActive
    ) {
        if (listener == null) return;
        mainHandler.post(() -> listener.onStatusChecked(isSubscribed, isTrialActive));
    }

    private void postStatusFailed(@Nullable OnRemoteStatusCheckListener listener, @NonNull String errorMessage) {
        if (listener == null) return;
        mainHandler.post(() -> listener.onCheckFailed(errorMessage));
    }

    private void postPlansLoaded(
            @Nullable OnSubscriptionPlansListener listener,
            @NonNull List<SubscriptionPlan> plans
    ) {
        if (listener == null) return;
        mainHandler.post(() -> listener.onPlansLoaded(plans));
    }

    private void postPlansLoadFailed(@Nullable OnSubscriptionPlansListener listener, @NonNull String errorMessage) {
        if (listener == null) return;
        mainHandler.post(() -> listener.onPlansLoadFailed(errorMessage));
    }
}
