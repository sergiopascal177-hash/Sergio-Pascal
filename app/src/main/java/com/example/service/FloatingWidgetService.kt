package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BotManager
import com.example.data.BotState
import com.example.data.LogLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class FloatingWidgetService : Service() {

    companion object {
        const val CHANNEL_ID = "commanda_bot_floating_channel"
        const val NOTIFICATION_ID = 1001

        var isRunning = false
            private set

        fun start(context: Context) {
            if (Settings.canDrawOverlays(context)) {
                val intent = Intent(context, FloatingWidgetService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FloatingWidgetService::class.java)
            context.stopService(intent)
        }
    }

    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main)
    private var stateJob: Job? = null

    // UI element references
    private lateinit var statusIndicator: View
    private lateinit var statusText: TextView
    private lateinit var actionCountText: TextView
    private lateinit var btnStartResume: TextView
    private lateinit var btnPause: TextView
    private lateinit var btnStop: TextView
    private lateinit var btnToggleExpand: TextView
    private lateinit var controlsRow: LinearLayout

    private var isExpanded = true

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        startInForeground()

        if (Settings.canDrawOverlays(this)) {
            initFloatingWidget()
            observeState()
            BotManager.addLog("Floating widget active on screen", LogLevel.INFO)
        } else {
            stopSelf()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        stateJob?.cancel()
        serviceScope.cancel()

        floatingView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        floatingView = null
        BotManager.addLog("Floating widget dismissed", LogLevel.INFO)
    }

    private fun startInForeground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "COMMANDA BOT Floating Controls",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active overlay widget controller for COMMANDA BOT"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("COMMANDA BOT")
            .setContentText("Floating control widget active")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun initFloatingWidget() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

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
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 30
            y = 200
        }

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val bgDrawable = GradientDrawable().apply {
                setColor(Color.parseColor("#E612101F")) // Dark translucent slate
                cornerRadius = dpToPx(16f)
                setStroke(dpToPx(1.5f).toInt(), Color.parseColor("#7A54D8")) // Cyber glow border
            }
            background = bgDrawable
            val p = dpToPx(8f).toInt()
            setPadding(p, p, p, p)
            elevation = dpToPx(10f)
        }

        // Header Row: Mascot icon, title, status indicator, action badge, minimize button
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val mascotIcon = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dpToPx(26f).toInt(), dpToPx(26f).toInt())
            setImageResource(R.drawable.commanda_mascot)
            val p = dpToPx(2f).toInt()
            setPadding(p, p, p, p)
        }
        headerRow.addView(mascotIcon)

        // Status indicator dot
        statusIndicator = View(this).apply {
            val dotSize = dpToPx(8f).toInt()
            layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                marginStart = dpToPx(6f).toInt()
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#FF3366")) // stopped default
            }
        }
        headerRow.addView(statusIndicator)

        statusText = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dpToPx(4f).toInt()
            }
            text = "STOPPED"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            paint.isFakeBoldText = true
        }
        headerRow.addView(statusText)

        actionCountText = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dpToPx(8f).toInt()
            }
            text = "0 acts"
            setTextColor(Color.parseColor("#00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        }
        headerRow.addView(actionCountText)

        // Expand/collapse button
        btnToggleExpand = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dpToPx(10f).toInt()
            }
            text = "▼"
            setTextColor(Color.parseColor("#A5A2C0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            val p = dpToPx(4f).toInt()
            setPadding(p, p, p, p)
            setOnClickListener {
                isExpanded = !isExpanded
                controlsRow.visibility = if (isExpanded) View.VISIBLE else View.GONE
                text = if (isExpanded) "▲" else "▼"
            }
        }
        headerRow.addView(btnToggleExpand)

        rootLayout.addView(headerRow)

        // Controls Row: Start/Resume, Pause, Stop, Dismiss
        controlsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val rowTopMargin = dpToPx(6f).toInt()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                this.topMargin = rowTopMargin
            }
        }

        btnStartResume = createControlButton("▶ START", "#00E676") {
            if (BotManager.botState.value == BotState.PAUSED) {
                BotManager.resumeBot(this)
            } else {
                BotManager.startBot(this)
            }
        }
        controlsRow.addView(btnStartResume)

        btnPause = createControlButton("⏸ PAUSE", "#FFB300") {
            BotManager.pauseBot(this)
        }
        controlsRow.addView(btnPause)

        btnStop = createControlButton("⏹ STOP", "#FF3366") {
            BotManager.stopBot(this)
        }
        controlsRow.addView(btnStop)

        val btnClose = createControlButton("✖", "#6E6B8E") {
            stopSelf()
        }
        controlsRow.addView(btnClose)

        rootLayout.addView(controlsRow)

        // Drag & Move Touch Listener
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isMoving = false

        rootLayout.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isMoving = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                        isMoving = true
                    }
                    params.x = initialX + dx
                    params.y = initialY + dy
                    try {
                        windowManager?.updateViewLayout(rootLayout, params)
                    } catch (_: Exception) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isMoving) {
                        // Tapped on root layout outside buttons -> toggle expand
                        isExpanded = !isExpanded
                        controlsRow.visibility = if (isExpanded) View.VISIBLE else View.GONE
                        btnToggleExpand.text = if (isExpanded) "▲" else "▼"
                    }
                    true
                }
                else -> false
            }
        }

        floatingView = rootLayout
        windowManager?.addView(floatingView, params)
    }

    private fun createControlButton(
        label: String,
        strokeHex: String,
        onClick: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            setTextColor(Color.WHITE)
            paint.isFakeBoldText = true

            val btnBg = GradientDrawable().apply {
                setColor(Color.parseColor("#292445"))
                cornerRadius = dpToPx(8f)
                setStroke(dpToPx(1f).toInt(), Color.parseColor(strokeHex))
            }
            background = btnBg

            val hPad = dpToPx(8f).toInt()
            val vPad = dpToPx(5f).toInt()
            setPadding(hPad, vPad, hPad, vPad)

            val m = dpToPx(3f).toInt()
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(m, 0, m, 0)
            }
            layoutParams = lp

            setOnClickListener {
                onClick()
            }
        }
    }

    private fun observeState() {
        stateJob = serviceScope.launch {
            launch {
                BotManager.botState.collect { state ->
                    updateUiState(state)
                }
            }
            launch {
                BotManager.totalActions.collect { actions ->
                    actionCountText.text = "$actions acts"
                }
            }
        }
    }

    private fun updateUiState(state: BotState) {
        val (colorHex, label) = when (state) {
            BotState.RUNNING -> Pair("#00E676", "RUNNING")
            BotState.PAUSED -> Pair("#FFB300", "PAUSED")
            BotState.STOPPED -> Pair("#FF3366", "STOPPED")
        }

        statusText.text = label
        statusText.setTextColor(Color.parseColor(colorHex))

        val dotBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(colorHex))
        }
        statusIndicator.background = dotBg

        when (state) {
            BotState.RUNNING -> {
                btnStartResume.visibility = View.GONE
                btnPause.visibility = View.VISIBLE
                btnStop.visibility = View.VISIBLE
            }
            BotState.PAUSED -> {
                btnStartResume.text = "▶ RESUME"
                btnStartResume.visibility = View.VISIBLE
                btnPause.visibility = View.GONE
                btnStop.visibility = View.VISIBLE
            }
            BotState.STOPPED -> {
                btnStartResume.text = "▶ START"
                btnStartResume.visibility = View.VISIBLE
                btnPause.visibility = View.GONE
                btnStop.visibility = View.GONE
            }
        }
    }

    private fun dpToPx(dp: Float): Float {
        return dp * resources.displayMetrics.density
    }
}
