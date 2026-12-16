package com.foc.exam.driver.util.myket;

import android.app.Activity;
import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.foc.exam.driver.BuildConfig;
import com.foc.exam.driver.R;
import com.foc.exam.driver.api.model.wallet.SkuPayment;
import com.foc.exam.driver.ui.view.LoadingDialog;
import com.foc.exam.driver.util.AppUtil;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.ArrayList;
import java.util.List;

import ir.myket.billingclient.IabHelper;
import ir.myket.billingclient.util.Purchase;

public class MyketInAppPurchase {

    public static final String TAG = "myketpayinfo";

    public interface OnPurchaseCompletedListener {
        void onPurchaseCompleted(@Nullable String sku, @Nullable String planTitle);
    }

    private final Activity activity;
    @Nullable
    private final OnPurchaseCompletedListener completedListener;
    private final LoadingDialog loadingDialog;

    @Nullable
    private IabHelper mHelper;
    private boolean isPurchasing = false;
    @Nullable
    private String activeSku;
    @Nullable
    private String activePlanTitle;

    public MyketInAppPurchase(@NonNull Activity activity) {
        this(activity, null);
    }

    public MyketInAppPurchase(
            @NonNull Activity activity,
            @Nullable OnPurchaseCompletedListener completedListener
    ) {
        this.activity = activity;
        this.completedListener = completedListener;
        this.loadingDialog = new LoadingDialog(activity, false);
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
    }

    public void goToPurchase(@Nullable String sku) {
        goToPurchase(sku, null);
    }

    public void goToPurchase(@Nullable String sku, @Nullable String planTitle) {
        if (!isActivityAlive() || isPurchasing) {
            return;
        }
        if (sku == null || sku.trim().isEmpty()) {
            showError(activity.getString(R.string.err_payment_9));
            return;
        }

        disposeHelperOnly();
        isPurchasing = true;
        activeSku = sku.trim();
        activePlanTitle = (planTitle != null && !planTitle.trim().isEmpty()) ? planTitle.trim() : null;
        showLoading();

        final String targetSku = activeSku;
        try {
            mHelper = new IabHelper(activity, BuildConfig.IAB_PUBLIC_KEY);
            mHelper.startSetup(result -> {
                if (mHelper == null || !isActivityAlive()) {
                    disposePayment();
                    return;
                }
                if (result == null || !result.isSuccess()) {
                    disposePayment();
                    showError(activity.getString(R.string.please_install_myket));
                    return;
                }

                List<String> skus = new ArrayList<>();
                skus.add(targetSku);
                try {
                    mHelper.queryInventoryAsync(false, skus, (inventoryResult, inventory) -> {
                        if (mHelper == null || !isActivityAlive()) {
                            disposePayment();
                            return;
                        }
                        if (inventoryResult == null || inventoryResult.isFailure() || inventory == null) {
                            disposePayment();
                            showError(activity.getString(R.string.err_payment_1));
                            return;
                        }

                        Purchase existingPurchase = inventory.getPurchase(targetSku);
                        if (existingPurchase == null) {
                            purchaseProduct(targetSku);
                        } else {
                            // خرید قبلی مصرف‌نشده: ابتدا با سرور تایید و سپس مصرف می‌شود.
                            verifyAndConsumePurchase(existingPurchase);
                        }
                    });
                } catch (Exception e) {
                    Log.e(TAG, "queryInventoryAsync failed", e);
                    disposePayment();
                    showError(activity.getString(R.string.err_payment_1));
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "startSetup failed", e);
            disposePayment();
            showError(activity.getString(R.string.please_install_myket));
        }
    }

    private void purchaseProduct(@NonNull String sku) {
        if (mHelper == null || !isActivityAlive()) {
            disposePayment();
            return;
        }
        try {
            mHelper.launchPurchaseFlow(activity, sku, (result, info) -> {
                if (mHelper == null || !isActivityAlive()) {
                    disposePayment();
                    return;
                }
                if (result == null || result.isFailure() || info == null) {
                    Log.i(TAG, "purchaseProduct failed: " + (result != null ? result.getMessage() : "null"));
                    disposePayment();
                    showError(activity.getString(R.string.err_payment_2));
                    return;
                }

                // ابتدا تایید سمت سرور و سپس consume انجام می‌شود تا در صورت قطع اینترنت، خرید نسوزد.
                verifyAndConsumePurchase(info);
            });
        } catch (Exception e) {
            Log.e(TAG, "launchPurchaseFlow failed", e);
            disposePayment();
            showError(activity.getString(R.string.err_payment_9));
        }
    }

    /**
     * تایید خرید با سرور اختصاصی قبل از consumeAsync.
     * هشدار: پیش از انتشار نسخه نهایی حتماً تایید توکن با سرور خود را فعال کنید و
     * فقط در صورت پاسخ موفق سرور، {@link #consumeProduct(Purchase, String, String)} را صدا بزنید.
     */
    private void verifyAndConsumePurchase(@NonNull Purchase purchase) {
        showLoading();
        /*
        new ApiService(activity).goSecondPayment(purchase.getToken(), purchase.getSku(), response -> {
            if (!isActivityAlive()) {
                disposePayment();
                return;
            }
            if (response == null) {
                disposePayment();
                showError(activity.getString(R.string.err));
                return;
            }
            if (response.status) {
                consumeProduct(purchase, activePlanTitle, response.getMessage());
            } else {
                disposePayment();
                showError(response.getMessage());
            }
        }, error -> {
            disposePayment();
            showError(activity.getString(R.string.err));
        });
        */

        // تا زمان اتصال وب‌سرویس تایید، مستقیماً مصرف و فعال‌سازی موقت انجام می‌شود تا لودینگ قفل نشود.
        consumeProduct(purchase, activePlanTitle, null);
    }

    private void consumeProduct(
            @NonNull Purchase info,
            @Nullable String resolvedTitle,
            @Nullable String serverMessage
    ) {
        if (mHelper == null || !isActivityAlive()) {
            disposePayment();
            return;
        }
        showLoading();
        try {
            mHelper.consumeAsync(info, (purchase, result) -> {
                if (mHelper == null || !isActivityAlive()) {
                    disposePayment();
                    return;
                }
                if (result != null && result.isSuccess()) {
                    String sku = purchase != null ? purchase.getSku() : activeSku;
                    disposePayment();
                    String message;
                    if (serverMessage != null && !serverMessage.trim().isEmpty()) {
                        message = serverMessage.trim();
                    } else if (resolvedTitle != null && !resolvedTitle.trim().isEmpty()) {
                        message = activity.getString(R.string.sub_activated_plan_toast_fmt, resolvedTitle.trim());
                    } else {
                        message = activity.getString(R.string.sub_activated_toast);
                    }
                    showSuccess(sku, resolvedTitle, message);
                } else {
                    disposePayment();
                    showError(activity.getString(R.string.err_payment_4));
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "consumeAsync failed", e);
            disposePayment();
            showError(activity.getString(R.string.err_payment_3));
        }
    }

    private void showLoading() {
        runOnUi(() -> {
            if (isActivityAlive() && !loadingDialog.isShowing()) {
                try {
                    loadingDialog.show();
                } catch (Exception ignored) {
                }
            }
        });
    }

    private void dismissLoading() {
        runOnUi(() -> {
            if (loadingDialog.isShowing()) {
                try {
                    loadingDialog.dismiss();
                } catch (Exception ignored) {
                }
            }
        });
    }

    private void showError(@Nullable String message) {
        dismissLoading();
        if (message == null || message.trim().isEmpty()) {
            return;
        }
        runOnUi(() -> {
            if (isActivityAlive()) {
                AppUtil.showSnackBar(getSnackbarAnchor(), message, 2);
            }
        });
    }

    private void showSuccess(
            @Nullable String sku,
            @Nullable String planTitle,
            @NonNull String message
    ) {
        dismissLoading();
        runOnUi(() -> {
            if (!isActivityAlive()) {
                return;
            }
            AppUtil.showSnackBar(getSnackbarAnchor(), message, 1);
            if (completedListener != null) {
                completedListener.onPurchaseCompleted(sku, planTitle);
            }
        });
    }

    @Nullable
    private View getSnackbarAnchor() {
        View content = activity.findViewById(android.R.id.content);
        if (content != null) {
            return content;
        }
        return activity.getWindow() != null ? activity.getWindow().getDecorView().getRootView() : null;
    }

    private void runOnUi(@NonNull Runnable action) {
        if (activity != null) {
            activity.runOnUiThread(action);
        }
    }

    private boolean isActivityAlive() {
        return activity != null && !activity.isFinishing() && !activity.isDestroyed();
    }

    private void disposeHelperOnly() {
        if (mHelper != null) {
            try {
                mHelper.dispose();
            } catch (Exception ignored) {
            }
            mHelper = null;
        }
    }

    /**
     * پایان یک چرخه خرید (بدون لغو عضویت EventBus تا کاربر بتواند دوباره خرید انجام دهد).
     */
    public void disposePayment() {
        disposeHelperOnly();
        isPurchasing = false;
        activeSku = null;
        activePlanTitle = null;
        dismissLoading();
    }

    /**
     * آزادسازی کامل هنگام بسته شدن Activity (جلوگیری از نشت حافظه و اجرای تکراری رویدادها).
     */
    public void release() {
        disposePayment();
        if (EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().unregister(this);
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onMessageEvent(SkuPayment event) {
        if (event == null) {
            return;
        }
        goToPurchase(event.sku, event.name);
    }
}
