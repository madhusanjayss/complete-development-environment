package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.ExtendedAppColors

enum class ActivityType(
    val storageKey: String,
    val defaultDisplayName: String,
    val defaultShortLabel: String,
    val defaultIconKey: ActivityIconKey,
    val isEntertainment: Boolean
) {
    STUDY(
        storageKey = "STUDY",
        defaultDisplayName = "Study",
        defaultShortLabel = "Study",
        defaultIconKey = ActivityIconKey.MENU_BOOK,
        isEntertainment = false
    ),
    INSTAGRAM(
        storageKey = "INSTAGRAM",
        defaultDisplayName = "Instagram",
        defaultShortLabel = "Social",
        defaultIconKey = ActivityIconKey.PHOTO_CAMERA,
        isEntertainment = true
    ),
    YOUTUBE(
        storageKey = "YOUTUBE",
        defaultDisplayName = "YouTube",
        defaultShortLabel = "YouTube",
        defaultIconKey = ActivityIconKey.PLAY_CIRCLE,
        isEntertainment = true
    ),
    VIDEO_GAMES(
        storageKey = "VIDEO_GAMES",
        defaultDisplayName = "Video Games",
        defaultShortLabel = "Gaming",
        defaultIconKey = ActivityIconKey.SPORTS_ESPORTS,
        isEntertainment = true
    ),
    SLEEP(
        storageKey = "SLEEP",
        defaultDisplayName = "Sleep",
        defaultShortLabel = "Sleep",
        defaultIconKey = ActivityIconKey.BEDTIME,
        isEntertainment = false
    );

    fun color(colors: ExtendedAppColors): Color = when (this) {
        STUDY -> colors.studyColor
        INSTAGRAM -> colors.instagramColor
        YOUTUBE -> colors.youtubeColor
        VIDEO_GAMES -> colors.videoGamesColor
        SLEEP -> colors.sleepColor
    }

    companion object {
        fun fromKey(key: String): ActivityType? {
            val normalized = key.trim().uppercase()
            return entries.firstOrNull {
                it.storageKey == normalized ||
                    it.name == normalized ||
                    it.defaultDisplayName.uppercase() == normalized
            }
        }
    }
}

enum class ActivityIconKey(val key: String, val label: String, val icon: ImageVector) {
    MENU_BOOK("menu_book", "Book", Icons.Outlined.MenuBook),
    SCHOOL("school", "Academic", Icons.Outlined.School),
    AUTO_STORIES("auto_stories", "Reading", Icons.Outlined.AutoStories),
    CODE("code", "Coding", Icons.Outlined.Code),
    WORK("work", "Work", Icons.Outlined.WorkOutline),
    PHOTO_CAMERA("photo_camera", "Social", Icons.Outlined.PhotoCamera),
    PUBLIC("public", "Feed", Icons.Outlined.Public),
    PLAY_CIRCLE("play_circle", "Video", Icons.Outlined.PlayCircle),
    MOVIE("movie", "Media", Icons.Outlined.Movie),
    HEADPHONES("headphones", "Audio", Icons.Outlined.Headphones),
    SPORTS_ESPORTS("sports_esports", "Gaming", Icons.Outlined.SportsEsports),
    BEDTIME("bedtime", "Sleep", Icons.Outlined.Bedtime),
    SELF_IMPROVEMENT("self_improvement", "Rest", Icons.Outlined.SelfImprovement),
    FITNESS("fitness", "Active", Icons.Outlined.FitnessCenter);

    companion object {
        fun fromKey(key: String?, fallback: ActivityIconKey): ActivityIconKey {
            if (key.isNullOrBlank()) return fallback
            return entries.firstOrNull { it.key == key } ?: fallback
        }
    }
}

data class ActivityConfig(
    val type: ActivityType,
    val customName: String = type.defaultDisplayName,
    val iconKey: ActivityIconKey = type.defaultIconKey
) {
    val displayName: String
        get() = customName.trim().ifEmpty { type.defaultDisplayName }

    val icon: ImageVector
        get() = iconKey.icon
}
