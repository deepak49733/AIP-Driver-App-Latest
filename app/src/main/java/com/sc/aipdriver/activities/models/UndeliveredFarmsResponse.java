package com.sc.aipdriver.activities.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

public class UndeliveredFarmsResponse {

    @SerializedName("Version")
    @Expose
    private String version;

    @SerializedName("Statuscode")
    @Expose
    private Integer statusCode;

    @SerializedName("Message")
    @Expose
    private String message;

    @SerializedName("Data")
    @Expose
    private UndeliveredFarmsData data;

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public Integer getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(Integer statusCode) {
        this.statusCode = statusCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public UndeliveredFarmsData getData() {
        return data;
    }

    public void setData(UndeliveredFarmsData data) {
        this.data = data;
    }
}
