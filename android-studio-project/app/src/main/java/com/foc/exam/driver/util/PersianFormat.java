package com.foc.exam.driver.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class PersianFormat {
    private static final char[] PERSIAN_DIGITS = {'۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹'};

    private PersianFormat() {
    }

    public static String toFa(int number) {
        return toFa(String.valueOf(number));
    }

    public static String toFa(String input) {
        if (input == null) return "";
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= '0' && c <= '9') {
                sb.append(PERSIAN_DIGITS[c - '0']);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String formatTimer(int totalSeconds) {
        int sec = Math.max(0, totalSeconds);
        int m = sec / 60;
        int s = sec % 60;
        return String.format(Locale.US, "%02d:%02d", m, s);
    }

    public static String formatDate(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US);
        return toFa(sdf.format(new Date(timestamp)));
    }
}
