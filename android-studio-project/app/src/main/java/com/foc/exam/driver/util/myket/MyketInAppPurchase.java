package com.foc.exam.driver.util.myket;

import android.app.Activity;
import android.util.Log;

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

    private IabHelper mHelper;
    private boolean allowPayment = false;

    private Activity activity;
    private PayListener listener;
    private LoadingDialog loadingDialog;

    public MyketInAppPurchase(Activity activity) {
        this.activity = activity;
        init();
        EventBus.getDefault().register(this);
    }

    public void init() {

        this.loadingDialog = new LoadingDialog(activity, false);

        listener = new PayListener() {
            @Override
            public void payError(String message) {
                loadingDialog.dismiss();
                if (message != null)
                    AppUtil.showSnackBar(activity.getWindow().getDecorView().getRootView(), message, 2);
            }

            @Override
            public void payOK(String message) {
                loadingDialog.dismiss();
                AppUtil.showSnackBar(activity.getWindow().getDecorView().getRootView(), message, 1);
                activity.onBackPressed();
            }

            @Override
            public void onLoading() {
                loadingDialog.show();
            }
        };


    }

    //start purchase product
    public void goToPurchase(String id) {

        listener.onLoading();

        IabHelper.OnIabSetupFinishedListener startSetup = result -> {


            if (result.isSuccess()) {
                List<String> pays = new ArrayList<>();
                pays.add(id);
                mHelper.queryInventoryAsync(false, pays, (result1, inventory) -> {

                    if (mHelper == null) return;

                    if (result.isFailure()) {
                        listener.payError(activity.getString(R.string.err_payment_1));
                        return;
                    }

                    Purchase purchaseDetail = inventory.getPurchase(id);
                    if (purchaseDetail == null)
                        purchaseProduct(id);
                    else
                        consumeProduct(purchaseDetail);


                });
            } else {
                disposePayment();
                listener.payError(activity.getString(R.string.please_install_myket));
            }

        };


        //connect to myket
        mHelper = new IabHelper(activity, BuildConfig.IAB_PUBLIC_KEY);
        mHelper.startSetup(startSetup);

    }

    private void purchaseProduct(String id) {
        try {

            mHelper.launchPurchaseFlow(activity, id, (result, info) -> {

                if (mHelper == null) return;

                if (result.isFailure()) {
                    Log.i(TAG, "purchaseProduct: "+result.getMessage());
                    disposePayment();
                    listener.payError(activity.getString(R.string.err_payment_2));
                    return;
                }

                //Purchase successful
                consumeProduct(info);


            });

        } catch (Exception e) {
            disposePayment();
            listener.payError(activity.getString(R.string.err_payment_9));
        }
    }


    private void consumeProduct(Purchase info) {
        listener.onLoading();

        try {
            mHelper.consumeAsync(info, (purchase, result) -> {

                if (mHelper == null) return;

                if (result.isSuccess()) {
                    increaseCharge(purchase.getToken(), purchase.getSku());
                } else {
                    disposePayment();
                    listener.payError(activity.getString(R.string.err_payment_4));
                }

            });

        } catch (Exception e) {
            disposePayment();
            listener.payError(activity.getString(R.string.err_payment_3));
        }

    }

    private void increaseCharge(String token, String sku) {

        listener.onLoading();
      /*  new ApiService(activity).goSecondPayment(token, sku, response -> {

            if (response == null) {
                listener.payError(null);
                return;
            }

            if (response.status)
                listener.payOK(response.getMessage() + "");
            else
                listener.payError(response.getMessage() + "");

        }, error -> listener.payError(activity.getString(R.string.err)));*/

    }


    public void disposePayment() {
        // EventBus.getDefault().unregister(this);
        if (mHelper != null)
            mHelper.dispose();
        mHelper = null;
    }


    public static interface PayListener {
        void payError(String message);

        void payOK(String message);

        void onLoading();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onMessageEvent(SkuPayment event) {
        goToPurchase(event.sku);
    }

}
