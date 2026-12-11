package com.shahriyar.kiosk

import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var passwordDisplay: TextView
    private var enteredPassword = StringBuilder()
    private val correctPassword = "1234" // টেস্ট পাসওয়ার্ড
    
    // অ্যালার্ম সাউন্ডের জন্য MediaPlayer
    private var alarmPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // ১. স্ক্রিন সবসময় জাগিয়ে রাখা
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        
        // ২. স্ক্রিনের ব্রাইটনেস সর্বোচ্চ (100%)
        window.attributes = window.attributes.apply {
            screenBrightness = 1.0f
        }

        // ৩. স্ট্যাটাস বার এবং নেভিগেশন বার হাইড করা (Full Screen)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContentView(R.layout.activity_main)

        passwordDisplay = findViewById(R.id.passwordDisplay)
        
        // ৪. সর্বোচ্চ ভলিউম সেট করা
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
            0
        )

        setupKeypad()
        startAlarmLoop() // অ্যাপ ওপেন হওয়ার সাথে সাথে সাইরেন বাজানো শুরু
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
                // সঠিক পাসওয়ার্ড: অ্যালার্ম বন্ধ করে আনলক স্ক্রিনে যাও
                stopAlarm()
                Toast.makeText(this, "Unlocked!", Toast.LENGTH_SHORT).show()
                showUnlockedScreen()
            } else {
                // ভুল পাসওয়ার্ড: শুধু টোস্ট দেখাও, অ্যালার্ম তো এমনিতেই বাজছে
                Toast.makeText(this, "Wrong Password!", Toast.LENGTH_SHORT).show()
                enteredPassword.clear()
                updateDisplay()
            }
        }
    }

    private fun updateDisplay() {
        passwordDisplay.text = enteredPassword.toString().replace(Regex("."), "* ")
    }

    // ==========================================
    // একটানা বিপ সাউন্ড (সাইরেন) বাজানোর ফাংশন
    // ==========================================
    private fun startAlarmLoop() {
        try {
            if (alarmPlayer == null) {
                // MediaPlayer তৈরি করা এবং একটি টোন প্লে করা
                alarmPlayer = MediaPlayer().apply {
                    setAudioStreamType(AudioManager.STREAM_MUSIC)
                    // এখানে একটি সিস্টেমের ডিফল্ট টোন ব্যবহার করা হচ্ছে
                    val toneUri = android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI
                    setDataSource(this@MainActivity, toneUri)
                    isLooping = true // বারবার বাজবে
                    setVolume(1.0f, 1.0f) // সর্বোচ্চ ভলিউম
                    prepare()
                    start()
                }
            } else {
                alarmPlayer?.start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // যদি কোনো কারণে অ্যালার্ম সাউন্ড না পাওয়া যায়, তবে টোন বাজাবে
            fallbackTone()
        }
    }

    private fun fallbackTone() {
        try {
            // বিকল্প উপায়: যদি সিস্টেম অ্যালার্ম না থাকে, এটি ব্যবহার হবে
            val toneGen = android.media.ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            toneGen.startTone(android.media.ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 60000)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ==========================================
    // সাইরেন বন্ধ করার ফাংশন
    // ==========================================
    private fun stopAlarm() {
        try {
            alarmPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
            alarmPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showUnlockedScreen() {
        setContentView(R.layout.activity_unlocked)
    }

    override fun onPause() {
        super.onPause()
        stopAlarm() // অ্যাপ মিনিমাইজ বা ব্যাকগ্রাউন্ডে গেলে সাউন্ড বন্ধ হবে
    }
    
    override fun onDestroy() {
        super.onDestroy()
        stopAlarm()
    }

    override fun onBackPressed() {
        // ব্যাক বাটন ব্লক করা
    }
}
