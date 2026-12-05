package com.guangyu.stonequery.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.YearMonth

/** 页面路由 */
sealed interface Screen {
    data object Home : Screen
    data class Calendar(val anchorMonth: YearMonth) : Screen
    data object Rules : Screen
}

@Composable
fun AppRoot() {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    when (val s = screen) {
        is Screen.Home -> HomeScreen(
            selectedDate = selectedDate,
            onDateSelected = { selectedDate = it },
            onOpenCalendar = { screen = Screen.Calendar(YearMonth.from(selectedDate)) },
            onOpenRules = { screen = Screen.Rules },
        )
        is Screen.Calendar -> CalendarScreen(
            anchorMonth = s.anchorMonth,
            onBack = { screen = Screen.Home },
            onPickDate = { d ->
                selectedDate = d
                screen = Screen.Home
            },
            onOpenRules = { screen = Screen.Rules },
        )
        is Screen.Rules -> RulesScreen(
            onBack = { screen = Screen.Home },
        )
    }
}
