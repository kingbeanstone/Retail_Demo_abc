package com.example.storefront

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.orders.IOrderService

class MainActivity : Activity() {

    private val tag = "Storefront"

    private var orderService: IOrderService? = null
    private lateinit var statusView: TextView
    private lateinit var actionButton: Button

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            orderService = IOrderService.Stub.asInterface(service)
            statusView.text = "Connected"
            actionButton.isEnabled = true
            Log.d(tag, "connected to order service")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            orderService = null
            actionButton.isEnabled = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setPadding(48, 48, 48, 48)
        }
        statusView = TextView(this).apply { text = "Connecting..." }
        actionButton = Button(this).apply {
            text = "Submit"
            isEnabled = false
            setOnClickListener { onSubmit() }
        }
        root.addView(statusView)
        root.addView(actionButton)
        setContentView(root)

        bindOrderService()
    }

    private fun bindOrderService() {
        val intent = Intent("com.example.orders.BIND").setPackage("com.example.orders")
        bindService(intent, connection, Context.BIND_AUTO_CREATE)
    }

    private fun onSubmit() {
        val service = orderService ?: return
        statusView.text = "Working..."
        Log.d(tag, "submitOrder begin")
        val result = service.submitOrder("order-" + System.currentTimeMillis())
        Log.d(tag, "submitOrder end: $result")
        statusView.text = "Result: $result"
    }

    override fun onDestroy() {
        super.onDestroy()
        unbindService(connection)
    }
}
