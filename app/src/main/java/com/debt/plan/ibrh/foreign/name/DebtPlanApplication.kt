package com.debt.plan.ibrh.foreign.name

import android.app.Application
import com.debt.plan.ibrh.foreign.name.reminder.ensurePaymentReminderChannel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class DebtPlanApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        val settings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
            .build()

        FirebaseFirestore.getInstance().firestoreSettings = settings
        ensurePaymentReminderChannel()
    }
}
