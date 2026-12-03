package com.sc.aipdriver.activities.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

public class UpdateOrderTransferStatusRequest {

    @SerializedName("TransferId")
    @Expose
    private Integer transferId;

    @SerializedName("DriverId")
    @Expose
    private Integer driverId;

    @SerializedName("VehicleId")
    @Expose
    private Integer vehicleId;

    @SerializedName("StartOdometer")
    @Expose
    private String startOdometer;

    @SerializedName("StartOilPercent")
    @Expose
    private String startOilPercent;

    @SerializedName("InspectionImg")
    @Expose
    private String inspectionImg;

    @SerializedName("Action")
    @Expose
    private String action;

    public Integer getTransferId() {
        return transferId;
    }

    public void setTransferId(Integer transferId) {
        this.transferId = transferId;
    }

    public Integer getDriverId() {
        return driverId;
    }

    public void setDriverId(Integer driverId) {
        this.driverId = driverId;
    }

    public Integer getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Integer vehicleId) {
        this.vehicleId = vehicleId;
    }

    public String getStartOdometer() {
        return startOdometer;
    }

    public void setStartOdometer(String startOdometer) {
        this.startOdometer = startOdometer;
    }

    public String getStartOilPercent() {
        return startOilPercent;
    }

    public void setStartOilPercent(String startOilPercent) {
        this.startOilPercent = startOilPercent;
    }

    public String getInspectionImg() {
        return inspectionImg;
    }

    public void setInspectionImg(String inspectionImg) {
        this.inspectionImg = inspectionImg;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }
}
