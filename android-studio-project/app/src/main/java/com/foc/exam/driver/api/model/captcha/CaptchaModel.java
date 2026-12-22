
package com.foc.exam.driver.api.model.captcha;

import com.google.gson.annotations.SerializedName;

public class CaptchaModel {

    @SerializedName("captcha_image")
    private String mCaptchaImage;
    @SerializedName("expire")
    private Long mExpire;
    @SerializedName("id")
    private Long mId;
    @SerializedName("status")
    private Boolean mStatus;

    public String getCaptchaImage() {
        return mCaptchaImage;
    }

    public void setCaptchaImage(String captchaImage) {
        mCaptchaImage = captchaImage;
    }

    public Long getExpire() {
        return mExpire;
    }

    public void setExpire(Long expire) {
        mExpire = expire;
    }

    public Long getId() {
        return mId;
    }

    public void setId(Long id) {
        mId = id;
    }

    public Boolean getStatus() {
        return mStatus;
    }

    public void setStatus(Boolean status) {
        mStatus = status;
    }

}
