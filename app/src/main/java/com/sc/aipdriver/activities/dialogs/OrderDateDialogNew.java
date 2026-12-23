package com.sc.aipdriver.activities.dialogs;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.sc.aipdriver.activities.ui.FarmListRoute.formatToMMDDYYYY;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.sc.aipdriver.R;
import com.sc.aipdriver.activities.interfaces.ApiClient;
import com.sc.aipdriver.activities.interfaces.ApiInterface;
import com.sc.aipdriver.activities.models.BaseResponse;
import com.sc.aipdriver.activities.models.PriorityFarmData;
import com.sc.aipdriver.activities.otherclasses.SharedprefrenceManager;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import cn.pedant.SweetAlert.SweetAlertDialog;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OrderDateDialogNew extends DialogFragment {

    private static final String ARG_DATE = "arg_date";
    private static final String ARG_ROUTE = "arg_route";

    public interface OnDateSelectedListener {
        void onDateSelected(String date);
    }

    private DatePicker datePicker;
    private Button btnContinue;
    private Button btnOkcal;
    private Button btnCancel;
    private TextView tvDateSelected;
    private TextView tvBack;
    private LinearLayout rlCalRow;
    private ScrollView svContent;
    private RelativeLayout rlCal;

    private OnDateSelectedListener listener;
    private String selectedDate = "";
    private String showDate = "";
    private String routeName = "";
    private ApiInterface apiService;
    private SharedprefrenceManager sharedprefrenceManager;

    public static OrderDateDialogNew newInstance(String date, String route) {
        OrderDateDialogNew dialog = new OrderDateDialogNew();
        Bundle bundle = new Bundle();
        bundle.putString(ARG_DATE, date);
        bundle.putString(ARG_ROUTE, route);
        dialog.setArguments(bundle);
        return dialog;
    }

    public void setListener(OnDateSelectedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null) {
            getDialog().getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
            getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.WHITE));
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.dialog_order_date_new, container, false);

        if (getArguments() != null) {
            routeName = getArguments().getString(ARG_ROUTE, "");
        }
        if (getContext() != null) {
            apiService = ApiClient.getClient(getContext()).create(ApiInterface.class);
            sharedprefrenceManager = new SharedprefrenceManager(getContext());
        }

        datePicker = view.findViewById(R.id.datePicker);
        btnContinue = view.findViewById(R.id.btn_continue);
        btnOkcal = view.findViewById(R.id.btnOkcal);
        btnCancel = view.findViewById(R.id.btnCancel);
        tvDateSelected = view.findViewById(R.id.tv_selecteddate);
        tvBack = view.findViewById(R.id.tv_back);
        rlCalRow = view.findViewById(R.id.rl_cal_row);
        svContent = view.findViewById(R.id.sv_content);
        rlCal = view.findViewById(R.id.rlCalendar);
        ImageView ivCal = view.findViewById(R.id.iv_calendar);

        // Compute default date: 1 day after current date (tomorrow)
        Calendar tomorrowCal = Calendar.getInstance();
        tomorrowCal.add(Calendar.DAY_OF_MONTH, 1);
        SimpleDateFormat displaySdf = new SimpleDateFormat("M/d/yyyy", Locale.US);
        SimpleDateFormat apiSdf = new SimpleDateFormat("yyyy-M-d", Locale.US);

        showDate = displaySdf.format(tomorrowCal.getTime());
        selectedDate = apiSdf.format(tomorrowCal.getTime());

        // Allow driver to select current date (today) or future dates in DatePicker
        Calendar todayCal = Calendar.getInstance();
        todayCal.set(Calendar.HOUR_OF_DAY, 0);
        todayCal.set(Calendar.MINUTE, 0);
        todayCal.set(Calendar.SECOND, 0);
        todayCal.set(Calendar.MILLISECOND, 0);
        datePicker.setMinDate(todayCal.getTimeInMillis());

        // Set initial date picker date to tomorrow
        datePicker.updateDate(
                tomorrowCal.get(Calendar.YEAR),
                tomorrowCal.get(Calendar.MONTH),
                tomorrowCal.get(Calendar.DAY_OF_MONTH)
        );

        tvDateSelected.setText(showDate);

        // Header BACK button click -> dismiss dialog
        tvBack.setOnClickListener(v -> dismiss());

        // Open calendar picker
        View.OnClickListener openCalendarListener = v -> {
            svContent.setVisibility(GONE);
            rlCal.setVisibility(VISIBLE);
        };
        rlCalRow.setOnClickListener(openCalendarListener);
        ivCal.setOnClickListener(openCalendarListener);

        btnCancel.setOnClickListener(v -> {
            rlCal.setVisibility(GONE);
            svContent.setVisibility(VISIBLE);
        });

        btnOkcal.setOnClickListener(v -> {
            int day = datePicker.getDayOfMonth();
            int month = datePicker.getMonth() + 1;
            int year = datePicker.getYear();
            showDate = month + "/" + day + "/" + year;
            selectedDate = year + "-" + month + "-" + day;

            tvDateSelected.setText(showDate);
            rlCal.setVisibility(GONE);
            svContent.setVisibility(VISIBLE);
        });

        btnContinue.setOnClickListener(v -> {
            checkRouteAvailabilityAndProceed();
        });

        return view;
    }

    private boolean hasValidFarms(List<PriorityFarmData> data, String targetDate) {
        if (data == null || data.isEmpty()) {
            return false;
        }
        String expectedDate = formatToMMDDYYYY(targetDate);
        for (PriorityFarmData farm : data) {
            if (farm != null && farm.getRemove() == 0) {
                String farmDate = farm.getOrderDate();
                if (farmDate != null && !farmDate.trim().isEmpty()) {
                    String formattedFarmDate = formatToMMDDYYYY(farmDate);
                    if (expectedDate != null && expectedDate.equalsIgnoreCase(formattedFarmDate)) {
                        return true;
                    }
                } else {
                    return true;
                }
            }
        }
        return false;
    }

    private void checkRouteAvailabilityAndProceed() {
        if (getContext() == null) {
            proceedToNextPage();
            return;
        }

        if (apiService == null || sharedprefrenceManager == null) {
            apiService = ApiClient.getClient(getContext()).create(ApiInterface.class);
            sharedprefrenceManager = new SharedprefrenceManager(getContext());
        }

        String apiDate = formatApiDate(selectedDate);
        String formattedDisplayDate = formatDisplayDate(selectedDate);
        String orgId = sharedprefrenceManager.getOrgID();
        String parentId = sharedprefrenceManager.getParentId();
        String driverId = sharedprefrenceManager.getDriverID();
        String token = sharedprefrenceManager.getToken();

        btnContinue.setEnabled(false);
        ShowLoading loadingDialog = new ShowLoading(getContext());
        loadingDialog.show();

        Call<BaseResponse<List<PriorityFarmData>>> call = apiService.getFarmINS(
                routeName,
                orgId,
                apiDate,
                driverId,
                token
        );

        call.enqueue(new Callback<BaseResponse<List<PriorityFarmData>>>() {
            @Override
            public void onResponse(@NonNull Call<BaseResponse<List<PriorityFarmData>>> call, @NonNull Response<BaseResponse<List<PriorityFarmData>>> response) {
                boolean isPrimarySuccess = response.code() == 200
                        && response.body() != null
                        && (response.body().getStatusCode() == null || response.body().getStatusCode() == 200)
                        && hasValidFarms(response.body().getData(), selectedDate);

                if (isPrimarySuccess) {
                    loadingDialog.dismiss();
                    btnContinue.setEnabled(true);
                    proceedToNextPage();
                } else {
                    checkRouteAvailabilityFallback(loadingDialog, formattedDisplayDate, orgId, parentId, driverId, token);
                }
            }

            @Override
            public void onFailure(@NonNull Call<BaseResponse<List<PriorityFarmData>>> call, @NonNull Throwable t) {
                Log.e("OrderDateDialogNew", "Error checking getFarmINS: " + t.getMessage());
                checkRouteAvailabilityFallback(loadingDialog, formattedDisplayDate, orgId, parentId, driverId, token);
            }
        });
    }

    private void checkRouteAvailabilityFallback(ShowLoading loadingDialog, String formattedDate, String orgId, String parentId, String driverId, String token) {
        Call<BaseResponse<List<PriorityFarmData>>> call = apiService.getFarmsWithPriorityDateWise(
                routeName,
                orgId,
                parentId,
                formattedDate,
                driverId,
                null,
                token
        );

        call.enqueue(new Callback<BaseResponse<List<PriorityFarmData>>>() {
            @Override
            public void onResponse(@NonNull Call<BaseResponse<List<PriorityFarmData>>> call, @NonNull Response<BaseResponse<List<PriorityFarmData>>> response) {
                loadingDialog.dismiss();
                btnContinue.setEnabled(true);

                boolean isFallbackSuccess = response.code() == 200
                        && response.body() != null
                        && (response.body().getStatusCode() == null || response.body().getStatusCode() == 200)
                        && hasValidFarms(response.body().getData(), selectedDate);

                if (isFallbackSuccess) {
                    proceedToNextPage();
                } else {
                    showNoRouteError();
                }
            }

            @Override
            public void onFailure(@NonNull Call<BaseResponse<List<PriorityFarmData>>> call, @NonNull Throwable t) {
                loadingDialog.dismiss();
                btnContinue.setEnabled(true);
                Log.e("OrderDateDialogNew", "Error checking FarmPriorityOD: " + t.getMessage());
                showNoRouteError();
            }
        });
    }

    private void proceedToNextPage() {
        if (listener != null) {
            listener.onDateSelected(selectedDate);
        }
        dismiss();
    }

    private void showNoRouteError() {
        if (getContext() != null) {
            new SweetAlertDialog(getContext(), SweetAlertDialog.WARNING_TYPE)
                    .setTitleText("Notice")
                    .setContentText("No farm added for this date")
                    .setConfirmText("OK")
                    .setConfirmClickListener(sweetAlertDialog -> sweetAlertDialog.dismissWithAnimation())
                    .show();
        }
    }

    private String formatApiDate(String inputDate) {
        if (inputDate == null || inputDate.isEmpty()) {
            Calendar cal = Calendar.getInstance();
            return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
        }
        try {
            SimpleDateFormat inputFormat;
            if (inputDate.contains("-")) {
                inputFormat = new SimpleDateFormat("yyyy-M-d", Locale.US);
            } else {
                inputFormat = new SimpleDateFormat("MM/dd/yyyy", Locale.US);
            }
            Date date = inputFormat.parse(inputDate);
            if (date != null) {
                return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return inputDate;
    }

    private String formatDisplayDate(String inputDate) {
        if (inputDate == null || inputDate.isEmpty()) {
            Calendar cal = Calendar.getInstance();
            return new SimpleDateFormat("MM/dd/yyyy", Locale.US).format(cal.getTime());
        }
        try {
            SimpleDateFormat inputFormat;
            if (inputDate.contains("-")) {
                inputFormat = new SimpleDateFormat("yyyy-M-d", Locale.US);
            } else {
                inputFormat = new SimpleDateFormat("MM/dd/yyyy", Locale.US);
            }
            Date date = inputFormat.parse(inputDate);
            SimpleDateFormat outputFormat = new SimpleDateFormat("MM/dd/yyyy", Locale.US);
            if (date != null) {
                return outputFormat.format(date);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return inputDate;
    }

    @Override
    public void dismiss() {
        try {
            if (isAdded() && getFragmentManager() != null && !getFragmentManager().isDestroyed() && !getFragmentManager().isStateSaved()) {
                super.dismissAllowingStateLoss();
            } else if (getDialog() != null && getDialog().isShowing()) {
                getDialog().dismiss();
            }
        } catch (Exception e) {
            Log.e("OrderDateDialog", "Error in dismiss: " + e.getMessage());
        }
    }

    @Override
    public void dismissAllowingStateLoss() {
        try {
            if (isAdded() && getFragmentManager() != null && !getFragmentManager().isDestroyed()) {
                super.dismissAllowingStateLoss();
            } else if (getDialog() != null && getDialog().isShowing()) {
                getDialog().dismiss();
            }
        } catch (Exception e) {
            Log.e("OrderDateDialog", "Error in dismissAllowingStateLoss: " + e.getMessage());
        }
    }
}
