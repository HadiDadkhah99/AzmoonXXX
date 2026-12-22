package com.foc.exam.driver.api;

import android.content.Context;

import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;

public class ApiRequest {

    private static RequestQueue requestQueue;


    public static RequestQueue instance(Context context) {


        if (requestQueue == null) {
            RequestQueue queue = Volley.newRequestQueue(context);
            queue.getCache().clear();
            return requestQueue=queue;
        }

        requestQueue.getCache().clear();
        return requestQueue;
    }


}
