package com.shahriyar.kiosk

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.KeyEvent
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
    
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var isAlarmPlaying = false
    private var isUnlocked = false
    private var isPermissionGranted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // ১. স্ক্রিন সবসময় জাগিয়ে রাখা
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply { screenBrightness = 1.0f }
        
        // ২. ফুল স্ক্রিন Immersive Sticky মোড (UI কখনো আসবে না)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        
        // ৩. অ্যাপটি ফোরগ্রাউন্ডে থাকলে স্ক্রিন অফ হলেও সাউন্ড বন্ধ হবে না
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)

        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

        if (hasRequiredPermissions()) {
            startKioskMode()
        } else {
            showPermissionScreen()
        }
    }

    // ==========================================
    // পারমিশন সেটআপ (ওভারলে ও Write Settings)
    // ==========================================
    private fun hasRequiredPermissions(): Boolean {
        val overlay = Settings.canDrawOverlays(this)
        val writeSettings = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.System.canWrite(this) else true
        return overlay && writeSettings
    }

    private fun showPermissionScreen() {
        isPermissionGranted = false
        setContentView(R.layout.activity_permission)
        val btnGrant = findViewById<Button>(R.id.btnGrantPermission)
        
        btnGrant.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                startActivityForResult(intent, 101)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.System.canWrite(this)) {
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                intent.data = Uri.parse("package:$packageName")
                startActivityForResult(intent, 102)
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 101 || requestCode == 102) {
            if (hasRequiredPermissions()) {
                isPermissionGranted = true
                startKioskMode()
            } else {
                showPermissionScreen()
            }
        }
    }

    // ==========================================
    // কিওস্ক মোড (পারমিশন পাওয়ার পর)
    // ==========================================
    private fun startKioskMode() {
        setContentView(R.layout.activity_main)

        passwordDisplay = findViewById(R.id.passwordDisplay)
        mainLayout = findViewById(R.id.mainLayout)
        fakeGreenLine = findViewById(R.id.fakeGreenLine)

        setupKeypad()
        startScreenBlink()
        startFakeGreenLine()

        isAlarmPlaying = true
        startVibration()
        playUserAudio()
        lockVolumeButtons()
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
                isUnlocked = true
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
    // অডিও এবং ভাইব্রেশন (লুপে)
    // ==========================================
    private fun playUserAudio() {
        try {
            val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
            audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                0
            )

            val mediaId = resources.getIdentifier("siren", "raw", packageName)
            if (mediaId == 0) {
                Toast.makeText(this, "Audio file not found! Check res/raw/siren.mp3", Toast.LENGTH_LONG).show()
                return
            }

            mediaPlayer = MediaPlayer.create(this, mediaId)
            mediaPlayer?.isLooping = true
            mediaPlayer?.setVolume(1.0f, 1.0f)
            mediaPlayer?.start()

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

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
        try {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) { e.printStackTrace() }
        vibrator?.cancel()
    }

    // ==========================================
    // অ্যানিমেশন (ব্লিংক ও গ্রিন লাইন)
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

    private fun startFakeGreenLine() {
        val animator = ObjectAnimator.ofFloat(fakeGreenLine, "translationY", -50f, 2500f)
        animator.duration = 1200
        animator.repeatCount = ObjectAnimator.INFINITE
        animator.start()
    }

    private fun showUnlockedScreen() {
        setContentView(R.layout.activity_unlocked)
    }

    // ==========================================
    // ভলিউম বাটন ব্লক
    // ==========================================
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || 
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || 
            keyCode == KeyEvent.KEYCODE_VOLUME_MUTE) {
            return true // ভলিউম বাটন ইগনোর করবে
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun lockVolumeButtons() {
        // ভলিউম বাটন প্রেস করলে ভলিউম পরিবর্তন হবে না, কোডটি উপরে onKeyDown এ হ্যান্ডেল করা হয়েছে
    }

    // ==========================================
    // হোম/রিসেন্ট ব্লক এবং স্ক্রিন অন রাখা
    // ==========================================
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (isPermissionGranted && !hasFocus && !isUnlocked) {
            // হোম বা রিসেন্ট চাপলে আবার ফিরে আসবে
            val intent = Intent(this, MainActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }
    }

    override fun onPause() {
        super.onPause()
        if (isPermissionGranted && !isUnlocked && isAlarmPlaying) {
            // অ্যাপ পজ হলেও আবার ফিরিয়ে আনবে (স্ক্রিন অফ হলে এটি ট্রিগার হবে না)
            if (!isScreenOff()) {
                val intent = Intent(this, MainActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                startActivity(intent)
            }
        }
    }

    private fun isScreenOff(): Boolean {
        val powerManager = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        return !powerManager.isInteractive
    }

    override fun onBackPressed() {
        // ফিজিক্যাল ব্যাক বাটন ব্লকড
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAllAlarms()
    }
}
