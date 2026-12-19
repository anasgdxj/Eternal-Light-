package com.example.ui.navigation

import androidx.compose.runtime.Immutable
import com.example.domain.model.DhikrCategory

/**
 * Strongly-typed destination contract replacing scattered raw string routes across MainActivity.
 * Notification deep-links and shortcuts resolve through [fromDeepLinkRoute] safely.
 */
sealed interface NoorDestination {
    val route: String
    val showsFloatingDock: Boolean get() = true
    val showsMiniPlayer: Boolean get() = true
    val dockRouteKey: String get() = route

    data object Portal : NoorDestination {
        override val route = "portal"
    }

    data object Quran : NoorDestination {
        override val route = "quran"
    }

    data object Prayer : NoorDestination {
        override val route = "prayer"
    }

    data object Dhikr : NoorDestination {
        override val route = "dhikr"
    }

    data object Adhkar : NoorDestination {
        override val route = "adhkar"
        override val dockRouteKey = "dhikr"
    }

    data object FloatingAthkar : NoorDestination {
        override val route = "floating_athkar"
        override val dockRouteKey = "dhikr"
    }

    data object Knowledge : NoorDestination {
        override val route = "knowledge"
    }

    data object Journal : NoorDestination {
        override val route = "journal"
    }

    data object Settings : NoorDestination {
        override val route = "settings"
        override val showsFloatingDock = false
    }

    data object AnasqorPlus : NoorDestination {
        override val route = "anasqor_plus"
        override val showsFloatingDock = false
        override val showsMiniPlayer = false
    }

    data object BlurShield : NoorDestination {
        override val route = "blur_shield"
        override val showsFloatingDock = false
        override val showsMiniPlayer = false
    }

    data object BlurShieldApps : NoorDestination {
        override val route = "blur_shield_apps"
        override val showsFloatingDock = false
        override val showsMiniPlayer = false
    }

    data object BlurShieldDisclosure : NoorDestination {
        override val route = "blur_shield_disclosure"
        override val showsFloatingDock = false
        override val showsMiniPlayer = false
    }

    companion object {
        private val allByRoute: Map<String, NoorDestination> by lazy {
            listOf(
                Portal, Quran, Prayer, Dhikr, Adhkar, FloatingAthkar,
                Knowledge, Journal, Settings, AnasqorPlus,
                BlurShield, BlurShieldApps, BlurShieldDisclosure
            ).associateBy { it.route }
        }

        fun fromRoute(route: String?): NoorDestination =
            allByRoute[route] ?: Portal
    }
}

sealed interface DeepLinkAction {
    data class OpenDestination(val destination: NoorDestination) : DeepLinkAction
    data object ResumeLastQuran : DeepLinkAction
    data class OpenQuranFilter(val filterKey: String) : DeepLinkAction
    data class OpenAdhkarCategory(val category: DhikrCategory) : DeepLinkAction
    data object OpenLunarTab : DeepLinkAction
}

object NoorDeepLinkResolver {
    fun resolve(rawTarget: String?): DeepLinkAction? {
        if (rawTarget.isNullOrBlank()) return null
        return when (rawTarget) {
            "quran_resume" -> DeepLinkAction.ResumeLastQuran
            "quran_juz" -> DeepLinkAction.OpenQuranFilter("by_juz")
            "quran_favorites" -> DeepLinkAction.OpenQuranFilter("favorites")
            "quran_recitations" -> DeepLinkAction.OpenQuranFilter("recitations")
            "adhkar_morning" -> DeepLinkAction.OpenAdhkarCategory(DhikrCategory.MORNING)
            "adhkar_evening" -> DeepLinkAction.OpenAdhkarCategory(DhikrCategory.EVENING)
            "adhkar_prayer" -> DeepLinkAction.OpenAdhkarCategory(DhikrCategory.PRAYER)
            "adhkar_sleep" -> DeepLinkAction.OpenAdhkarCategory(DhikrCategory.SLEEP)
            "adhkar_dua" -> DeepLinkAction.OpenAdhkarCategory(DhikrCategory.DUA)
            "lunar" -> DeepLinkAction.OpenLunarTab
            else -> NoorDestination.fromRoute(rawTarget).takeIf {
                it.route == rawTarget
            }?.let { DeepLinkAction.OpenDestination(it) }
        }
    }
}

@Immutable
data class PortalSubTabArgs(
    val prayerTab: Int = 0,
    val dhikrTab: Int = 0,
    val adhkarCategory: DhikrCategory = DhikrCategory.MORNING,
    val quranFilterKey: String? = null,
    val knowledgeTab: Int = 0,
    val journalTab: Int = 0
)
