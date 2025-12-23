package com.example.debt_plan_ibrh.ui.home

import androidx.lifecycle.ViewModel
import com.example.debt_plan_ibrh.model.Debt
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

class HomeViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val _debts = MutableStateFlow<List<Debt>>(emptyList())
    val debts: StateFlow<List<Debt>> = _debts.asStateFlow()

    private val _selectedDebt = MutableStateFlow<Debt?>(null)
    val selectedDebt: StateFlow<Debt?> = _selectedDebt.asStateFlow()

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
        }
    }

    private fun listenDebts(userId: String) {
        firestore.collection("users")
            .document(userId)
            .collection("debts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    return@addSnapshotListener
                }

                val list = snapshot?.documents?.map { doc ->
                    Debt(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        totalAmount = doc.getDouble("totalAmount") ?: 0.0,
                        monthlyAmount = doc.getDouble("monthlyAmount"),
                        note = doc.getString("note"),
                        paidAmount = doc.getDouble("paidAmount") ?: 0.0,
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )

                } ?: emptyList()

                _debts.value = list
            }
    }

    fun addDebt(
        title: String,
        totalAmount: Double,
        monthlyAmount: Double?,
        note: String?
    ) {
        val uid = auth.currentUser?.uid ?: return

        val data = hashMapOf(
            "title" to title,
            "totalAmount" to totalAmount,
            "monthlyAmount" to monthlyAmount,
            "note" to note,
            "paidAmount" to 0.0,
            "createdAt" to System.currentTimeMillis()
        )

        firestore.collection("users")
            .document(uid)
            .collection("debts")
            .add(data)
    }

    fun removeDebt(debtId: String) {
        val uid = auth.currentUser?.uid ?: return

        firestore.collection("users")
            .document(uid)
            .collection("debts")
            .document(debtId)
            .delete()
    }

    fun selectDebt(debt: Debt) {
        _selectedDebt.value = debt
    }

    fun getDebtById(debtId: String) = flow<Debt?> {
        val uid = auth.currentUser?.uid ?: run { emit(null); return@flow }

        val doc = firestore.collection("users")
            .document(uid)
            .collection("debts")
            .document(debtId)
            .get()
            .await()

        emit(
            if (doc.exists()) {
                Debt(
                    id = doc.id,
                    title = doc.getString("title") ?: "",
                    totalAmount = doc.getDouble("totalAmount") ?: 0.0,
                    monthlyAmount = doc.getDouble("monthlyAmount"),
                    note = doc.getString("note"),
                    paidAmount = doc.getDouble("paidAmount") ?: 0.0,
                    createdAt = doc.getLong("createdAt") ?: 0L
                )

            } else null
        )
    }

    fun updateDebt(debt: Debt) {
        val uid = auth.currentUser?.uid ?: return

        val data = hashMapOf(
            "title" to debt.title,
            "totalAmount" to debt.totalAmount,
            "monthlyAmount" to (debt.monthlyAmount ?: 0.0),
            "note" to (debt.note ?: "")
        )

        firestore.collection("users")
            .document(uid)
            .collection("debts")
            .document(debt.id)
            .update(data as Map<String, Any>)
    }

    fun addPayment(debtId: String, amount: Double) {
        val uid = auth.currentUser?.uid ?: return
        if (amount <= 0) return

        val ref = firestore.collection("users")
            .document(uid)
            .collection("debts")
            .document(debtId)

        firestore.runTransaction { tx ->
            val snap = tx.get(ref)
            val currentPaid = snap.getDouble("paidAmount") ?: 0.0
            val newPaid = currentPaid + amount
            tx.update(ref, "paidAmount", newPaid)
        }
    }

}
