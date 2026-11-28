package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.components.AppIcons

sealed class AppDestination(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    data object Dashboard : AppDestination("dashboard", "Dashboard", AppIcons.Dashboard)
    data object OpenSave : AppDestination("open_save", "Open Save", AppIcons.FolderOpen)
    data object Players : AppDestination("players", "Players", AppIcons.Groups)
    data object Clubs : AppDestination("clubs", "Clubs", AppIcons.Shield)
    data object Staff : AppDestination("staff", "Staff", AppIcons.Badge)
    data object Competitions : AppDestination("competitions", "Competitions", AppIcons.EmojiEvents)
    data object Nations : AppDestination("nations", "Nations", AppIcons.Public)
    data object Transfers : AppDestination("transfers", "Transfers", AppIcons.SwapHoriz)
    data object Finance : AppDestination("finance", "Finance", AppIcons.AccountBalance)
    data object Settings : AppDestination("settings", "Settings", Icons.Default.Settings)

    companion object {
        val allPrimary: List<AppDestination> by lazy {
            listOf(
                Dashboard,
                OpenSave,
                Players,
                Clubs,
                Staff,
                Competitions,
                Nations,
                Transfers,
                Finance,
                Settings
            )
        }

        val bottomBarItems: List<AppDestination> by lazy {
            listOf(
                Dashboard,
                OpenSave,
                Players,
                Clubs
            )
        }
    }
}

object DetailRoutes {
    const val PLAYER_DETAIL = "player_detail/{playerId}"
    const val CLUB_DETAIL = "club_detail/{clubId}"
    const val STAFF_DETAIL = "staff_detail/{staffId}"
    const val COMPETITION_DETAIL = "competition_detail/{compId}"
    const val NATION_DETAIL = "nation_detail/{nationId}"
    const val COMPARE_SAVES = "compare_saves"
    const val CHUNK_INSPECTOR = "chunk_inspector"

    fun playerDetail(id: Int) = "player_detail/$id"
    fun clubDetail(id: Int) = "club_detail/$id"
    fun staffDetail(id: Int) = "staff_detail/$id"
    fun competitionDetail(id: Int) = "competition_detail/$id"
    fun nationDetail(id: Int) = "nation_detail/$id"
}
