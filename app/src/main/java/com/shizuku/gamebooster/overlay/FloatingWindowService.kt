package com.shizuku.gamebooster.overlay

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.shizuku.gamebooster.shizuku.ShizukuShell
import kotlin.concurrent.thread

class FloatingWindowService : Service() {

    private lateinit var windowManager: WindowManager
    private var floatingView: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isExpanded = false

    private lateinit var tvStats: TextView
    private lateinit var expandedPanel: LinearLayout

    private val updateStatsRunnable = object : Runnable {
        override fun run() {
            updateRamInfo()
            handler.postDelayed(this, 2000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createFloatingView()
        handler.post(updateStatsRunnable)
    }

    private fun startForegroundNotification() {
        val channelId = "floating_booster_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Floating Game Booster",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
            val notification = Notification.Builder(this, channelId)
                .setContentTitle("Game Booster Overlay Aktif")
                .setContentText("Ketuk floating bubble untuk kontrol cepat.")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build()
            startForeground(101, notification)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createFloatingView() {
        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 200
        }

        // Container Utama
        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#E612121A"))
                cornerRadius = 32f
                setStroke(2, Color.parseColor("#00E5FF"))
            }
            background = bg
            setPadding(24, 16, 24, 16)
        }

        // Baris Header (Selalu Terlihat / Bubble)
        val headerText = TextView(this).apply {
            text = "â¡ RAM: --%"
            setTextColor(Color.parseColor("#00E5FF"))
            textSize = 13f
            tvStats = this
        }
        rootLayout.addView(headerText)

        // Panel Expandable (Kontrol Cepat)
        expandedPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, 16, 0, 0)
        }

        val btn120Hz = createActionButton("Lock 120Hz") {
            thread {
                ShizukuShell.setRefreshRate(120)
                handler.post { Toast.makeText(this, "Refresh rate 120Hz diterapkan", Toast.LENGTH_SHORT).show() }
            }
        }
        val btnNoAnim = createActionButton("Matikan Animasi") {
            thread {
                ShizukuShell.disableAnimations()
                handler.post { Toast.makeText(this, "Animasi sistem dimatikan", Toast.LENGTH_SHORT).show() }
            }
        }
        val btnResetRes = createActionButton("Reset Resolusi") {
            thread {
                ShizukuShell.resetResolution()
                handler.post { Toast.makeText(this, "Resolusi dikembalikan default", Toast.LENGTH_SHORT).show() }
            }
        }
        val btnClose = createActionButton("Tutup Overlay", "#FF5252") {
            stopSelf()
        }

        expandedPanel.addView(btn120Hz)
        expandedPanel.addView(btnNoAnim)
        expandedPanel.addView(btnResetRes)
        expandedPanel.addView(btnClose)
        rootLayout.addView(expandedPanel)

        // Handle Drag & Click
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isClick = false

        rootLayout.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isClick = true
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                        isClick = false
                        params.x = initialX + dx
                        params.y = initialY + dy
                        windowManager.updateViewLayout(rootLayout, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (isClick) {
                        isExpanded = !isExpanded
                        expandedPanel.visibility = if (isExpanded) View.VISIBLE else View.GONE
                        windowManager.updateViewLayout(rootLayout, params)
                    }
                    true
                }
                else -> false
            }
        }

        floatingView = rootLayout
        windowManager.addView(floatingView, params)
    }

    private fun createActionButton(label: String, textColor: String = "#FFFFFF", onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.parseColor(textColor))
            textSize = 11f
            setBackgroundColor(Color.parseColor("#2A2A3B"))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 6, 0, 6)
            }
            layoutParams = lp
            setPadding(16, 8, 16, 8)
            setOnClickListener { onClick() }
        }
    }

    private fun updateRamInfo() {
        val actManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager.getMemoryInfo(memInfo)
        val totalMem = memInfo.totalMem
        val availMem = memInfo.availMem
        val usedPercent = (((totalMem - availMem).toDouble() / totalMem.toDouble()) * 100).toInt()
        tvStats.text = "â¡ RAM: $usedPercent%"
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(updateStatsRunnable)
        floatingView?.let { windowManager.removeView(it) }
    }
}
