package com.foc.exam.driver.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.foc.exam.driver.BuildConfig;
import com.foc.exam.driver.R;
import com.foc.exam.driver.api.ApiService;
import com.foc.exam.driver.data.SubscriptionManager;
import com.foc.exam.driver.util.AppStorage;
import com.foc.exam.driver.util.AppUtil;
import com.foc.exam.driver.util.DeviceSecurityHelper;
import com.foc.exam.driver.util.EdgeToEdgeHelper;
import com.foc.exam.driver.util.PersianFormat;

/**
 * صفحه اسپلش ابتدایی برنامه:
 * پیش از ورود به صفحه اصلی، وضعیت کاربر، فعال بودن دوره رایگان و اعتبار باقی‌مانده (به ثانیه)
 * را از سرور دریافت می‌کند.
 */
public class SplashActivity extends AppCompatActivity {
    private static final long MIN_SPLASH_DURATION_MS = 1500L;

    private SubscriptionManager subscriptionManager;
    private View splashRoot;
    private View brandGroup;
    private View loadingGroup;
    private View errorGroup;
    private TextView tvError;
    private Button btnRetry;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    @Nullable
    private Runnable pendingNavigation;
    private boolean isChecking = false;
    private boolean hasNavigated = false;
    private long checkStartedAtMs = 0L;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(AppUtil.lockLayoutDirection(newBase, true));
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppUtil.applyWindowLayoutDirection(this, true);
        setContentView(R.layout.activity_splash);

        splashRoot = findViewById(R.id.splashRoot);
        brandGroup = findViewById(R.id.splashBrandGroup);
        loadingGroup = findViewById(R.id.splashLoadingGroup);
        errorGroup = findViewById(R.id.splashErrorGroup);
        tvError = findViewById(R.id.tvSplashError);
        btnRetry = findViewById(R.id.btnSplashRetry);
        TextView tvVersion = findViewById(R.id.tvSplashVersion);

        EdgeToEdgeHelper.setup(this, splashRoot, splashRoot, splashRoot, false, false);

        tvVersion.setText(getString(
                R.string.splash_version_fmt,
                PersianFormat.toFa(BuildConfig.VERSION_NAME)
        ));

        btnRetry.setOnClickListener(v -> checkLoginStatus());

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
        checkLoginStatus();
    }

    private void checkLoginStatus() {
        if (isChecking || hasNavigated || isFinishing() || isDestroyed()) {
            return;
        }
        isChecking = true;
        checkStartedAtMs = SystemClock.elapsedRealtime();
        showLoadingState();

        AppStorage storage = AppStorage.instance(this);
        String savedToken = storage.getToken();
        if ((storage.isLogin() || storage.isGuestLogin()) && savedToken != null && !savedToken.trim().isEmpty()) {
            getUserStatus();
        } else {
            loginGuest();
        }
    }

    private void loginGuest() {
        ApiService.init(this).loginGuest(response -> {
                    if (isFinishing() || isDestroyed() || hasNavigated) {
                        isChecking = false;
                        return;
                    }
                    if (response == null) {
                        isChecking = false;
                        showErrorState(getString(R.string.err));
                        return;
                    }

                    if (response.getResult()) {
                        String newToken = response.getToken();
                        if (newToken == null || newToken.trim().isEmpty()) {
                            isChecking = false;
                            showErrorState(getString(R.string.err));
                            return;
                        }
                        AppStorage.instance(this)
                                .setToken(newToken.trim())
                                .setUser(null)
                                .setId(null)
                                .setGuestLogin(true);
                        getUserStatus();
                    } else if ("HAVE_TO_LOGIN".equalsIgnoreCase(response.getMessage())) {
                        isChecking = false;
                        AppStorage.instance(this).clearSession();
                        openStartActivity();
                    } else {
                        isChecking = false;
                        showErrorState(response.getMessage());
                    }
                }, error -> {
                    isChecking = false;
                    if (isFinishing() || isDestroyed() || hasNavigated) {
                        return;
                    }
                    showErrorState(getString(R.string.err));
                }
        );
    }

    private void getUserStatus() {
        if (hasNavigated || isFinishing() || isDestroyed()) {
            isChecking = false;
            return;
        }

        String token = AppStorage.instance(this).getToken();
        if (token == null || token.trim().isEmpty()) {
            loginGuest();
            return;
        }

        ApiService.init(this).getUser(token.trim(), response -> {
            if (isFinishing() || isDestroyed() || hasNavigated) {
                isChecking = false;
                return;
            }
            if (response == null) {
                isChecking = false;
                showErrorState(getString(R.string.err));
                return;
            }

            if (!response.status) {
                isChecking = false;
               /* if ("HAVE_TO_LOGIN".equalsIgnoreCase(response.message)) {
                    AppStorage.instance(SplashActivity.this).clearSession();
                }*/
                //just show error
                showErrorState(response.message);
                return;
            }

            AppStorage storage = AppStorage.instance(SplashActivity.this);
            if (response.token != null && !response.token.trim().isEmpty()) {
                storage.setToken(response.token.trim());
            }
            String username = response.username != null ? response.username.trim() : "";
            storage.setUser(username.isEmpty() ? null : username);

            syncPendingPurchaseThenLoadCredit();
        }, error -> {
            isChecking = false;
            if (isFinishing() || isDestroyed() || hasNavigated) {
                return;
            }
            showErrorState(getString(R.string.err));
        });
    }

    private void syncPendingPurchaseThenLoadCredit() {
        if (hasNavigated || isFinishing() || isDestroyed()) {
            isChecking = false;
            return;
        }
        AppStorage storage = AppStorage.instance(this);
        if (!storage.hasPendingPurchase()) {
            loadMyCredit();
            return;
        }
        String pendingToken = storage.getPendingPurchaseToken();
        String pendingSku = storage.getPendingProductId();
        ApiService.init(this).goSecondPayment(pendingToken, pendingSku, response -> {
            if (isFinishing() || isDestroyed() || hasNavigated) {
                isChecking = false;
                return;
            }
            if (response == null) {
                isChecking = false;
                showErrorState(getString(R.string.sub_pending_retry_err));
                return;
            }
            storage.clearPendingPurchase();
            loadMyCredit();
        }, error -> {
            isChecking = false;
            if (isFinishing() || isDestroyed() || hasNavigated) {
                return;
            }
            showErrorState(getString(R.string.sub_pending_retry_err));
        });
    }

    private void loadMyCredit() {
        if (hasNavigated || isFinishing() || isDestroyed()) {
            isChecking = false;
            return;
        }
        ApiService.init(this).getMyCredit(response -> {
            if (isFinishing() || isDestroyed() || hasNavigated) {
                isChecking = false;
                return;
            }
            if (response == null || !response.status) {
                isChecking = false;
                String msg = (response != null && response.message != null && !response.message.trim().isEmpty())
                        ? response.message.trim()
                        : getString(R.string.err);
                showErrorState(msg);
                return;
            }
            subscriptionManager.applyWalletModel(response);
            isChecking = false;
            proceedAfterMinDuration();
        }, error -> {
            isChecking = false;
            if (isFinishing() || isDestroyed() || hasNavigated) {
                return;
            }
            showErrorState(getString(R.string.err));
        });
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

    private void openStartActivity() {
        if (hasNavigated || isFinishing() || isDestroyed()) {
            return;
        }
        hasNavigated = true;
        cancelPendingNavigation();
        Intent intent = new Intent(this, StartActivity.class);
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
