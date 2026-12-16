package com.foc.exam.driver.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.foc.exam.driver.BuildConfig;
import com.foc.exam.driver.R;
import com.foc.exam.driver.data.SubscriptionManager;
import com.foc.exam.driver.util.DeviceSecurityHelper;
import com.foc.exam.driver.util.EdgeToEdgeHelper;
import com.foc.exam.driver.util.PersianFormat;

import java.util.List;

/**
 * صفحه اسپلش ابتدایی برنامه:
 * پیش از ورود به صفحه اصلی، وضعیت اشتراک کاربر را از سرور بررسی می‌کند
 * (در صورت فعال بودن، اشتراک را فعال می‌کند و در غیر این صورت دوره رایگان معتبر را حفظ می‌کند).
 */
public class SplashActivity extends AppCompatActivity {
    private static final long MIN_SPLASH_DURATION_MS = 700L;

    private SubscriptionManager subscriptionManager;
    private View splashRoot;
    private View brandGroup;
    private View loadingGroup;
    private View errorGroup;
    private TextView tvStatus;
    private TextView tvError;
    private Button btnRetry;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    @Nullable
    private Runnable pendingNavigation;
    private boolean isChecking = false;
    private boolean hasNavigated = false;
    private long checkStartedAtMs = 0L;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        splashRoot = findViewById(R.id.splashRoot);
        brandGroup = findViewById(R.id.splashBrandGroup);
        loadingGroup = findViewById(R.id.splashLoadingGroup);
        errorGroup = findViewById(R.id.splashErrorGroup);
        tvStatus = findViewById(R.id.tvSplashStatus);
        tvError = findViewById(R.id.tvSplashError);
        btnRetry = findViewById(R.id.btnSplashRetry);
        TextView tvVersion = findViewById(R.id.tvSplashVersion);

        EdgeToEdgeHelper.setup(this, splashRoot, splashRoot, splashRoot, false, false);

        tvVersion.setText(getString(
                R.string.splash_version_fmt,
                PersianFormat.toFa(BuildConfig.VERSION_NAME)
        ));

        btnRetry.setOnClickListener(v -> checkSubscriptionStatus());

        brandGroup.setAlpha(0f);
        brandGroup.setTranslationY(24f);
        brandGroup.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(420L)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        if (DeviceSecurityHelper.isParallelOrClonedEnvironment(this)) {
            splashRoot.setVisibility(View.INVISIBLE);
            splashRoot.post(() ->
                    SubscriptionDialogHelper.showParallelEnvironmentBlockedDialog(this));
            return;
        }

        subscriptionManager = SubscriptionManager.getInstance(this);
        checkSubscriptionStatus();
    }

    private void checkSubscriptionStatus() {
        if (isChecking || hasNavigated || isFinishing() || isDestroyed()) {
            return;
        }
        isChecking = true;
        checkStartedAtMs = SystemClock.elapsedRealtime();
        tvStatus.setText(R.string.splash_checking_status);
        showLoadingState();

        subscriptionManager.fetchRemoteSubscriptionStatus(
                new SubscriptionManager.OnRemoteStatusCheckListener() {
                    @Override
                    public void onStatusChecked(boolean isSubscribed, boolean isTrialActive) {
                        if (isFinishing() || isDestroyed() || hasNavigated) {
                            isChecking = false;
                            return;
                        }
                        loadSubscriptionPlans();
                    }

                    @Override
                    public void onCheckFailed(@NonNull String errorMessage) {
                        isChecking = false;
                        if (isFinishing() || isDestroyed() || hasNavigated) {
                            return;
                        }
                        showErrorState(errorMessage);
                    }
                }
        );
    }

    private void loadSubscriptionPlans() {
        tvStatus.setText(R.string.splash_loading_plans);
        subscriptionManager.fetchSubscriptionPlans(
                new SubscriptionManager.OnSubscriptionPlansListener() {
                    @Override
                    public void onPlansLoaded(@NonNull List<SubscriptionManager.SubscriptionPlan> plans) {
                        isChecking = false;
                        if (isFinishing() || isDestroyed() || hasNavigated) {
                            return;
                        }
                        proceedAfterMinDuration();
                    }

                    @Override
                    public void onPlansLoadFailed(@NonNull String errorMessage) {
                        isChecking = false;
                        if (isFinishing() || isDestroyed() || hasNavigated) {
                            return;
                        }
                        showErrorState(errorMessage);
                    }
                }
        );
    }

    private void proceedAfterMinDuration() {
        long elapsed = SystemClock.elapsedRealtime() - checkStartedAtMs;
        long remainingDelay = Math.max(0L, MIN_SPLASH_DURATION_MS - elapsed);
        if (remainingDelay == 0L) {
            openMainActivity();
        } else {
            cancelPendingNavigation();
            pendingNavigation = this::openMainActivity;
            mainHandler.postDelayed(pendingNavigation, remainingDelay);
        }
    }

    private void showLoadingState() {
        errorGroup.setVisibility(View.GONE);
        loadingGroup.setVisibility(View.VISIBLE);
        btnRetry.setEnabled(false);
    }

    private void showErrorState(@Nullable String message) {
        loadingGroup.setVisibility(View.GONE);
        errorGroup.setVisibility(View.VISIBLE);
        btnRetry.setEnabled(true);
        if (message != null && !message.trim().isEmpty()) {
            tvError.setText(message);
        } else {
            tvError.setText(R.string.splash_error_network);
        }
    }

    private void openMainActivity() {
        if (hasNavigated || isFinishing() || isDestroyed()) {
            return;
        }
        hasNavigated = true;
        cancelPendingNavigation();
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        applyFadeTransition();
        finish();
    }

    @SuppressWarnings("deprecation")
    private void applyFadeTransition() {
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void cancelPendingNavigation() {
        if (pendingNavigation != null) {
            mainHandler.removeCallbacks(pendingNavigation);
            pendingNavigation = null;
        }
    }

    @Override
    protected void onDestroy() {
        cancelPendingNavigation();
        if (brandGroup != null) {
            brandGroup.animate().cancel();
        }
        super.onDestroy();
    }
}
