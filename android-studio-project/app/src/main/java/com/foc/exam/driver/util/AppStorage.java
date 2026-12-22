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
}
