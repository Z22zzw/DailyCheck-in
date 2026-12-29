package com.z22zzw.dailycheckin.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object CheckIn : Screen("checkin", "打卡", Icons.Rounded.TaskAlt)
    data object Project : Screen("project", "项目", Icons.Rounded.FolderOpen)
    data object Note : Screen("note", "随笔", Icons.AutoMirrored.Rounded.Notes)
    data object Ai : Screen("ai", "AI", Icons.Rounded.AutoAwesome)
}

val bottomNavItems = listOf(Screen.CheckIn, Screen.Project, Screen.Note, Screen.Ai)
