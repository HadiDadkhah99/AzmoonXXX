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
    private final NavController navController;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final View mainView;

    //text watcher login
    private TextWatcher enterNumberLoginTextWatcher, captchaTextWatcher;
    private CompoundButton.OnCheckedChangeListener checkedChangeListener;

    //number
    private String number = "", captcha = "", captchaID = "", captchaBase64 = null;

    //loading login
    private boolean loadingLogin = false, captchaLoading = false, privacyAccepted = false;
    private boolean destroyed = false;

    //captcha timer & privacy dialog
    private CountDownTimer countDownTimer;
    private DialogWebHtml privacyDialog;


    public LoginVM(Activity activity, NavController navController, View mainView) {
        this.context = activity;
        this.navController = navController;
        this.mainView = mainView;

        //init
        init();
        getCaptcha();
    }

    private boolean isInactive() {
        return destroyed || context == null || context.isFinishing() || context.isDestroyed();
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
                number = s != null ? s.toString().trim() : "";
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
                captcha = s != null ? s.toString().trim() : "";
                if (captcha.length() == 4) {
                    AppUtil.hideSoftInput(mainView);
                }
            }
        };

        checkedChangeListener = (buttonView, isChecked) -> {
            privacyAccepted = isChecked;
            notifyPropertyChanged(BR.privacyAccepted);
        };
    }

    private void startCaptchaTimer(long seconds) {
        cancelCaptchaTimer();
        if (seconds <= 0L || isInactive()) {
            return;
        }
        countDownTimer = new CountDownTimer(seconds * 1000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
            }

            @Override
            public void onFinish() {
                if (!isInactive()) {
                    getCaptcha();
                }
            }
        };
        countDownTimer.start();
    }

    private void cancelCaptchaTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }

    public void getCaptcha() {
        if (isInactive() || captchaLoading) {
            return;
        }
        cancelCaptchaTimer();
        captchaLoading = true;
        notifyPropertyChanged(BR.captchaLoading);

        ApiService.init(context).getCaptcha(c -> {
            if (isInactive()) {
                return;
            }
            captchaLoading = false;
            if (c == null || c.getId() == null || c.getCaptchaImage() == null || c.getCaptchaImage().trim().isEmpty()) {
                this.captchaID = "";
                this.captchaBase64 = null;
                notifyPropertyChanged(BR.captchaBase64);
                notifyPropertyChanged(BR.captchaLoading);
                return;
            }
            this.captchaID = String.valueOf(c.getId());
            this.captchaBase64 = c.getCaptchaImage();
            notifyPropertyChanged(BR.captchaBase64);
            notifyPropertyChanged(BR.captchaLoading);
            Long expire = c.getExpire();
            if (expire != null && expire > 0L) {
                startCaptchaTimer(expire);
            }
        }, error -> {
            if (isInactive()) {
                return;
            }
            this.captchaID = "";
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

    public void resetInputs() {
        number = "";
        captcha = "";
        privacyAccepted = false;
        loadingLogin = false;
        notifyPropertyChanged(BR.privacyAccepted);
        notifyPropertyChanged(BR.loadingLogin);
    }

    public void nextClick(View v) {
        if (isInactive() || loadingLogin) {
            return;
        }
        if (!privacyAccepted) {
            return;
        }
        if (number == null || number.length() != 10 || !number.startsWith("9")) {
            AppUtil.showSnackBar(mainView, context.getString(R.string.alert_fix_number), 0);
            return;
        }
        if (captcha == null || captcha.length() != 4 || captchaID == null || captchaID.trim().isEmpty()) {
            AppUtil.showSnackBar(mainView, context.getString(R.string.alert_fix_captcha), 0);
            return;
        }

        AppUtil.hideSoftInput(v);
        go();
    }

    public void go() {
        if (isInactive() || loadingLogin) {
            return;
        }

        loadingLogin = true;
        notifyPropertyChanged(BR.loadingLogin);

        final String n = number;
        final String currentCaptchaId = captchaID;

        ApiService.init(context).sendSmsCode("0" + n, captcha, currentCaptchaId, response -> {
            if (isInactive()) {
                return;
            }
            loadingLogin = false;
            notifyPropertyChanged(BR.loadingLogin);

            if (response == null) {
                AppUtil.showSnackBar(mainView, context.getString(R.string.err), 2);
                return;
            }

            if (response.getResult()) {
                if (navController != null
                        && navController.getCurrentDestination() != null
                        && navController.getCurrentDestination().getId() == R.id.loginFragment) {
                    Bundle bundle = new Bundle();
                    bundle.putString(EnterCodeFragment.NUMBER, n);
                    navController.navigate(R.id.login_to_enterCode, bundle);
                }
            } else {
                getCaptcha();
                String msg = response.getMessage();
                if (msg == null || msg.trim().isEmpty()) {
                    msg = context.getString(R.string.err);
                }
                AppUtil.showSnackBar(mainView, msg, 0);
            }
        }, error -> {
            if (isInactive()) {
                return;
            }
            loadingLogin = false;
            notifyPropertyChanged(BR.loadingLogin);
            String msg = (error != null && error.getMessage() != null && !error.getMessage().trim().isEmpty())
                    ? error.getMessage()
                    : context.getString(R.string.err);
            AppUtil.showSnackBar(mainView, msg, 2);
        });
    }

    public void refreshCaptcha(View v) {
        getCaptcha();
    }

    public void clickPrivacy(View v) {
        if (isInactive()) {
            return;
        }
        mainHandler.postDelayed(() -> {
            if (isInactive()) {
                return;
            }
            dismissPrivacyDialog();
            privacyDialog = new DialogWebHtml(context, ApiData.AGREE_PRIVACY_LINK);
            privacyDialog.show();
        }, 8L);
    }

    private void dismissPrivacyDialog() {
        if (privacyDialog != null) {
            if (privacyDialog.isShowing()) {
                try {
                    privacyDialog.dismiss();
                } catch (Exception ignored) {
                }
            }
            privacyDialog = null;
        }
    }

    public void destroy() {
        destroyed = true;
        cancelCaptchaTimer();
        mainHandler.removeCallbacksAndMessages(null);
        dismissPrivacyDialog();
    }
}
