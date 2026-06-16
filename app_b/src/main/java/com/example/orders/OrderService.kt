package com.example.orders

import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import com.example.ledger.ILedgerService
import java.util.concurrent.CountDownLatch

class OrderService : Service() {

    private val tag = "Orders"

    private var ledgerService: ILedgerService? = null
    private val ledgerReady = CountDownLatch(1)

    private val ledgerConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            ledgerService = ILedgerService.Stub.asInterface(service)
            ledgerReady.countDown()
            Log.d(tag, "connected to ledger service")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            ledgerService = null
        }
    }

    private val binder = object : IOrderService.Stub() {
        override fun submitOrder(payload: String): Int {
            Log.d(tag, "submitOrder begin")
            ledgerReady.await()
            val ledger = ledgerService ?: return -1
            val result = ledger.appendEntry(payload)
            Log.d(tag, "submitOrder end: $result")
            return result
        }
    }

    override fun onCreate() {
        super.onCreate()
        val intent = Intent("com.example.ledger.BIND").setPackage("com.example.ledger")
        bindService(intent, ledgerConnection, Context.BIND_AUTO_CREATE)
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        super.onDestroy()
        unbindService(ledgerConnection)
    }
}
