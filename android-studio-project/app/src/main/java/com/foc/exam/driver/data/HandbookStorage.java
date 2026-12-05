package com.foc.exam.driver.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;

public final class HandbookStorage {
    public static final String HANDBOOK_URL = "https://dl.driveing.ir/book/booka15.pdf";
    private static final String FILE_NAME = "booka15.pdf";
    private static final String TEMP_FILE_NAME = "booka15.pdf.tmp";
    private static final String PREFS_NAME = "aeenran_handbook_v1";
    private static final String KEY_LAST_PAGE = "last_page";

    private HandbookStorage() {
    }

    public static File getPdfFile(Context context) {
        return new File(context.getApplicationContext().getFilesDir(), FILE_NAME);
    }

    public static File getTempPdfFile(Context context) {
        return new File(context.getApplicationContext().getFilesDir(), TEMP_FILE_NAME);
    }

    public static boolean isDownloaded(Context context) {
        File file = getPdfFile(context);
        return file.exists() && file.isFile() && file.length() > 1024;
    }

    public static void deletePdf(Context context) {
        File file = getPdfFile(context);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
        File tmp = getTempPdfFile(context);
        if (tmp.exists()) {
            //noinspection ResultOfMethodCallIgnored
            tmp.delete();
        }
        setLastPage(context, 0);
    }

    public static int getLastPage(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return Math.max(0, prefs.getInt(KEY_LAST_PAGE, 0));
    }

    public static void setLastPage(Context context, int pageIndex) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_LAST_PAGE, Math.max(0, pageIndex)).apply();
    }
}
