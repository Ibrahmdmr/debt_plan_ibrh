package com.example.debt_plan_ibrh

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.debt_plan_ibrh.ui.DebtPlanApp  // DİKKAT: ui paketi

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            DebtPlanApp()
        }
    }
}
