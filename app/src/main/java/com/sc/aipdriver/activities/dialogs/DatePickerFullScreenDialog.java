package com.sc.aipdriver.activities.dialogs;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import static com.sc.aipdriver.activities.ui.FarmListRoute.formatToMMDDYYYY;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;

import android.preference.PreferenceManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.sc.aipdriver.R;
import com.sc.aipdriver.activities.IsInternetAvailableKt;
import com.sc.aipdriver.activities.interfaces.ApiClient;
import com.sc.aipdriver.activities.interfaces.ApiInterface;
import com.sc.aipdriver.activities.models.BaseResponse;
import com.sc.aipdriver.activities.models.PriorityFarmData;
import com.sc.aipdriver.activities.otherclasses.PreferenceUtils;
import com.sc.aipdriver.activities.otherclasses.SharedprefrenceManager;
import com.sc.aipdriver.activities.otherclasses.ShouldLogout;
import com.sc.aipdriver.activities.ui.FarmListRoute;
import com.sc.aipdriver.activities.ui.SelectRoute;

import java.text.ParseException;
import java.util.List;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import cn.pedant.SweetAlert.SweetAlertDialog;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DatePickerFullScreenDialog extends DialogFragment {

    private static final String ARG_DATE = "arg_date";
    private static final String TITLE = "route";

    private DatePicker datePicker;

    private Button btnOk;
    private Button btnOkcal;
    private Button btnCancel;
    private TextView tvDateFor;
    private TextView tvChangeDate;
    private TextView tvTitle;
    ShouldLogout shouldLogout = null;
    ApiInterface apiService;
    private TextView tvCancel;
    ImageView ivCal;
    private RelativeLayout rlDateSelected;
    private RelativeLayout rlCal;


    private Calendar calendar;

    public interface OnDateSelectedListener {
        void onDateSelected(String date);
    }


    private OnDateSelectedListener listener;
    String selectedDate ="";
    String showDate ="";
    SharedprefrenceManager sharedprefrenceManager;

    public static DatePickerFullScreenDialog newInstance(String date, String route) {
        DatePickerFullScreenDialog dialog = new DatePickerFullScreenDialog();
        Bundle bundle = new Bundle();
        bundle.putString(ARG_DATE, date);
        bundle.putString(TITLE, route);
        dialog.setArguments(bundle);

        Log.d("Analysis__","Inside date picker");
        return dialog;
    }

    public void setListener(OnDateSelectedListener listener) {

        this.listener = listener;
    }

    @Override
    public void onStart() {
        super.onStart();
        apiService = ApiClient.getClient(getActivity()).create(ApiInterface.class);
        if (getDialog() != null) {
            getDialog().getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            );
            getDialog().getWindow().setBackgroundDrawable(
                    new ColorDrawable(Color.WHITE)
            );
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        View view = inflater.inflate(R.layout.dialog_fullscreen_datepicker, container, false);
        datePicker = view.findViewById(R.id.datePicker);
        btnOk = view.findViewById(R.id.btn_ok);
        tvTitle = view.findViewById(R.id.tv_title);
        btnOkcal = view.findViewById(R.id.btnOkcal);
        sharedprefrenceManager = new SharedprefrenceManager(requireContext());
        shouldLogout = new ShouldLogout(requireContext(),sharedprefrenceManager);
        btnCancel = view.findViewById(R.id.btnCancel);
        tvDateFor = view.findViewById(R.id.tv_selecteddate);
        tvDateFor.setText(sharedprefrenceManager.getShowDate());
        tvChangeDate = view.findViewById(R.id.tv_changeDate);
        tvCancel = view.findViewById(R.id.tv_cancel);
        rlDateSelected = view.findViewById(R.id.rl_dated);
        rlCal = view.findViewById(R.id.rlCalendar);
        ivCal = view.findViewById(R.id.iv_calendar);
        tvCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                cancelRide();
            }
        });
        String dateStr = getArguments() != null ? getArguments().getString(ARG_DATE) : null;
        if (dateStr == null || dateStr.isEmpty()) {
            dateStr = new SimpleDateFormat("MM/dd/yyyy", Locale.US).format(Calendar.getInstance().getTime());
        }
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(
                    "MM/dd/yyyy",
                    Locale.getDefault()
            );

            Date date = sdf.parse(changeDateString(dateStr));
            Calendar calendar = Calendar.getInstance();
            if (date != null) {
                calendar.setTime(date);
            }

            datePicker.updateDate(
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );
            selectedDate = dateStr;
            tvDateFor.setText(dateStr);

        } catch (ParseException e) {
            e.printStackTrace();
        }

//        btnCancel = view.findViewById(R.id.btnCancel);

        // ❗ Disable today & future dates
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, +1);
        tvChangeDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rlDateSelected.setVisibility(GONE);
                rlCal.setVisibility(VISIBLE);
            }
        });
        ivCal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rlDateSelected.setVisibility(GONE);
                rlCal.setVisibility(VISIBLE);
            }
        });
        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rlCal.setVisibility(GONE);
                rlDateSelected.setVisibility(VISIBLE);
            }
        });
        btnOk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!IsInternetAvailableKt.isInternetAvailable(requireContext())) {
                    checkInternet();
                } else {
                    checkRouteAvailabilityAndProceed();
                }
            }
        });
//        datePicker.setMaxDate(calendar.getTimeInMillis());
        btnOkcal.setOnClickListener(v -> {
            int day = datePicker.getDayOfMonth();
            int month = datePicker.getMonth() + 1;
            int year = datePicker.getYear();
            showDate = month + "/" + day + "/" + year;
             selectedDate = year + "-" + month + "-" + day;
            sharedprefrenceManager.setShowDate(showDate);
            String formattedDate = formatToMMDDYYYY(showDate);
            sharedprefrenceManager.setImprovedDate(formattedDate);
            tvDateFor.setText(showDate+"");
            rlCal.setVisibility(GONE);
            rlDateSelected.setVisibility(VISIBLE);

        });
        return view;
    }
    private void checkInternet() {

            new SweetAlertDialog(requireActivity(), SweetAlertDialog.WARNING_TYPE)
                    .setTitleText("No Internet Connection")
                    .setContentText("No offline data available. Please connect to the internet to continue.")
                    .setConfirmText("OK")
                    .setConfirmClickListener(sweetAlertDialog -> {
                        sweetAlertDialog.dismissWithAnimation();
                        if (IsInternetAvailableKt.isInternetAvailable(requireActivity())) {

                        } else {
                            checkInternet();
                        }
                    })
                    .show();

    }
    public static String changeDateString(String date) {
        if (date == null) return "";

        if (date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            String[] parts = date.split("-");
            return parts[1] + "/" + parts[2] + "/" + parts[0];
        }
        return date;
    }
    private void cancelRide() {
        Call<BaseResponse> call = apiService.cancelRide(sharedprefrenceManager.getParentId(),sharedprefrenceManager.getDriverID(), sharedprefrenceManager.getToken());
        call.enqueue(new Callback<BaseResponse>() {
            @Override
            public void onResponse(Call<BaseResponse> call, Response<BaseResponse> response) {
                if (response.code() == 200) {

                    shouldLogout.shouldLogout(true,requireContext());
                }
            }

            @Override
            public void onFailure(Call<BaseResponse> call, Throwable t) {
                Log.e("Data  errorratro", t.getMessage());
                Toast.makeText(requireContext(), "No internt Connection", Toast.LENGTH_SHORT).show();
//                System.err.println("In Select Car Vehicle  Failure" );

            }
        });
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
        if (getContext() == null || !isAdded()) {
            proceedToNextPage();
            return;
        }

        if (apiService == null) {
            apiService = ApiClient.getClient(requireContext()).create(ApiInterface.class);
        }
        if (sharedprefrenceManager == null) {
            sharedprefrenceManager = new SharedprefrenceManager(requireContext());
        }

        String routeName = getArguments() != null ? getArguments().getString(TITLE, "") : "";
        if (selectedDate == null || selectedDate.isEmpty()) {
            if (tvDateFor != null && tvDateFor.getText() != null) {
                selectedDate = tvDateFor.getText().toString().trim();
            }
        }

        String apiDate = formatApiDate(selectedDate);
        String formattedDisplayDate = formatDisplayDate(selectedDate);
        String orgId = sharedprefrenceManager.getOrgID();
        String parentId = sharedprefrenceManager.getParentId();
        String driverId = sharedprefrenceManager.getDriverID();
        String token = sharedprefrenceManager.getToken();

        btnOk.setEnabled(false);
        ShowLoading loadingDialog = new ShowLoading(requireContext());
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
                    btnOk.setEnabled(true);
                    proceedToNextPage();
                } else {
                    checkRouteAvailabilityFallback(loadingDialog, routeName, formattedDisplayDate, orgId, parentId, driverId, token);
                }
            }

            @Override
            public void onFailure(@NonNull Call<BaseResponse<List<PriorityFarmData>>> call, @NonNull Throwable t) {
                Log.e("DatePickerDialog", "Error checking getFarmINS: " + t.getMessage());
                checkRouteAvailabilityFallback(loadingDialog, routeName, formattedDisplayDate, orgId, parentId, driverId, token);
            }
        });
    }

    private void checkRouteAvailabilityFallback(ShowLoading loadingDialog, String routeName, String formattedDate, String orgId, String parentId, String driverId, String token) {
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
                btnOk.setEnabled(true);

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
                btnOk.setEnabled(true);
                Log.e("DatePickerDialog", "Error checking FarmPriorityOD: " + t.getMessage());
                showNoRouteError();
            }
        });
    }

    private void proceedToNextPage() {
        if (listener != null) {
            if (selectedDate == null || selectedDate.isEmpty()) {
                if (tvDateFor != null && tvDateFor.getText() != null) {
                    String tvDate = tvDateFor.getText().toString().trim();
                    if (!tvDate.isEmpty()) {
                        String formattedDate = formatToMMDDYYYY(tvDate);
                        sharedprefrenceManager.setImprovedDate(formattedDate);
                        SimpleDateFormat inputFormat = new SimpleDateFormat("M/dd/yyyy", Locale.getDefault());
                        SimpleDateFormat outputFormat = new SimpleDateFormat("yyyy-M-d", Locale.getDefault());
                        try {
                            Date datee = inputFormat.parse(tvDate);
                            if (datee != null) {
                                selectedDate = outputFormat.format(datee);
                            }
                        } catch (ParseException e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
            listener.onDateSelected(selectedDate);
        }
        dismiss();
    }

    private void showNoRouteError() {
        if (getContext() != null) {
            new SweetAlertDialog(requireActivity(), SweetAlertDialog.WARNING_TYPE)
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
            Log.e("DatePickerDialog", "Error in dismiss: " + e.getMessage());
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
            Log.e("DatePickerDialog", "Error in dismissAllowingStateLoss: " + e.getMessage());
        }
    }
}
