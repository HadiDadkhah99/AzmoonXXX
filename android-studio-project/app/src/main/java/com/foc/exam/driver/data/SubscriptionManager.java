package com.foc.exam.driver.data;

import android.app.Activity;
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

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * مدیریت دوره آزمایشی رایگان و اشتراک برنامه (مقاوم در برابر دستکاری تاریخ گوشی).
 *
 * برای اتصال به درگاه پرداخت واقعی (کافه‌بازار، مایکت، زرین‌پال و ...)،
 * کافیست متد {@link #purchaseSubscription(Activity, SubscriptionType, OnSubscriptionResultListener)} را
 * به کد پرداخت خود متصل کرده و پس از تایید خرید، {@link #activateSubscription(SubscriptionType)} را فراخوانی کنید.
 *
 * برای استعلام آنلاین وضعیت اشتراک در صفحه اسپلش، آدرس HTTPS سرویس خود را در
 * {@link #SUBSCRIPTION_STATUS_URL} قرار دهید یا بدنه متد {@link #fetchRemoteSubscriptionStatus(OnRemoteStatusCheckListener)}
 * را با وب‌سرویس اختصاصی خود جایگزین کرده و نتیجه را به {@link #applyRemoteSubscriptionStatus(RemoteSubscriptionStatus)} بدهید.
 */
public class SubscriptionManager {
    /**
     * آدرس وب‌سرویس استعلام وضعیت اشتراک کاربر (پیشنهاد می‌شود حتماً با https:// باشد).
     * شناسه هش‌شده دستگاه به‌صورت پارامتر query و هدر (deviceId و X-Device-Id) ارسال می‌شود.
     *
     * نمونه پاسخ JSON مورد انتظار:
     * {"active": true, "type": "monthly", "expiresAtMs": 1767225600000}
     * یا در حالت بدون اشتراک:
     * {"active": false}
     */
    public static final String SUBSCRIPTION_STATUS_URL = "";

    private static final int NETWORK_TIMEOUT_MS = 8_000;
    private static final int MAX_RESPONSE_CHARS = 65_536;
    private static final long UNIX_SECONDS_THRESHOLD = 1_000_000_000_000L;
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

    public interface OnRemoteStatusCheckListener {
        void onStatusChecked(boolean isSubscribed, boolean isTrialActive);
        void onCheckFailed(@NonNull String errorMessage);
    }

    public static final class RemoteSubscriptionStatus {
        private final boolean active;
        @Nullable
        private final SubscriptionType subscriptionType;
        private final long expiresAtMillis;

        public RemoteSubscriptionStatus(
                boolean active,
                @Nullable SubscriptionType subscriptionType,
                long expiresAtMillis
        ) {
            this.active = active;
            this.subscriptionType = subscriptionType;
            this.expiresAtMillis = expiresAtMillis;
        }

        public static RemoteSubscriptionStatus active(@Nullable SubscriptionType type) {
            return new RemoteSubscriptionStatus(true, type, -1L);
        }

        public static RemoteSubscriptionStatus active(@Nullable SubscriptionType type, long expiresAtMillis) {
            return new RemoteSubscriptionStatus(true, type, expiresAtMillis);
        }

        public static RemoteSubscriptionStatus inactive() {
            return new RemoteSubscriptionStatus(false, null, -1L);
        }

        public boolean isActive() {
            return active;
        }

        @Nullable
        public SubscriptionType getSubscriptionType() {
            return subscriptionType;
        }

        public long getExpiresAtMillis() {
            return expiresAtMillis;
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
     * استعلام وضعیت اشتراک کاربر از سرور در ابتدای اجرای برنامه (صفحه اسپلش).
     * اگر سرور اشتراک را فعال اعلام کند، اشتراک فعال می‌شود؛
     * در غیر این صورت، اشتراک پولی پاک می‌شود و اگر دوره رایگان ۲۴ ساعته همچنان معتبر باشد فعال می‌ماند.
     */
    public void fetchRemoteSubscriptionStatus(@Nullable OnRemoteStatusCheckListener listener) {
        final String endpoint = SUBSCRIPTION_STATUS_URL != null ? SUBSCRIPTION_STATUS_URL.trim() : "";
        networkExecutor.execute(() -> {
            if (endpoint.isEmpty()) {
                // TODO: آدرس API سرور خود را در SUBSCRIPTION_STATUS_URL وارد کنید.
                // تا زمانی که آدرس تنظیم نشده، وضعیت فعلی (اشتراک تست محلی یا دوره رایگان) حفظ می‌شود.
                syncTrialClock();
                final boolean subscribed = isSubscribed();
                final boolean trialActive = !subscribed && isTrialActive();
                postStatusChecked(listener, subscribed, trialActive);
                return;
            }

            try {
                String deviceId = DeviceSecurityHelper.getDeviceFingerprint(appContext);
                RemoteSubscriptionStatus status = queryRemoteSubscriptionStatus(endpoint, deviceId);
                applyRemoteSubscriptionStatus(status);
                final boolean subscribed = isSubscribed();
                final boolean trialActive = !subscribed && isTrialActive();
                postStatusChecked(listener, subscribed, trialActive);
            } catch (Exception e) {
                final String message = appContext.getString(R.string.splash_error_network);
                postStatusFailed(listener, message);
            }
        });
    }

    /**
     * اعمال نتیجه استعلام آنلاین روی وضعیت محلی:
     * - فعال: فعال‌سازی اشتراک با نوع و تاریخ انقضای دریافتی از سرور
     * - غیرفعال: حذف اشتراک پولی بدون دستکاری تایمر دوره رایگان (تا در صورت معتبر بودن، رایگان فعال بماند)
     */
    public synchronized void applyRemoteSubscriptionStatus(@Nullable RemoteSubscriptionStatus status) {
        if (status != null && status.isActive()) {
            SubscriptionType resolvedType = status.getSubscriptionType();
            long expiresAtMs = status.getExpiresAtMillis();
            if (resolvedType != null && !resolvedType.isLifetime()
                    && expiresAtMs > 0L && expiresAtMs <= System.currentTimeMillis()) {
                clearSubscription();
                syncTrialClock();
                return;
            }
            activateSubscription(resolvedType, expiresAtMs);
        } else {
            clearSubscription();
            syncTrialClock();
        }
    }

    private RemoteSubscriptionStatus queryRemoteSubscriptionStatus(
            @NonNull String endpointUrl,
            @NonNull String deviceId
    ) throws Exception {
        if (!endpointUrl.startsWith("https://") && !endpointUrl.startsWith("http://")) {
            throw new IllegalArgumentException("Invalid subscription endpoint scheme");
        }
        String separator = endpointUrl.contains("?") ? "&" : "?";
        String requestUrl = endpointUrl + separator + "deviceId="
                + URLEncoder.encode(deviceId, StandardCharsets.UTF_8.name());

        HttpURLConnection connection = null;
        try {
            URL url = new URL(requestUrl);
            connection = (HttpURLConnection) url.openConnection();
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

            String body = readBoundedResponse(connection.getInputStream());
            return parseRemoteSubscriptionResponse(body);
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

    private static RemoteSubscriptionStatus parseRemoteSubscriptionResponse(@NonNull String rawJson)
            throws Exception {
        JSONObject root = new JSONObject(rawJson);
        JSONObject data = root.optJSONObject("data");
        JSONObject payload = data != null ? data : root;

        boolean active = optBooleanFirst(payload, "active", "isActive", "isSubscribed", "subscribed");
        if (!active) {
            return RemoteSubscriptionStatus.inactive();
        }

        String typeRaw = optStringFirst(payload, "type", "subscriptionType", "subscription_type", "plan");
        long expiresAtMs = optLongFirst(payload, -1L, "expiresAtMs", "expires_at_ms", "expiresAt", "expires_at");
        if (expiresAtMs > 0L && expiresAtMs < UNIX_SECONDS_THRESHOLD) {
            expiresAtMs *= 1000L;
        }

        SubscriptionType resolvedType;
        if (typeRaw != null && !typeRaw.trim().isEmpty()) {
            resolvedType = SubscriptionType.fromKey(typeRaw);
        } else if (expiresAtMs > 0L) {
            long remaining = expiresAtMs - System.currentTimeMillis();
            resolvedType = remaining <= 10L * DAY_MS ? SubscriptionType.WEEKLY : SubscriptionType.MONTHLY;
        } else {
            resolvedType = SubscriptionType.LIFETIME;
        }

        return RemoteSubscriptionStatus.active(resolvedType, expiresAtMs);
    }

    private static boolean optBooleanFirst(JSONObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                Object value = obj.opt(key);
                if (value instanceof Boolean) {
                    return (Boolean) value;
                }
                if (value instanceof Number) {
                    return ((Number) value).intValue() == 1;
                }
                if (value instanceof String) {
                    String normalized = ((String) value).trim().toLowerCase(Locale.US);
                    return "true".equals(normalized) || "1".equals(normalized);
                }
            }
        }
        return false;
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

    private static long optLongFirst(JSONObject obj, long fallback, String... keys) {
        for (String key : keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                return obj.optLong(key, fallback);
            }
        }
        return fallback;
    }

    private void postStatusChecked(
            @Nullable OnRemoteStatusCheckListener listener,
            boolean isSubscribed,
            boolean isTrialActive
    ) {
        if (listener == null) return;
        mainHandler.post(() -> listener.onStatusChecked(isSubscribed, isTrialActive));
    }

    private void postStatusFailed(
            @Nullable OnRemoteStatusCheckListener listener,
            @NonNull String errorMessage
    ) {
        if (listener == null) return;
        mainHandler.post(() -> listener.onCheckFailed(errorMessage));
    }

    /**
     * فعال‌سازی اشتراک با دریافت نوع اشتراک به‌عنوان ورودی (هفتگی، ماهانه یا دائمی).
     */
    public synchronized void activateSubscription(@Nullable SubscriptionType subscriptionType) {
        activateSubscription(subscriptionType, -1L);
    }

    /**
     * فعال‌سازی اشتراک با نوع اشتراک و زمان انقضای اختیاری (بر حسب میلی‌ثانیه).
     * اگر برای اشتراک مدت‌دار {@code expiresAtMillis <= 0} باشد، مدت پیش‌فرض همان طرح اعمال می‌شود.
     */
    public synchronized void activateSubscription(
            @Nullable SubscriptionType subscriptionType,
            long expiresAtMillis
    ) {
        SubscriptionType resolvedType = subscriptionType != null ? subscriptionType : SubscriptionType.LIFETIME;
        long nowWall = System.currentTimeMillis();
        long expiresAt;
        if (resolvedType.isLifetime()) {
            expiresAt = -1L;
        } else if (expiresAtMillis > 0L) {
            expiresAt = expiresAtMillis;
        } else {
            expiresAt = nowWall + resolvedType.getDurationMs();
        }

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
     * حذف وضعیت اشتراک پولی بدون تغییر دادن تایمر دوره رایگان نصب اول.
     */
    public synchronized void clearSubscription() {
        prefs.edit()
                .putBoolean(KEY_SUBSCRIBED, false)
                .remove(KEY_SUBSCRIBED_AT)
                .remove(KEY_SUBSCRIPTION_TYPE)
                .remove(KEY_SUBSCRIPTION_EXPIRES_AT)
                .apply();
    }

    /**
     * متد کمکی برای تست (بازگردانی به حالت بدون اشتراک).
     */
    public void clearSubscriptionForTesting() {
        clearSubscription();
    }
}
