package com.example.ui.viewmodel.coordinators

import android.app.Application
import com.example.data.local.BookmarkDao
import com.example.data.local.DailyWirdCompletionEntity
import com.example.data.local.JournalDao
import com.example.data.local.JournalEntryEntity
import com.example.data.local.KnowledgeBookmarkEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.WirdDao
import com.example.domain.engine.AmbientSoundEngine
import com.example.domain.engine.PrayerTimeCalculator
import com.example.domain.model.DhikrPreset
import com.example.domain.model.KnowledgeCategory
import com.example.domain.model.KnowledgeEntry
import com.example.domain.model.OverlayCustomizationSettings
import com.example.domain.model.ReflectionMood
import com.example.domain.overlay.FloatingAthkarOverlayService
import com.example.membership.MembershipCachePolicy
import com.example.membership.MembershipUiState
import com.example.widget.NoorHomeWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Owns Dhikr/Tasbih counter, floating athkar overlay configuration, daily wird habits,
 * contemplative journal entries, Khatmah tracking, Asma favorites, and Knowledge filtering.
 */
class DhikrJournalCoordinator(
    private val application: Application,
    private val scope: CoroutineScope,
    private val prefsManager: PreferencesManager,
    private val membershipUiState: StateFlow<MembershipUiState>,
    private val overlaySettings: StateFlow<OverlayCustomizationSettings>,
    private val journalDao: JournalDao,
    private val wirdDao: WirdDao,
    private val bookmarkDao: BookmarkDao,
    private val ambientSoundEngine: AmbientSoundEngine,
    private val todayKey: StateFlow<String>
) {
    val journalEntries: StateFlow<List<JournalEntryEntity>> = journalDao.observeEntries()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val completedWirdIds: StateFlow<Set<String>> = todayKey
        .flatMapLatest { dateKey -> wirdDao.observeCompletedHabitIds(dateKey) }
        .map { completedIds -> completedIds.toSet() }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())

    val activeWirdDaysCount: StateFlow<Int> = wirdDao.observeActiveDaysCount()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

    val bookmarkedKnowledgeIds: StateFlow<Set<String>> = bookmarkDao.observeBookmarkedIds()
        .map { it.toSet() }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _knowledgeCategory = MutableStateFlow(KnowledgeCategory.ALL)
    val knowledgeCategory: StateFlow<KnowledgeCategory> = _knowledgeCategory.asStateFlow()

    private val _knowledgeSearchQuery = MutableStateFlow("")
    val knowledgeSearchQuery: StateFlow<String> = _knowledgeSearchQuery.asStateFlow()

    private val _showOnlyBookmarkedKnowledge = MutableStateFlow(false)
    val showOnlyBookmarkedKnowledge: StateFlow<Boolean> = _showOnlyBookmarkedKnowledge.asStateFlow()

    suspend fun incrementDhikr(): Boolean {
        ambientSoundEngine.playSoftDhikrPulse()
        val reachedTarget = prefsManager.incrementDhikrAtomically()
        NoorHomeWidgetUpdater.refreshTasbih(application)
        return reachedTarget
    }

    fun resetDhikrCount() {
        scope.launch {
            prefsManager.updateDhikrState(currentCount = 0)
            NoorHomeWidgetUpdater.refreshTasbih(application)
        }
    }

    fun selectDhikrPreset(preset: DhikrPreset) {
        scope.launch {
            prefsManager.updateDhikrState(
                dhikrId = preset.id,
                currentCount = 0,
                targetCount = preset.defaultTarget
            )
            NoorHomeWidgetUpdater.refreshAll(application)
        }
    }

    fun setDhikrTarget(target: Int) {
        scope.launch {
            prefsManager.updateDhikrState(
                targetCount = target.coerceAtLeast(1),
                currentCount = 0
            )
            NoorHomeWidgetUpdater.refreshTasbih(application)
        }
    }

    fun setKnowledgeCategory(category: KnowledgeCategory) {
        _knowledgeCategory.value = category
    }

    fun setKnowledgeSearch(query: String) {
        _knowledgeSearchQuery.value = query
    }

    fun toggleBookmarkedFilter() {
        _showOnlyBookmarkedKnowledge.value = !_showOnlyBookmarkedKnowledge.value
    }

    fun toggleBookmark(entry: KnowledgeEntry) {
        scope.launch {
            if (bookmarkedKnowledgeIds.value.contains(entry.id)) {
                bookmarkDao.removeBookmark(entry.id)
            } else {
                bookmarkDao.addBookmark(KnowledgeBookmarkEntity(entryId = entry.id))
            }
        }
    }

    fun toggleWirdHabit(habitId: String) {
        scope.launch {
            val dateKey = todayKey.value
            if (completedWirdIds.value.contains(habitId)) {
                wirdDao.unmarkCompleted(dateKey, habitId)
            } else {
                wirdDao.markCompleted(DailyWirdCompletionEntity(dateKey = dateKey, habitId = habitId))
            }
        }
    }

    fun addJournalReflection(title: String, body: String, mood: ReflectionMood) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return
        val resolvedTitle = cleanTitle.ifEmpty { "تأمل في ${mood.labelArabic}" }
        val hijri = PrayerTimeCalculator.formatHijriDateArabic()
        scope.launch {
            journalDao.insertEntry(
                JournalEntryEntity(
                    title = resolvedTitle,
                    body = cleanBody,
                    moodKey = mood.name,
                    hijriDate = hijri
                )
            )
        }
    }

    fun deleteJournalEntry(id: Long) {
        scope.launch {
            journalDao.deleteById(id)
        }
    }

    fun selectKhatmahTargetDays(days: Int) {
        scope.launch {
            prefsManager.setKhatmahTargetDays(days)
        }
    }

    fun toggleKhatmahJuz(juzNumber: Int) {
        scope.launch {
            prefsManager.toggleKhatmahJuz(juzNumber)
            NoorHomeWidgetUpdater.refreshQuran(application)
        }
    }

    fun resetKhatmahProgress() {
        scope.launch {
            prefsManager.resetKhatmahProgress()
            NoorHomeWidgetUpdater.refreshQuran(application)
        }
    }

    fun toggleFavoriteAsma(asmaId: Int) {
        scope.launch {
            prefsManager.toggleFavoriteAsma(asmaId)
        }
    }

    fun selectOverlayStyle(styleId: Int) {
        val state = membershipUiState.value
        if (!MembershipCachePolicy.isOverlayStyleAllowed(
                styleId = styleId,
                maxFreeStyles = state.entitlements.maxFloatingOverlayStyles,
                isPlusActive = state.isPlusActive
            )
        ) {
            return
        }
        scope.launch {
            prefsManager.updateOverlaySettings { it.copy(selectedStyleId = styleId.coerceIn(1, 30)) }
        }
    }

    fun setOverlayOpacity(opacity: Float) {
        scope.launch {
            prefsManager.updateOverlaySettings { it.copy(opacity = opacity.coerceIn(0.45f, 1.0f)) }
        }
    }

    fun setOverlayFontSize(fontSizeSp: Float) {
        scope.launch {
            prefsManager.updateOverlaySettings { it.copy(fontSizeSp = fontSizeSp.coerceIn(12f, 22f)) }
        }
    }

    fun setOverlayDuration(seconds: Int) {
        scope.launch {
            prefsManager.updateOverlaySettings { it.copy(autoDismissSeconds = seconds.coerceIn(4, 10)) }
        }
    }

    fun setOverlayRepeatInterval(seconds: Int) {
        scope.launch {
            prefsManager.updateOverlaySettings { it.copy(repeatIntervalSeconds = seconds.coerceIn(15, 120)) }
        }
    }

    fun setOverlayHaptic(enabled: Boolean) {
        scope.launch {
            prefsManager.updateOverlaySettings { it.copy(hapticEnabled = enabled) }
        }
    }

    fun launchLiveOverlayTest() {
        FloatingAthkarOverlayService.startOrTrigger(
            context = application,
            styleId = overlaySettings.value.selectedStyleId
        )
    }

    fun stopLiveOverlay() {
        FloatingAthkarOverlayService.stop(application)
    }
}
