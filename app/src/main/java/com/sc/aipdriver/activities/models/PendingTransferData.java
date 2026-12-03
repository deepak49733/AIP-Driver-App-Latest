package com.sc.aipdriver.activities.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class PendingTransferData {

    @SerializedName("Status")
    @Expose
    private Boolean status;

    @SerializedName("Message")
    @Expose
    private String message;

    @SerializedName("DriverId")
    @Expose
    private Integer driverId;

    @SerializedName("OrderDate")
    @Expose
    private String orderDate;

    @SerializedName("TotalRequests")
    @Expose
    private Integer totalRequests;

    @SerializedName("Data")
    @Expose
    private List<PendingTransferItem> data;

    public Boolean getStatus() {
        return status;
    }

    public void setStatus(Boolean status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Integer getDriverId() {
        return driverId;
    }

    public void setDriverId(Integer driverId) {
        this.driverId = driverId;
    }

    public String getOrderDate() {
        return orderDate;
    }

    public void setOrderDate(String orderDate) {
        this.orderDate = orderDate;
    }

    public Integer getTotalRequests() {
        return totalRequests;
    }

    public void setTotalRequests(Integer totalRequests) {
        this.totalRequests = totalRequests;
    }

    public List<PendingTransferItem> getData() {
        return data;
    }

    public void setData(List<PendingTransferItem> data) {
        this.data = data;
    }
}
