package com.example.ledger

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log

class LedgerService : Service() {

    private val tag = "Ledger"

    private val binder = object : ILedgerService.Stub() {
        override fun appendEntry(payload: String): Int {
            Log.d(tag, "appendEntry begin")
            val result = LedgerStore.append(payload)
            Log.d(tag, "appendEntry end: $result")
            return result
        }
    }

    override fun onCreate() {
        super.onCreate()
        LedgerStore.startMaintenance()
    }

    override fun onBind(intent: Intent?): IBinder = binder
}
