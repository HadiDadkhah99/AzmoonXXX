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
import com.foc.exam.driver.api.ApiService;
import com.foc.exam.driver.data.SubscriptionManager;
import com.foc.exam.driver.util.AppStorage;
import com.foc.exam.driver.util.AppUtil;
import com.foc.exam.driver.util.DeviceSecurityHelper;
import com.foc.exam.driver.util.EdgeToEdgeHelper;
import com.foc.exam.driver.util.PersianFormat;

import java.util.List;

/**
 * صفحه اسپلش ابتدایی برنامه:
 * پیش از ورود به صفحه اصلی، وضعیت اشتراک، مجاز بودن دوره رایگان و مدت‌زمان دوره رایگان (به ثانیه)
 * را از سرور دریافت می‌کند (تا زمان تنظیم آدرس API، به‌صورت شبیه‌سازی‌شده از SubscriptionManager خوانده می‌شود).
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
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
        showLoadingState();

        if (new AppStorage(this).isLogin() || new AppStorage(this).isGuestLogin()) {
            new Handler().postDelayed(() -> {
                //already login so go to main activity
                startActivity(new Intent(this, MainActivity.class));
                finish();
            }, MIN_SPLASH_DURATION_MS);
        } else
            loginGuest();
    }

    private void loginGuest() {
        new ApiService(this).loginGuest(response -> {
                    if (response == null)
                        return;

                    if (response.getResult()) {

                        //save data
                        new AppStorage(this).setToken(response.getToken()).setUser(null).setId(null).setGuestLogin(true);
                        //go activity
                        startActivity(new Intent(this, MainActivity.class));
                        finish();

                    } else if ("HAVE_TO_LOGIN".equalsIgnoreCase(response.getMessage())) {
                        //need login
                        //startActivity(new Intent(this, LoginActivity.class));
                        //finish();
                    } else
                        AppUtil.showSnackBar(getWindow().getDecorView().getRootView(), response.getMessage(), 2);


                }, error -> {
                    showErrorState(getString(R.string.err));
                }
        );
    }

    private void getUserStatus() {
        if (isChecking || hasNavigated || isFinishing() || isDestroyed()) {
            return;
        }

        isChecking = true;
        checkStartedAtMs = SystemClock.elapsedRealtime();


        ApiService.init(this).getUser(AppStorage.instance(this).getToken(), response -> {
            if (isFinishing() || isDestroyed() || hasNavigated) {
                isChecking = false;
                return;
            }

            //check user status is active or not active
            if(!response.status){
                AppUtil.showSnackBar(getWindow().getDecorView().getRootView(), response.message, 2);
                return;
            }

            //set new token
            AppStorage.instance(SplashActivity.this).setToken(response.token);

            //is trial active
            boolean isTrialActive = response.isTrialActive;
            //remaining time
            long time = response.credit;

            loadSubscriptionPlans();


        }, error -> {
            isChecking = false;
            if (isFinishing() || isDestroyed() || hasNavigated) {
                return;
            }
            showErrorState(getString(R.string.err));
        });


    }

    private void loadSubscriptionPlans() {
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
