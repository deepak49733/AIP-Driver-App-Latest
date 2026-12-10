package com.sc.aipdriver.activities.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.location.Address;
import android.location.Geocoder;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.sc.aipdriver.R;
import com.sc.aipdriver.activities.IsInternetAvailableKt;
import com.sc.aipdriver.activities.adapters.TransferFarmAdapter;
import com.sc.aipdriver.activities.fragments.FinishDialog;
import com.sc.aipdriver.activities.otherclasses.Utils;
import com.sc.aipdriver.activities.interfaces.ApiClient;
import com.sc.aipdriver.activities.interfaces.ApiInterface;
import com.sc.aipdriver.activities.models.CommonError;
import com.sc.aipdriver.activities.models.DriverTransferItem;
import com.sc.aipdriver.activities.models.DriverTransferResponse;
import com.sc.aipdriver.activities.models.InitiateOrderTransferRequest;
import com.sc.aipdriver.activities.models.InitiateOrderTransferResponse;
import com.sc.aipdriver.activities.models.RideFinishRequest;
import com.sc.aipdriver.activities.models.TransferData;
import com.sc.aipdriver.activities.models.UndeliveredFarmItem;
import com.sc.aipdriver.activities.models.UndeliveredFarmsResponse;
import com.sc.aipdriver.activities.models.UpdateTransferLocationRequest;
import com.sc.aipdriver.activities.models.UpdateTransferLocationResponse;
import com.sc.aipdriver.activities.otherclasses.SharedprefrenceManager;
import com.sc.aipdriver.activities.otherclasses.ShouldLogout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TransferRideActivity extends AppCompatActivity implements FinishDialog.SendData, FinishDialog.UploadImages {

    private ImageView ivBack;
    private Spinner spDriver;
    private TextView tvContact;
    private CheckBox cbSelectAll;
    private RecyclerView rvFarms;
    private AppCompatButton btnTransferRide;
    private AppCompatButton btnFinishRide;

    private ApiInterface apiInterface;
    private SharedprefrenceManager sharedprefrenceManager;
    private TransferFarmAdapter farmAdapter;

    private List<DriverTransferItem> driverList = new ArrayList<>();
    private List<UndeliveredFarmItem> farmList = new ArrayList<>();
    private DriverTransferItem selectedDriver = null;
    private boolean isUpdatingSelectAll = false;
    private boolean isTransferred = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transfer_ride);

        sharedprefrenceManager = new SharedprefrenceManager(this);
        apiInterface = ApiClient.getClient(this).create(ApiInterface.class);

        initViews();
        setupListeners();

        fetchDriversForTransfer();
        fetchUndeliveredFarms();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        spDriver = findViewById(R.id.spDriver);
        tvContact = findViewById(R.id.tvContact);
        cbSelectAll = findViewById(R.id.cbSelectAll);
        rvFarms = findViewById(R.id.rvFarms);
        btnTransferRide = findViewById(R.id.btnTransferRide);
        btnFinishRide = findViewById(R.id.btnFinishRide);

        rvFarms.setLayoutManager(new LinearLayoutManager(this));
        farmAdapter = new TransferFarmAdapter(farmList, new TransferFarmAdapter.OnSelectionChangeListener() {
            @Override
            public void onSelectionChanged() {
                isUpdatingSelectAll = true;
                cbSelectAll.setChecked(farmAdapter.isAllSelected());
                isUpdatingSelectAll = false;
            }
        });
        rvFarms.setAdapter(farmAdapter);
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> handleBackNavigation());

        cbSelectAll.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!isUpdatingSelectAll) {
                farmAdapter.selectAll(isChecked);
            }
        });

        btnTransferRide.setOnClickListener(v -> handleTransferRide());
        btnFinishRide.setOnClickListener(v -> handleFinishRide());
    }

    private void fetchDriversForTransfer() {
        if (!IsInternetAvailableKt.isInternetAvailable(this)) {
            Toast.makeText(this, "No Internet Connection", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = getIntent();
        String driverId = (intent != null && intent.hasExtra("driverId") && intent.getStringExtra("driverId") != null && !intent.getStringExtra("driverId").isEmpty())
                ? intent.getStringExtra("driverId") : sharedprefrenceManager.getDriverID();

        String orgId = (intent != null && intent.hasExtra("orgId") && intent.getStringExtra("orgId") != null && !intent.getStringExtra("orgId").isEmpty())
                ? intent.getStringExtra("orgId") : sharedprefrenceManager.getOrgID();

        String token = sharedprefrenceManager.getToken();

        if (driverId == null || driverId.isEmpty()) driverId = "0";
        if (orgId == null || orgId.isEmpty()) orgId = "0";

        Log.d("TransferRide", "fetchDriversForTransfer - driverId: " + driverId + ", orgId: " + orgId + ", token: " + token);

        apiInterface.getDriversForTransfer(driverId, orgId, token)
                .enqueue(new Callback<DriverTransferResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<DriverTransferResponse> call,
                                           @NonNull Response<DriverTransferResponse> response) {
                        Log.d("TransferRide", "getDriversForTransfer response code: " + response.code());
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getData() != null) {
                            driverList = response.body().getData();
                            Log.d("TransferRide", "Fetched drivers size: " + driverList.size());
                            populateDriverSpinner();
                        } else {
                            Log.e("TransferRide", "Failed to fetch drivers: " + response.message());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<DriverTransferResponse> call, @NonNull Throwable t) {
                        Log.e("TransferRide", "Error fetching drivers: " + t.getMessage(), t);
                    }
                });
    }

    private void populateDriverSpinner() {
        List<DriverTransferItem> spinnerList = new ArrayList<>();

        DriverTransferItem placeholder = new DriverTransferItem();
        placeholder.setDriverId(0);
        placeholder.setDriverName("Select Driver");
        placeholder.setContactNumber("-");
        spinnerList.add(placeholder);

        if (driverList != null) {
            spinnerList.addAll(driverList);
        }

        ArrayAdapter<DriverTransferItem> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                spinnerList
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDriver.setAdapter(adapter);

        spDriver.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                DriverTransferItem item = spinnerList.get(position);
                if (item != null && item.getDriverId() != null && item.getDriverId() > 0) {
                    selectedDriver = item;
                    String contact = item.getContactNumber();
                    tvContact.setText("Contact: " + (contact != null && !contact.isEmpty() ? contact : "-"));
                } else {
                    selectedDriver = null;
                    tvContact.setText("Contact: -");
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedDriver = null;
                tvContact.setText("Contact: -");
            }
        });

        spDriver.setSelection(0);
        selectedDriver = null;
        tvContact.setText("Contact: -");
    }

    private void fetchUndeliveredFarms() {
        if (!IsInternetAvailableKt.isInternetAvailable(this)) {
            Toast.makeText(this, "No Internet Connection", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = getIntent();
        String driverId = (intent != null && intent.hasExtra("driverId") && intent.getStringExtra("driverId") != null && !intent.getStringExtra("driverId").isEmpty())
                ? intent.getStringExtra("driverId") : sharedprefrenceManager.getDriverID();

        String routeId = (intent != null && intent.hasExtra("routeId") && intent.getStringExtra("routeId") != null && !intent.getStringExtra("routeId").isEmpty())
                ? intent.getStringExtra("routeId") : sharedprefrenceManager.getRouteId();

        String orderDate = (intent != null && intent.hasExtra("orderDate") && intent.getStringExtra("orderDate") != null && !intent.getStringExtra("orderDate").isEmpty())
                ? intent.getStringExtra("orderDate") : sharedprefrenceManager.getDate();

        if (orderDate == null || orderDate.isEmpty()) {
            orderDate = sharedprefrenceManager.getImprovedDate();
        }

        String token = sharedprefrenceManager.getToken();

        if (driverId == null || driverId.isEmpty()) driverId = "0";
        if (routeId == null || routeId.isEmpty()) routeId = "0";
        if (orderDate == null) orderDate = "";

        Log.d("TransferRide", "fetchUndeliveredFarms - driverId: " + driverId + ", routeId: " + routeId + ", orderDate: " + orderDate + ", token: " + token);

        apiInterface.getUndeliveredFarms(driverId, routeId, orderDate, token)
                .enqueue(new Callback<UndeliveredFarmsResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<UndeliveredFarmsResponse> call,
                                           @NonNull Response<UndeliveredFarmsResponse> response) {
                        Log.d("TransferRide", "getUndeliveredFarms response code: " + response.code());
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getData() != null
                                && response.body().getData().getData() != null) {
                            farmList = response.body().getData().getData();
                            Log.d("TransferRide", "Fetched farms size: " + farmList.size());
                            farmAdapter.updateData(farmList);
                        } else {
                            Log.e("TransferRide", "Failed to fetch undelivered farms: " + response.message());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<UndeliveredFarmsResponse> call, @NonNull Throwable t) {
                        Log.e("TransferRide", "Error fetching undelivered farms: " + t.getMessage(), t);
                    }
                });
    }

    private void handleTransferRide() {
        if (!IsInternetAvailableKt.isInternetAvailable(this)) {
            Toast.makeText(this, "No Internet Connection", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedDriver == null || selectedDriver.getDriverId() == null || selectedDriver.getDriverId() <= 0) {
            Toast.makeText(this, "Please select a driver to transfer ride", Toast.LENGTH_SHORT).show();
            return;
        }

        List<UndeliveredFarmItem> selectedFarms = farmAdapter.getSelectedFarms();
        if (selectedFarms.isEmpty()) {
            Toast.makeText(this, "Please select at least one farm to transfer", Toast.LENGTH_SHORT).show();
            return;
        }

        btnTransferRide.setEnabled(false);

        InitiateOrderTransferRequest request = new InitiateOrderTransferRequest();
        List<Integer> rideIds = new ArrayList<>();
        for (UndeliveredFarmItem farm : selectedFarms) {
            if (farm.getRideId() != null) {
                rideIds.add(farm.getRideId());
            }
        }
        request.setRideIds(rideIds);

        int fromDriverId = sharedprefrenceManager.getDriverIdInt();
        request.setFromDriverId(fromDriverId);

        int toDriverId = selectedDriver.getDriverId() != null ? selectedDriver.getDriverId() : 0;
        request.setToDriverId(toDriverId);

        Intent intent = getIntent();

        int orgId = 0;
        try {
            if (intent != null && intent.hasExtra("orgId") && intent.getStringExtra("orgId") != null && !intent.getStringExtra("orgId").isEmpty()) {
                orgId = Integer.parseInt(intent.getStringExtra("orgId"));
            } else {
                orgId = Integer.parseInt(sharedprefrenceManager.getOrgID());
            }
        } catch (Exception e) {
            try {
                orgId = Integer.parseInt(sharedprefrenceManager.getOrgID());
            } catch (Exception ex) {
                orgId = 0;
            }
        }
        request.setOrgId(orgId);

        int studId = 0;
        try {
            if (intent != null && intent.hasExtra("parentId") && intent.getStringExtra("parentId") != null && !intent.getStringExtra("parentId").isEmpty()) {
                studId = Integer.parseInt(intent.getStringExtra("parentId"));
            } else {
                studId = sharedprefrenceManager.getParentIdInt();
            }
        } catch (Exception e) {
            studId = sharedprefrenceManager.getParentIdInt();
        }
        request.setStudId(studId);

        String token = sharedprefrenceManager.getToken();

        Log.d("TransferRide", "Initiating transfer - RideIds: " + rideIds + ", FromDriver: " + fromDriverId + ", ToDriver: " + toDriverId + ", OrgId: " + orgId + ", StudId: " + studId);

        apiInterface.initiateOrderTransfer(request, token)
                .enqueue(new Callback<InitiateOrderTransferResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<InitiateOrderTransferResponse> call,
                                           @NonNull Response<InitiateOrderTransferResponse> response) {
                        btnTransferRide.setEnabled(true);
                        if (response.isSuccessful() && response.body() != null
                                && response.body().getData() != null) {
                            TransferData transferData = response.body().getData();
                            if (Boolean.TRUE.equals(transferData.getStatus())) {
                                isTransferred = true;
                                sharedprefrenceManager.setNeedRouteRefresh(true);
                                String msg = transferData.getMessage() != null ? transferData.getMessage() : "Order transfer request initiated successfully.";
                                Toast.makeText(TransferRideActivity.this, msg, Toast.LENGTH_SHORT).show();

                                Integer transferId = transferData.getTransferId();
                                if (transferId != null && transferId > 0) {
                                    updateLocationInBackground(transferId, fromDriverId, token);
                                }

                                cbSelectAll.setChecked(false);
                                fetchDriversForTransfer();
                                fetchUndeliveredFarms();
                            } else {
                                String msg = transferData.getMessage() != null ? transferData.getMessage() : "Transfer failed";
                                Toast.makeText(TransferRideActivity.this, msg, Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(TransferRideActivity.this, "Failed to initiate order transfer", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<InitiateOrderTransferResponse> call, @NonNull Throwable t) {
                        btnTransferRide.setEnabled(true);
                        Log.e("TransferRide", "Initiate transfer error: " + t.getMessage(), t);
                        Toast.makeText(TransferRideActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateLocationInBackground(int transferId, int driverId, String token) {
        try {
            if (androidx.core.app.ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED &&
                androidx.core.app.ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                sendLocationUpdateApi(transferId, driverId, "Location permission denied", 0.0, 0.0, token);
                return;
            }
            FusedLocationProviderClient fusedLocationClient = LocationServices.getFusedLocationProviderClient(getApplicationContext());
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                double lat = 0.0;
                double lng = 0.0;
                String addressStr = "Location unavailable";

                if (location != null) {
                    lat = location.getLatitude();
                    lng = location.getLongitude();
                    try {
                        Geocoder geocoder = new Geocoder(getApplicationContext(), Locale.getDefault());
                        List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
                        if (addresses != null && !addresses.isEmpty()) {
                            Address address = addresses.get(0);
                            StringBuilder sb = new StringBuilder();
                            if (address.getLocality() != null) {
                                sb.append(address.getLocality());
                            }
                            if (address.getSubLocality() != null) {
                                if (sb.length() > 0) sb.append(", ");
                                sb.append(address.getSubLocality());
                            }
                            if (address.getAdminArea() != null) {
                                if (sb.length() > 0) sb.append(", ");
                                sb.append(address.getAdminArea());
                            }
                            if (sb.length() > 0) {
                                addressStr = sb.toString();
                            } else if (address.getAddressLine(0) != null) {
                                addressStr = address.getAddressLine(0);
                            }
                        }
                    } catch (Exception e) {
                        Log.e("TransferRide", "Geocoder error: " + e.getMessage());
                    }
                }

                sendLocationUpdateApi(transferId, driverId, addressStr, lat, lng, token);
            }).addOnFailureListener(e -> sendLocationUpdateApi(transferId, driverId, "Location unavailable", 0.0, 0.0, token));
        } catch (SecurityException e) {
            Log.e("TransferRide", "Location permission security error: " + e.getMessage());
            sendLocationUpdateApi(transferId, driverId, "Location permission error", 0.0, 0.0, token);
        } catch (Exception e) {
            Log.e("TransferRide", "Location service error: " + e.getMessage());
            sendLocationUpdateApi(transferId, driverId, "Location unavailable", 0.0, 0.0, token);
        }
    }

    private void sendLocationUpdateApi(int transferId, int driverId, String locationStr, double lat, double lng, String token) {
        UpdateTransferLocationRequest request = new UpdateTransferLocationRequest();
        request.setTransferId(transferId);
        request.setDriverId(driverId);
        request.setFinishingLocation(locationStr);
        request.setLatitude(lat);
        request.setLongitude(lng);

        Log.d("TransferRide", "Updating transfer location in background - TransferId: " + transferId + ", DriverId: " + driverId + ", Location: " + locationStr);

        apiInterface.updateTransferLocation(request, token)
                .enqueue(new Callback<UpdateTransferLocationResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<UpdateTransferLocationResponse> call,
                                           @NonNull Response<UpdateTransferLocationResponse> response) {
                        Log.d("TransferRide", "UpdateTransferLocation bg response code: " + response.code());
                        // Quietly handled in background - no Toast or UI message shown to user
                    }

                    @Override
                    public void onFailure(@NonNull Call<UpdateTransferLocationResponse> call, @NonNull Throwable t) {
                        Log.e("TransferRide", "UpdateTransferLocation bg failed: " + t.getMessage());
                        // Quietly handled in background - no Toast or UI message shown to user
                    }
                });
    }

    private void handleFinishRide() {
        FinishDialog finishDialog = new FinishDialog();
        finishDialog.instance("", this, this);
        Utils.showDialogFragment(finishDialog, getSupportFragmentManager(), finishDialog.getTag());
    }

    @Override
    public void uploadImages(MultipartBody.Part img1, MultipartBody.Part img2) {
        String rideId = sharedprefrenceManager.getParentId();
        if (rideId == null || rideId.equals("0")) {
            rideId = sharedprefrenceManager.getRideId();
        }
        apiInterface.uploadEndImage(rideId, img1, img2).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                Log.d("TransferRide", "Upload end images success");
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                Log.e("TransferRide", "Upload end images failure: " + t.getMessage());
            }
        });
    }

    @Override
    public void finishData(String endodometer, String totalmiles, String endoil) {
        if (androidx.core.app.ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
                || androidx.core.app.ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {

            FusedLocationProviderClient fusedLocationClient = LocationServices.getFusedLocationProviderClient(getApplicationContext());
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                double lat = location != null ? location.getLatitude() : 0.0;
                double lng = location != null ? location.getLongitude() : 0.0;
                String addressStr = "";
                String cityStr = "";
                String stateStr = "";
                String countryStr = "";

                if (location != null) {
                    try {
                        Geocoder geocoder = new Geocoder(getApplicationContext(), Locale.getDefault());
                        List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
                        if (addresses != null && !addresses.isEmpty()) {
                            Address addr = addresses.get(0);
                            addressStr = addr.getAddressLine(0) != null ? addr.getAddressLine(0) : "";
                            cityStr = addr.getLocality() != null ? addr.getLocality() : "";
                            stateStr = addr.getAdminArea() != null ? addr.getAdminArea() : "";
                            countryStr = addr.getCountryName() != null ? addr.getCountryName() : "";
                        }
                    } catch (Exception e) {
                        Log.e("TransferRide", "Geocoder error: " + e.getMessage());
                    }
                }
                executeRideFinishApi(endodometer, totalmiles, endoil, lat, lng, addressStr, cityStr, stateStr, countryStr);
            }).addOnFailureListener(e -> executeRideFinishApi(endodometer, totalmiles, endoil, 0.0, 0.0, "", "", "", ""));
        } else {
            executeRideFinishApi(endodometer, totalmiles, endoil, 0.0, 0.0, "", "", "", "");
        }
    }

    private void executeRideFinishApi(String endodometer, String totalmiles, String endoil, double lat, double lng, String address, String city, String state, String country) {
        RideFinishRequest request = new RideFinishRequest();
        request.setAction("End");
        String rideId = sharedprefrenceManager.getParentId();
        if (rideId == null || rideId.equals("0")) {
            rideId = sharedprefrenceManager.getRideId();
        }
        request.setRideId(rideId);
        request.setUID(sharedprefrenceManager.getDriverID());
        request.setDriverId(sharedprefrenceManager.getDriverID());
        request.setToken(sharedprefrenceManager.getToken());
        request.setLat(String.valueOf(lat));
        request.setLng(String.valueOf(lng));
        request.setEndOdometer(endodometer);
        request.setEndOilPercent(endoil);
        request.setTotalMiles(totalmiles);
        request.setAddress(address);
        request.setState(state);
        request.setCity(city);
        request.setCountry(country);
        request.setRouteId(sharedprefrenceManager.getRouteId());

        Log.d("TransferRide", "Finishing ride - RideId: " + rideId + ", DriverId: " + sharedprefrenceManager.getDriverID());

        apiInterface.rideFinish(request, sharedprefrenceManager.getDriverID(), sharedprefrenceManager.getToken())
                .enqueue(new Callback<com.sc.aipdriver.activities.models.CommonError>() {
                    @Override
                    public void onResponse(@NonNull Call<com.sc.aipdriver.activities.models.CommonError> call, @NonNull Response<com.sc.aipdriver.activities.models.CommonError> response) {
                        if (response.isSuccessful()) {
                            Toast.makeText(TransferRideActivity.this, "Ride finished successfully", Toast.LENGTH_SHORT).show();
                            sharedprefrenceManager.clearRideState();
                            ShouldLogout shouldLogout = new ShouldLogout(TransferRideActivity.this, sharedprefrenceManager);
                            shouldLogout.shouldLogout(true, TransferRideActivity.this);
                        } else {
                            Toast.makeText(TransferRideActivity.this, "Failed to finish ride", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<com.sc.aipdriver.activities.models.CommonError> call, @NonNull Throwable t) {
                        Log.e("TransferRide", "rideFinish error: " + t.getMessage(), t);
                        Toast.makeText(TransferRideActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void handleBackNavigation() {
        if (isTransferred) {
            sharedprefrenceManager.setNeedRouteRefresh(true);
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        if (isTransferred) {
            sharedprefrenceManager.setNeedRouteRefresh(true);
        }
        super.onBackPressed();
    }
}
