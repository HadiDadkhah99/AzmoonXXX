package com.foc.exam.driver.viewmodel;

import android.app.Activity;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.CompoundButton;



import androidx.databinding.BaseObservable;
import androidx.databinding.Bindable;
import androidx.navigation.NavController;

import com.foc.exam.driver.BR;
import com.foc.exam.driver.R;
import com.foc.exam.driver.api.ApiData;
import com.foc.exam.driver.api.ApiService;
import com.foc.exam.driver.ui.dialog.DialogWebHtml;
import com.foc.exam.driver.ui.fragment.EnterCodeFragment;
import com.foc.exam.driver.util.AppUtil;

public class LoginVM extends BaseObservable {

    private final Activity context;
    private NavController navController;


    //text watcher login
    private TextWatcher enterNumberLoginTextWatcher, captchaTextWatcher;
    private CompoundButton.OnCheckedChangeListener checkedChangeListener;

    //number
    private String number = "", captcha = "", captchaID = "", captchaBase64 = null;

    //loading login
    private boolean loadingLogin, captchaLoading = false, privacyAccepted = false;

    private View mainView;

    //captcha timer
    private CountDownTimer countDownTimer;


    public LoginVM(Activity activity, NavController navController, View mainView) {

        this.context = activity;
        this.navController = navController;
        this.mainView = mainView;


        //init
        init();
        getCaptcha();
    }


    void init() {
        enterNumberLoginTextWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                number = s.toString();

            }
        };
        captchaTextWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                captcha = s.toString();
                if (captcha.length() == 4)
                    AppUtil.hideSoftInput(mainView);
            }
        };

        checkedChangeListener = (buttonView, isChecked) -> {
            privacyAccepted = isChecked;
            notifyPropertyChanged(BR.privacyAccepted);
        };


    }

    private void startCaptchaTimer(long second) {

        if (countDownTimer != null)
            countDownTimer.cancel();

        countDownTimer = new CountDownTimer(second * 1000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {

            }

            @Override
            public void onFinish() {

                getCaptcha();

            }
        };
        countDownTimer.start();

    }

    public void getCaptcha() {

        captchaLoading = true;
        notifyPropertyChanged(BR.captchaLoading);

        ApiService.init(context).getCaptcha(c -> {
            this.captchaID = c.getId() + "";
            this.captchaBase64 = c.getCaptchaImage();
            notifyPropertyChanged(BR.captchaBase64);
            captchaLoading = false;
            notifyPropertyChanged(BR.captchaLoading);
            startCaptchaTimer(c.getExpire());
        }, error -> {
            this.captchaID = null;
            this.captchaBase64 = null;
            notifyPropertyChanged(BR.captchaBase64);
            captchaLoading = false;
            notifyPropertyChanged(BR.captchaLoading);

        });
    }

    @Bindable
    public boolean isCaptchaLoading() {
        return captchaLoading;
    }

    @Bindable
    public String getCaptchaBase64() {
        return captchaBase64;
    }

    @Bindable
    public TextWatcher getEnterNumberLoginTextWatcher() {
        return enterNumberLoginTextWatcher;
    }

    @Bindable
    public TextWatcher getCaptchaTextWatcher() {
        return captchaTextWatcher;
    }

    @Bindable
    public boolean isLoadingLogin() {
        return loadingLogin;
    }

    @Bindable
    public CompoundButton.OnCheckedChangeListener getCheckedChangeListener() {
        return checkedChangeListener;
    }

    @Bindable
    public boolean isPrivacyAccepted() {
        return privacyAccepted;
    }

    public void nextClick(View v) {

        if (number == null || number.length() != 10 || !number.startsWith("9")) {
            AppUtil.showSnackBar(mainView, context.getString(R.string.alert_fix_number), 0);
            return;
        }

        if (captcha == null || captcha.length() != 4) {
            AppUtil.showSnackBar(mainView, context.getString(R.string.alert_fix_captcha), 0);
            return;
        }

        //hide keyboard
        AppUtil.hideSoftInput(v);


        go();

    }

    public void go() {


        //show loading
        loadingLogin = true;
        notifyPropertyChanged(BR.loadingLogin);

        //**
        final String n = number;

        //send sms code
        new ApiService(context).sendSmsCode("0" + n, captcha, captchaID, response -> {

            //hide loading
            loadingLogin = false;
            notifyPropertyChanged(BR.loadingLogin);

            //if response is null
            if (response == null)
                return;


            //save token and login
            if (response.getResult()) {

                Bundle bundle = new Bundle();
                bundle.putString(EnterCodeFragment.NUMBER, n);
                navController.navigate(R.id.login_to_enterCode, bundle);

            } else {
                getCaptcha();
                AppUtil.showSnackBar(mainView, response.getMessage(), 0);
            }


        }, error -> {
            AppUtil.showSnackBar(mainView, error.getMessage(), 0);
            loadingLogin = false;
            notifyPropertyChanged(BR.loadingLogin);
        });


    }

    public void refreshCaptcha(View v) {
        getCaptcha();
    }

    public void clickPrivacy(View v) {
        new Handler(Looper.getMainLooper()).postDelayed(() ->
                new DialogWebHtml(context, ApiData.AGREE_PRIVACY_LINK).show(), 8);
    }

    public void destroy(){
        if (countDownTimer != null)
            countDownTimer.cancel();
    }


}
