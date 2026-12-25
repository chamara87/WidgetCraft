package com.widgetcraft.app.data

import android.Manifest
import android.app.ActivityManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.widgetcraft.app.model.ScheduleEvent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class DeviceStatsSnapshot(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val batteryTempC: Float,
    val batteryHealthLabel: String,
    val storageUsedGb: Float,
    val storageTotalGb: Float,
    val storageUsedPercent: Int,
    val ramUsedGb: Float,
    val ramTotalGb: Float,
    val ramUsedPercent: Int,
    val networkLabel: String,
    val isWifiConnected: Boolean
)

object DeviceInfoProvider {

    fun readDeviceStats(context: Context): DeviceStatsSnapshot {
        // Battery info via sticky broadcast
        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) {
            ((level.toFloat() / scale.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 82
        }

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 310) ?: 310
        val tempC = rawTemp / 10f

        val health = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
        val healthLabel = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Warm"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Low"
            else -> "Normal"
        }

        // Internal storage info
        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.blockCountLong * statFs.blockSizeLong
        val availBytes = statFs.availableBlocksLong * statFs.blockSizeLong
        val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
        val gbDivisor = 1024f * 1024f * 1024f
        val storageTotalGb = (totalBytes / gbDivisor).coerceAtLeast(1f)
        val storageUsedGb = (usedBytes / gbDivisor).coerceIn(0f, storageTotalGb)
        val storagePct = ((storageUsedGb / storageTotalGb) * 100f).roundToInt().coerceIn(0, 100)

        // RAM info
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = (memInfo.totalMem / gbDivisor).coerceAtLeast(1f)
        val availRamGb = (memInfo.availMem / gbDivisor).coerceIn(0f, totalRamGb)
        val usedRamGb = (totalRamGb - availRamGb).coerceIn(0f, totalRamGb)
        val ramPct = ((usedRamGb / totalRamGb) * 100f).roundToInt().coerceIn(0, 100)

        // Network connectivity
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(activeNetwork)
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val networkLabel = when {
            isWifi -> "Wi-Fi"
            isCellular -> "Mobile"
            caps != null -> "Online"
            else -> "Offline"
        }

        return DeviceStatsSnapshot(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempC,
            batteryHealthLabel = healthLabel,
            storageUsedGb = storageUsedGb,
            storageTotalGb = storageTotalGb,
            storageUsedPercent = storagePct,
            ramUsedGb = usedRamGb,
            ramTotalGb = totalRamGb,
            ramUsedPercent = ramPct,
            networkLabel = networkLabel,
            isWifiConnected = isWifi
        )
    }

    fun toggleFlashlight(context: Context, desiredOn: Boolean): Boolean {
        return runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (torchCameraId != null) {
                cameraManager.setTorchMode(torchCameraId, desiredOn)
                desiredOn
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun hasCalendarPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun readUpcomingEvents(
        context: Context,
        customEvents: List<ScheduleEvent>,
        use24HourFormat: Boolean,
        maxCount: Int = 5
    ): List<ScheduleEvent> {
        val systemEvents = if (hasCalendarPermission(context)) {
            querySystemCalendar(context, use24HourFormat, maxCount)
        } else {
            emptyList()
        }
        return (systemEvents + customEvents).take(maxCount)
    }

    private fun querySystemCalendar(
        context: Context,
        use24HourFormat: Boolean,
        limit: Int
    ): List<ScheduleEvent> {
        val results = mutableListOf<ScheduleEvent>()
        val now = System.currentTimeMillis()
        val end = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, 3)
        }.timeInMillis

        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, end)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.ALL_DAY
        )

        val timeFormat = SimpleDateFormat(
            if (use24HourFormat) "HH:mm" else "h:mm a",
            Locale.getDefault()
        )
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val todayCal = Calendar.getInstance()

        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val locIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)

                while (cursor.moveToNext() && results.size < limit) {
                    val title = cursor.getString(titleIdx)?.takeIf { it.isNotBlank() } ?: continue
                    val begin = cursor.getLong(beginIdx)
                    val isAllDay = cursor.getInt(allDayIdx) == 1
                    val eventCal = Calendar.getInstance().apply { timeInMillis = begin }
                    val isToday = eventCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                        eventCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)

                    val label = when {
                        isAllDay && isToday -> "All day"
                        isAllDay -> dayFormat.format(Date(begin))
                        isToday -> timeFormat.format(Date(begin))
                        else -> "${dayFormat.format(Date(begin))} ${timeFormat.format(Date(begin))}"
                    }

                    results.add(
                        ScheduleEvent(
                            id = "sys_${cursor.getLong(idIdx)}_$begin",
                            title = title,
                            timeLabel = label,
                            location = cursor.getString(locIdx).orEmpty(),
                            isFromSystemCalendar = true
                        )
                    )
                }
            }
        }
        return results
    }
}
