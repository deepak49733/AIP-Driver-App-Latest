package com.sc.aipdriver.activities.models;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class PendingTransferItem {

    @SerializedName("TransferId")
    @Expose
    private Integer transferId;

    @SerializedName("FromDriverId")
    @Expose
    private Integer fromDriverId;

    @SerializedName("ToDriverId")
    @Expose
    private Integer toDriverId;

    @SerializedName("FromDriverName")
    @Expose
    private String fromDriverName;

    @SerializedName("ToRideId")
    @Expose
    private Integer toRideId;

    @SerializedName("RouteId")
    @Expose
    private Integer routeId;

    @SerializedName("RouteName")
    @Expose
    private String routeName;

    @SerializedName("OrgId")
    @Expose
    private Integer orgId;

    @SerializedName("StudId")
    @Expose
    private Integer studId;

    @SerializedName("OrderDate")
    @Expose
    private String orderDate;

    @SerializedName("FinishingLocation")
    @Expose
    private String finishingLocation;

    @SerializedName("Latitude")
    @Expose
    private Double latitude;

    @SerializedName("Longitude")
    @Expose
    private Double longitude;

    @SerializedName("InitiatedDate")
    @Expose
    private String initiatedDate;

    @SerializedName("TotalOrders")
    @Expose
    private Integer totalOrders;

    @SerializedName("FarmNames")
    @Expose
    private String farmNames;

    @SerializedName("Farms")
    @Expose
    private List<String> farms;

    @SerializedName("FarmList")
    @Expose
    private List<String> farmList;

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

    public String getFromDriverName() {
        return fromDriverName;
    }

    public void setFromDriverName(String fromDriverName) {
        this.fromDriverName = fromDriverName;
    }

    public Integer getToRideId() {
        return toRideId;
    }

    public void setToRideId(Integer toRideId) {
        this.toRideId = toRideId;
    }

    public Integer getRouteId() {
        return routeId;
    }

    public void setRouteId(Integer routeId) {
        this.routeId = routeId;
    }

    public String getRouteName() {
        return routeName;
    }

    public void setRouteName(String routeName) {
        this.routeName = routeName;
    }

    public Integer getOrgId() {
        return orgId;
    }

    public void setOrgId(Integer orgId) {
        this.orgId = orgId;
    }

    public Integer getStudId() {
        return studId;
    }

    public void setStudId(Integer studId) {
        this.studId = studId;
    }

    public String getOrderDate() {
        return orderDate;
    }

    public void setOrderDate(String orderDate) {
        this.orderDate = orderDate;
    }

    public String getFinishingLocation() {
        return finishingLocation;
    }

    public void setFinishingLocation(String finishingLocation) {
        this.finishingLocation = finishingLocation;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public String getInitiatedDate() {
        return initiatedDate;
    }

    public void setInitiatedDate(String initiatedDate) {
        this.initiatedDate = initiatedDate;
    }

    public Integer getTotalOrders() {
        return totalOrders;
    }

    public void setTotalOrders(Integer totalOrders) {
        this.totalOrders = totalOrders;
    }

    public String getFarmNames() {
        return farmNames;
    }

    public void setFarmNames(String farmNames) {
        this.farmNames = farmNames;
    }

    public List<String> getFarms() {
        return farms;
    }

    public void setFarms(List<String> farms) {
        this.farms = farms;
    }

    public List<String> getFarmList() {
        return farmList;
    }

    public void setFarmList(List<String> farmList) {
        this.farmList = farmList;
    }

    public String getFormattedFarmNames() {
        if (farms != null && !farms.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < farms.size(); i++) {
                sb.append("• ").append(farms.get(i));
                if (i < farms.size() - 1) sb.append("\n");
            }
            return sb.toString();
        } else if (farmList != null && !farmList.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < farmList.size(); i++) {
                sb.append("• ").append(farmList.get(i));
                if (i < farmList.size() - 1) sb.append("\n");
            }
            return sb.toString();
        } else if (farmNames != null && !farmNames.isEmpty()) {
            String[] names = farmNames.split(",");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < names.length; i++) {
                sb.append("• ").append(names[i].trim());
                if (i < names.length - 1) sb.append("\n");
            }
            return sb.toString();
        } else if (routeName != null && !routeName.isEmpty()) {
            return "• " + routeName;
        }
        return "• Farm";
    }
}
