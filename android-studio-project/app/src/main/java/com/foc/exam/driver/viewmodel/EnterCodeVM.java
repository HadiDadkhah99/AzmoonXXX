package com.foc.exam.driver.viewmodel;

import android.content.Context;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;



import androidx.appcompat.app.AppCompatActivity;
import androidx.databinding.BaseObservable;
import androidx.databinding.Bindable;

import com.foc.exam.driver.BR;
import com.foc.exam.driver.api.ApiService;
import com.foc.exam.driver.model.EnterCodeModel;
import com.foc.exam.driver.ui.MainActivity;
import com.foc.exam.driver.util.AppStorage;
import com.foc.exam.driver.util.AppUtil;

public class EnterCodeVM extends BaseObservable {


    private Context context;
    private View mainView;

    //enter code model
    private final EnterCodeModel enterCodeModel = new EnterCodeModel();
    //text change listener
    private TextWatcher enterCodeTextWatcher;
    //show key bord
    private boolean showKeyboardCodeEnter;
    //number
    private String number;
    //loading
    private boolean loadingEnterCode;

    //edit text

    public EnterCodeVM(Context context, View mainView, String number) {
        this.context = context;
        this.mainView = mainView;
        this.number = number;

        //init
        init();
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

                enterCodeModel.fix(s.toString());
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

        if (loadingEnterCode)
            return;

        //show loading
        loadingEnterCode = true;
        notifyPropertyChanged(BR.loadingEnterCode);

        new ApiService(context).login("0" + number, enterCodeModel.getText(), response -> {
                    loadingEnterCode = false;
                    notifyPropertyChanged(BR.loadingEnterCode);
                    if (response == null)
                        return;

                    if (response.getResult()) {

                        //save data
                        new AppStorage(context).setToken(response.getToken()).setUser(response.getUserName()).setId(response.getId()).setLogin(true).setGuestLogin(false);
                        //go activity
                        context.startActivity(new Intent(context, MainActivity.class));
                        ((AppCompatActivity) context).finish();

                    } else
                        AppUtil.showSnackBar(mainView, response.getMessage(), 0);


                }, error -> {
                    loadingEnterCode = false;
                    notifyPropertyChanged(BR.loadingEnterCode);
                    AppUtil.showSnackBar(mainView, error.getMessage(), 2);
                }
        );

    }


    @Bindable
    public EnterCodeModel getEnterCodeModel() {
        return enterCodeModel;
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

    /**
     * back
     */
    public void backClick() {
        ((AppCompatActivity) context).onBackPressed();
    }


}
