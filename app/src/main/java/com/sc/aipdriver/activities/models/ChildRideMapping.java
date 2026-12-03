package com.sc.aipdriver.activities.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

public class ChildRideMapping {

    @SerializedName("FromRideId")
    @Expose
    private Integer fromRideId;

    @SerializedName("ToRideId")
    @Expose
    private Integer toRideId;

    public Integer getFromRideId() {
        return fromRideId;
    }

    public void setFromRideId(Integer fromRideId) {
        this.fromRideId = fromRideId;
    }

    public Integer getToRideId() {
        return toRideId;
    }

    public void setToRideId(Integer toRideId) {
        this.toRideId = toRideId;
    }
}
