package com.foc.exam.driver.ui.dialog;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;


import androidx.annotation.NonNull;

import com.foc.exam.driver.BuildConfig;
import com.foc.exam.driver.R;

public class DialogWebHtml extends Dialog {


    public DialogWebHtml(@NonNull Context context,String link) {
        super(context);
        this.link=link;
        setCancelable(false);
    }

    private String link;
    private View loading;
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.dialog_web_html);


        getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        getWindow().setGravity(Gravity.CENTER);
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        findViewById(R.id.appCompatButton_ok).setOnClickListener(v ->
                dismiss()
        );

        webView = findViewById(R.id.webView2);
        loading = findViewById(R.id.loadingLayout);
        webView.getSettings().setUserAgentString("WebViewDriverExam-" + BuildConfig.VERSION_CODE);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.setWebViewClient(webViewClient);
        webView.loadUrl(link);
    }

    public WebViewClient webViewClient = new WebViewClient() {

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String urlNewString) {
            view.loadUrl(urlNewString);
            loading.setVisibility(View.VISIBLE);
            return true;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            loading.setVisibility(View.GONE);
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError err) {
            loading.setVisibility(View.VISIBLE);
        }
    };

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
