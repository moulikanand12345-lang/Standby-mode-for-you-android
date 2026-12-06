package com.standby.clock

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.*
import android.widget.*

class MainActivity : Activity() {
    // Tap the clock to cycle themes. First one is Midnight Amber.
    private val colors = intArrayOf(0xFFFFB000.toInt(), 0xFF7FDBFF.toInt(), 0xFF7CFFB2.toInt(), 0xFFFF7A9C.toInt())
    private var ci = 0
    private lateinit var clock: TextClock
    private lateinit var date: TextClock
    private lateinit var clockPage: LinearLayout
    private lateinit var mediaPage: LinearLayout
    private val buttons = mutableListOf<TextView>()
    private lateinit var gd: GestureDetector

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }

        val font = Typeface.create("sans-serif-light", Typeface.NORMAL) // swap for Nunito via res/font later
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val full = FrameLayout.LayoutParams(-1, -1)

        clock = TextClock(this).apply {
            format12Hour = "h:mm"; format24Hour = "HH:mm"
            textSize = 150f; typeface = font; gravity = Gravity.CENTER
        }
        date = TextClock(this).apply {
            format12Hour = "EEEE, d MMMM"; format24Hour = "EEEE, d MMMM"
            textSize = 22f; typeface = font; gravity = Gravity.CENTER
        }
        clockPage = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            addView(clock); addView(date)
        }

        mediaPage = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            visibility = View.GONE
        }
        listOf("⏮" to KeyEvent.KEYCODE_MEDIA_PREVIOUS, "⏯" to KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "⏭" to KeyEvent.KEYCODE_MEDIA_NEXT)
            .forEach { (label, code) ->
                val t = TextView(this).apply {
                    text = label; textSize = 64f; setPadding(60, 20, 60, 20)
                    setOnClickListener { key(code) }
                }
                buttons.add(t); mediaPage.addView(t)
            }

        root.addView(clockPage, full); root.addView(mediaPage, full)
        setContentView(root)
        applyColor()

        gd = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (vx < -800) showMedia(true) else if (vx > 800) showMedia(false)
                return true
            }
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (clockPage.visibility == View.VISIBLE) { ci = (ci + 1) % colors.size; applyColor() }
                return true
            }
        })
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        gd.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }

    private fun showMedia(show: Boolean) {
        mediaPage.visibility = if (show) View.VISIBLE else View.GONE
        clockPage.visibility = if (show) View.GONE else View.VISIBLE
    }

    private fun applyColor() {
        val c = colors[ci]
        clock.setTextColor(c)
        date.setTextColor((c and 0x00FFFFFF) or 0x99000000.toInt())
        buttons.forEach { it.setTextColor(c) }
    }

    private fun key(code: Int) {
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }
}
