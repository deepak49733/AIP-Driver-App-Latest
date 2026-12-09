package com.sc.aipdriver.activities.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

/**
 * Created by dev on 5/3/18.
 */

public class CommonError {
    @SerializedName("Version")
    @Expose
    private String version;
    @SerializedName("StatusCode")
    @Expose
    private Integer statusCode;
    @SerializedName("Message")
    @Expose
    private String message;
    @SerializedName("Data")
    @Expose
    private com.google.gson.JsonElement data;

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

    public String getData() {
        if (data == null) return null;
        if (data.isJsonPrimitive()) {
            return data.getAsString();
        } else if (data.isJsonObject()) {
            com.google.gson.JsonObject obj = data.getAsJsonObject();
            if (obj.has("ParentRideId") && !obj.get("ParentRideId").isJsonNull()) {
                return obj.get("ParentRideId").getAsString();
            } else if (obj.has("ParentId") && !obj.get("ParentId").isJsonNull()) {
                return obj.get("ParentId").getAsString();
            } else if (obj.has("parentId") && !obj.get("parentId").isJsonNull()) {
                return obj.get("parentId").getAsString();
            } else if (obj.has("parentRideId") && !obj.get("parentRideId").isJsonNull()) {
                return obj.get("parentRideId").getAsString();
            } else {
                return data.toString();
            }
        }
        return data.toString();
    }

    public void setData(com.google.gson.JsonElement data) {
        this.data = data;
    }
}
