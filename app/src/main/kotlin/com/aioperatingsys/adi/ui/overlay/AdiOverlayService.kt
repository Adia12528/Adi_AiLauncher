package com.aioperatingsys.adi.ui.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Floating overlay pill rendered above third-party apps during active agent tasks.
 * Shows live step progress and provides a one-tap Stop button.
 */
class AdiOverlayService : Service() {

  private lateinit var windowManager: WindowManager
  private var pillView: LinearLayout? = null
  private var statusLabel: TextView? = null
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var collectJob: Job? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(WindowManager::class.java)
    attachPill()
    collectJob = serviceScope.launch {
      OverlayController.statusText.collect { text ->
        statusLabel?.text = text
      }
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    collectJob?.cancel()
    serviceScope.cancel()
    pillView?.let { runCatching { windowManager.removeView(it) } }
    pillView = null
  }

  private fun attachPill() {
    if (!Settings.canDrawOverlays(this)) return

    val container = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      val padH = dp(14)
      val padV = dp(8)
      setPadding(padH, padV, padH, padV)
      background = GradientDrawable().apply {
        setColor(Color.parseColor("#E6161B26"))
        cornerRadius = dp(24).toFloat()
        setStroke(dp(1), Color.parseColor("#4D7C9EFF"))
      }
      elevation = dp(8).toFloat()
    }

    val label = TextView(this).apply {
      text = OverlayController.statusText.value
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      maxLines = 1
      ellipsize = TextUtils.TruncateAt.END
      maxWidth = dp(210)
    }

    val stopBtn = TextView(this).apply {
      text = "Stop"
      setTextColor(Color.parseColor("#FF8A80"))
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
      setPadding(dp(12), dp(2), dp(2), dp(2))
      setOnClickListener {
        OverlayController.onStopClicked?.invoke()
        stopSelf()
      }
    }

    container.addView(label)
    container.addView(stopBtn)

    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
      y = dp(48)
    }

    runCatching {
      var initialX = 0
      var initialY = 0
      var initialTouchX = 0f
      var initialTouchY = 0f
      container.setOnTouchListener { _, event ->
        when (event.action) {
          MotionEvent.ACTION_DOWN -> {
            initialX = params.x
            initialY = params.y
            initialTouchX = event.rawX
            initialTouchY = event.rawY
            true
          }
          MotionEvent.ACTION_MOVE -> {
            params.x = initialX + (event.rawX - initialTouchX).toInt()
            params.y = initialY + (event.rawY - initialTouchY).toInt()
            runCatching { windowManager.updateViewLayout(container, params) }
            true
          }
          else -> false
        }
      }
      windowManager.addView(container, params)
      pillView = container
      statusLabel = label
    }
  }

  private fun dp(value: Int): Int {
    return TypedValue.applyDimension(
      TypedValue.COMPLEX_UNIT_DIP,
      value.toFloat(),
      resources.displayMetrics,
    ).toInt()
  }

  companion object {
    fun show(context: Context, status: String) {
      OverlayController.update(status)
      if (!Settings.canDrawOverlays(context)) return
      runCatching {
        context.startService(Intent(context, AdiOverlayService::class.java))
      }
    }

    fun hide(context: Context) {
      runCatching {
        context.stopService(Intent(context, AdiOverlayService::class.java))
      }
    }
  }
}

object OverlayController {
  private val _statusText = MutableStateFlow("Adi: Working...")
  val statusText = _statusText.asStateFlow()

  @Volatile
  var onStopClicked: (() -> Unit)? = null

  fun update(text: String) {
    _statusText.value = text
  }
}
