package com.sc.aipdriver.activities.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.sc.aipdriver.R;
import com.sc.aipdriver.activities.adapters.PendingTransferAdapter;
import com.sc.aipdriver.activities.interfaces.ApiClient;
import com.sc.aipdriver.activities.interfaces.ApiInterface;
import com.sc.aipdriver.activities.models.CommonError;
import com.sc.aipdriver.activities.models.GetPendingTransferResponse;
import com.sc.aipdriver.activities.models.PendingTransferItem;
import com.sc.aipdriver.activities.models.UpdateOrderTransferStatusData;
import com.sc.aipdriver.activities.models.UpdateOrderTransferStatusRequest;
import com.sc.aipdriver.activities.models.UpdateOrderTransferStatusResponse;
import com.sc.aipdriver.activities.otherclasses.SharedprefrenceManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PendingTransferActivity extends AppCompatActivity {

    private ImageView ivBack;
    private RecyclerView rvPendingTransfers;
    private TextView tvEmpty;

    private ApiInterface apiInterface;
    private SharedprefrenceManager sharedprefrenceManager;
    private PendingTransferAdapter adapter;
    private List<PendingTransferItem> transferList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pending_transfer);

        sharedprefrenceManager = new SharedprefrenceManager(this);
        apiInterface = ApiClient.getClient(this).create(ApiInterface.class);

        initViews();
        fetchPendingTransfers();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        rvPendingTransfers = findViewById(R.id.rvPendingTransfers);
        tvEmpty = findViewById(R.id.tvEmpty);

        ivBack.setOnClickListener(v -> finish());

        rvPendingTransfers.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PendingTransferAdapter(transferList, new PendingTransferAdapter.OnPendingTransferActionListener() {
            @Override
            public void onAccept(PendingTransferItem item) {
                handleAcceptTransfer(item);
            }

            @Override
            public void onCancel(PendingTransferItem item) {
                handleCancelTransfer(item);
            }
        });
        rvPendingTransfers.setAdapter(adapter);
    }

    private void fetchPendingTransfers() {
        String driverId = sharedprefrenceManager.getDriverID();
        if (driverId == null || driverId.isEmpty()) driverId = "0";

        // Requirement: Pass current date in orderDate parameter
        String currentDate = new SimpleDateFormat("MM/dd/yyyy", Locale.US).format(new Date());
        String token = sharedprefrenceManager.getToken();

        Log.d("PendingTransfer", "fetchPendingTransfers - driverId: " + driverId + ", orderDate: " + currentDate);

        apiInterface.getPendingTransferRequests(driverId, currentDate, token)
                .enqueue(new Callback<GetPendingTransferResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<GetPendingTransferResponse> call,
                                           @NonNull Response<GetPendingTransferResponse> response) {
                        Log.d("PendingTransfer", "Response code: " + response.code());
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getData() != null
                                && response.body().getData().getData() != null) {

                            transferList = response.body().getData().getData();
                            Log.d("PendingTransfer", "Fetched items: " + transferList.size());
                            adapter.updateData(transferList);

                            if (transferList.isEmpty()) {
                                tvEmpty.setVisibility(View.VISIBLE);
                                rvPendingTransfers.setVisibility(View.GONE);
                                navigateToNormalFlowAndFinish();
                            } else {
                                tvEmpty.setVisibility(View.GONE);
                                rvPendingTransfers.setVisibility(View.VISIBLE);
                            }
                        } else {
                            Log.e("PendingTransfer", "Failed to fetch pending transfers");
                            tvEmpty.setVisibility(View.VISIBLE);
                            rvPendingTransfers.setVisibility(View.GONE);
                            navigateToNormalFlowAndFinish();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<GetPendingTransferResponse> call, @NonNull Throwable t) {
                        Log.e("PendingTransfer", "Error: " + t.getMessage(), t);
                        tvEmpty.setVisibility(View.VISIBLE);
                        rvPendingTransfers.setVisibility(View.GONE);
                    }
                });
    }

    private void navigateToNormalFlowAndFinish() {
        Log.d("PendingTransfer", "No pending transfers found. Redirecting to normal flow (SelectRoute)");
        Toast.makeText(this, "No pending transfers found.", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(PendingTransferActivity.this, SelectRoute.class);
        intent.putExtra("StatusID", "1");
        startActivity(intent);
        finish();
    }

    private void handleAcceptTransfer(PendingTransferItem item) {
        if (item == null || item.getTransferId() == null) return;
        Log.d("FLOW_TRACKER", "[PendingTransferActivity] User clicked ACCEPT for TransferId: " + item.getTransferId());

        /*
        // UpdateOrderTransferStatus API call commented out as requested for Transfer Mode flow:
        updateTransferStatus(item, "Accept");
        */

        int routeId = item.getRouteId() != null ? item.getRouteId() : 0;
        String routeName = item.getRouteName() != null ? item.getRouteName() : "";
        String orderDate = item.getOrderDate() != null ? item.getOrderDate() : "";

        if (routeId > 0) {
            sharedprefrenceManager.setRouteId(routeId);
        }
        if (!routeName.isEmpty()) {
            sharedprefrenceManager.setRouteName(routeName);
        }
        if (!orderDate.isEmpty()) {
            sharedprefrenceManager.setDate(orderDate);
            sharedprefrenceManager.setImprovedDate(orderDate);
        }

        Log.d("FLOW_TRACKER", "[PendingTransferActivity] Accept Transfer -> Bypassing UpdateOrderTransferStatus, navigating to FarmListRoute with TransferId: " + item.getTransferId() + ", Action: Accept");

        int tId = item.getTransferId() != null ? item.getTransferId() : 0;
        Intent intent = new Intent(PendingTransferActivity.this, FarmListRoute.class);
        intent.putExtra("ROUTE", routeName);
        intent.putExtra("ROUTEID", String.valueOf(routeId));
        intent.putExtra("date", orderDate);
        intent.putExtra("orderdate", orderDate);
        intent.putExtra("SEQUENCE", "Start");
        intent.putExtra("isResumed", false);
        intent.putExtra("isTransferMode", true);
        intent.putExtra("TransferId", tId);
        intent.putExtra("Action", "Accept");
        startActivity(intent);
        finish();
    }

    private void handleCancelTransfer(PendingTransferItem item) {
        Log.d("FLOW_TRACKER", "[PendingTransferActivity] User clicked CANCEL for TransferId: " + (item != null ? item.getTransferId() : "null"));
        updateTransferStatus(item, "Cancel");
    }

    private void updateTransferStatus(PendingTransferItem item, String action) {
        if (item == null || item.getTransferId() == null) return;

        UpdateOrderTransferStatusRequest request = new UpdateOrderTransferStatusRequest();
        request.setTransferId(item.getTransferId());
        request.setDriverId(sharedprefrenceManager.getDriverIdInt());

        int vehicleId = 0;
        try {
            vehicleId = Integer.parseInt(sharedprefrenceManager.getVehicleId());
        } catch (Exception e) {
            vehicleId = 0;
        }
        request.setVehicleId(vehicleId);

        request.setStartOdometer(sharedprefrenceManager.getCarodometer());
        request.setStartOilPercent(sharedprefrenceManager.getBegningOil());
        request.setInspectionImg(sharedprefrenceManager.getImg1());
        request.setAction(action);

        String token = sharedprefrenceManager.getToken();

        Log.d("FLOW_TRACKER", "[PendingTransferActivity] Sending UpdateOrderTransferStatus API -> Action: " + action + ", TransferId: " + item.getTransferId() + ", DriverId: " + sharedprefrenceManager.getDriverIdInt());

        apiInterface.updateOrderTransferStatus(request, token)
                .enqueue(new Callback<UpdateOrderTransferStatusResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<UpdateOrderTransferStatusResponse> call,
                                           @NonNull Response<UpdateOrderTransferStatusResponse> response) {
                        Log.d("PendingTransfer", "updateOrderTransferStatus code: " + response.code());
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getData() != null) {
                            UpdateOrderTransferStatusData data = response.body().getData();
                            String msg = data.getMessage() != null ? data.getMessage() : ("Transfer " + action.toLowerCase() + "ed successfully");
                            Toast.makeText(PendingTransferActivity.this, msg, Toast.LENGTH_SHORT).show();

                            if ("Accept".equalsIgnoreCase(action) && Boolean.TRUE.equals(data.getStatus())) {
                                int newParentRideId = data.getNewParentRideId() != null ? data.getNewParentRideId() : 0;
                                int routeId = item.getRouteId() != null ? item.getRouteId() : 0;
                                String routeName = item.getRouteName() != null ? item.getRouteName() : "";
                                String orderDate = item.getOrderDate() != null ? item.getOrderDate() : "";

                                if (newParentRideId > 0) {
                                    sharedprefrenceManager.setParentId(newParentRideId);
                                }
                                if (routeId > 0) {
                                    sharedprefrenceManager.setRouteId(routeId);
                                }
                                if (!routeName.isEmpty()) {
                                    sharedprefrenceManager.setRouteName(routeName);
                                }
                                if (!orderDate.isEmpty()) {
                                    sharedprefrenceManager.setDate(orderDate);
                                    sharedprefrenceManager.setImprovedDate(orderDate);
                                }

                                Log.d("FLOW_TRACKER", "[PendingTransferActivity] Accept Transfer Success -> NewParentRideId: " + newParentRideId + ", RouteId: " + routeId + ", OrderDate: " + orderDate + " -> Navigating to FarmListRoute (ss2)");

                                Intent intent = new Intent(PendingTransferActivity.this, FarmListRoute.class);
                                intent.putExtra("ROUTE", routeName);
                                intent.putExtra("ROUTEID", String.valueOf(routeId));
                                intent.putExtra("date", orderDate);
                                intent.putExtra("orderdate", orderDate);
                                intent.putExtra("SEQUENCE", "Start");
                                intent.putExtra("isResumed", false);
                                startActivity(intent);
                                finish();
                                return;
                            }
                        } else {
                            Toast.makeText(PendingTransferActivity.this, "Transfer " + action.toLowerCase() + "ed", Toast.LENGTH_SHORT).show();
                        }
                        fetchPendingTransfers();
                    }

                    @Override
                    public void onFailure(@NonNull Call<UpdateOrderTransferStatusResponse> call, @NonNull Throwable t) {
                        Log.e("PendingTransfer", "updateOrderTransferStatus error: " + t.getMessage(), t);
                        Toast.makeText(PendingTransferActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                        fetchPendingTransfers();
                    }
                });
    }
}
