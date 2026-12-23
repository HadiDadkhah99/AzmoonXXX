package com.foc.exam.driver.ui.dialog;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;

import com.foc.exam.driver.BuildConfig;
import com.foc.exam.driver.R;

public class DialogWebHtml extends Dialog {

    private final String link;
    private View loading;
    private WebView webView;

    public DialogWebHtml(@NonNull Context context, String link) {
        super(context);
        this.link = link;
        setCancelable(false);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.dialog_web_html);

        Window window = getWindow();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            window.setGravity(Gravity.CENTER);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        findViewById(R.id.appCompatButton_ok).setOnClickListener(v -> dismiss());

        webView = findViewById(R.id.webView2);
        loading = findViewById(R.id.loadingLayout);
        webView.getSettings().setUserAgentString("WebViewDriverExam-" + BuildConfig.VERSION_CODE);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.setWebViewClient(webViewClient);

        setOnKeyListener((dialog, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP) {
                if (webView != null && webView.canGoBack()) {
                    webView.goBack();
                } else {
                    dismiss();
                }
                return true;
            }
            return false;
        });

        if (isAllowedUrl(link)) {
            webView.loadUrl(link);
        } else {
            loading.setVisibility(View.GONE);
        }
    }

    private static boolean isAllowedUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return false;
        }
        Uri uri = Uri.parse(url.trim());
        String scheme = uri.getScheme();
        return "https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme);
    }

    public final WebViewClient webViewClient = new WebViewClient() {

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            if (request == null || request.getUrl() == null) {
                return true;
            }
            String url = request.getUrl().toString();
            if (isAllowedUrl(url)) {
                loading.setVisibility(View.VISIBLE);
                view.loadUrl(url);
            }
            return true;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            if (loading != null) {
                loading.setVisibility(View.GONE);
            }
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError err) {
            super.onReceivedError(view, req, err);
            if (loading != null && (req == null || req.isForMainFrame())) {
                loading.setVisibility(View.GONE);
            }
        }
    };

    @Override
    public void dismiss() {
        if (webView != null) {
            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.destroy();
            webView = null;
        }
        super.dismiss();
    }
}
