package com.nool.twinmindclone.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nool.twinmindclone.ui.dashboard.DashboardScreen
import com.nool.twinmindclone.ui.record.RecordScreen
import com.nool.twinmindclone.ui.summary.SummaryScreen

sealed class Screen(val route: String) {
    object Dashboard : Screen("dashboard")

    object Record : Screen("record/{sessionId}?autoStart={autoStart}") {
        fun create(sessionId: Long, autoStart: Boolean) =
            "record/$sessionId?autoStart=$autoStart"
    }

    object Summary : Screen("summary/{sessionId}") {
        fun create(sessionId: Long) = "summary/$sessionId"
    }
}

@Composable
fun TwinMindRoot() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route
    ) {
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                // from Capture Note button → autoStart = true
                onStartNewMeeting = { sessionId ->
                    navController.navigate(
                        Screen.Record.create(
                            sessionId = sessionId,
                            autoStart = true
                        )
                    )
                },
                onOpenSummary = { sessionId ->
                    navController.navigate(Screen.Summary.create(sessionId))
                }
            )
        }

        composable(
            Screen.Record.route,
            arguments = listOf(
                navArgument("sessionId") { type = NavType.LongType },
                navArgument("autoStart") {
                    type = NavType.BoolType
                    defaultValue = false   // if not passed, don't auto-start
                }
            )
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments!!.getLong("sessionId")
            val autoStart = backStackEntry.arguments!!.getBoolean("autoStart")

            RecordScreen(
                sessionId = sessionId,
                autoStart = autoStart,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            Screen.Summary.route,
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments!!.getLong("sessionId")
            SummaryScreen(sessionId = sessionId, onBack = { navController.popBackStack() })
        }
    }
}