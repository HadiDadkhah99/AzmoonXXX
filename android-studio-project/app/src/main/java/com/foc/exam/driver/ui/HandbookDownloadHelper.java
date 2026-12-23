package com.foc.exam.driver.ui;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.foc.exam.driver.R;
import com.foc.exam.driver.data.HandbookStorage;
import com.foc.exam.driver.util.PersianFormat;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public final class HandbookDownloadHelper {
    private static final ExecutorService DOWNLOAD_EXECUTOR = Executors.newSingleThreadExecutor();

    private HandbookDownloadHelper() {
    }

    public static void openOrDownloadHandbook(
            MainActivity activity,
            @Nullable Runnable onDownloaded,
            Runnable onOpenPdf
    ) {
        if (activity == null || activity.isFinishing()) return;
        if (HandbookStorage.isDownloaded(activity)) {
            onOpenPdf.run();
            return;
        }
        showDownloadDialog(activity, onDownloaded, onOpenPdf);
    }

    public static void showDownloadDialog(
            MainActivity activity,
            @Nullable Runnable onDownloaded,
            Runnable onOpenPdf
    ) {
        if (activity == null || activity.isFinishing()) return;

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_pdf_download, null, false);
        dialog.setContentView(view);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        TextView tvBadge = view.findViewById(R.id.tvPdfBadge);
        TextView tvTitle = view.findViewById(R.id.tvPdfTitle);
        TextView tvSubtitle = view.findViewById(R.id.tvPdfSubtitle);
        ProgressBar progressBar = view.findViewById(R.id.pbPdfDownload);
        TextView tvSize = view.findViewById(R.id.tvPdfSize);
        TextView tvPercent = view.findViewById(R.id.tvPdfPercent);
        Button btnRetry = view.findViewById(R.id.btnPdfRetry);
        Button btnCancel = view.findViewById(R.id.btnPdfCancel);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.90f);
            window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        Handler mainHandler = new Handler(Looper.getMainLooper());
        AtomicBoolean cancelled = new AtomicBoolean(false);

        Runnable startDownload = new Runnable() {
            @Override
            public void run() {
                cancelled.set(false);
                tvBadge.setBackgroundResource(R.drawable.bg_corner_status_ok);
                tvBadge.setText(R.string.pdf_download_badge);
                tvTitle.setText(R.string.pdf_download_title);
                tvSubtitle.setText(R.string.pdf_download_preparing);
                progressBar.setVisibility(View.VISIBLE);
                progressBar.setIndeterminate(true);
                progressBar.setProgress(0);
                tvSize.setText("");
                tvPercent.setText(activity.getString(R.string.pdf_download_percent_fmt, PersianFormat.toFa(0)));
                btnRetry.setVisibility(View.GONE);

                DOWNLOAD_EXECUTOR.execute(() -> {
                    boolean success = false;
                    File targetFile = HandbookStorage.getPdfFile(activity);
                    File tempFile = HandbookStorage.getTempPdfFile(activity);
                    HttpURLConnection connection = null;

                    try {
                        if (tempFile.exists()) {
                            //noinspection ResultOfMethodCallIgnored
                            tempFile.delete();
                        }

                        URL url = new URL(HandbookStorage.HANDBOOK_URL);
                        int redirects = 0;
                        while (redirects < 5) {
                            connection = (HttpURLConnection) url.openConnection();
                            connection.setInstanceFollowRedirects(false);
                            connection.setConnectTimeout(15000);
                            connection.setReadTimeout(30000);
                            connection.setRequestProperty("User-Agent", "AeenRan-Android/1.0");
                            connection.connect();

                            int code = connection.getResponseCode();
                            if (code == HttpURLConnection.HTTP_MOVED_TEMP
                                    || code == HttpURLConnection.HTTP_MOVED_PERM
                                    || code == HttpURLConnection.HTTP_SEE_OTHER
                                    || code == 307
                                    || code == 308) {
                                String location = connection.getHeaderField("Location");
                                connection.disconnect();
                                if (location == null || location.isEmpty()) {
                                    throw new IllegalStateException("Empty redirect location");
                                }
                                url = new URL(url, location);
                                redirects++;
                                continue;
                            }
                            if (code < 200 || code >= 300) {
                                throw new IllegalStateException("HTTP error " + code);
                            }
                            break;
                        }

                        if (connection == null) {
                            throw new IllegalStateException("No HTTP connection");
                        }

                        long totalBytes = connection.getContentLengthLong();
                        if (totalBytes <= 0) {
                            totalBytes = connection.getContentLength();
                        }
                        final long knownTotal = totalBytes;

                        try (InputStream in = new BufferedInputStream(connection.getInputStream());
                             FileOutputStream out = new FileOutputStream(tempFile)) {
                            byte[] buffer = new byte[8192];
                            long downloaded = 0;
                            int read;
                            long lastUiUpdate = 0;

                            while ((read = in.read(buffer)) != -1) {
                                if (cancelled.get()) {
                                    break;
                                }
                                out.write(buffer, 0, read);
                                downloaded += read;

                                long now = System.currentTimeMillis();
                                if (now - lastUiUpdate >= 60 || (knownTotal > 0 && downloaded >= knownTotal)) {
                                    lastUiUpdate = now;
                                    final long cur = downloaded;
                                    mainHandler.post(() -> {
                                        if (!dialog.isShowing() || cancelled.get()) return;
                                        tvSubtitle.setText(R.string.pdf_download_in_progress);
                                        if (knownTotal > 0) {
                                            int pct = Math.min(100, Math.max(0, (int) ((cur * 100L) / knownTotal)));
                                            progressBar.setIndeterminate(false);
                                            progressBar.setProgress(pct);
                                            tvPercent.setText(activity.getString(
                                                    R.string.pdf_download_percent_fmt,
                                                    PersianFormat.toFa(pct)
                                            ));
                                            tvSize.setText(activity.getString(
                                                    R.string.pdf_download_size_fmt,
                                                    formatMb(cur),
                                                    formatMb(knownTotal)
                                            ));
                                        } else {
                                            progressBar.setIndeterminate(true);
                                            tvPercent.setText("");
                                            tvSize.setText(activity.getString(
                                                    R.string.pdf_download_size_unknown_fmt,
                                                    formatMb(cur)
                                            ));
                                        }
                                    });
                                }
                            }
                            out.flush();
                        }

                        if (!cancelled.get() && isValidPdf(tempFile)) {
                            if (targetFile.exists()) {
                                //noinspection ResultOfMethodCallIgnored
                                targetFile.delete();
                            }
                            if (tempFile.renameTo(targetFile)) {
                                HandbookStorage.setLastPage(activity, 0);
                                success = true;
                            }
                        }
                    } catch (Exception ignored) {
                        success = false;
                    } finally {
                        if (connection != null) {
                            connection.disconnect();
                        }
                        if (!success && tempFile.exists()) {
                            //noinspection ResultOfMethodCallIgnored
                            tempFile.delete();
                        }
                    }

                    final boolean finishedOk = success;
                    mainHandler.post(() -> {
                        if (cancelled.get() || activity.isFinishing() || activity.isDestroyed()) {
                            return;
                        }
                        if (finishedOk) {
                            if (dialog.isShowing()) {
                                dialog.dismiss();
                            }
                            if (onDownloaded != null) {
                                onDownloaded.run();
                            }
                            onOpenPdf.run();
                        } else {
                            tvBadge.setBackgroundResource(R.drawable.bg_corner_status_err);
                            tvTitle.setText(R.string.pdf_download_error_title);
                            tvSubtitle.setText(R.string.pdf_download_error_body);
                            progressBar.setIndeterminate(false);
                            progressBar.setProgress(0);
                            tvSize.setText("");
                            tvPercent.setText("");
                            btnRetry.setVisibility(View.VISIBLE);
                        }
                    });
                });
            }
        };

        btnCancel.setOnClickListener(v -> {
            cancelled.set(true);
            File tempFile = HandbookStorage.getTempPdfFile(activity);
            if (tempFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                tempFile.delete();
            }
            if (dialog.isShowing()) {
                dialog.dismiss();
            }
        });

        btnRetry.setOnClickListener(v -> startDownload.run());

        dialog.show();
        startDownload.run();
    }

    private static boolean isValidPdf(File file) {
        if (!file.exists() || file.length() < 1024) return false;
        byte[] header = new byte[5];
        try (FileInputStream fis = new FileInputStream(file)) {
            int read = fis.read(header);
            return read == 5
                    && header[0] == '%'
                    && header[1] == 'P'
                    && header[2] == 'D'
                    && header[3] == 'F'
                    && header[4] == '-';
        } catch (Exception e) {
            return false;
        }
    }

    private static String formatMb(long bytes) {
        double mb = bytes / (1024.0 * 1024.0);
        return PersianFormat.toFa(String.format(Locale.US, "%.1f", mb));
    }
}
