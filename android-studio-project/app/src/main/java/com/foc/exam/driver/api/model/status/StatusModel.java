package com.foc.exam.driver.api.model.status;

import com.google.gson.annotations.SerializedName;

public class StatusModel {


    @SerializedName("message")
    public String message = "";
    @SerializedName("socket_server")
    public String socketServer;

    @SerializedName("status")
    public boolean status;

}
