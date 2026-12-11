package com.shahriyar.kiosk

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var passwordDisplay: TextView
    private lateinit var mainLayout: LinearLayout
    private lateinit var fakeGreenLine: View
    
    private var enteredPassword = StringBuilder()
    private val correctPassword = "1234"
    
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isAlarmPlaying = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply { screenBrightness = 1.0f }
        
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContentView(R.layout.activity_main)

        passwordDisplay = findViewById(R.id.passwordDisplay)
        mainLayout = findViewById(R.id.mainLayout)
        fakeGreenLine = findViewById(R.id.fakeGreenLine)
        
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

        checkPermissions()
        setupKeypad()
        
        startScreenBlink()
        startFakeGreenLine()
        
        isAlarmPlaying = true
        startVibration()
        playSystemSound()
    }

    private fun checkPermissions() {
        // ওভারলে পারমিশন
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Please allow overlay permission!", Toast.LENGTH_LONG).show()
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivity(intent)
        }
    }

    private fun setupKeypad() {
        val buttons = listOf(
            R.id.btn1 to "1", R.id.btn2 to "2", R.id.btn3 to "3",
            R.id.btn4 to "4", R.id.btn5 to "5", R.id.btn6 to "6",
            R.id.btn7 to "7", R.id.btn8 to "8", R.id.btn9 to "9",
            R.id.btn0 to "0"
        )

        for ((id, digit) in buttons) {
            findViewById<Button>(id).setOnClickListener {
                if (enteredPassword.length < 8) {
                    enteredPassword.append(digit)
                    updateDisplay()
                }
            }
        }

        findViewById<Button>(R.id.btnClear).setOnClickListener {
            enteredPassword.clear()
            updateDisplay()
        }

        findViewById<Button>(R.id.btnUnlock).setOnClickListener {
            if (enteredPassword.toString() == correctPassword) {
                stopAllAlarms()
                showUnlockedScreen()
            } else {
                Toast.makeText(this, "ACCESS DENIED", Toast.LENGTH_SHORT).show()
                enteredPassword.clear()
                updateDisplay()
            }
        }
    }

    private fun updateDisplay() {
        passwordDisplay.text = enteredPassword.toString().replace(Regex("."), "* ")
    }

    // ==========================================
    // ১. সিস্টেম সাউন্ড প্লে করা (RingtoneManager)
    // ==========================================
    private fun playSystemSound() {
        try {
            // অ্যালার্ম সাউন্ড সেট করা
            val alarmUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            ringtone = RingtoneManager.getRingtone(applicationContext, alarmUri)
            
            // সাউন্ডের স্ট্রিম সেট করা (যাতে ভলিউম কন্ট্রোল অ্যালার্মের সাথে সিঙ্ক থাকে)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone?.audioAttributes = android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                ringtone?.streamType = AudioManager.STREAM_ALARM
            }

            // ভলিউম সর্বোচ্চ সেট করা
            val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
            audioManager.setStreamVolume(
                AudioManager.STREAM_ALARM,
                audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM),
                0
            )

            // লুপ চালু করা (API 28+ এ Ringtone-এ সরাসরি loop করা যায় না, তাই আমরা Handler দিয়ে বারবার বাজাবো)
            ringtone?.play()
            
            // সাউন্ড বারবার বাজানোর জন্য রিকার্সিভ কল
            handler.postDelayed(object : Runnable {
                override fun run() {
                    if (isAlarmPlaying) {
                        if (ringtone?.isPlaying == false) {
                            ringtone?.play()
                        }
                        handler.postDelayed(this, 1000) // প্রতি ১ সেকেন্ড পর চেক করবে
                    }
                }
            }, 1000)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "System sound error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // ==========================================
    // ২. ভাইব্রেশন
    // ==========================================
    private fun startVibration() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val pattern = longArrayOf(0, 1000, 1000)
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 1000, 1000), 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopAllAlarms() {
        isAlarmPlaying = false
        
        // রিংটোন বন্ধ
        try {
            ringtone?.stop()
            ringtone = null
        } catch (e: Exception) { e.printStackTrace() }

        // ভাইব্রেশন বন্ধ
        vibrator?.cancel()
        
        handler.removeCallbacksAndMessages(null)
    }

    // ==========================================
    // ৩. স্ক্রিন ব্লিংক (লাল ও কালো)
    // ==========================================
    private fun startScreenBlink() {
        val colorAnimator = ValueAnimator.ofArgb(0xFF000000.toInt(), 0xFFCC0000.toInt())
        colorAnimator.duration = 800
        colorAnimator.repeatCount = ValueAnimator.INFINITE
        colorAnimator.repeatMode = ValueAnimator.REVERSE
        
        colorAnimator.addUpdateListener { animation ->
            mainLayout.setBackgroundColor(animation.animatedValue as Int)
        }
        colorAnimator.start()
    }

    // ==========================================
    // ৪. গ্রিন স্ক্যানিং লাইন
    // ==========================================
    private fun startFakeGreenLine() {
        val animator = ObjectAnimator.ofFloat(fakeGreenLine, "translationY", -50f, 2500f)
        animator.duration = 1200
        animator.repeatCount = ObjectAnimator.INFINITE
        animator.start()
    }

    private fun showUnlockedScreen() {
        setContentView(R.layout.activity_unlocked)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isAlarmPlaying) {
            // হোম বা রিসেন্ট চাপলে আবার নিজে থেকে ওপেন হবে
            val intent = intent
            startActivity(intent)
        }
    }

    override fun onBackPressed() {
        // ফিজিক্যাল ব্যাক বাটন ব্লকড
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAllAlarms()
    }
}
