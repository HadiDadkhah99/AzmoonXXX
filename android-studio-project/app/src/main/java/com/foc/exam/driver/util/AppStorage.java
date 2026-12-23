package com.foc.exam.driver.util;

import android.content.Context;
import android.content.SharedPreferences;

public class AppStorage {

    private final SharedPreferences sharedPreferences;
    private static final String app_share = "app_storage";
    private static final String TOKEN = "token";
    private static final String LOGIN = "login";
    private static final String GUEST_LOGIN = "guest_login";
    private static final String USER = "user";
    private static final String ID = "id";
    private static final String PENDING_PURCHASE_TOKEN = "pending_purchase_token";
    private static final String PENDING_PRODUCT_ID = "pending_product_id";
    private static final String PENDING_PLAN_TITLE = "pending_plan_title";

    public AppStorage(Context context) {
        sharedPreferences = context.getApplicationContext().getSharedPreferences(app_share, Context.MODE_PRIVATE);
    }

    public static AppStorage instance(Context context) {
        return new AppStorage(context);
    }

    public AppStorage setToken(String token) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(TOKEN, token != null ? token : "");
        editor.apply();
        return this;
    }

    public String getToken() {
        return sharedPreferences.getString(TOKEN, "");
    }

    public AppStorage setUser(String user) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(USER, user != null ? user : "");
        editor.apply();
        return this;
    }

    public String getUser() {
        return sharedPreferences.getString(USER, "");
    }

    public AppStorage setId(String id) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(ID, id != null ? id : "");
        editor.apply();
        return this;
    }

    public String getId() {
        return sharedPreferences.getString(ID, "");
    }

    public AppStorage setLogin(boolean login) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(LOGIN, login);
        editor.apply();
        return this;
    }

    public AppStorage setGuestLogin(boolean login) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(GUEST_LOGIN, login);
        editor.apply();
        return this;
    }

    public boolean isLogin() {
        return sharedPreferences.getBoolean(LOGIN, false);
    }

    public boolean isGuestLogin() {
        return sharedPreferences.getBoolean(GUEST_LOGIN, false);
    }

    public AppStorage clearSession() {
        sharedPreferences.edit()
                .remove(TOKEN)
                .remove(USER)
                .remove(ID)
                .putBoolean(LOGIN, false)
                .putBoolean(GUEST_LOGIN, false)
                .apply();
        return this;
    }

    public void savePendingPurchase(String purchaseToken, String productId, String planTitle) {
        sharedPreferences.edit()
                .putString(PENDING_PURCHASE_TOKEN, purchaseToken != null ? purchaseToken.trim() : "")
                .putString(PENDING_PRODUCT_ID, productId != null ? productId.trim() : "")
                .putString(PENDING_PLAN_TITLE, planTitle != null ? planTitle.trim() : "")
                .commit();
    }

    public boolean hasPendingPurchase() {
        return !getPendingPurchaseToken().isEmpty() && !getPendingProductId().isEmpty();
    }

    public String getPendingPurchaseToken() {
        String value = sharedPreferences.getString(PENDING_PURCHASE_TOKEN, "");
        return value != null ? value.trim() : "";
    }

    public String getPendingProductId() {
        String value = sharedPreferences.getString(PENDING_PRODUCT_ID, "");
        return value != null ? value.trim() : "";
    }

    public String getPendingPlanTitle() {
        String value = sharedPreferences.getString(PENDING_PLAN_TITLE, "");
        return value != null ? value.trim() : "";
    }

    public void clearPendingPurchase() {
        sharedPreferences.edit()
                .remove(PENDING_PURCHASE_TOKEN)
                .remove(PENDING_PRODUCT_ID)
                .remove(PENDING_PLAN_TITLE)
                .commit();
    }
}
