package com.example.ledger

import android.util.Log
import java.util.concurrent.CountDownLatch

object LedgerStore {

    private val tag = "Ledger"

    private val gate = Any()
    private val entries = ArrayList<String>()

    private val acquired = CountDownLatch(1)
    private val release = CountDownLatch(1)

    @Volatile
    private var started = false

    @Synchronized
    fun startMaintenance() {
        if (started) return
        started = true
        Thread({
            synchronized(gate) {
                acquired.countDown()
                release.await()
            }
        }, "ledger-indexer").start()
        acquired.await()
        Log.d(tag, "maintenance started")
    }

    fun append(payload: String): Int {
        synchronized(gate) {
            entries.add(payload)
            return entries.size
        }
    }
}
