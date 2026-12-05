package com.foc.exam.driver.util;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.MediaDrm;
import android.os.Build;
import android.os.Process;
import android.provider.Settings;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * تشخیص اجرای برنامه در محیط‌های پارالل، دوگانه (Dual App) و کلونرها
 * به همراه تولید شناسه یکتای سخت‌افزاری دستگاه برای همگام‌سازی سروری.
 */
public final class DeviceSecurityHelper {
    private static final String EXPECTED_PACKAGE = "com.foc.exam.driver";
    private static final Pattern USER_PATH_PATTERN = Pattern.compile("/user/(\\d+)/");
    private static final UUID WIDEVINE_UUID = new UUID(0xEDEF8BA979D64ACEL, 0xA3C827DCD51D21EDL);

    private static final String[] CLONER_MARKERS = {
            "parallel",
            "lbe",
            "dualspace",
            "excelliance",
            "multiapp",
            "ludashi",
            "virtual",
            "super.clone",
            "2face",
            "mochat",
            "taichi",
            "dkplugin",
            "blackbox",
            "xposed",
            "island",
            "shelter"
    };

    private DeviceSecurityHelper() {
    }

    /**
     * بررسی می‌کند آیا برنامه در محیط پارالل (Parallel Space / Dual App / Work Profile)
     * یا به صورت کلون‌شده اجرا شده است یا خیر.
     */
    public static boolean isParallelOrClonedEnvironment(Context context) {
        if (context == null) return false;
        Context appCtx = context.getApplicationContext();
        String pkg = appCtx.getPackageName();

        // ۱. بررسی تغییر نام پکیج توسط ابزارهای کلون‌کننده (مثل App Cloner)
        if (!EXPECTED_PACKAGE.equals(pkg)) {
            return true;
        }

        // ۲. بررسی مسیر فایل‌های داخلی برنامه (UserId != 0 یا مسیر کلونرها)
        File filesDir = appCtx.getFilesDir();
        if (filesDir != null) {
            String path = filesDir.getAbsolutePath();
            String lower = path.toLowerCase(Locale.US);

            for (String marker : CLONER_MARKERS) {
                if (lower.contains(marker)) {
                    return true;
                }
            }

            Matcher matcher = USER_PATH_PATTERN.matcher(path);
            if (matcher.find()) {
                try {
                    int userId = Integer.parseInt(matcher.group(1));
                    if (userId != 0) {
                        return true;
                    }
                } catch (NumberFormatException ignored) {
                    return true;
                }
            }

            // در اجرای استاندارد مسیر یا /data/user/0/<pkg>/files است یا /data/data/<pkg>/files
            String expectedSuffix = "/" + pkg + "/files";
            if (!path.endsWith(expectedSuffix)) {
                return true;
            }
            if (!path.startsWith("/data/user/0/")
                    && !path.startsWith("/data/data/")
                    && !path.contains("/user/0/" + pkg)) {
                return true;
            }
        }

        // ۳. بررسی پکیج‌های متصل به UID پردازش فعلی (تشخیص سندباکس کلونرها مثل Parallel Space)
        try {
            PackageManager pm = appCtx.getPackageManager();
            String[] pkgs = pm.getPackagesForUid(Process.myUid());
            if (pkgs != null && pkgs.length > 0) {
                boolean hasExpectedPkg = false;
                for (String p : pkgs) {
                    if (EXPECTED_PACKAGE.equals(p)) {
                        hasExpectedPkg = true;
                    } else {
                        return true;
                    }
                }
                if (!hasExpectedPkg) {
                    return true;
                }
            }
        } catch (Exception ignored) {
        }

        return false;
    }

    /**
     * تولید شناسه یکتای هش‌شده از ترکیب ANDROID_ID و شناسه سخت‌افزاری Widevine DRM
     * برای ارسال به سرور جهت بررسی سوابق نصب قبلی.
     */
    @SuppressLint("HardwareIds")
    public static String getDeviceFingerprint(Context context) {
        String androidId = "";
        try {
            androidId = Settings.Secure.getString(
                    context.getApplicationContext().getContentResolver(),
                    Settings.Secure.ANDROID_ID
            );
        } catch (Exception ignored) {
        }

        String widevineId = getWidevineDeviceId();
        String raw = (androidId != null ? androidId : "") + "|" + widevineId;
        return sha256Hex(raw);
    }

    private static String getWidevineDeviceId() {
        MediaDrm drm = null;
        try {
            drm = new MediaDrm(WIDEVINE_UUID);
            byte[] bytes = drm.getPropertyByteArray(MediaDrm.PROPERTY_DEVICE_UNIQUE_ID);
            if (bytes != null && bytes.length > 0) {
                return bytesToHex(bytes);
            }
        } catch (Exception ignored) {
        } finally {
            if (drm != null) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        drm.close();
                    } else {
                        drm.release();
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return "";
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(digest);
        } catch (Exception e) {
            return input;
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.US, "%02x", b));
        }
        return sb.toString();
    }
}
