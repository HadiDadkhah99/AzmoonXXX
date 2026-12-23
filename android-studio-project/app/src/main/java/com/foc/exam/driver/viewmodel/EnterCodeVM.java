package com.foc.exam.driver.viewmodel;

import android.app.Activity;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.databinding.BaseObservable;
import androidx.databinding.Bindable;
import androidx.navigation.NavController;

import com.foc.exam.driver.BR;
import com.foc.exam.driver.R;
import com.foc.exam.driver.api.ApiService;
import com.foc.exam.driver.data.SubscriptionManager;
import com.foc.exam.driver.model.EnterCodeModel;
import com.foc.exam.driver.ui.SplashActivity;
import com.foc.exam.driver.util.AppStorage;
import com.foc.exam.driver.util.AppUtil;

public class EnterCodeVM extends BaseObservable {

    private final Activity activity;
    @Nullable
    private final NavController navController;
    private final View mainView;
    private final String number;

    //enter code model
    private final EnterCodeModel enterCodeModel = new EnterCodeModel();
    //text change listener
    private TextWatcher enterCodeTextWatcher;
    //show keyboard
    private boolean showKeyboardCodeEnter;
    //loading
    private boolean loadingEnterCode = false;
    private boolean destroyed = false;

    public EnterCodeVM(Activity activity, @Nullable NavController navController, View mainView, String number) {
        this.activity = activity;
        this.navController = navController;
        this.mainView = mainView;
        this.number = number != null ? number.trim() : "";

        //init
        init();
    }

    private boolean isInactive() {
        return destroyed || activity == null || activity.isFinishing() || activity.isDestroyed();
    }

    void init() {
        enterCodeTextWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                enterCodeModel.fix(s != null ? s.toString().trim() : "");
                notifyPropertyChanged(BR.enterCodeModel);

                //check length code
                if (enterCodeModel.getText().length() == 4) {
                    hideKeyboard();
                }
            }
        };
    }

    /**
     * Confirm
     */
    public void confirmClick() {
        if (isInactive() || loadingEnterCode) {
            return;
        }
        String code = enterCodeModel.getText();
        if (code == null || code.length() != 4) {
            AppUtil.showSnackBar(mainView, activity.getString(R.string.alert_fix_code), 0);
            return;
        }

        //show loading
        loadingEnterCode = true;
        notifyPropertyChanged(BR.loadingEnterCode);

        ApiService.init(activity).login("0" + number, code, response -> {
            if (isInactive()) {
                return;
            }
            loadingEnterCode = false;
            notifyPropertyChanged(BR.loadingEnterCode);
            if (response == null) {
                AppUtil.showSnackBar(mainView, activity.getString(R.string.err), 2);
                return;
            }

            if (response.getResult()) {
                String token = response.getToken();
                if (token == null || token.trim().isEmpty()) {
                    AppUtil.showSnackBar(mainView, activity.getString(R.string.err), 2);
                    return;
                }
                //save data
                AppStorage.instance(activity)
                        .setToken(token.trim())
                        .setUser(response.getUserName())
                        .setId(response.getId())
                        .setLogin(true)
                        .setGuestLogin(false);
                //reset welcome dialog flag so if server returns isTrialActive=true after login, the dialog shows with server credit duration
                SubscriptionManager.getInstance(activity).resetWelcomeDialogFlag();
                //route through SplashActivity so getUser() loads trial/credit status before MainActivity
                Intent intent = new Intent(activity, SplashActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                activity.startActivity(intent);
                activity.finish();
            } else {
                String msg = response.getMessage();
                if (msg == null || msg.trim().isEmpty()) {
                    msg = activity.getString(R.string.err);
                }
                AppUtil.showSnackBar(mainView, msg, 0);
            }
        }, error -> {
            if (isInactive()) {
                return;
            }
            loadingEnterCode = false;
            notifyPropertyChanged(BR.loadingEnterCode);
            String msg = (error != null && error.getMessage() != null && !error.getMessage().trim().isEmpty())
                    ? error.getMessage()
                    : activity.getString(R.string.err);
            AppUtil.showSnackBar(mainView, msg, 2);
        });
    }

    @Bindable
    public EnterCodeModel getEnterCodeModel() {
        return enterCodeModel;
    }

    public String getDisplayNumber() {
        return number.isEmpty() ? "" : "+98 " + number;
    }

    @Bindable
    public boolean isShowKeyboardCodeEnter() {
        return showKeyboardCodeEnter;
    }

    @Bindable
    public TextWatcher getEnterCodeTextWatcher() {
        return enterCodeTextWatcher;
    }

    @Bindable
    public boolean isLoadingEnterCode() {
        return loadingEnterCode;
    }

    public void setShowKeyboardCodeEnter(boolean showKeyboardCodeEnter) {
        this.showKeyboardCodeEnter = showKeyboardCodeEnter;
    }

    public void showKeyboard() {
        setShowKeyboardCodeEnter(true);
        notifyPropertyChanged(BR.showKeyboardCodeEnter);
    }

    public void hideKeyboard() {
        setShowKeyboardCodeEnter(false);
        notifyPropertyChanged(BR.showKeyboardCodeEnter);
    }

    public void resetCode() {
        enterCodeModel.fix("");
        notifyPropertyChanged(BR.enterCodeModel);
    }

    /**
     * back
     */
    public void backClick() {
        if (isInactive()) {
            return;
        }
        hideKeyboard();
        if (navController != null && navController.navigateUp()) {
            return;
        }
        if (activity instanceof AppCompatActivity) {
            ((AppCompatActivity) activity).getOnBackPressedDispatcher().onBackPressed();
        } else {
            activity.finish();
        }
    }

    public void destroy() {
        destroyed = true;
    }
}
