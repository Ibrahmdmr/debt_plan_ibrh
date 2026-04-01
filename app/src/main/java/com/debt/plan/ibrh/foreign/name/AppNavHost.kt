package com.debt.plan.ibrh.foreign.name

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.debt.plan.ibrh.foreign.name.ui.add.AddDebtScreen
import com.debt.plan.ibrh.foreign.name.ui.edit.EditDebtScreen
import com.debt.plan.ibrh.foreign.name.ui.home.HomeScreen
import com.debt.plan.ibrh.foreign.name.ui.home.HomeViewModel
import com.debt.plan.ibrh.foreign.name.ui.splash.SplashScreen

@Composable
fun AppNavHost(navController: NavHostController) {
    val homeViewModel: HomeViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = "splash"
    ) {
        composable("splash") {
            SplashScreen(
                onSplashFinished = {
                    navController.navigate("home") {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }

        composable("home") {
            val debtsState = homeViewModel.debts.collectAsState()

            HomeScreen(
                debts = debtsState.value,
                onAddDebtClick = { navController.navigate("addDebt") },
                onDeleteDebtClick = { debt -> homeViewModel.removeDebt(debt.id) },
                onDebtClick = { debt ->
                    navController.navigate("editDebt/${debt.id}")
                },
                onAddPaymentClick = { debt, amount ->
                    homeViewModel.addPayment(debt.id, amount)
                }
            )
        }

        composable("addDebt") {
            AddDebtScreen(
                onBackClick = { navController.popBackStack() },
                onDebtSaved = { title, totalAmount, monthlyAmount, note ->
                    homeViewModel.addDebt(
                        title = title,
                        totalAmount = totalAmount,
                        monthlyAmount = monthlyAmount,
                        note = note
                    )
                    navController.popBackStack()
                }
            )
        }

        composable("editDebt/{debtId}") { backStackEntry ->
            val debtId = backStackEntry.arguments?.getString("debtId").orEmpty()

            val debtState = homeViewModel.getDebtById(debtId).collectAsState(initial = null)

            val debt = debtState.value
            if (debt != null) {
                EditDebtScreen(
                    debt = debt,
                    onBackClick = { navController.popBackStack() },
                    onDebtUpdated = { updated ->
                        homeViewModel.updateDebt(updated)
                        navController.popBackStack()
                    }
                )
            }
        }


    }
}
