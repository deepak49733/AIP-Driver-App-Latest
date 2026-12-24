package com.sc.aipdriver.activities

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import cn.pedant.SweetAlert.SweetAlertDialog
import com.sc.aipdriver.activities.interfaces.ApiClient
import com.sc.aipdriver.activities.interfaces.ApiInterface
import com.sc.aipdriver.activities.models.BaseResponse
import com.sc.aipdriver.activities.models.CommonError
import com.sc.aipdriver.activities.models.ImprovedPriorityFarmData
import com.sc.aipdriver.activities.models.PermissionModel
import com.sc.aipdriver.activities.models.PriorityFarmData
import com.sc.aipdriver.activities.otherclasses.SharedprefrenceManager
import com.sc.aipdriver.activities.room.AppDatabase
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentActivity
import com.sc.aipdriver.activities.dialogs.FarmDetailBottomSheet
import com.sc.aipdriver.activities.dialogs.FarmDetailSheet
import com.sc.aipdriver.activities.dialogs.DatePickerFullScreenDialog
import com.sc.aipdriver.activities.dialogs.MonthlyScheduleDialogNew
import com.sc.aipdriver.activities.dialogs.OrderDateDialogNew
import com.sc.aipdriver.activities.ui.CalendarActivity
import com.sc.aipdriver.activities.ui.DashboardActivity
import com.sc.aipdriver.activities.ui.FarmDetailActivity
import com.sc.aipdriver.activities.ui.FarmDetailActivityNew
import com.sc.aipdriver.activities.ui.FarmListRoute
import com.sc.aipdriver.activities.ui.FarmListRouteNew
import com.sc.aipdriver.activities.ui.ImprovedFarmDetailActivity
import com.sc.aipdriver.activities.ui.ImprovedFarmList
import com.sc.aipdriver.activities.ui.LoginActivity
import com.sc.aipdriver.activities.ui.MonthlyScheduleActivityNew
import com.sc.aipdriver.activities.ui.SelectRoute
import com.sc.aipdriver.activities.ui.SelectRouteNew
import com.sc.aipdriver.activities.fragments.SelectCar
import com.sc.aipdriver.activities.worker.SyncScheduler
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class AppController : Application(), Application.ActivityLifecycleCallbacks {

    private var currentActivity: Activity? = null
    private var handler: Handler? = null
    private var statusCheckRunnable: Runnable? = null
    private var sharedprefrenceManager: SharedprefrenceManager? = null
    private var apiService: ApiInterface? = null
    private var isPopupShowing = false

    private val internalRouteId get() = sharedprefrenceManager?.routeId ?: "0"
    private val internalOrderDate get() = sharedprefrenceManager?.date ?: ""

    override fun onCreate() {
        super.onCreate()

        sharedprefrenceManager = SharedprefrenceManager(this)
        apiService = ApiClient.getClient(this).create(ApiInterface::class.java)
        registerActivityLifecycleCallbacks(this)
        startGlobalStatusCheck()

        // Start background sync worker
        SyncScheduler.startSyncWorker(this)
        NetworkListener.listenNetwork(this)
    }

    private fun startGlobalStatusCheck() {
        Log.d("GlobalStatus", "startGlobalStatusCheck: Timer initialized")
        handler = Handler(Looper.getMainLooper())
        statusCheckRunnable = object : Runnable {
            override fun run() {
                Log.d("GlobalStatus", "Timer triggered: Running checkGlobalRouteStatus")
                checkGlobalRouteStatus()
                handler?.postDelayed(this, 5000) // 5 sec
            }
        }
        handler?.post(statusCheckRunnable!!)
    }

    private fun isRoutePlanningOrScheduleActive(activity: Activity?): Boolean {
        if (activity == null) return false

        if (activity is CalendarActivity) {
            return true
        }

        return false
    }

    private fun checkGlobalRouteStatus() {
        val activity = currentActivity
        Log.d("GlobalStatus", "checkGlobalRouteStatus: currentActivity = ${activity?.javaClass?.simpleName}, isPopupShowing = $isPopupShowing, isSchedulePopupShowing = $isSchedulePopupShowing")

        if (activity == null || activity is LoginActivity) {
            Log.d("GlobalStatus", "Check skipped: activity null or LoginActivity")
            return
        }
        if (!isInternetAvailable(this)) {
            Log.d("GlobalStatus", "Check skipped: No internet connection")
            return
        }

        val token = sharedprefrenceManager?.token ?: ""
        val driverId = sharedprefrenceManager?.driverID ?: ""

        if (driverId.isEmpty() || driverId == "0") {
            Log.d("GlobalStatus", "Check skipped: Missing required driverId")
            return
        }

        // 1. Always check Schedule Update every 5 seconds for driver schedule updates
        checkScheduleUpdate(token)

        // 2. Always check Route Update every 5 seconds for active route
        checkRouteUpdate(token)

        if (isPopupShowing) {
            Log.d("GlobalStatus", "Permission Check skipped: popup currently showing")
            return
        }

        // Step 1: Call showPermission to get latest assigned route and date
        Log.d("GlobalStatus", "Step 1: Calling showPermission for driverId: $driverId")
        apiService?.showPermission(driverId.toInt(), token)
            ?.enqueue(object : Callback<PermissionModel?> {
                override fun onResponse(call: Call<PermissionModel?>, response: Response<PermissionModel?>) {
                    if (response.isSuccessful && response.body()?.data != null) {
                        val pData = response.body()!!.data

                        // Update SharedPrefs with latest info ONLY if pData.routeId is non-zero
                        if (pData.routeId != 0) {
                            sharedprefrenceManager?.setRouteId(pData.routeId)
                        }
                        if (pData.parentId != null && pData.parentId != 0) {
                            sharedprefrenceManager?.setParentId(pData.parentId)
                        }

                        val pRideId = pData.getRideId()
                        val pFarmId = pData.getFarmId()

                        // RCA Fix: STRICT LOCAL-FIRST logic.
                        // Only adopt server's RideId/FarmId if local app is NOT in a ride.
                        val localRideId = sharedprefrenceManager?.getRideId() ?: "0"
                        val isLocalRideActive = localRideId != "0" && localRideId != "" && localRideId != "null"

                        if (!isLocalRideActive) {
                            if (pRideId != 0 && pFarmId != 0) {
                                sharedprefrenceManager?.setRideId(pRideId)
                                sharedprefrenceManager?.setFID(pFarmId.toString())
                            }
                        } else {
                            // If local ride is active, only update RideId if it's the same or if server provides a valid numeric ID for our current ride
                            if (pRideId != 0 && pFarmId != 0) {
                                val localFid = sharedprefrenceManager?.getFID()?.toIntOrNull() ?: 0
                                if (localFid == pFarmId) {
                                    sharedprefrenceManager?.setRideId(pRideId)
                                }
                            }
                        }

                        val rawDate = pData.orderDate ?: ""
                        if (rawDate.isNotEmpty()) {
                            sharedprefrenceManager?.date = rawDate
                        }

                        Log.d("GlobalStatus", "Permission received: routeId=${pData.routeId}, date=$rawDate")

                    } else {
                        Log.e("GlobalStatus", "showPermission API Error: ${response.code()}")
                    }
                }

                override fun onFailure(call: Call<PermissionModel?>, t: Throwable) {
                    Log.e("GlobalStatus", "showPermission failure: ${t.message}")
                }
            })
    }
    private fun getValidOrderDate(): String {
        var rawDate = sharedprefrenceManager?.date ?: ""
        if (rawDate.isEmpty()) {
            rawDate = sharedprefrenceManager?.improvedDate ?: ""
        }
        if (rawDate.isEmpty()) {
            rawDate = sharedprefrenceManager?.showDate ?: ""
        }
        if (rawDate.isEmpty()) {
            rawDate = sharedprefrenceManager?.lastOrderDate ?: ""
        }
        if (rawDate.isEmpty()) {
            rawDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
        return rawDate
    }

    private fun callUpdateRouteApi() {
        val routeId = sharedprefrenceManager?.routeId ?: "0"
        val driverId = sharedprefrenceManager?.driverID ?: "0"
        val token = sharedprefrenceManager?.token ?: ""
        val rawDate = getValidOrderDate()
        val formattedDate = FarmListRoute.formatToYYYYMMDD(rawDate)

        Log.d("UpdateRoute", "Route update API call with routeId=$routeId, date=$formattedDate, driverId=$driverId")

        if (routeId.isEmpty() || routeId == "0" || driverId.isEmpty() || driverId == "0" || token.isEmpty()) return

        apiService?.updateRoute(routeId, formattedDate, driverId, token)
            ?.enqueue(object : Callback<CommonError?> {
                override fun onResponse(
                    call: Call<CommonError?>,
                    response: Response<CommonError?>
                ) {
                    if (response.isSuccessful) {
                        Log.d("UpdateRoute", "Route update API success")
                    } else {
                        Log.e("UpdateRoute", "Route update API error: " + response.code())
                    }
                }

                override fun onFailure(call: Call<CommonError?>, t: Throwable) {
                    Log.e("UpdateRoute", "Route update API failure: " + t.message)
                }
            })
    }

    private fun checkRouteUpdate(token: String) {
        val driverId = sharedprefrenceManager?.driverID ?: "0"
        val routeId = sharedprefrenceManager?.routeId ?: "0"
        val rawDate = getValidOrderDate()
        val formattedDate = FarmListRoute.formatToYYYYMMDD(rawDate)

        Log.d("GlobalStatus", "Step 2: Calling getRoute with routeId=$routeId, date=$formattedDate, driverId=$driverId")

        if (routeId.isEmpty() || routeId == "0") {
            Log.d("GlobalStatus", "getRoute skipped: invalid routeId=$routeId")
            return
        }

        apiService?.getRoute(routeId, formattedDate, driverId, token)
            ?.enqueue(object : Callback<BaseResponse<Int>> {
                override fun onResponse(call: Call<BaseResponse<Int>>, response: Response<BaseResponse<Int>>) {
                    if (response.isSuccessful && response.body() != null) {
                        val data = response.body()?.data
                        Log.d("GlobalStatus", "getRoute Data: $data")
                        if (data == 1) {
                            showGlobalPopup()
                        }
                    } else {
                        Log.e("GlobalStatus", "getRoute API error: ${response.code()}")
                    }
                }

                override fun onFailure(call: Call<BaseResponse<Int>>, t: Throwable) {
                    Log.e("GlobalStatus", "getRoute failure: ${t.message}")
                }
            })
    }

    private var isSchedulePopupShowing = false

    private fun callUpdateScheduleApi() {
        val driverId = sharedprefrenceManager?.driverID ?: "0"
        val token = sharedprefrenceManager?.token ?: ""

        Log.d("UpdateSchedule", "UpdateSchedule API call with driverId=$driverId")

        if (driverId.isEmpty() || driverId == "0" || token.isEmpty()) return

        apiService?.updateSchedule(driverId, token)
            ?.enqueue(object : Callback<CommonError?> {
                override fun onResponse(
                    call: Call<CommonError?>,
                    response: Response<CommonError?>
                ) {
                    if (response.isSuccessful) {
                        Log.d("UpdateSchedule", "UpdateSchedule API success")
                    } else {
                        Log.e("UpdateSchedule", "UpdateSchedule API error: ${response.code()}")
                    }
                }

                override fun onFailure(call: Call<CommonError?>, t: Throwable) {
                    Log.e("UpdateSchedule", "UpdateSchedule API failure: ${t.message}")
                }
            })
    }

    private fun checkScheduleUpdate(token: String) {
        val driverId = sharedprefrenceManager?.driverID ?: "0"

        if (driverId.isEmpty() || driverId == "0") {
            Log.d("GlobalStatus", "getSchedule skipped: invalid driverId=$driverId")
            return
        }

        Log.d("GlobalStatus", "Calling getSchedule for driverId=$driverId")

        apiService?.getSchedule(driverId, token)
            ?.enqueue(object : Callback<BaseResponse<Int>> {
                override fun onResponse(call: Call<BaseResponse<Int>>, response: Response<BaseResponse<Int>>) {
                    if (response.isSuccessful && response.body() != null) {
                        val data = response.body()?.data
                        Log.d("GlobalStatus", "getSchedule Data: $data")
                        if (data == 1) {
                            showScheduleUpdatePopup()
                        }
                    } else {
                        Log.e("GlobalStatus", "getSchedule API error: ${response.code()}")
                    }
                }

                override fun onFailure(call: Call<BaseResponse<Int>>, t: Throwable) {
                    Log.e("GlobalStatus", "getSchedule failure: ${t.message}")
                }
            })
    }

    private fun showScheduleUpdatePopup() {
        val activity = currentActivity
        if (activity == null || activity.isFinishing || activity.isDestroyed || isSchedulePopupShowing) return

        // Only show Schedule Update popup if the user is currently on MonthlyScheduleActivityNew
        if (activity !is MonthlyScheduleActivityNew) {
            Log.d("GlobalStatus", "showScheduleUpdatePopup skipped: activity is not MonthlyScheduleActivityNew (current: ${activity.javaClass.simpleName})")
            return
        }

        isSchedulePopupShowing = true
        Log.d("GlobalStatus", "Displaying Schedule Update popup on ${activity.javaClass.simpleName}")
        activity.runOnUiThread {
            SweetAlertDialog(activity, SweetAlertDialog.WARNING_TYPE)
                .setTitleText("Schedule Update")
                .setContentText("Your schedule has been updated. Please check the schedule.")
                .setConfirmText("OK")
                .setConfirmClickListener { sDialog ->
                    isSchedulePopupShowing = false
                    sDialog.dismissWithAnimation()

                    callUpdateScheduleApi()

                    activity.fetchScheduleAndRender()
                }
                .show()
        }
    }

    private fun showGlobalPopup() {
        val activity = currentActivity
        if (activity == null || activity.isFinishing || activity.isDestroyed || isPopupShowing || isRoutePlanningOrScheduleActive(activity)) return

        isPopupShowing = true
        Log.d("GlobalStatus", "Displaying popup on ${activity.javaClass.simpleName}")
        activity.runOnUiThread {
            SweetAlertDialog(activity, SweetAlertDialog.WARNING_TYPE)
                .setTitleText("Route Update")
                .setContentText("Your route has been updated. Please check the farm list.")
                .setConfirmText("OK")
                .setConfirmClickListener { sDialog ->
                    isPopupShowing = false
                    sDialog.dismissWithAnimation()
                    if (activity is FragmentActivity) {
                        try {
                            val fragments = activity.supportFragmentManager.fragments
                            for (fragment in fragments) {
                                if (fragment is FarmDetailSheet) {
                                    Log.d("GlobalStatus", "Refreshing open FarmDetailSheet")
                                    fragment.refreshData()
                                    Handler(Looper.getMainLooper()).postDelayed({
                                        if (fragment.isAdded) fragment.refreshData()
                                    }, 1000)
                                } else if (fragment is FarmDetailBottomSheet) {
                                    Log.d("GlobalStatus", "Refreshing open FarmDetailBottomSheet")
                                    fragment.refreshData()
                                    Handler(Looper.getMainLooper()).postDelayed({
                                        if (fragment.isAdded) fragment.refreshData()
                                    }, 1000)
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("GlobalStatus", "Error refreshing fragments: ${e.message}")
                        }
                    }
                    if (activity is FarmListRoute) {
                        Log.d("GlobalStatus", "Refreshing FarmListRoute")
                        activity.shouldUpdateRouteAfterRefresh = true
                        activity.getFarmsByRoute()
                        callUpdateRouteApi()
                    } else if (activity is FarmListRouteNew) {
                        Log.d("GlobalStatus", "Refreshing FarmListRouteNew")
                        activity.fetchFarms()
                        callUpdateRouteApi()
                    } else if (activity is ImprovedFarmList) {
                        Log.d("GlobalStatus", "Refreshing ImprovedFarmList")
                        activity.shouldUpdateRouteAfterRefresh = true
                        activity.getFarmsByRoute()
                        callUpdateRouteApi()
                    } else if (activity is FarmDetailActivity) {
                        Log.d("GlobalStatus", "Refreshing FarmDetailActivity")
                        activity.refreshData()
                        fetchUpdatedFarmsInBackground()
                        callUpdateRouteApi()
                    } else if (activity is ImprovedFarmDetailActivity) {
                        Log.d("GlobalStatus", "Refreshing ImprovedFarmDetailActivity")
                        activity.refreshData()
                        fetchUpdatedFarmsInBackground()
                        callUpdateRouteApi()
                    } else if (activity is FarmDetailActivityNew) {
                        Log.d("GlobalStatus", "Refreshing FarmDetailActivityNew")
                        activity.refreshData()
                        fetchUpdatedFarmsInBackground()
                        callUpdateRouteApi()
                        Handler(Looper.getMainLooper()).postDelayed({
                            if (!activity.isFinishing && !activity.isDestroyed) {
                                activity.refreshData()
                            }
                        }, 1000)
                    } else {
                        Log.d("GlobalStatus", "Background refresh")
                        fetchUpdatedFarmsInBackground()
                    }
                }
                .show()
        }
    }

    private fun fetchUpdatedFarmsInBackground() {
        val route = sharedprefrenceManager?.routeId ?: ""
        val parentId = sharedprefrenceManager?.parentId ?: "0"
        val rawDate = getValidOrderDate()
        val driverId = sharedprefrenceManager?.driverID ?: ""
        val token = sharedprefrenceManager?.token ?: ""

        if (route.isEmpty() || driverId.isEmpty() || token.isEmpty()) return

        val normalizedDate = FarmListRoute.formatToMMDDYYYY(rawDate)

        apiService?.getAllFarmList(route, parentId, normalizedDate, driverId, token)
            ?.enqueue(object : Callback<BaseResponse<List<ImprovedPriorityFarmData>>> {
                override fun onResponse(
                    call: Call<BaseResponse<List<ImprovedPriorityFarmData>>>,
                    response: Response<BaseResponse<List<ImprovedPriorityFarmData>>>
                ) {
                    if (response.isSuccessful && response.body() != null) {
                        val farms = response.body()?.data
                            ?.filter { it.getRemove() == 0 }
                        if (farms != null && farms.isNotEmpty()) {
                            Executors.newSingleThreadExecutor().execute {
                                val db = AppDatabase.getDatabase(this@AppController)
                                
                                // RCA Fix: Highly robust active farm preservation
                                val currentFidStr = sharedprefrenceManager?.getFID() ?: "0"
                                val currentFid = try { currentFidStr.toInt() } catch (e: Exception) { 0 }
                                
                                if (currentFid != 0) {
                                    farms.forEach { farm ->
                                        if (farm.id == currentFid) {
                                            farm.setIsActiveRide(1)
                                        } else {
                                            farm.setIsActiveRide(0)
                                        }
                                    }
                                }
                                
                                db.improvedPriorityFarmDao().clearImprovedFarms()
                                db.improvedPriorityFarmDao().insertImprovedFarms(farms)
                                Log.d("GlobalStatus", "Background improved farm update successful: ${farms.size} farms")

                                // Call UpdateRoute API after successful background update
                                val updateRouteDate = FarmListRoute.formatToYYYYMMDD(rawDate)
                                apiService?.updateRoute(route, updateRouteDate, driverId, token)?.enqueue(object : Callback<CommonError> {
                                    override fun onResponse(call: Call<CommonError>, response: Response<CommonError>) {
                                        if (response.isSuccessful) {
                                            Log.d("GlobalStatus Update", "Background UpdateRoute API success")
                                        } else {
                                            Log.e("GlobalStatus", "Background UpdateRoute API error: ${response.code()}")
                                        }
                                    }
                                    override fun onFailure(call: Call<CommonError>, t: Throwable) {
                                        Log.e("GlobalStatus", "Background UpdateRoute API failure: ${t.message}")
                                    }
                                })
                            }
                        }
                    }
                }

                override fun onFailure(call: Call<BaseResponse<List<ImprovedPriorityFarmData>>>, t: Throwable) {
                    Log.e("GlobalStatus", "Background improved farm update failed: ${t.message}")
                }
            })
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityResumed(activity: Activity) {
        currentActivity = activity
        if (activity !is LoginActivity && activity !is SelectCar && activity !is DashboardActivity) {
            sharedprefrenceManager?.setLastActiveActivity(activity.javaClass.name)
            val extras = activity.intent?.extras
            if (extras != null) {
                val farmId = extras.getString("FarmID") ?: extras.getString("farmIdd") ?: extras.getString("farmId") ?: extras.getString("farmid") ?: ""
                val routeId = extras.getString("ROUTEID") ?: extras.getString("routeId") ?: extras.getString("routeid") ?: ""
                val orderDate = extras.getString("orderdate") ?: extras.getString("date") ?: ""
                val routeName = extras.getString("ROUTE") ?: extras.getString("RouteName") ?: ""
                val farmName = extras.getString("FarmName") ?: extras.getString("farmName") ?: ""

                if (farmId.isNotEmpty()) sharedprefrenceManager?.setLastFarmId(farmId)
                if (routeId.isNotEmpty()) sharedprefrenceManager?.setLastRouteId(routeId)
                if (orderDate.isNotEmpty()) sharedprefrenceManager?.setLastOrderDate(orderDate)
                if (routeName.isNotEmpty()) sharedprefrenceManager?.setLastRouteName(routeName)
                if (farmName.isNotEmpty()) sharedprefrenceManager?.setLastFarmName(farmName)
            }
        }
    }
    override fun onActivityPaused(activity: Activity) {
        if (currentActivity == activity) {
            currentActivity = null
        }
    }
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}
}
