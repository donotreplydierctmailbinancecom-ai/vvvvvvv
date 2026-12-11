package com.shahriyar.kiosk

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var passwordInput: EditText
    private lateinit var unlockButton: Button
    private var toneGenerator: ToneGenerator? = null
    private val correctPassword = "1234" // টেস্ট পাসওয়ার্ড

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // ১. স্ক্রিন সবসময় জাগিয়ে রাখা
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        
        // ২. স্ক্রিনের ব্রাইটনেস সর্বোচ্চ (100%) করা
        window.attributes = window.attributes.apply {
            screenBrightness = 1.0f
        }

        // ৩. স্ট্যাটাস বার এবং নেভিগেশন বার হাইড করা (Full Screen)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        // ৪. প্রথমে লক স্ক্রিন দেখানো
        showLockScreen()
    }

    private fun showLockScreen() {
        setContentView(R.layout.activity_main)
        
        passwordInput = findViewById(R.id.passwordInput)
        unlockButton = findViewById(R.id.unlockButton)

        // ৫. সর্বোচ্চ ভলিউম সেট করা
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
            0
        )

        // ৬. আনলক বাটনে ক্লিক করলে
        unlockButton.setOnClickListener {
            val enteredPassword = passwordInput.text.toString()
            
            if (enteredPassword == correctPassword) {
                // সঠিক পাসওয়ার্ড: বিপ বন্ধ করে আনলক স্ক্রিন দেখাও
                stopBeep()
                showUnlockedScreen()
            } else {
                // ভুল পাসওয়ার্ড: বিপ বাজাও এবং ইনপুট খালি করো
                playErrorBeep()
                Toast.makeText(this, "Wrong Password!", Toast.LENGTH_SHORT).show()
                passwordInput.setText("")
            }
        }
    }

    private fun showUnlockedScreen() {
        setContentView(R.layout.activity_unlocked)
        // এখানে ভবিষ্যতে মূল অ্যাপের কাজ যোগ হবে
    }

    private fun playErrorBeep() {
        try {
            // ToneGenerator ব্যবহার করে উচ্চ ভলিউমে বিপ সাউন্ড
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            }
            // TONE_CDMA_ALERT_CALL_GUARD একটি জোরে ও বিরক্তিকর শব্দ করে
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1500)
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

    override fun onPause() {
        super.onPause()
        // অ্যাপ মিনিমাইজ হওয়া বন্ধ করতে (ভবিষ্যতে Device Owner দিয়ে কঠোর হবে)
    }

    override fun onBackPressed() {
        // ব্যাক বাটন ব্লক করা
    }
}
