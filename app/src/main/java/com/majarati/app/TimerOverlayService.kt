package com.majarati.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView

class TimerOverlayService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var remaining = 0
    private var wm: WindowManager? = null
    private var bubble: TextView? = null

    private val ticker = object : Runnable {
        override fun run() {
            if (remaining > 0) {
                remaining--
                render()
                handler.postDelayed(this, 1000)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel("mj_timer", "مؤقت مجرتي", NotificationManager.IMPORTANCE_LOW)
        )
        val notif = Notification.Builder(this, "mj_timer")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("مجرتي - المؤقت شغال")
            .setOngoing(true)
            .build()
        startForeground(1, notif)
        createBubble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val secs = intent?.getIntExtra("secs", -1) ?: -1
        if (secs >= 0) remaining = secs
        render()
        handler.removeCallbacks(ticker)
        handler.postDelayed(ticker, 1000)
        return START_NOT_STICKY
    }

    private fun render() {
        val t = remaining.coerceAtLeast(0)
        bubble?.text = String.format("⏱ %02d:%02d", t / 60, t % 60)
    }

    private fun createBubble() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val tv = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setPadding(36, 18, 36, 18)
            background = GradientDrawable().apply {
                cornerRadius = 60f
                setColor(0xE026796E.toInt())
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 40
        params.y = 300

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        tv.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x; startY = params.y
                    touchX = e.rawX; touchY = e.rawY
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (e.rawX - touchX).toInt()
                    params.y = startY + (e.rawY - touchY).toInt()
                    wm?.updateViewLayout(tv, params)
                }
            }
            true
        }
        wm?.addView(tv, params)
        bubble = tv
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        bubble?.let { try { wm?.removeView(it) } catch (_: Exception) {} }
        bubble = null
        super.onDestroy()
    }
}
