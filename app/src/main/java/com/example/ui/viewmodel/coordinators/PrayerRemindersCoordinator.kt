package com.example.ui.viewmodel.coordinators

import android.annotation.SuppressLint
import android.app.Application
import android.location.Location
import com.example.data.local.CuratedIslamicRepository
import com.example.data.local.PreferencesManager
import com.example.data.local.UserPreferencesState
import com.example.domain.engine.CompassSensorManager
import com.example.domain.engine.LocationFixPolicy
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.model.CityLocation
import com.example.domain.model.CustomPushReminder
import com.example.domain.model.PrayerCalculationMethod
import com.example.domain.model.PrayerKey
import com.example.domain.model.PrayerReminderOffset
import com.example.domain.model.PrayerSchedule
import com.example.domain.model.ReminderKind
import com.example.domain.model.ReminderSettingsState
import com.example.domain.notifications.NoorNotificationHelper
import com.example.domain.notifications.ReminderScheduler
import com.example.membership.MembershipCachePolicy
import com.example.membership.MembershipUiState
import com.example.widget.NoorHomeWidgetUpdater
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.TimeZone

/**
 * Owns live prayer schedule calculations, GPS/city updates, Qibla compass sensor lifecycle,
 * and scheduled prayer/adhkar notification alarms.
 */
class PrayerRemindersCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val prefsManager: PreferencesManager,
    private val preferences: StateFlow<UserPreferencesState>,
    private val membershipUiState: StateFlow<MembershipUiState>,
    private val todayKey: MutableStateFlow<String>
) {
    private val compassManager = CompassSensorManager(application)
    val compassAzimuth: StateFlow<Float?> = compassManager.azimuthDegrees
    val hasCompassHardware: Boolean get() = compassManager.hasCompassHardware

    private val _tickerMillis = MutableStateFlow(System.currentTimeMillis())

    val prayerSchedule: StateFlow<PrayerSchedule> = combine(
        preferences,
        _tickerMillis
    ) { prefs, nowMillis ->
        val fallbackCity = CuratedIslamicRepository.cities.firstOrNull { it.id == prefs.selectedCityId }
            ?: CuratedIslamicRepository.cities.first()

        val activeCity = if (prefs.useGpsCoordinates && prefs.gpsLatitude != null && prefs.gpsLongitude != null) {
            CityLocation(
                id = "gps",
                nameArabic = "موقعك الحالي",
                countryArabic = "تحديد جغرافي تلقائي",
                latitude = prefs.gpsLatitude,
                longitude = prefs.gpsLongitude,
                timeZoneId = TimeZone.getDefault().id
            )
        } else {
            fallbackCity
        }

        PrayerTimeCalculator.computeSchedule(
            city = activeCity,
            method = prefs.calculationMethod,
            isFromGps = prefs.useGpsCoordinates && prefs.gpsLatitude != null,
            nowMillis = nowMillis
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PrayerTimeCalculator.computeSchedule(
            city = CuratedIslamicRepository.cities.first(),
            method = PrayerCalculationMethod.UMM_AL_QURA,
            isFromGps = false
        )
    )

    private val _locationFeedback = MutableStateFlow<String?>(null)
    val locationFeedback: StateFlow<String?> = _locationFeedback.asStateFlow()
    private var locationRequestCancellation: CancellationTokenSource? = null

    fun initialize() {
        scope.launch {
            while (true) {
                delay(1000L)
                _tickerMillis.value = System.currentTimeMillis()
                todayKey.value = PrayerTimeCalculator.currentDateKey()
            }
        }
        scope.launch(Dispatchers.IO) {
            val initialPrefs = prefsManager.preferencesFlow.first()
            val initialReminders = prefsManager.reminderSettingsFlow.first()
            if (initialReminders.activeCount > 0) {
                ReminderScheduler.rescheduleAll(application, initialPrefs, initialReminders)
            }
        }
    }

    fun startCompass() {
        compassManager.start()
    }

    fun stopCompass() {
        compassManager.stop()
    }

    fun selectCity(cityId: String) {
        _locationFeedback.value = null
        scope.launch {
            prefsManager.selectCity(cityId)
            rescheduleRemindersInternal()
            NoorHomeWidgetUpdater.refreshAll(application)
        }
    }

    fun selectCalculationMethod(method: PrayerCalculationMethod) {
        scope.launch {
            prefsManager.setCalculationMethod(method)
            rescheduleRemindersInternal()
            NoorHomeWidgetUpdater.refreshAll(application)
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchCoarseLocation() {
        val client = LocationServices.getFusedLocationProviderClient(application)

        locationRequestCancellation?.cancel()
        val cancellation = CancellationTokenSource()
        locationRequestCancellation = cancellation
        _locationFeedback.value = "جارٍ طلب قراءة حديثة لموقعك لتحديث المواقيت والقبلة..."

        fun finishRequest() {
            if (locationRequestCancellation === cancellation) {
                locationRequestCancellation = null
            }
            cancellation.cancel()
        }

        fun showNoFreshLocation() {
            _locationFeedback.value =
                "لم تصل قراءة حديثة من الجهاز. فعّل خدمات الموقع ثم أعد المحاولة، أو اختر المدينة يدوياً."
            finishRequest()
        }

        fun acceptLocation(location: Location?, maxAgeMillis: Long) {
            val now = System.currentTimeMillis()
            val acceptable = location != null && LocationFixPolicy.isAcceptable(
                latitude = location.latitude,
                longitude = location.longitude,
                fixTimeMillis = location.time,
                nowMillis = now,
                maxAgeMillis = maxAgeMillis
            )

            if (!acceptable || location == null) {
                showNoFreshLocation()
                return
            }

            scope.launch {
                try {
                    prefsManager.setGpsLocation(location.latitude, location.longitude)
                    rescheduleRemindersInternal()
                    NoorHomeWidgetUpdater.refreshAll(application)
                    _locationFeedback.value =
                        "تم تحديد موقع حديث وتحديث المواقيت واتجاه القبلة."
                } catch (_: Exception) {
                    _locationFeedback.value =
                        "وصل الموقع، لكن تعذر حفظه. أعد المحاولة أو اختر المدينة يدوياً."
                } finally {
                    finishRequest()
                }
            }
        }

        fun useRecentCachedLocation() {
            try {
                client.lastLocation
                    .addOnSuccessListener { lastLocation ->
                        acceptLocation(
                            location = lastLocation,
                            maxAgeMillis = LocationFixPolicy.MAX_CACHED_LOCATION_AGE_MILLIS
                        )
                    }
                    .addOnFailureListener {
                        showNoFreshLocation()
                    }
            } catch (_: SecurityException) {
                _locationFeedback.value =
                    "إذن الموقع غير متاح. اسمح بالموقع التقريبي من إعدادات التطبيق أو اختر المدينة يدوياً."
                finishRequest()
            }
        }

        try {
            val request = CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
                .setMaxUpdateAgeMillis(0L)
                .setDurationMillis(25_000L)
                .build()

            client.getCurrentLocation(request, cancellation.token)
                .addOnSuccessListener { currentLocation ->
                    if (currentLocation != null) {
                        acceptLocation(currentLocation, maxAgeMillis = 60_000L)
                    } else {
                        useRecentCachedLocation()
                    }
                }
                .addOnFailureListener {
                    useRecentCachedLocation()
                }
        } catch (_: SecurityException) {
            _locationFeedback.value =
                "إذن الموقع غير متاح. اسمح بالموقع التقريبي من إعدادات التطبيق أو اختر المدينة يدوياً."
            finishRequest()
        } catch (_: IllegalStateException) {
            showNoFreshLocation()
        }
    }

    fun setLocationDeniedFeedback() {
        _locationFeedback.value =
            "لم يتم منح إذن الموقع. يمكنك تفعيل الموقع التقريبي من إعدادات التطبيق أو اختيار المدينة يدوياً."
    }

    fun setCustomReminder(
        kind: ReminderKind,
        enabled: Boolean,
        hour24: Int,
        minute: Int,
        customMessage: String? = null
    ) {
        scope.launch {
            val updated = prefsManager.updateReminderSettings { current ->
                when (kind) {
                    ReminderKind.CUSTOM_PRAYER -> current.copy(
                        customPrayerEnabled = enabled,
                        customPrayerHour = hour24,
                        customPrayerMinute = minute,
                        customPrayerMessage = customMessage?.trim() ?: current.customPrayerMessage
                    )
                    ReminderKind.MORNING_ADHKAR -> current.copy(
                        morningAdhkarEnabled = enabled,
                        morningAdhkarHour = hour24,
                        morningAdhkarMinute = minute,
                        morningAdhkarMessage = customMessage?.trim() ?: current.morningAdhkarMessage
                    )
                    ReminderKind.EVENING_ADHKAR -> current.copy(
                        eveningAdhkarEnabled = enabled,
                        eveningAdhkarHour = hour24,
                        eveningAdhkarMinute = minute,
                        eveningAdhkarMessage = customMessage?.trim() ?: current.eveningAdhkarMessage
                    )
                    ReminderKind.DAILY_WIRD -> current.copy(
                        dailyWirdEnabled = enabled,
                        dailyWirdHour = hour24,
                        dailyWirdMinute = minute,
                        dailyWirdMessage = customMessage?.trim() ?: current.dailyWirdMessage
                    )
                }
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun upsertCustomPushReminder(reminder: CustomPushReminder) {
        scope.launch {
            val clean = reminder.copy(
                titleArabic = reminder.titleArabic.trim().ifEmpty { "تذكير أَنْسَقُور" }.take(80),
                bodyArabic = reminder.bodyArabic.trim().ifEmpty { "ألا بذكر الله تطمئن القلوب." }.take(240)
            )
            val maxAllowed = membershipUiState.value.entitlements.maxCustomReminders.coerceAtLeast(2)
            val updated = prefsManager.updateReminderSettings { current ->
                val exists = current.customPushReminders.any { it.id == clean.id }
                val nextList = if (exists) {
                    current.customPushReminders.map { if (it.id == clean.id) clean else it }
                } else if (MembershipCachePolicy.canAddCustomReminder(
                        currentCount = current.customPushReminders.size,
                        maxAllowed = maxAllowed,
                        isEditExisting = false
                    )
                ) {
                    (current.customPushReminders + clean).take(maxAllowed)
                } else {
                    current.customPushReminders
                }
                current.copy(customPushReminders = nextList)
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun toggleCustomPushReminder(id: String) {
        scope.launch {
            val updated = prefsManager.updateReminderSettings { current ->
                current.copy(
                    customPushReminders = current.customPushReminders.map { item ->
                        if (item.id == id) item.copy(enabled = !item.enabled) else item
                    }
                )
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun deleteCustomPushReminder(id: String) {
        scope.launch {
            val updated = prefsManager.updateReminderSettings { current ->
                current.copy(
                    customPushReminders = current.customPushReminders.filterNot { it.id == id }
                )
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun scheduleSunnahFastingReminder() {
        upsertCustomPushReminder(
            CustomPushReminder(
                id = "sunnah_fasting_evening",
                titleArabic = "تذكير صيام السنّة والأيام البيض",
                bodyArabic = "تذكّر نية الصيام إن صادف غداً الأيام البيض أو الإثنين والخميس — تسحروا فإن في السحور بركة.",
                hour24 = 20,
                minute = 30,
                enabled = true,
                targetRoute = "lunar"
            )
        )
    }

    fun toggleAutoPrayerReminder(key: PrayerKey) {
        scope.launch {
            val updated = prefsManager.updateReminderSettings { current ->
                val nextSet = if (current.enabledAutoPrayers.contains(key)) {
                    current.enabledAutoPrayers - key
                } else {
                    current.enabledAutoPrayers + key
                }
                current.copy(enabledAutoPrayers = nextSet)
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun setPrayerReminderOffset(offset: PrayerReminderOffset) {
        scope.launch {
            val updated = prefsManager.updateReminderSettings { current ->
                current.copy(prayerOffset = offset)
            }
            rescheduleRemindersInternal(overrideReminders = updated)
        }
    }

    fun rescheduleRemindersOnPermissionChange() {
        scope.launch {
            rescheduleRemindersInternal()
        }
    }

    fun sendTestReminderNotification(
        titleArabic: String = "نُور الأَبَد • تذكير تجريبي",
        bodyArabic: String = "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾ — التنبيهات المجدولة تعمل بدقة."
    ) {
        NoorNotificationHelper.showReminderNotification(
            context = application,
            notificationId = 9999,
            titleArabic = titleArabic,
            bodyArabic = bodyArabic,
            targetRoute = "adhkar_morning"
        )
    }

    fun release() {
        locationRequestCancellation?.cancel()
        locationRequestCancellation = null
        compassManager.stop()
    }

    private suspend fun rescheduleRemindersInternal(
        overrideReminders: ReminderSettingsState? = null
    ) {
        val freshPrefs = prefsManager.preferencesFlow.first()
        val freshReminders = overrideReminders ?: prefsManager.reminderSettingsFlow.first()
        withContext(Dispatchers.IO) {
            ReminderScheduler.rescheduleAll(application, freshPrefs, freshReminders)
        }
    }
}
