package com.foc.exam.driver.util;


import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.cardview.widget.CardView;

import com.foc.exam.driver.R;
import com.google.android.material.snackbar.BaseTransientBottomBar;
import com.google.android.material.snackbar.Snackbar;



public class AppUtil {



    /**
     * 0-> normal
     * 1->success
     * 2->failed
     */
    public static void showSnackBar(View view, String message, int type) {

        View myView = LayoutInflater.from(view.getContext()).inflate(R.layout.snack_bar_layout, null, false);

        Snackbar snackbar = Snackbar.make(view, message, BaseTransientBottomBar.LENGTH_LONG);
        View snackView = snackbar.getView();
        snackView.setBackground(new ColorDrawable(android.graphics.Color.TRANSPARENT));
        ((ViewGroup) snackView).removeAllViews();
        ((ViewGroup) snackView).addView(myView);


        TextView textView = myView.findViewById(R.id.text_snack_bar);
        CardView cardView = myView.findViewById(R.id.snackCardView);

        cardView.setCardBackgroundColor(type == 0 ? view.getResources().getColor(R.color.white) : type == 1 ? view.getResources().getColor(R.color.green_1) : type == 2 ? view.getResources().getColor(R.color.red_2):type == 3 ? view.getResources().getColor(R.color.orange2) : view.getResources().getColor(R.color.white));
        textView.setTextColor(type == 0 ? view.getResources().getColor(R.color.black) : view.getResources().getColor(R.color.white));

        textView.setText(message);

        snackbar.show();

    }

}
