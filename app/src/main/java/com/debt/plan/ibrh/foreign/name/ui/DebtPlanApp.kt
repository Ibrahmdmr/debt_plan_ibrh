package com.example.debt_plan_ibrh

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.debt.plan.ibrh.foreign.name.AppNavHost
import com.debt.plan.ibrh.foreign.name.ui.thema.DebtPlanTheme

@Composable
fun DebtPlanApp() {
    val navController = rememberNavController()
    val dark = isSystemInDarkTheme()

    DebtPlanTheme(darkTheme = dark) {
        Surface(modifier = Modifier.fillMaxSize()) {
            AppNavHost(navController)
        }
    }
}
