package com.foc.exam.driver.api.model.notification;

import com.google.gson.annotations.SerializedName;

public class ResponseNotifications {

    @SerializedName("status")
    public boolean status;
    @SerializedName("message")
    public String message;

}
