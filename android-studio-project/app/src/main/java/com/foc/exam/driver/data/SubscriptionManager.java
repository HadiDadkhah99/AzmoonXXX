package com.foc.exam.driver.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.foc.exam.driver.R;
import com.foc.exam.driver.api.model.wallet.SkuModel;
import com.foc.exam.driver.api.model.wallet.WalletModel;
import com.foc.exam.driver.util.PersianFormat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * مدیریت وضعیت اشتراک (دریافت‌شده از سرور در اسپلش و پروفایل) و دوره آزمایشی رایگان مدت‌دار
 * (مقاوم در برابر دستکاری تاریخ گوشی).
 *
 * بررسی نوع و انقضای اشتراک‌های پولی (هفتگی، ماهانه، دائمی و ...) صرفاً سمت سرور انجام می‌شود؛
 * هیچ وضعیت خرید یا پلنی روی حافظه گوشی ذخیره نمی‌شود.
 */
public class SubscriptionManager {
    private static final long MAX_TRIAL_DURATION_SECONDS = 3650L * 24L * 60L * 60L;
    private static final long ONE_YEAR_MILLIS = 365L * 24L * 60L * 60L * 1000L;
    public static final int FREE_SIGNS_PREVIEW_LIMIT = 10;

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
    // وضعیت اشتراک پولی، اعتبار زمانی سرور و لیست طرح‌ها صرفاً در حافظه موقت (RAM) نگه داشته می‌شود.
    private boolean subscribed = false;
    private boolean serverStatusLoaded = false;
    private boolean serverTrialActive = false;
    private boolean serverTrialUnlimited = false;
    private long serverCreditSeconds = 0L;
    private long serverCreditAnchorElapsedMs = 0L;
    @NonNull
    private String activeSubscriptionName = "";
    @NonNull
    private String activeSubscriptionDescription = "";
    private List<SubscriptionPlan> cachedPlans = Collections.emptyList();
    private boolean plansLoaded = false;
    private long trialDurationSeconds = 0L;

    private SubscriptionManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = this.appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        clearLegacyPurchaseKeys();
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

    @NonNull
    public synchronized String getActiveSubscriptionDescription() {
        return isSubscribed() ? activeSubscriptionDescription : "";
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
        this.activeSubscriptionDescription = "";
    }

    public synchronized void clearSubscription() {
        this.subscribed = false;
        this.serverStatusLoaded = false;
        this.serverTrialActive = false;
        this.serverTrialUnlimited = false;
        this.serverCreditSeconds = 0L;
        this.serverCreditAnchorElapsedMs = 0L;
        this.trialDurationSeconds = 0L;
        this.activeSubscriptionName = "";
        this.activeSubscriptionDescription = "";
        this.cachedPlans = Collections.emptyList();
        this.plansLoaded = false;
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
            this.activeSubscriptionDescription = "";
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
                this.trialDurationSeconds = 0L;
                prefs.edit()
                        .putBoolean(KEY_TRIAL_ALLOWED, true)
                        .remove(KEY_TRIAL_DURATION_SECONDS)
                        .apply();
            }
        } else {
            this.serverTrialActive = false;
            this.serverTrialUnlimited = false;
            this.trialDurationSeconds = 0L;
            this.subscribed = (safeSeconds > 0L);
            if (!this.subscribed) {
                this.activeSubscriptionName = "";
                this.activeSubscriptionDescription = "";
            }
            prefs.edit()
                    .putBoolean(KEY_TRIAL_ALLOWED, false)
                    .remove(KEY_TRIAL_DURATION_SECONDS)
                    .apply();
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
        if (serverStatusLoaded) {
            return (serverTrialActive && serverCreditSeconds > 0L) ? serverCreditSeconds : 0L;
        }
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

    public void resetWelcomeDialogFlag() {
        prefs.edit().putBoolean(KEY_WELCOME_SHOWN, false).apply();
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
        if (remainingMs > ONE_YEAR_MILLIS) {
            return "";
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
        if (remainingMs <= 0L || remainingMs > ONE_YEAR_MILLIS) {
            return "";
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
    // اعمال پاسخ getMyCredit سرور (بدون ذخیره در حافظه گوشی)
    // -------------------------------------------------------------------------

    /**
     * اعمال پاسخ سرویس getMyCredit (طرح فعال، اعتبار باقی‌مانده به ثانیه و لیست طرح‌های فروش).
     */
    public synchronized void applyWalletModel(@NonNull WalletModel wallet) {
        if (!wallet.status) {
            return;
        }
        long safeSeconds = Math.max(0L, (long) wallet.credit);
        this.serverStatusLoaded = true;

        if (wallet.activePlan != null) {
            this.subscribed = true;
            this.serverTrialActive = false;
            this.serverTrialUnlimited = false;
            this.serverCreditSeconds = safeSeconds;
            this.serverCreditAnchorElapsedMs = SystemClock.elapsedRealtime();
            this.activeSubscriptionName = wallet.activePlan.title != null
                    ? wallet.activePlan.title.trim()
                    : "";
            this.activeSubscriptionDescription = wallet.activePlan.description != null
                    ? wallet.activePlan.description.trim()
                    : "";
        } else {
            this.subscribed = false;
            this.activeSubscriptionName = "";
            this.activeSubscriptionDescription = "";
            if (this.serverTrialActive) {
                if (safeSeconds > 0L) {
                    this.serverCreditSeconds = safeSeconds;
                    this.serverCreditAnchorElapsedMs = SystemClock.elapsedRealtime();
                    this.serverTrialUnlimited = false;
                }
            } else {
                this.serverCreditSeconds = 0L;
                this.serverCreditAnchorElapsedMs = SystemClock.elapsedRealtime();
                this.serverTrialUnlimited = false;
            }
        }

        List<SubscriptionPlan> plans = new ArrayList<>();
        if (wallet.skuList != null) {
            for (SkuModel sku : wallet.skuList) {
                if (sku == null) continue;
                String id = sku.id != null ? sku.id.trim() : "";
                String title = sku.title != null ? sku.title.trim() : "";
                if (id.isEmpty() || title.isEmpty()) continue;
                String description = sku.description != null ? sku.description.trim() : "";
                long priceToman = extractPriceToman(sku.price);
                String priceText = formatPlanPrice(sku.price, priceToman);
                plans.add(new SubscriptionPlan(
                        id,
                        title,
                        description,
                        priceText,
                        priceToman,
                        sku.isBestValue
                ));
            }
        }
        this.cachedPlans = Collections.unmodifiableList(plans);
        this.plansLoaded = true;
    }

    public synchronized boolean isPlansLoaded() {
        return plansLoaded;
    }

    @NonNull
    public synchronized List<SubscriptionPlan> getSubscriptionPlans() {
        return cachedPlans != null ? cachedPlans : Collections.emptyList();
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

}
