package com.debt.plan.ibrh.foreign.name

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.debt.plan.ibrh.foreign.name.ui.add.AddDebtScreen
import com.debt.plan.ibrh.foreign.name.ui.detail.DebtDetailScreen
import com.debt.plan.ibrh.foreign.name.ui.detail.DebtDetailLoadingScreen
import com.debt.plan.ibrh.foreign.name.ui.detail.DebtNotFoundScreen
import com.debt.plan.ibrh.foreign.name.ui.edit.EditDebtScreen
import com.debt.plan.ibrh.foreign.name.ui.home.HomeScreen
import com.debt.plan.ibrh.foreign.name.ui.home.HomeViewModel
import com.debt.plan.ibrh.foreign.name.ui.home.messageRes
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
            val uiState = homeViewModel.uiState.collectAsStateWithLifecycle()

            HomeScreen(
                uiState = uiState.value,
                onAddDebtClick = { navController.navigateSingleTop("addDebt") },
                onDeleteDebtClick = { debt -> homeViewModel.removeDebt(debt.id) },
                onDebtClick = { debt ->
                    navController.navigateSingleTop("debt/${debt.id}")
                },
                onEditDebtClick = { debt ->
                    navController.navigateSingleTop("editDebt/${debt.id}")
                },
                onAddPaymentClick = { debt, amount ->
                    homeViewModel.addPayment(debt.id, amount)
                },
                onRetryClick = homeViewModel::retry
            )
        }

        composable("debt/{debtId}") { backStackEntry ->
            val debtId = backStackEntry.arguments?.getString("debtId").orEmpty()
            val uiState = homeViewModel.uiState.collectAsStateWithLifecycle()
            val debt = remember(uiState.value.debts, debtId) {
                uiState.value.debts.firstOrNull { it.id == debtId }
            }
            val paymentHistoryState = remember(debtId) {
                homeViewModel.observePaymentHistory(debtId)
            }.collectAsStateWithLifecycle(initialValue = com.debt.plan.ibrh.foreign.name.ui.home.PaymentHistoryUiState())

            when {
                debt != null -> {
                    DebtDetailScreen(
                        debt = debt,
                        paymentHistoryState = paymentHistoryState.value,
                        isProcessing = uiState.value.isProcessing,
                        isAddingPayment = uiState.value.addingPaymentDebtId == debt.id,
                        onBackClick = { navController.popBackStack() },
                        onEditClick = { navController.navigateSingleTop("editDebt/${debt.id}") },
                        onDeleteClick = {
                            homeViewModel.removeDebt(debt.id)
                            navController.popBackStack()
                        },
                        onAddPaymentClick = { amount -> homeViewModel.addPayment(debt.id, amount) }
                    )
                }
                uiState.value.isLoading -> {
                    DebtDetailLoadingScreen(onBackClick = { navController.popBackStack() })
                }
                else -> {
                    DebtNotFoundScreen(onBackClick = { navController.popBackStack() })
                }
            }
        }

        composable("addDebt") {
            val uiState = homeViewModel.uiState.collectAsStateWithLifecycle()
            AddDebtScreen(
                isSaving = uiState.value.isSavingDebt,
                errorMessage = uiState.value.error?.let { stringResource(it.messageRes) },
                onBackClick = { navController.popBackStack() },
                onDebtSaved = { title, totalAmount, monthlyAmount, paymentDayOfMonth, reminderEnabled, note ->
                    homeViewModel.addDebt(
                        title = title,
                        totalAmount = totalAmount,
                        monthlyAmount = monthlyAmount,
                        paymentDayOfMonth = paymentDayOfMonth,
                        reminderEnabled = reminderEnabled,
                        note = note,
                        onComplete = { isSuccessful ->
                            if (isSuccessful) navController.popBackStack()
                        }
                    )
                }
            )
        }

        composable("editDebt/{debtId}") { backStackEntry ->
            val debtId = backStackEntry.arguments?.getString("debtId").orEmpty()

            val debtState = homeViewModel.getDebtById(debtId).collectAsStateWithLifecycle(initialValue = null)

            val debt = debtState.value
            if (debt != null) {
                val uiState = homeViewModel.uiState.collectAsStateWithLifecycle()
                EditDebtScreen(
                    debt = debt,
                    isSaving = uiState.value.isSavingDebt,
                    errorMessage = uiState.value.error?.let { stringResource(it.messageRes) },
                    onBackClick = { navController.popBackStack() },
                    onDebtUpdated = { updated ->
                        homeViewModel.updateDebt(updated) { isSuccessful ->
                            if (isSuccessful) navController.popBackStack()
                        }
                    }
                )
            }
        }


    }
}

private fun NavHostController.navigateSingleTop(route: String) {
    navigate(route) {
        launchSingleTop = true
    }
}
