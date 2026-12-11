package com.sc.aipdriver.activities.ui;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import com.sc.aipdriver.R;
import com.sc.aipdriver.activities.interfaces.ApiClient;
import com.sc.aipdriver.activities.interfaces.ApiInterface;
import com.sc.aipdriver.activities.models.ApiResponse;
import com.sc.aipdriver.activities.models.BaseResponse;
import com.sc.aipdriver.activities.models.FarmInfo;
import com.sc.aipdriver.activities.models.ImprovedPriorityFarmData;
import com.sc.aipdriver.activities.otherclasses.SharedprefrenceManager;
import com.sc.aipdriver.activities.room.AppDatabase;
import com.sc.aipdriver.activities.ui.FarmListRoute;

import java.util.List;

import cn.pedant.SweetAlert.SweetAlertDialog;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FarmDetailActivityNew extends AppCompatActivity {

    private TextView tvBack;
    private TextView tvFarmName;
    private TextView tvOfficePhone;
    private TextView tvEmergencyContact;
    private TextView tvAlternateContact;
    private TextView tvAddress;
    private TextView tvInstructions;
    private LinearLayout llExpandInstructions;
    private ImageView ivFarmImage;
    private ImageView ivDropLocationImage;

    private Dialog fullScreenDialog;

    private ApiInterface apiService;
    private SharedprefrenceManager sharedprefrenceManager;

    private String farmId = "";
    private String farmName = "";
    private String fullInstructionsText = "";
    private String userImageIntent = "";
    private String dropImageIntent = "";

    private String currentFarmImageUrl = "";
    private String currentDropImageUrl = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_farm_detail_new);

        apiService = ApiClient.getClient(this).create(ApiInterface.class);
        sharedprefrenceManager = new SharedprefrenceManager(this);

        if (getIntent() != null) {
            farmId = getIntent().getStringExtra("FarmID");
            if (farmId == null || farmId.isEmpty()) {
                farmId = getIntent().getStringExtra("farmId");
            }
            farmName = getIntent().getStringExtra("FarmName");
            if (getIntent().hasExtra("Instruction")) {
                String ins = getIntent().getStringExtra("Instruction");
                if (ins != null && !ins.trim().isEmpty() && !ins.equalsIgnoreCase("yes") && !ins.equalsIgnoreCase("no")) {
                    fullInstructionsText = ins.trim();
                }
            }
            if (getIntent().hasExtra("UserImage")) {
                userImageIntent = getIntent().getStringExtra("UserImage");
            }
            if (getIntent().hasExtra("SemenDropLocationImage")) {
                dropImageIntent = getIntent().getStringExtra("SemenDropLocationImage");
            }
        }

        initViews();
        setupListeners();
        populateInitialData();
        fetchFarmDetails();
    }

    private void initViews() {
        View rlHeader = findViewById(R.id.rl_header);
        com.sc.aipdriver.activities.otherclasses.StatusBarUtils.applyStatusBarPadding(rlHeader);

        tvBack = findViewById(R.id.tv_back);
        tvFarmName = findViewById(R.id.tv_farm_name);
        tvOfficePhone = findViewById(R.id.tv_office_phone);
        tvEmergencyContact = findViewById(R.id.tv_emergency_contact);
        tvAlternateContact = findViewById(R.id.tv_alternate_contact);
        tvAddress = findViewById(R.id.tv_address);
        tvInstructions = findViewById(R.id.tv_instructions);
        llExpandInstructions = findViewById(R.id.ll_expand_instructions);
        ivFarmImage = findViewById(R.id.iv_farm_image);
        ivDropLocationImage = findViewById(R.id.iv_drop_location_image);
    }

    private void setupListeners() {
        tvBack.setOnClickListener(v -> finish());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
            }
        });

        llExpandInstructions.setOnClickListener(v -> showFullInstructionsDialog());

        ivFarmImage.setOnClickListener(v -> showFullScreenImage(currentFarmImageUrl));
        ivDropLocationImage.setOnClickListener(v -> showFullScreenImage(currentDropImageUrl));

        tvOfficePhone.setOnClickListener(v -> openDialer(tvOfficePhone.getText()));
        tvEmergencyContact.setOnClickListener(v -> openDialer(tvEmergencyContact.getText()));
        tvAlternateContact.setOnClickListener(v -> openDialer(tvAlternateContact.getText()));
    }

    private void openDialer(CharSequence phoneText) {
        if (phoneText == null) return;
        String phoneNumber = phoneText.toString().trim();
        if (!phoneNumber.isEmpty()) {
            try {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + phoneNumber));
                startActivity(intent);
            } catch (Exception e) {
                Log.e("FarmDetailActivityNew", "Error opening dialer: " + e.getMessage());
            }
        }
    }

    private String getSanitizedImageUrl(String path) {
        if (path == null || path.trim().isEmpty()) return "";
        path = path.trim();
        if (path.startsWith("http://") || path.startsWith("https://")) {
            return path.replace(" ", "%20").replace("(", "%28").replace(")", "%29");
        }
        String baseUrl = ApiClient.BASE_URL;
        if (baseUrl.endsWith("/") && path.startsWith("/")) {
            path = path.substring(1);
        }
        path = path.replace(" ", "%20").replace("(", "%28").replace(")", "%29");
        return baseUrl + path;
    }

    private void loadImage(String imagePath, ImageView targetImageView) {
        if (isFinishing() || isDestroyed()) return;

        String fullUrl = getSanitizedImageUrl(imagePath);
        if (!fullUrl.isEmpty()) {
            Log.d("FarmDetailActivityNew", "Loading sanitized image URL: " + fullUrl);
            RequestOptions options = new RequestOptions()
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.ic_launcher_)
                    .error(R.drawable.ic_launcher_);

            try {
                Glide.with(getApplicationContext())
                        .load(fullUrl)
                        .apply(options)
                        .into(targetImageView);
            } catch (Exception e) {
                Log.e("FarmDetailActivityNew", "Error loading image with Glide: " + e.getMessage());
            }
        } else {
            targetImageView.setImageResource(R.drawable.ic_launcher_);
        }
    }

    private void showFullScreenImage(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) return;

        String fullUrl = getSanitizedImageUrl(imagePath);
        if (fullUrl.isEmpty()) return;

        if (fullScreenDialog != null && fullScreenDialog.isShowing()) {
            fullScreenDialog.dismiss();
        }

        fullScreenDialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        fullScreenDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_full_screen_image, null);
        fullScreenDialog.setContentView(dialogView);

        if (fullScreenDialog.getWindow() != null) {
            fullScreenDialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
            fullScreenDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        }

        ImageView ivFullImage = dialogView.findViewById(R.id.iv_full_image);
        ImageView ivCloseDialog = dialogView.findViewById(R.id.iv_close_dialog);

        RequestOptions options = new RequestOptions()
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.ic_launcher_)
                .error(R.drawable.ic_launcher_);

        try {
            Glide.with(getApplicationContext())
                    .load(fullUrl)
                    .apply(options)
                    .into(ivFullImage);
        } catch (Exception e) {
            Log.e("FarmDetailActivityNew", "Error loading full screen image with Glide: " + e.getMessage());
        }

        ivCloseDialog.setOnClickListener(v -> fullScreenDialog.dismiss());
        dialogView.setOnClickListener(v -> fullScreenDialog.dismiss());

        fullScreenDialog.show();
    }

    private void populateInitialData() {
        if (farmName != null && !farmName.isEmpty()) {
            tvFarmName.setText(farmName);
        } else {
            tvFarmName.setText("");
        }

        if (fullInstructionsText != null && !fullInstructionsText.trim().isEmpty()) {
            tvInstructions.setText(fullInstructionsText);
        } else {
            fullInstructionsText = "";
            tvInstructions.setText("");
        }

        if (userImageIntent != null && !userImageIntent.trim().isEmpty()) {
            currentFarmImageUrl = userImageIntent;
            loadImage(userImageIntent, ivFarmImage);
        }
        if (dropImageIntent != null && !dropImageIntent.trim().isEmpty()) {
            currentDropImageUrl = dropImageIntent;
            loadImage(dropImageIntent, ivDropLocationImage);
        }
    }

    private void showFullInstructionsDialog() {
        new SweetAlertDialog(this, SweetAlertDialog.NORMAL_TYPE)
                .setTitleText("Full Instructions")
                .setContentText(fullInstructionsText)
                .setConfirmText("OK")
                .setConfirmClickListener(dialog -> dialog.dismissWithAnimation())
                .show();
    }

    public void refreshData() {
        fetchFarmDetails();
        fetchAllFarmListAndBind();
    }

    private void fetchFarmDetails() {
        if (farmId == null || farmId.isEmpty()) return;

        Call<ApiResponse> call = apiService.getFarmInfo(sharedprefrenceManager.getRideId(), farmId);
        call.enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                if (response.code() == 200 && response.body() != null && response.body().getData() != null) {
                    FarmInfo info = response.body().getData();
                    bindFarmInfo(info);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                Log.e("FarmDetailActivityNew", "Error fetching farm info: " + t.getMessage());
            }
        });
    }

    private void fetchAllFarmListAndBind() {
        String route = sharedprefrenceManager.getRouteId();
        String parentId = sharedprefrenceManager.getParentId();
        String rawDate = sharedprefrenceManager.getDate();
        if (rawDate == null || rawDate.isEmpty()) {
            rawDate = sharedprefrenceManager.getImprovedDate();
        }
        if (rawDate == null || rawDate.isEmpty()) {
            rawDate = sharedprefrenceManager.getShowDate();
        }
        String driverId = sharedprefrenceManager.getDriverID();
        String token = sharedprefrenceManager.getToken();

        if (route == null || route.isEmpty() || driverId == null || driverId.isEmpty() || token == null || token.isEmpty()) {
            return;
        }

        String normalizedDate = FarmListRoute.formatToMMDDYYYY(rawDate);

        apiService.getAllFarmList(route, parentId != null ? parentId : "0", normalizedDate, driverId, token)
                .enqueue(new Callback<BaseResponse<List<ImprovedPriorityFarmData>>>() {
                    @Override
                    public void onResponse(Call<BaseResponse<List<ImprovedPriorityFarmData>>> call, Response<BaseResponse<List<ImprovedPriorityFarmData>>> response) {
                        if (response.code() == 200 && response.body() != null && response.body().getData() != null) {
                            List<ImprovedPriorityFarmData> list = response.body().getData();
                            if (list != null && farmId != null && !farmId.isEmpty()) {
                                int targetId = Integer.parseInt(farmId);
                                for (ImprovedPriorityFarmData item : list) {
                                    if (item.getId() == targetId) {
                                        bindImprovedFarmData(item);
                                        break;
                                    }
                                }
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<BaseResponse<List<ImprovedPriorityFarmData>>> call, Throwable t) {
                        Log.e("FarmDetailActivityNew", "getAllFarmList failed: " + t.getMessage());
                    }
                });
    }

    private void bindImprovedFarmData(ImprovedPriorityFarmData item) {
        if (item == null) return;

        if (item.getFarmName() != null && !item.getFarmName().isEmpty()) {
            tvFarmName.setText(item.getFarmName());
        }
        if (item.getOfficePhone() != null && !item.getOfficePhone().isEmpty()) {
            tvOfficePhone.setText(item.getOfficePhone());
        }
        if (item.getFarmEmergencyNo() != null && !item.getFarmEmergencyNo().isEmpty()) {
            tvEmergencyContact.setText(item.getFarmEmergencyNo());
        }
        if (item.getFarmEmergencyNo_2nd() != null && !item.getFarmEmergencyNo_2nd().isEmpty()) {
            tvAlternateContact.setText(item.getFarmEmergencyNo_2nd());
        }

        String formattedAddr = item.getFormattedDeliveryAddress();
        if (formattedAddr != null && !formattedAddr.trim().isEmpty()) {
            tvAddress.setText(formattedAddr);
        }

        String newIns = "";
        if (isValidInstruction(item.getCallaheadinstructionstext())) {
            newIns = item.getCallaheadinstructionstext().trim();
        } else if (isValidInstruction(item.getInstruction())) {
            newIns = item.getInstruction().trim();
        }

        if (isValidInstruction(newIns)) {
            fullInstructionsText = newIns;
            tvInstructions.setText(fullInstructionsText);
        }

        if (item.getUserImage1() != null && !item.getUserImage1().trim().isEmpty()) {
            currentFarmImageUrl = item.getUserImage1();
            loadImage(currentFarmImageUrl, ivFarmImage);
        }
        if (item.getSemenDropLocationImage() != null && !item.getSemenDropLocationImage().trim().isEmpty()) {
            currentDropImageUrl = item.getSemenDropLocationImage();
            loadImage(currentDropImageUrl, ivDropLocationImage);
        }
    }

    private boolean isValidInstruction(String str) {
        if (str == null) return false;
        String trimmed = str.trim();
        return !trimmed.isEmpty() 
                && !trimmed.equalsIgnoreCase("yes") 
                && !trimmed.equalsIgnoreCase("no")
                && !trimmed.equalsIgnoreCase("test123");
    }

    private void bindFarmInfo(FarmInfo info) {
        if (info == null) return;

        tvFarmName.setText(info.getFirmName() != null ? info.getFirmName() : (farmName != null ? farmName : ""));
        tvOfficePhone.setText(info.getOfficePhone() != null ? info.getOfficePhone() : "");
        tvEmergencyContact.setText(info.getFarmEmergencyNo() != null ? info.getFarmEmergencyNo() : "");
        tvAlternateContact.setText(info.getFarmEmergencyNo2nd() != null ? info.getFarmEmergencyNo2nd() : "");

        String formattedAddr = info.getFormattedDeliveryAddress();
        if (formattedAddr == null || formattedAddr.trim().isEmpty()) {
            formattedAddr = info.getAddress() != null ? info.getAddress() : "";
        }
        tvAddress.setText(formattedAddr);

        String instructions = "";

        // 1. Check CallAheadInstructions from API first (primary detailed instruction field)
        if (isValidInstruction(info.getCallAheadInstructions())) {
            instructions = info.getCallAheadInstructions().trim();
        }

        // 2. Check local database for Callaheadinstructionstext
        if (!isValidInstruction(instructions)) {
            try {
                if (farmId != null && !farmId.isEmpty()) {
                    int fIdInt = Integer.parseInt(farmId);
                    AppDatabase db = AppDatabase.Companion.getDatabase(getApplicationContext());
                    ImprovedPriorityFarmData localFarm = db.improvedPriorityFarmDao().getFarmById(fIdInt);
                    if (localFarm != null) {
                        if (isValidInstruction(localFarm.getCallaheadinstructionstext())) {
                            instructions = localFarm.getCallaheadinstructionstext().trim();
                        } else if (isValidInstruction(localFarm.getInstruction())) {
                            instructions = localFarm.getInstruction().trim();
                        }
                    }
                }
            } catch (Exception e) {
                Log.e("FarmDetailActivityNew", "Error reading DB instruction: " + e.getMessage());
            }
        }

        // 3. Fallback to fullInstructionsText from Intent extra
        if (!isValidInstruction(instructions) && isValidInstruction(fullInstructionsText)) {
            instructions = fullInstructionsText;
        }

        // 4. Check DirectionToSemenDropSite from API
        if (!isValidInstruction(instructions) && isValidInstruction(info.getDirectionToSemenDropSite())) {
            instructions = info.getDirectionToSemenDropSite().trim();
        }

        // 5. Final fallback to info.getInstruction() if nothing else is available
        if (!isValidInstruction(instructions) && isValidInstruction(info.getInstruction())) {
            instructions = info.getInstruction().trim();
        }

        if (isValidInstruction(instructions)) {
            fullInstructionsText = instructions;
            tvInstructions.setText(fullInstructionsText);
        } else {
            fullInstructionsText = "";
            tvInstructions.setText("");
        }

        String farmImg = (info.getUserImage1() != null && !info.getUserImage1().trim().isEmpty())
                ? info.getUserImage1() : userImageIntent;
        if (farmImg != null && !farmImg.trim().isEmpty()) {
            currentFarmImageUrl = farmImg;
        }
        loadImage(farmImg, ivFarmImage);

        String dropImg = (info.getSemenDropLocationImg1() != null && !info.getSemenDropLocationImg1().trim().isEmpty())
                ? info.getSemenDropLocationImg1() : dropImageIntent;
        if (dropImg != null && !dropImg.trim().isEmpty()) {
            currentDropImageUrl = dropImg;
        }
        loadImage(dropImg, ivDropLocationImage);
    }

    @Override
    protected void onDestroy() {
        if (fullScreenDialog != null && fullScreenDialog.isShowing()) {
            fullScreenDialog.dismiss();
        }
        super.onDestroy();
    }
}
