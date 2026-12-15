package com.reshade.lite.android

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.Toast

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private lateinit var shaderView: ShaderOverlayView
    private lateinit var floatingBtn: Button
    private var currentPreset = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE

        shaderView = ShaderOverlayView(this)
        val filterParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        windowManager.addView(shaderView, filterParams)

        floatingBtn = Button(this).apply {
            text = "RS: HDR"
            textSize = 11f
            setBackgroundColor(Color.argb(170, 20, 20, 20))
            setTextColor(Color.CYAN)
            setOnClickListener {
                currentPreset = (currentPreset + 1) % 4
                shaderView.setPreset(currentPreset)
                val names = listOf("RS: HDR", "RS: WARM", "RS: NIGHT", "RS: OFF")
                text = names[currentPreset]
                Toast.makeText(this@OverlayService, "Preset: ${names[currentPreset]}", Toast.LENGTH_SHORT).show()
            }
        }

        val btnParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 120
        }
        windowManager.addView(floatingBtn, btnParams)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::shaderView.isInitialized) windowManager.removeView(shaderView)
        if (::floatingBtn.isInitialized) windowManager.removeView(floatingBtn)
    }

    class ShaderOverlayView(context: Context) : View(context) {
        private var preset = 0
        private val paint = Paint()

        fun setPreset(p: Int) {
            preset = p
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0 || h <= 0 || preset == 3) return

            val radius = Math.max(w, h) * 0.72f
            val edgeAlpha = when (preset) {
                0 -> 85
                1 -> 95
                2 -> 140
                else -> 0
            }
            val radial = RadialGradient(
                w / 2f, h / 2f, radius,
                intArrayOf(Color.TRANSPARENT, Color.argb(edgeAlpha, 0, 0, 0)),
                floatArrayOf(0.55f, 1.0f),
                Shader.TileMode.CLAMP
            )
            paint.shader = radial
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null

            when (preset) {
                0 -> canvas.drawColor(Color.argb(14, 0, 180, 255))
                1 -> canvas.drawColor(Color.argb(24, 255, 165, 40))
                2 -> canvas.drawColor(Color.argb(45, 10, 15, 35))
            }
        }
    }
}
