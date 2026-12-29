package com.sc.aipdriver.activities.otherclasses;

import static androidx.core.app.ActivityCompat.finishAffinity;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import androidx.work.WorkManager;

import com.sc.aipdriver.R;
import com.sc.aipdriver.activities.interfaces.ApiClient;
import com.sc.aipdriver.activities.interfaces.ApiInterface;
import com.sc.aipdriver.activities.models.PermissionData;
import com.sc.aipdriver.activities.models.PermissionModel;
import com.sc.aipdriver.activities.room.AppDatabase;
import com.sc.aipdriver.activities.ui.LoginActivity;

import java.util.concurrent.atomic.AtomicBoolean;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ShouldLogout {
    ApiInterface apiService;
    private Context context;
    private SharedprefrenceManager sharedprefrenceManager;
    private static final AtomicBoolean isLoggingOut = new AtomicBoolean(false);

    public ShouldLogout(Context context, SharedprefrenceManager sharedprefrenceManager) {
        this.context = context;
        this.sharedprefrenceManager = sharedprefrenceManager;
        apiService = ApiClient.getClient(context).create(ApiInterface.class);
    }

    public static void resetLoggingOutState() {
        isLoggingOut.set(false);
    }

    public void driverLogoutIfRequired(boolean performlogout, Context context) {
        Call<PermissionModel> call = apiService.shouldLogoutt(Integer.parseInt(sharedprefrenceManager.getDriverID()), sharedprefrenceManager.getToken());
        call.enqueue(new Callback<PermissionModel>() {
            @Override
            public void onResponse(Call<PermissionModel> call, Response<PermissionModel> response) {
                if (response.code() == 401) {
                    if (performlogout) {
                        logout(context);
                    }
                } else if (response.code() == 200) {
                    if (response.body() != null && response.body().getData() != null) {
                        if (performlogout) {
                            logout(context);
                        }
                    }
                }
            }

            @Override
            public void onFailure(Call<PermissionModel> call, Throwable t) {
                Log.e("errorratro", t.getMessage());
                System.err.println("In Select Car Show permission Failure");
                if (performlogout) {
                    logout(context);
                }
            }
        });
    }

    public boolean shouldLogout(boolean performlogout, Context context) {
        Call<PermissionModel> call = apiService.shouldLogout(Integer.parseInt(sharedprefrenceManager.getDriverID()), sharedprefrenceManager.getToken());
        call.enqueue(new Callback<PermissionModel>() {
            @Override
            public void onResponse(Call<PermissionModel> call, Response<PermissionModel> response) {
                if (response.code() == 401) {
                    driverLogoutIfRequired(performlogout, context);
                    return;
                }
                if (response.code() == 200) {
                    if (response.body() != null && response.body().getData() != null) {
                        PermissionData pData = response.body().getData();
                    }
                }
                driverLogoutIfRequired(performlogout, context);
            }

            @Override
            public void onFailure(Call<PermissionModel> call, Throwable t) {
                Log.e("errorratro", t.getMessage());
                System.err.println("In Select Car Show permission Failure");
                driverLogoutIfRequired(performlogout, context);
            }
        });

        return true;
    }

    public void logout(Context context) {
        if (context == null) return;

        // Prevent duplicate concurrent logout executions
        if (!isLoggingOut.compareAndSet(false, true)) {
            Log.d("ShouldLogout", "Logout process already in progress, skipping duplicate call.");
            return;
        }

        Log.d("ShouldLogout", "Executing user logout and full data cleanup...");

        Context appContext = context.getApplicationContext() != null ? context.getApplicationContext() : context;

        // 1. Clear SharedPreferences managed by SharedprefrenceManager (PREF_KEY / BILINGSOFTWARE)
        if (sharedprefrenceManager != null) {
            sharedprefrenceManager.clearAll();
            sharedprefrenceManager.clearRideState();
        } else {
            SharedprefrenceManager spm = new SharedprefrenceManager(appContext);
            spm.clearAll();
            spm.clearRideState();
        }

        // 2. Clear MyPref SharedPreferences (where auth token is stored) synchronously
        try {
            appContext.getSharedPreferences("MyPref", Context.MODE_PRIVATE).edit().clear().commit();
        } catch (Exception e) {
            Log.e("ShouldLogout", "Error clearing MyPref SharedPreferences: " + e.getMessage());
        }

        // 3. Clear Room Database tables and navigate to LoginActivity
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    AppDatabase db = AppDatabase.Companion.getDatabase(appContext);
                    db.priorityFarmDao().clearFarms();
                    db.improvedPriorityFarmDao().clearImprovedFarms();
                    db.clearAllTables();
                    Log.d("ShouldLogout", "Room database tables cleared successfully.");
                } catch (Exception e) {
                    Log.e("ShouldLogout", "Error clearing Room database tables: " + e.getMessage());
                }

                // 4. Cancel background WorkManager tasks
                try {
                    WorkManager.getInstance(appContext).cancelAllWork();
                    Log.d("ShouldLogout", "WorkManager tasks cancelled successfully.");
                } catch (Exception e) {
                    Log.e("ShouldLogout", "Error cancelling WorkManager tasks: " + e.getMessage());
                }

                // 5. Navigate to LoginActivity cleanly on Main thread
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        Intent intent = new Intent(appContext, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        appContext.startActivity(intent);

                        if (context instanceof Activity) {
                            finishAffinity((Activity) context);
                        }

                        Toast.makeText(appContext, R.string.logged_out, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }).start();
    }
}
