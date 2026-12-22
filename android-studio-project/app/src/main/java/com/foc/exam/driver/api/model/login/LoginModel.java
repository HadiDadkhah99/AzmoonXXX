
package com.foc.exam.driver.api.model.login;

import com.google.gson.annotations.SerializedName;


public class LoginModel {

    @SerializedName("message")
    private String mMessage;
    @SerializedName("result")
    private boolean mResult;
    @SerializedName("token")
    private String mToken;
    @SerializedName("username")
    private String mUserName;
    @SerializedName("id")
    private String mid;

    public String getId() {
        return mid;
    }

    public void setId(String id) {
        this.mid = id;
    }

    public String getMessage() {
        return mMessage;
    }

    public void setMessage(String message) {
        mMessage = message;
    }

    public boolean getResult() {
        return mResult;
    }

    public void setResult(boolean result) {
        mResult = result;
    }

    public String getToken() {
        return mToken;
    }

    public void setToken(String token) {
        mToken = token;
    }

    public void setUserName(String userName) {
        this.mUserName = userName;
    }

    public String getUserName() {
        return mUserName;
    }
}
