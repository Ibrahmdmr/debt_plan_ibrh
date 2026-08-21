package com.debt.plan.ibrh.foreign.name.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.debt.plan.ibrh.foreign.name.model.Debt
import com.debt.plan.ibrh.foreign.name.model.Payment
import com.debt.plan.ibrh.foreign.name.model.applyPaymentOrNull
import com.debt.plan.ibrh.foreign.name.model.progress
import com.debt.plan.ibrh.foreign.name.model.sanitized
import com.debt.plan.ibrh.foreign.name.model.sortedNewestFirst
import com.debt.plan.ibrh.foreign.name.model.toMoneyAmount
import com.debt.plan.ibrh.foreign.name.reminder.PaymentReminderScheduler
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.Timestamp
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

data class HomeUiState(
    val isLoading: Boolean = true,
    val isSavingDebt: Boolean = false,
    val deletingDebtId: String? = null,
    val addingPaymentDebtId: String? = null,
    val debts: List<Debt> = emptyList(),
    val error: HomeError? = null
) {
    val isProcessing: Boolean
        get() = isSavingDebt || deletingDebtId != null || addingPaymentDebtId != null
}

enum class HomeError {
    Auth,
    LoadDebts,
    SaveDebt,
    DeleteDebt,
    UpdateDebt,
    SavePayment,
    InvalidDebtTotal,
    InvalidPayment
}

data class PaymentHistoryUiState(
    val isLoading: Boolean = true,
    val payments: List<Payment> = emptyList(),
    val hasError: Boolean = false
)

class HomeViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private var debtsListener: ListenerRegistration? = null

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        ensureAnonymousUser()
    }

    private fun ensureAnonymousUser() {
        val current = auth.currentUser
        if (current != null) {
            listenDebts(current.uid)
        } else {
            auth.signInAnonymously()
                .addOnSuccessListener { result ->
                    val uid = result.user?.uid ?: return@addOnSuccessListener
                    listenDebts(uid)
                }
                .addOnFailureListener {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = HomeError.Auth
                    )
                }
        }
    }

    private fun listenDebts(userId: String) {
        debtsListener?.remove()
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)

        debtsListener = firestore.collection("users")
            .document(userId)
            .collection("debts")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = HomeError.LoadDebts
                    )
                    return@addSnapshotListener
                }

                val list = snapshot?.documents
                    ?.sortedWith(
                        compareByDescending<DocumentSnapshot> { it.getCreatedAtMillis() ?: Long.MIN_VALUE }
                            .thenByDescending { it.id }
                    )
                    ?.mapNotNull { it.toDebtOrNull() }
                    ?.distinctBy { it.id }
                    .orEmpty()

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    debts = list,
                    error = null
                )
            }
    }

    fun retry() {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            listenDebts(uid)
        } else {
            ensureAnonymousUser()
        }
    }

    fun addDebt(
        title: String,
        totalAmount: Double,
        monthlyAmount: Double?,
        paymentDayOfMonth: Int?,
        reminderEnabled: Boolean,
        note: String?,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val uid = auth.currentUser?.uid ?: return
        if (_uiState.value.isProcessing) return

        _uiState.value = _uiState.value.copy(isSavingDebt = true, error = null)

        val data = hashMapOf(
            "title" to title,
            "totalAmount" to totalAmount.toMoneyAmount(),
            "monthlyAmount" to monthlyAmount,
            "paymentDayOfMonth" to paymentDayOfMonth,
            "reminderEnabled" to (reminderEnabled && paymentDayOfMonth != null),
            "note" to note,
            "paidAmount" to 0.0,
            "createdAt" to System.currentTimeMillis()
        )

        firestore.collection("users")
            .document(uid)
            .collection("debts")
            .add(data)
            .addOnCompleteListener { task ->
                if (task.isSuccessful && reminderEnabled && paymentDayOfMonth != null) {
                    PaymentReminderScheduler.sync(
                        getApplication<Application>(),
                        Debt(
                            id = task.result.id,
                            title = title,
                            totalAmount = totalAmount,
                            monthlyAmount = monthlyAmount,
                            paymentDayOfMonth = paymentDayOfMonth,
                            reminderEnabled = true,
                            note = note
                        )
                    )
                }
                _uiState.value = _uiState.value.copy(
                    isSavingDebt = false,
                    error = if (task.isSuccessful) null else HomeError.SaveDebt
                )
                onComplete(task.isSuccessful)
            }
    }

    fun removeDebt(debtId: String) {
        val uid = auth.currentUser?.uid ?: return
        if (_uiState.value.isProcessing) return

        _uiState.value = _uiState.value.copy(deletingDebtId = debtId, error = null)

        val debtRef = firestore.collection("users")
            .document(uid)
            .collection("debts")
            .document(debtId)
        debtRef.collection("payments")
            .get()
            .addOnSuccessListener { payments ->
                val batch = firestore.batch()
                payments.documents.forEach { batch.delete(it.reference) }
                batch.delete(debtRef)
                batch.commit().addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        PaymentReminderScheduler.cancel(getApplication<Application>(), debtId)
                    }
                    _uiState.value = _uiState.value.copy(
                        deletingDebtId = null,
                        error = if (task.isSuccessful) null else HomeError.DeleteDebt
                    )
                }
            }
            .addOnFailureListener {
                _uiState.value = _uiState.value.copy(
                    deletingDebtId = null,
                    error = HomeError.DeleteDebt
                )
            }
    }

    fun getDebtById(debtId: String) = flow<Debt?> {
        val uid = auth.currentUser?.uid ?: run { emit(null); return@flow }

        val doc = runCatching {
            firestore.collection("users")
                .document(uid)
                .collection("debts")
                .document(debtId)
                .get()
                .await()
        }.getOrNull()

        emit(doc?.takeIf { it.exists() }?.toDebtOrNull())
    }

    fun observePaymentHistory(debtId: String) = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null || debtId.isBlank()) {
            trySend(PaymentHistoryUiState(isLoading = false, hasError = true))
            close()
            return@callbackFlow
        }

        trySend(PaymentHistoryUiState(isLoading = true))
        val registration = firestore.collection("users")
            .document(uid)
            .collection("debts")
            .document(debtId)
            .collection("payments")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(PaymentHistoryUiState(isLoading = false, hasError = true))
                    return@addSnapshotListener
                }

                val payments = snapshot?.documents
                    ?.mapNotNull { it.toPaymentOrNull() }
                    ?.sortedNewestFirst()
                    .orEmpty()

                trySend(
                    PaymentHistoryUiState(
                        isLoading = false,
                        payments = payments,
                        hasError = false
                    )
                )
            }

        awaitClose { registration.remove() }
    }

    fun updateDebt(
        debt: Debt,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val uid = auth.currentUser?.uid ?: return
        if (_uiState.value.isProcessing) return
        if (debt.totalAmount.toMoneyAmount() < debt.paidAmount.coerceAtLeast(0.0).toMoneyAmount()) {
            _uiState.value = _uiState.value.copy(error = HomeError.InvalidDebtTotal)
            return
        }

        val safeDebt = debt.sanitized()
        _uiState.value = _uiState.value.copy(isSavingDebt = true, error = null)

        val data = mapOf(
            "title" to safeDebt.title,
            "totalAmount" to safeDebt.totalAmount,
            "monthlyAmount" to (safeDebt.monthlyAmount ?: 0.0),
            "paymentDayOfMonth" to safeDebt.paymentDayOfMonth,
            "reminderEnabled" to safeDebt.reminderEnabled,
            "note" to (safeDebt.note ?: ""),
            "paidAmount" to safeDebt.paidAmount
        )

        firestore.collection("users")
            .document(uid)
            .collection("debts")
            .document(debt.id)
            .update(data)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    PaymentReminderScheduler.sync(getApplication<Application>(), safeDebt)
                }
                _uiState.value = _uiState.value.copy(
                    isSavingDebt = false,
                    error = if (task.isSuccessful) null else HomeError.UpdateDebt
                )
                onComplete(task.isSuccessful)
            }
    }

    fun addPayment(debtId: String, amount: Double) {
        val uid = auth.currentUser?.uid ?: return
        val payment = amount.toMoneyAmount()
        val currentState = _uiState.value
        val currentDebt = currentState.debts.firstOrNull { it.id == debtId }
        val currentRemaining = currentDebt?.progress()?.remaining

        if (currentState.isProcessing) return
        if (payment <= 0.0 || (currentRemaining != null && payment > currentRemaining)) {
            _uiState.value = currentState.copy(error = HomeError.InvalidPayment)
            return
        }

        _uiState.value = _uiState.value.copy(addingPaymentDebtId = debtId, error = null)

        val ref = firestore.collection("users")
            .document(uid)
            .collection("debts")
            .document(debtId)

        firestore.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) return@runTransaction PaymentTransactionResult.Invalid

            val debt = snap.toDebtOrNull() ?: return@runTransaction PaymentTransactionResult.Invalid
            val result = debt.applyPaymentOrNull(payment)
                ?: return@runTransaction PaymentTransactionResult.Invalid
            val paymentRef = ref.collection("payments").document()

            tx.update(ref, "paidAmount", result.newPaidAmount)
            tx.set(
                paymentRef,
                mapOf(
                    "amount" to payment,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            if (result.closesDebt) PaymentTransactionResult.AppliedClosed else PaymentTransactionResult.Applied
        }.addOnCompleteListener { task ->
            val error = when {
                !task.isSuccessful -> HomeError.SavePayment
                task.result == PaymentTransactionResult.Invalid -> HomeError.InvalidPayment
                else -> null
            }
            _uiState.value = _uiState.value.copy(
                addingPaymentDebtId = null,
                error = error
            )
            if (task.isSuccessful && task.result == PaymentTransactionResult.AppliedClosed) {
                PaymentReminderScheduler.cancel(getApplication<Application>(), debtId)
            }
        }
    }

    override fun onCleared() {
        debtsListener?.remove()
        debtsListener = null
        super.onCleared()
    }

    private fun DocumentSnapshot.toDebtOrNull(): Debt? {
        val totalAmount = getNumberAsDouble("totalAmount") ?: return null
        return Debt(
            id = id,
            title = (get("title") as? String).orEmpty().ifBlank { "Borç" },
            totalAmount = totalAmount,
            monthlyAmount = getNumberAsDouble("monthlyAmount") ?: getNumberAsDouble("monthlyPayment"),
            paymentDayOfMonth = getNumberAsInt("paymentDayOfMonth"),
            reminderEnabled = getBoolean("reminderEnabled") == true,
            note = get("note") as? String,
            paidAmount = getNumberAsDouble("paidAmount") ?: 0.0,
        ).sanitized().takeIf { it.totalAmount > 0.0 }
    }

    private fun DocumentSnapshot.toPaymentOrNull(): Payment? {
        val amount = getNumberAsDouble("amount")?.toMoneyAmount() ?: return null
        if (amount <= 0.0) return null
        return Payment(
            id = id,
            amount = amount,
            createdAt = getTimestamp("createdAt")
        )
    }

    private fun DocumentSnapshot.getNumberAsDouble(field: String): Double? {
        val value = get(field) as? Number ?: return null
        return value.toDouble().takeIf { it.isFinite() }
    }

    private fun DocumentSnapshot.getNumberAsInt(field: String): Int? {
        val value = get(field) as? Number ?: return null
        return value.toInt()
    }

    private fun DocumentSnapshot.getCreatedAtMillis(): Long? {
        return when (val value = get("createdAt")) {
            is Number -> value.toLong()
            is Timestamp -> value.toDate().time
            else -> null
        }
    }

    private enum class PaymentTransactionResult {
        Applied,
        AppliedClosed,
        Invalid
    }
}
