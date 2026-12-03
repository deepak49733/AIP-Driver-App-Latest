package com.sc.aipdriver.activities.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class UpdateOrderTransferStatusData {

    @SerializedName("Status")
    @Expose
    private Boolean status;

    @SerializedName("Message")
    @Expose
    private String message;

    @SerializedName("TransferId")
    @Expose
    private Integer transferId;

    @SerializedName("FromDriverId")
    @Expose
    private Integer fromDriverId;

    @SerializedName("ToDriverId")
    @Expose
    private Integer toDriverId;

    @SerializedName("NewParentRideId")
    @Expose
    private Integer newParentRideId;

    @SerializedName("VehicleId")
    @Expose
    private Integer vehicleId;

    @SerializedName("TotalChildRides")
    @Expose
    private Integer totalChildRides;

    @SerializedName("TotalOrders")
    @Expose
    private Integer totalOrders;

    @SerializedName("ChildRideMapping")
    @Expose
    private List<ChildRideMapping> childRideMapping;

    @SerializedName("TransferStatus")
    @Expose
    private String transferStatus;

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

    public Integer getTransferId() {
        return transferId;
    }

    public void setTransferId(Integer transferId) {
        this.transferId = transferId;
    }

    public Integer getFromDriverId() {
        return fromDriverId;
    }

    public void setFromDriverId(Integer fromDriverId) {
        this.fromDriverId = fromDriverId;
    }

    public Integer getToDriverId() {
        return toDriverId;
    }

    public void setToDriverId(Integer toDriverId) {
        this.toDriverId = toDriverId;
    }

    public Integer getNewParentRideId() {
        return newParentRideId;
    }

    public void setNewParentRideId(Integer newParentRideId) {
        this.newParentRideId = newParentRideId;
    }

    public Integer getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Integer vehicleId) {
        this.vehicleId = vehicleId;
    }

    public Integer getTotalChildRides() {
        return totalChildRides;
    }

    public void setTotalChildRides(Integer totalChildRides) {
        this.totalChildRides = totalChildRides;
    }

    public Integer getTotalOrders() {
        return totalOrders;
    }

    public void setTotalOrders(Integer totalOrders) {
        this.totalOrders = totalOrders;
    }

    public List<ChildRideMapping> getChildRideMapping() {
        return childRideMapping;
    }

    public void setChildRideMapping(List<ChildRideMapping> childRideMapping) {
        this.childRideMapping = childRideMapping;
    }

    public String getTransferStatus() {
        return transferStatus;
    }

    public void setTransferStatus(String transferStatus) {
        this.transferStatus = transferStatus;
    }
}
