package com.foc.exam.driver.ui.fragment;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.webkit.WebViewAssetLoader;

import com.foc.exam.driver.R;
import com.foc.exam.driver.data.HistoryRepository;
import com.foc.exam.driver.data.MistakeRepository;
import com.foc.exam.driver.data.QuestionRepository;
import com.foc.exam.driver.databinding.FragmentGameWebviewBinding;
import com.foc.exam.driver.model.ExamHistoryItem;
import com.foc.exam.driver.model.GameResultPayload;
import com.foc.exam.driver.model.MistakeItem;
import com.foc.exam.driver.util.EdgeToEdgeHelper;
import com.google.gson.Gson;

import java.util.ArrayList;

public class GameWebViewFragment extends Fragment {
    public static final String ARG_MODE = "arg_mode";
    public static final String ARG_CATEGORY = "arg_category";
    public static final String ARG_COUNT = "arg_count";
    public static final String ARG_TITLE = "arg_title";
    public static final String ARG_RENDER = "arg_render";
    public static final String ARG_MUTED = "arg_muted";

    private FragmentGameWebviewBinding binding;
    private String mode;
    private String category;
    private int count;
    private String title;
    private String renderMode;
    private boolean muted;

    @SuppressLint("SetJavaScriptEnabled")
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGameWebviewBinding.inflate(inflater, container, false);
        EdgeToEdgeHelper.applyInsets(
                binding.gameRoot,
                binding.gameRoot,
                binding.gameRoot
        );

        Bundle args = getArguments();
        mode = args != null ? args.getString(ARG_MODE) : "practice";
        if (mode == null) mode = "practice";
        category = args != null ? args.getString(ARG_CATEGORY) : "all";
        if (category == null) category = "all";
        count = args != null ? args.getInt(ARG_COUNT, 10) : 10;
        title = args != null ? args.getString(ARG_TITLE) : null;
        if (title == null) title = getString(R.string.title_game);
        renderMode = args != null ? args.getString(ARG_RENDER) : "3d";
        if (renderMode == null) renderMode = "3d";
        muted = args != null && args.getBoolean(ARG_MUTED, false);

        WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(requireContext()))
                .build();

        WebSettings settings = binding.gameWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);

        binding.gameWebView.setBackgroundColor(Color.parseColor("#1D273B"));
        binding.gameWebView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        binding.gameWebView.setWebChromeClient(new WebChromeClient());
        binding.gameWebView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");

        binding.gameWebView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, @NonNull WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (binding != null) {
                    binding.loadingOverlay.postDelayed(() -> hideLoadingOverlay(), 3500);
                }
            }
        });

        String url = "https://appassets.androidplatform.net/assets/game/index.html"
                + "?webview=1&autostart=1"
                + "&mode=" + Uri.encode(mode)
                + "&category=" + Uri.encode(category)
                + "&count=" + count
                + "&render=" + Uri.encode(renderMode)
                + "&title=" + Uri.encode(title)
                + "&muted=" + (muted ? "1" : "0");

        binding.gameWebView.loadUrl(url);

        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        navigateBack();
                    }
                }
        );

        return binding.getRoot();
    }

    private void navigateBack() {
        if (isAdded()) {
            NavHostFragment.findNavController(this).popBackStack();
        }
    }

    private void hideLoadingOverlay() {
        if (binding != null && binding.loadingOverlay.getVisibility() != View.GONE) {
            binding.loadingOverlay.animate()
                    .alpha(0f)
                    .setDuration(180)
                    .withEndAction(() -> {
                        if (binding != null) {
                            binding.loadingOverlay.setVisibility(View.GONE);
                        }
                    })
                    .start();
        }
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.gameWebView.stopLoading();
            binding.gameWebView.destroy();
        }
        binding = null;
        super.onDestroyView();
    }

    public class AndroidBridge {
        @JavascriptInterface
        public void onGameReady() {
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> hideLoadingOverlay());
        }

        @JavascriptInterface
        public void onGameExit() {
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> navigateBack());
        }

        @JavascriptInterface
        public void onGameCompleted(String json) {
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                GameResultPayload payload;
                try {
                    payload = new Gson().fromJson(json, GameResultPayload.class);
                } catch (Exception e) {
                    payload = null;
                }
                if (payload == null) {
                    navigateBack();
                    return;
                }

                ExamHistoryItem summary = new ExamHistoryItem();
                summary.title = payload.title != null && !payload.title.isEmpty() ? payload.title : title;
                summary.mode = payload.mode != null ? payload.mode : mode;
                summary.category = payload.category != null ? payload.category : category;
                summary.delivery = "drive";
                summary.correct = payload.correct;
                summary.total = Math.max(1, payload.total);
                summary.passed = payload.passed;
                summary.timestamp = payload.timestamp > 0 ? payload.timestamp : System.currentTimeMillis();

                new HistoryRepository(requireContext()).saveResult(summary);

                ArrayList<MistakeItem> mistakes = payload.mistakes != null
                        ? new ArrayList<>(payload.mistakes)
                        : new ArrayList<>();
                new MistakeRepository(requireContext()).recordMistakesByQuestionTexts(
                        mistakes,
                        QuestionRepository.getInstance(requireContext())
                );

                Bundle args = new Bundle();
                args.putString(ResultsFragment.ARG_TITLE, summary.title);
                args.putString(ResultsFragment.ARG_MODE, summary.mode);
                args.putString(ResultsFragment.ARG_CATEGORY, summary.category);
                args.putString(ResultsFragment.ARG_DELIVERY, "drive");
                args.putString(ResultsFragment.ARG_RENDER, renderMode);
                args.putBoolean(ResultsFragment.ARG_MUTED, muted);
                args.putInt(ResultsFragment.ARG_COUNT, summary.total);
                args.putInt(ResultsFragment.ARG_CORRECT, summary.correct);
                args.putInt(ResultsFragment.ARG_TOTAL, summary.total);
                args.putBoolean(ResultsFragment.ARG_PASSED, summary.passed);
                args.putSerializable(ResultsFragment.ARG_MISTAKES, mistakes);

                NavHostFragment.findNavController(GameWebViewFragment.this)
                        .navigate(R.id.action_gameWebViewFragment_to_resultsFragment, args);
            });
        }
    }
}
