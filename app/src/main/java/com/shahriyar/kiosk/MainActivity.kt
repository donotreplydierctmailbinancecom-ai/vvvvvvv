package com.shahriyar.kiosk

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
    private var toneGenerator: ToneGenerator? = null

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
        
        setupKeypad()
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
                // সঠিক পাসওয়ার্ড: আনলক স্ক্রিনে যাও
                stopBeep()
                showUnlockedScreen()
            } else {
                // ভুল পাসওয়ার্ড: বিপ সাউন্ড বাজাও এবং ইনপুট খালি করো
                playErrorBeep()
                Toast.makeText(this, "Wrong Password!", Toast.LENGTH_SHORT).show()
                enteredPassword.clear()
                updateDisplay()
            }
        }
    }

    private fun updateDisplay() {
        // পাসওয়ার্ডের পরিবর্তে স্টার (*) দেখানো, অথবা আপনি ডট দেখাতে পারেন
        passwordDisplay.text = enteredPassword.toString().replace(Regex("."), "* ")
    }

    private fun playErrorBeep() {
        try {
            val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
            audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                0
            )

            toneGenerator?.stopTone()
            toneGenerator?.release()
            
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            // একটি খাটো বিপ সাউন্ড (৫০০ মিলিসেকেন্ড)
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 500)

            // ৫০০ মিলিসেকেন্ড পর সাউন্ড বন্ধ করার জন্য
            Handler(Looper.getMainLooper()).postDelayed({
                stopBeep()
            }, 500)

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopBeep() {
        try {
            toneGenerator?.stopTone()
            toneGenerator?.release()
            toneGenerator = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun showUnlockedScreen() {
        setContentView(R.layout.activity_unlocked)
        // এখানে ভবিষ্যতে মূল অ্যাপের কাজ যোগ হবে
    }

    override fun onPause() {
        super.onPause()
        stopBeep() // অ্যাপ মিনিমাইজ হলে বিপ বন্ধ হবে
    }

    override fun onBackPressed() {
        // ব্যাক বাটন ব্লক করা
    }
}
