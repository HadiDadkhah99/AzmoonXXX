package com.foc.exam.driver.util;


import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.provider.Settings;

import java.util.Locale;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;

import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.foc.exam.driver.R;
import com.google.android.material.snackbar.BaseTransientBottomBar;
import com.google.android.material.snackbar.Snackbar;

public class AppUtil {

    /**
     * 0 -> normal
     * 1 -> success
     * 2 -> failed
     * 3 -> warning
     */
    public static void showSnackBar(View view, String message, int type) {
        if (view == null || message == null || message.trim().isEmpty()) {
            return;
        }
        Context context = view.getContext();
        View myView = LayoutInflater.from(context).inflate(R.layout.snack_bar_layout, null, false);

        Snackbar snackbar = Snackbar.make(view, message, BaseTransientBottomBar.LENGTH_LONG);
        View snackView = snackbar.getView();
        snackView.setBackground(new ColorDrawable(Color.TRANSPARENT));
        snackView.setPadding(0, 0, 0, 0);
        ((ViewGroup) snackView).removeAllViews();
        ((ViewGroup) snackView).addView(myView);

        TextView textView = myView.findViewById(R.id.text_snack_bar);
        CardView cardView = myView.findViewById(R.id.snackCardView);

        int bgColorRes;
        if (type == 1) {
            bgColorRes = R.color.green_1;
        } else if (type == 2) {
            bgColorRes = R.color.red_2;
        } else if (type == 3) {
            bgColorRes = R.color.orange2;
        } else {
            bgColorRes = R.color.white;
        }
        int textColorRes = (type == 0 || type == 3) ? R.color.black : R.color.white;

        cardView.setCardBackgroundColor(ContextCompat.getColor(context, bgColorRes));
        textView.setTextColor(ContextCompat.getColor(context, textColorRes));
        textView.setText(message);

        snackbar.show();
    }


    public static String getAndroidID(Context context) {
        if (context == null) {
            return "";
        }
        String id = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
        return id != null ? id : "";
    }


    public static void hideSoftInput(View view) {
        if (view == null || view.getWindowToken() == null) {
            return;
        }
        InputMethodManager inputMethodManager =
                (InputMethodManager) view.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (inputMethodManager != null) {
            inputMethodManager.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    public static Context lockLayoutDirection(Context base, boolean rtl) {
        if (base == null) {
            return null;
        }
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLayoutDirection(rtl ? new Locale("fa") : Locale.ENGLISH);
        return base.createConfigurationContext(config);
    }

    public static void applyWindowLayoutDirection(Activity activity, boolean rtl) {
        if (activity == null || activity.getWindow() == null) {
            return;
        }
        activity.getWindow().getDecorView().setLayoutDirection(
                rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR
        );
    }

}
