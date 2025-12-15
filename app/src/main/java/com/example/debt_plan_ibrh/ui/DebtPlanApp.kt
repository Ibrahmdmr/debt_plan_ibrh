package com.example.debt_plan_ibrh.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import com.example.debt_plan_ibrh.AppNavHost

@Composable
fun DebtPlanApp() {
    MaterialTheme {
        AppNavHost(rememberNavController())
    }
}
