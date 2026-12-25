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
import java.util.TimeZone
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

data class CalendarSyncSnapshot(
    val hasPermission: Boolean,
    val events: List<ScheduleEvent>,
    val systemEventCount: Int
)

object DeviceInfoProvider {

    fun readDeviceStats(context: Context): DeviceStatsSnapshot {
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
            BatteryManager.BATTERY_HEALTH_GOOD -> "Optimal"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Warm"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Low"
            else -> "Normal"
        }

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.blockCountLong * statFs.blockSizeLong
        val availBytes = statFs.availableBlocksLong * statFs.blockSizeLong
        val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
        val gbDivisor = 1024f * 1024f * 1024f
        val storageTotalGb = (totalBytes / gbDivisor).coerceAtLeast(1f)
        val storageUsedGb = (usedBytes / gbDivisor).coerceIn(0f, storageTotalGb)
        val storagePct = ((storageUsedGb / storageTotalGb) * 100f).roundToInt().coerceIn(0, 100)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = (memInfo.totalMem / gbDivisor).coerceAtLeast(1f)
        val availRamGb = (memInfo.availMem / gbDivisor).coerceIn(0f, totalRamGb)
        val usedRamGb = (totalRamGb - availRamGb).coerceIn(0f, totalRamGb)
        val ramPct = ((usedRamGb / totalRamGb) * 100f).roundToInt().coerceIn(0, 100)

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

    fun readCalendarSyncSnapshot(
        context: Context,
        customEvents: List<ScheduleEvent>,
        use24HourFormat: Boolean,
        maxCount: Int = 6
    ): CalendarSyncSnapshot {
        val granted = hasCalendarPermission(context)
        val systemEvents = if (granted) {
            querySystemCalendar(context, use24HourFormat, maxCount)
        } else {
            emptyList()
        }
        val combined = (systemEvents + customEvents).take(maxCount)
        return CalendarSyncSnapshot(
            hasPermission = granted,
            events = combined,
            systemEventCount = systemEvents.size
        )
    }

    private fun querySystemCalendar(
        context: Context,
        use24HourFormat: Boolean,
        limit: Int
    ): List<ScheduleEvent> {
        val now = System.currentTimeMillis()
        val end = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, 7)
        }.timeInMillis

        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, end)
        val uri = builder.build()

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.STATUS,
            CalendarContract.Instances.SELF_ATTENDEE_STATUS
        )

        val strictSelection = "(${CalendarContract.Instances.VISIBLE} = 1) AND " +
            "(${CalendarContract.Instances.STATUS} IS NULL OR ${CalendarContract.Instances.STATUS} != ${CalendarContract.Events.STATUS_CANCELED})"

        val sortOrder = "${CalendarContract.Instances.BEGIN} ASC, ${CalendarContract.Instances.ALL_DAY} DESC"

        val cursor = runCatching {
            context.contentResolver.query(uri, projection, strictSelection, null, sortOrder)
        }.getOrNull() ?: runCatching {
            context.contentResolver.query(uri, projection, null, null, sortOrder)
        }.getOrNull() ?: return emptyList()

        val results = mutableListOf<ScheduleEvent>()
        val seenKeys = mutableSetOf<String>()

        val timeFormat = SimpleDateFormat(
            if (use24HourFormat) "HH:mm" else "h:mm a",
            Locale.getDefault()
        )
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val localToday = Calendar.getInstance()
        val localTomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }

        cursor.use { c ->
            val idIdx = c.getColumnIndex(CalendarContract.Instances.EVENT_ID)
            val titleIdx = c.getColumnIndex(CalendarContract.Instances.TITLE)
            val beginIdx = c.getColumnIndex(CalendarContract.Instances.BEGIN)
            val endIdx = c.getColumnIndex(CalendarContract.Instances.END)
            val locIdx = c.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
            val allDayIdx = c.getColumnIndex(CalendarContract.Instances.ALL_DAY)
            val statusIdx = c.getColumnIndex(CalendarContract.Instances.STATUS)
            val attendeeIdx = c.getColumnIndex(CalendarContract.Instances.SELF_ATTENDEE_STATUS)

            while (c.moveToNext() && results.size < limit) {
                val title = if (titleIdx >= 0) c.getString(titleIdx)?.trim() else null
                if (title.isNullOrEmpty()) continue

                if (statusIdx >= 0 && !c.isNull(statusIdx) &&
                    c.getInt(statusIdx) == CalendarContract.Events.STATUS_CANCELED
                ) {
                    continue
                }

                if (attendeeIdx >= 0 && !c.isNull(attendeeIdx) &&
                    c.getInt(attendeeIdx) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED
                ) {
                    continue
                }

                val begin = if (beginIdx >= 0) c.getLong(beginIdx) else continue
                val eventEnd = if (endIdx >= 0) c.getLong(endIdx) else begin
                val isAllDay = allDayIdx >= 0 && c.getInt(allDayIdx) == 1
                val eventId = if (idIdx >= 0) c.getLong(idIdx) else begin

                // Skip timed events that already finished
                if (!isAllDay && eventEnd <= now) continue

                val dedupeKey = "${title.lowercase(Locale.ROOT)}_$begin"
                if (!seenKeys.add(dedupeKey)) continue

                val (label, inProgress) = if (isAllDay) {
                    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                        timeInMillis = begin
                    }
                    val isTodayUtc = isSameYmd(
                        utcCal.get(Calendar.YEAR),
                        utcCal.get(Calendar.MONTH),
                        utcCal.get(Calendar.DAY_OF_MONTH),
                        localToday
                    )
                    val isTomorrowUtc = isSameYmd(
                        utcCal.get(Calendar.YEAR),
                        utcCal.get(Calendar.MONTH),
                        utcCal.get(Calendar.DAY_OF_MONTH),
                        localTomorrow
                    )
                    val dayText = when {
                        isTodayUtc -> "Today"
                        isTomorrowUtc -> "Tmrw"
                        else -> {
                            val localProxy = Calendar.getInstance().apply {
                                set(
                                    utcCal.get(Calendar.YEAR),
                                    utcCal.get(Calendar.MONTH),
                                    utcCal.get(Calendar.DAY_OF_MONTH),
                                    12,
                                    0
                                )
                            }
                            dayFormat.format(localProxy.time)
                        }
                    }
                    dayText to isTodayUtc
                } else {
                    val eventCal = Calendar.getInstance().apply { timeInMillis = begin }
                    val isNow = begin <= now && eventEnd > now
                    val isToday = isSameCalendarDay(eventCal, localToday)
                    val isTomorrow = isSameCalendarDay(eventCal, localTomorrow)
                    val timeStr = timeFormat.format(Date(begin))
                    val formatted = when {
                        isNow -> "Now"
                        isToday -> timeStr
                        isTomorrow -> "Tmrw $timeStr"
                        else -> "${dayFormat.format(Date(begin))} $timeStr"
                    }
                    formatted to isNow
                }

                results.add(
                    ScheduleEvent(
                        id = "sys_${eventId}_$begin",
                        title = title,
                        timeLabel = label,
                        location = if (locIdx >= 0) c.getString(locIdx)?.trim().orEmpty() else "",
                        isFromSystemCalendar = true,
                        isInProgress = inProgress
                    )
                )
            }
        }
        return results
    }

    private fun isSameCalendarDay(a: Calendar, b: Calendar): Boolean {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }

    private fun isSameYmd(year: Int, month: Int, dayOfMonth: Int, local: Calendar): Boolean {
        return year == local.get(Calendar.YEAR) &&
            month == local.get(Calendar.MONTH) &&
            dayOfMonth == local.get(Calendar.DAY_OF_MONTH)
    }
}
