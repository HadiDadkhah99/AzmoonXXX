
package com.foc.exam.driver.api.model.sendSms;

import com.google.gson.annotations.SerializedName;


public class SendSMSModel {

    @SerializedName("message")
    private String mMessage;
    @SerializedName("result")
    private boolean mResult;

    public String getMessage() {
        return mMessage;
    }

    public void setMessage(String message) {
        mMessage = message;
    }

    public Boolean getResult() {
        return mResult;
    }

    public void setResult(Boolean result) {
        mResult = result;
    }

}
