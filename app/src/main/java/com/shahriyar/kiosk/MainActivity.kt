package com.shahriyar.kiosk

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var passwordDisplay: TextView
    private var enteredPassword = StringBuilder()
    private val correctPassword = "1234" // টেস্ট পাসওয়ার্ড

    // সাইরেন এবং ভাইব্রেশনের ভেরিয়েবল
    private var isAlarmPlaying = false
    private var sirenThread: Thread? = null
    private var vibrator: Vibrator? = null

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
        
        // ভাইব্রেটর সার্ভিস চালু করা
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

        setupKeypad()
        startSirenAndVibration() // অ্যাপ ওপেন হওয়ার সাথে সাথে শুরু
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
                // সঠিক পাসওয়ার্ড: সাইরেন ও ভাইব্রেশন বন্ধ করে আনলক স্ক্রিনে যাও
                stopSirenAndVibration()
                Toast.makeText(this, "Unlocked!", Toast.LENGTH_SHORT).show()
                showUnlockedScreen()
            } else {
                // ভুল পাসওয়ার্ড: সাইরেন তো এমনিতেই বাজছে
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
    // ১. ভয়ংকর সাইরেন ও ভাইব্রেশন চালু করার ফাংশন
    // ==========================================
    private fun startSirenAndVibration() {
        if (isAlarmPlaying) return
        isAlarmPlaying = true

        // --- ভাইব্রেশন চালু ---
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val pattern = longArrayOf(0, 500, 500) // ০.৫ সেকেন্ড ভাইব, ০.৫ সেকেন্ড পজ
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0)) // 0 মানে রিপিট
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 500, 500), 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // --- সাইরেন সাউন্ড চালু (কোড থেকে সাউন্ড জেনারেট) ---
        sirenThread = Thread {
            try {
                val sampleRate = 44100
                val durationInSeconds = 2
                val numSamples = sampleRate * durationInSeconds
                val sample = DoubleArray(numSamples)

                // পাগল করা সাইরেন ফ্রিকোয়েন্সি তৈরি (300Hz থেকে 900Hz)
                for (i in 0 until numSamples) {
                    val time = i.toDouble() / sampleRate
                    // ফ্রিকোয়েন্সি পরিবর্তন
                    val freq = 300.0 + (600.0 * Math.sin(2.0 * Math.PI * 2.0 * time))
                    // সাইন ওয়েভ তৈরি
                    sample[i] = Math.sin(2.0 * Math.PI * freq * time)
                }

                val generatedSnd = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    generatedSnd[i] = (sample[i] * Short.MAX_VALUE).toInt().toShort()
                }

                val audioTrack = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .setBufferSizeInBytes(numSamples * 2)
                        .build()
                } else {
                    @Suppress("DEPRECATION")
                    AudioTrack(
                        AudioManager.STREAM_ALARM,
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        numSamples * 2,
                        AudioTrack.MODE_STREAM
                    )
                }

                // ভলিউম সর্বোচ্চ সেট করা
                audioTrack.setStereoVolume(1.0f, 1.0f)

                audioTrack.play()

                // যতক্ষণ না অ্যাপ বন্ধ হচ্ছে বা আনলক হচ্ছে, ততক্ষণ লুপ হবে
                while (isAlarmPlaying) {
                    audioTrack.write(generatedSnd, 0, generatedSnd.size)
                }

                audioTrack.stop()
                audioTrack.release()

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        sirenThread?.start()
    }

    // ==========================================
    // ২. সাইরেন ও ভাইব্রেশন বন্ধ করার ফাংশন
    // ==========================================
    private fun stopSirenAndVibration() {
        isAlarmPlaying = false
        sirenThread?.interrupt()
        sirenThread = null
        vibrator?.cancel()
    }

    private fun showUnlockedScreen() {
        setContentView(R.layout.activity_unlocked)
    }

    // ==========================================
    // ৩. হোম বা রিসেন্ট বাটন চেপে বের হওয়ার চেষ্টা করলে
    // ==========================================
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // ইউজার হোম বা রিসেন্ট বাটনে চাপ দিলে সাথে সাথে আবার অ্যাপটি ওপেন হবে
        if (isAlarmPlaying) {
            val intent = intent
            startActivity(intent)
        }
    }

    // ফিজিক্যাল ব্যাক বাটন ব্লক করা (নেভিগেশন বার না থাকলেও কাজ করবে)
    override fun onBackPressed() {
        // কিছুই হবে না
    }

    override fun onDestroy() {
        super.onDestroy()
        stopSirenAndVibration()
    }
}
