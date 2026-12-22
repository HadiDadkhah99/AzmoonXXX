package com.foc.exam.driver.api;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.volley.Request;
import com.android.volley.Response;
import com.foc.exam.driver.BuildConfig;
import com.foc.exam.driver.api.model.Message;
import com.foc.exam.driver.api.model.captcha.CaptchaModel;
import com.foc.exam.driver.api.model.login.LoginModel;
import com.foc.exam.driver.api.model.notification.ResponseNotifications;
import com.foc.exam.driver.api.model.sendSms.SendSMSModel;
import com.foc.exam.driver.api.model.status.StatusModel;
import com.foc.exam.driver.api.model.userDetail.UserDetail;
import com.foc.exam.driver.util.AppStorage;
import com.foc.exam.driver.util.AppUtil;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class ApiService {

    private final Context appContext;

    public ApiService(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public static ApiService init(Context context) {
        return new ApiService(context);
    }

    @NonNull
    private static String safeParam(@Nullable String value) {
        return value != null ? value : "";
    }

    @NonNull
    private static String encodeQueryParam(@Nullable String value) {
        String safe = safeParam(value);
        try {
            return URLEncoder.encode(safe, StandardCharsets.UTF_8.name());
        } catch (Exception ignored) {
            return safe;
        }
    }

    public void getCaptcha(Response.Listener<CaptchaModel> success, Response.ErrorListener errorListener) {
        Type typeToken = new TypeToken<CaptchaModel>() {
        }.getType();

        GsonService<CaptchaModel> gsonService = new GsonService<>(
                Request.Method.POST,
                ApiData.GET_CAPTCHA,
                success,
                errorListener,
                typeToken
        );

        ApiRequest.instance(appContext).add(gsonService);
    }

    public void sendSmsCode(String number, String captcha, String captchaID, Response.Listener<SendSMSModel> success, Response.ErrorListener errorListener) {
        Type typeToken = new TypeToken<SendSMSModel>() {
        }.getType();

        Map<String, String> data = new HashMap<>();
        data.put("number", safeParam(number));
        data.put("captcha_value", safeParam(captcha));
        data.put("captcha_id", safeParam(captchaID));

        GsonService<SendSMSModel> gsonService = new GsonService<>(
                Request.Method.POST,
                ApiData.SEND_CODE,
                data,
                success,
                errorListener,
                typeToken
        );

        ApiRequest.instance(appContext).add(gsonService);
    }

    public void login(String number, String code, Response.Listener<LoginModel> success, Response.ErrorListener errorListener) {
        Type typeToken = new TypeToken<LoginModel>() {
        }.getType();
        Map<String, String> data = new HashMap<>();
        data.put("username", safeParam(number));
        data.put("code", safeParam(code));
        data.put("android_id", AppUtil.getAndroidID(appContext));
        data.put("market", "MYKET");
        data.put("version", String.valueOf(BuildConfig.VERSION_CODE));
        GsonService<LoginModel> gsonService = new GsonService<>(
                Request.Method.POST,
                ApiData.LOGIN,
                data,
                success,
                errorListener,
                typeToken
        );

        ApiRequest.instance(appContext).add(gsonService);
    }

    public void loginGuest(Response.Listener<LoginModel> success, Response.ErrorListener errorListener) {
        Type typeToken = new TypeToken<LoginModel>() {
        }.getType();
        Map<String, String> data = new HashMap<>();
        data.put("android_id", AppUtil.getAndroidID(appContext));
        data.put("market", "MYKET");
        data.put("version", String.valueOf(BuildConfig.VERSION_CODE));
        GsonService<LoginModel> gsonService = new GsonService<>(
                Request.Method.POST,
                ApiData.LOGIN,
                data,
                success,
                errorListener,
                typeToken
        );

        ApiRequest.instance(appContext).add(gsonService);
    }

    public void getUser(String token, Response.Listener<UserDetail> success, Response.ErrorListener errorListener) {
        Type typeToken = new TypeToken<UserDetail>() {
        }.getType();

        String url = ApiData.GET_USER_DETAIL + encodeQueryParam(token);
        GsonService<UserDetail> gsonService = new GsonService<>(
                Request.Method.GET,
                url,
                success,
                errorListener,
                typeToken
        );

        ApiRequest.instance(appContext).add(gsonService);
    }

    public void getMyNotifications(int page, Response.Listener<ResponseNotifications> success, Response.ErrorListener errorListener) {
        Type typeToken = new TypeToken<ResponseNotifications>() {
        }.getType();

        Map<String, String> data = new HashMap<>();
        data.put("token", safeParam(AppStorage.instance(appContext).getToken()));
        data.put("page", String.valueOf(page));

        GsonService<ResponseNotifications> gsonService = new GsonService<>(
                Request.Method.POST,
                ApiData.GET_USER_NOTIFICATIONS,
                data,
                success,
                errorListener,
                typeToken
        );

        ApiRequest.instance(appContext).add(gsonService);
    }

    public void getStatus(Response.Listener<StatusModel> success, Response.ErrorListener errorListener) {
        Type typeToken = new TypeToken<StatusModel>() {
        }.getType();

        Map<String, String> data = new HashMap<>();
        data.put("token", safeParam(AppStorage.instance(appContext).getToken()));

        GsonService<StatusModel> gsonService = new GsonService<>(
                Request.Method.POST,
                ApiData.GET_STATUS,
                data,
                success,
                errorListener,
                typeToken
        );

        ApiRequest.instance(appContext).add(gsonService);
    }

    public void goSecondPayment(String purchaseToken, String productID, Response.Listener<Message> success, Response.ErrorListener errorListener) {
        Type typeToken = new TypeToken<Message>() {
        }.getType();

        Map<String, String> data = new HashMap<>();
        data.put("token", safeParam(AppStorage.instance(appContext).getToken()));
        data.put("purchase_token", safeParam(purchaseToken));
        data.put("product_id", safeParam(productID));

        GsonService<Message> gsonService = new GsonService<>(
                Request.Method.POST,
                ApiData.SECOND_PAYMENT,
                data,
                success,
                errorListener,
                typeToken
        );

        ApiRequest.instance(appContext).add(gsonService);
    }
}