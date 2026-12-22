package com.foc.exam.driver.api;

import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.Response;
import com.google.gson.Gson;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import androidx.annotation.Nullable;

public class GsonService<T> extends Request<T> {

    private final Type typeToken;
    private final Gson gson;
    private final Response.Listener<T> listener_success;

    //data
    private Map<String, String> data;


    public GsonService(int method, String url, Response.Listener<T> listener_success, Response.ErrorListener listener, Type typeToken) {
        super(method, url,listener!=null?listener:error -> {});
        this.typeToken = typeToken;
        this.listener_success = listener_success;
        this.gson = new Gson();

        this.setRetryPolicy(new DefaultRetryPolicy(0, DefaultRetryPolicy.DEFAULT_MAX_RETRIES, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));


    }

    public GsonService(int method, String url, Map<String, String> data, Response.Listener<T> listener_success, Response.ErrorListener listener, Type typeToken) {
        super(method, url,listener!=null?listener:error -> {});
        this.typeToken = typeToken;
        this.listener_success = listener_success;
        this.data = data;
        this.gson = new Gson();

        this.setRetryPolicy(new DefaultRetryPolicy(0, DefaultRetryPolicy.DEFAULT_MAX_RETRIES, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));


    }

    @Nullable
    @Override
    protected Map<String, String> getParams() throws AuthFailureError {
        return data == null ? super.getParams() : data;
    }

    @Override
    protected Response<T> parseNetworkResponse(NetworkResponse response) {

        String data = new String(response.data, StandardCharsets.UTF_8);

        Log.i("input_foc", getUrl()+"\t"+data);

        T result = gson.fromJson(data, typeToken);


        return Response.success(result, null);

    }

    @Override
    protected void deliverResponse(T response) {

        listener_success.onResponse(response);


    }
}
