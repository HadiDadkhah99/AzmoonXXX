package com.foc.exam.driver.ui;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Context;
import android.os.Bundle;

import com.foc.exam.driver.R;
import com.foc.exam.driver.util.AppUtil;


public class StartActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(AppUtil.lockLayoutDirection(newBase, false));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppUtil.applyWindowLayoutDirection(this, false);
        setContentView(R.layout.start_activity_main);

    }


}