
package com.foc.exam.driver.api.model.userDetail;

import com.google.gson.annotations.SerializedName;


public class UserDetail {

    @SerializedName("status")
    public boolean status;

    @SerializedName("username")
    public String username;

    @SerializedName("token")
    public String token;

    @SerializedName("message")
    public String message="";

}
