package com.foc.exam.driver.api;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.volley.AuthFailureError;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NetworkResponse;
import com.android.volley.ParseError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.foc.exam.driver.BuildConfig;
import com.google.gson.Gson;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class GsonService<T> extends Request<T> {

    private static final int REQUEST_TIMEOUT_MS = 15_000;
    private static final Gson GSON = new Gson();

    private final Type typeToken;
    @Nullable
    private final Response.Listener<T> listenerSuccess;
    @Nullable
    private Map<String, String> data;

    public GsonService(
            int method,
            String url,
            @Nullable Response.Listener<T> listenerSuccess,
            @Nullable Response.ErrorListener errorListener,
            Type typeToken
    ) {
        this(method, url, null, listenerSuccess, errorListener, typeToken);
    }

    public GsonService(
            int method,
            String url,
            @Nullable Map<String, String> data,
            @Nullable Response.Listener<T> listenerSuccess,
            @Nullable Response.ErrorListener errorListener,
            Type typeToken
    ) {
        super(method, url, errorListener != null ? errorListener : error -> {
        });
        this.typeToken = typeToken;
        this.listenerSuccess = listenerSuccess;
        this.data = data;

        // جلوگیری از ارسال مجدد درخواست‌های غیرتکراری (مثل پرداخت یا پیامک) در POST
        int maxRetries = (method == Method.GET) ? 1 : 0;
        setRetryPolicy(new DefaultRetryPolicy(
                REQUEST_TIMEOUT_MS,
                maxRetries,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        ));
        setShouldCache(false);
    }

    @Nullable
    @Override
    protected Map<String, String> getParams() throws AuthFailureError {
        return data == null ? super.getParams() : data;
    }

    @Override
    protected Response<T> parseNetworkResponse(NetworkResponse response) {
        if (response == null || response.data == null) {
            return Response.error(new ParseError(new IllegalStateException("Empty network response")));
        }
        try {
            String raw = new String(response.data, StandardCharsets.UTF_8);
            if (BuildConfig.DEBUG) {
                Log.d("input_foc", redactUrlToken(getUrl()) + "\tlen=" + raw.length());
            }
            T result = GSON.fromJson(raw, typeToken);
            if (result == null) {
                return Response.error(new ParseError(new IllegalStateException("Parsed JSON is null")));
            }
            return Response.success(result, null);
        } catch (Exception e) {
            return Response.error(new ParseError(e));
        }
    }

    @Override
    protected void deliverResponse(T response) {
        if (listenerSuccess != null) {
            listenerSuccess.onResponse(response);
        }
    }

    @NonNull
    private static String redactUrlToken(@Nullable String url) {
        if (url == null) {
            return "";
        }
        return url.replaceAll("([?&]token=)[^&]*", "$1***");
    }
}
