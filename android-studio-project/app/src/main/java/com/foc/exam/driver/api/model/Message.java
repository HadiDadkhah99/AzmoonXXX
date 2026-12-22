package com.foc.exam.driver.api.model;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

public class Message {

    @SerializedName("type")
    public String type;
    @SerializedName("message")
    public String message;
    @SerializedName("status")
    public boolean status;

    public Message() {
    }

    public Message(String type) {
        this.type = type;
    }

    public Message(String type, String message) {
        this.type = type;
        this.message = message;
    }

    public String getType() {
        return type;
    }

    public boolean getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }



    public String toJson() {
        return new Gson().toJson(this);
    }
}
