package com.shahriyar.kiosk

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import android.os.Bundle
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
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var passwordDisplay: TextView
    private lateinit var mainLayout: LinearLayout
    private lateinit var fakeGreenLine: View
    
    private var enteredPassword = StringBuilder()
    private val correctPassword = "1234"
    
    private var isAlarmPlaying = false
    private var sirenThread: Thread? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // ফুল স্ক্রিন এবং ব্রাইটনেস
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

        // পারমিশন চেক এবং চাওয়া
        checkAndRequestPermissions()

        setupKeypad()
        
        // অ্যানিমেশন এবং অ্যালার্ম শুরু
        startScreenBlink()
        startFakeGreenLine()
        startSirenAndVibration()
    }

    private fun checkAndRequestPermissions() {
        // ওভারলে পারমিশন না থাকলে সেটিংসে পাঠাবে
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "অনুমতি দিন (Overlay Permission)", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
        
        // ভাইব্রেশন পারমিশন (Android 13+ এ আলাদা করে চাইতে হয় না, তবে কোডে রাখা ভালো)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // এখানে আমরা ভাইব্রেশনের জন্য সরাসরি পারমিশন চাইবো না কারণ এটি নরমাল পারমিশন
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
                stopSirenAndVibration()
                stopAnimations()
                showUnlockedScreen()
            } else {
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
    // ১. স্ক্রিন ব্লিংক (লাল/সাদা)
    // ==========================================
    private fun startScreenBlink() {
        val colorAnimator = ValueAnimator.ofArgb(0xFFFFFFFF.toInt(), 0xFFFF0000.toInt())
        colorAnimator.duration = 300
        colorAnimator.repeatCount = ValueAnimator.INFINITE
        colorAnimator.repeatMode = ValueAnimator.REVERSE
        
        colorAnimator.addUpdateListener { animation ->
            mainLayout.setBackgroundColor(animation.animatedValue as Int)
        }
        colorAnimator.start()
    }

    // ==========================================
    // ২. ফেক গ্রিন লাইন (হ্যাকিং অ্যানিমেশন)
    // ==========================================
    private fun startFakeGreenLine() {
        val animator = ObjectAnimator.ofFloat(fakeGreenLine, "translationY", -100f, 2000f)
        animator.duration = 1500
        animator.repeatCount = ObjectAnimator.INFINITE
        animator.start()
    }

    // ==========================================
    // ৩. সাইরেন এবং ভাইব্রেশন
    // ==========================================
    private fun startSirenAndVibration() {
        if (isAlarmPlaying) return
        isAlarmPlaying = true

        // ভাইব্রেশন
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val pattern = longArrayOf(0, 500, 500)
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 500, 500), 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // সাইরেন সাউন্ড
        sirenThread = Thread {
            try {
                val sampleRate = 44100
                val durationInSeconds = 1
                val numSamples = sampleRate * durationInSeconds
                val sample = DoubleArray(numSamples)

                for (i in 0 until numSamples) {
                    val time = i.toDouble() / sampleRate
                    val freq = 300.0 + (600.0 * Math.sin(2.0 * Math.PI * 4.0 * time))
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

                audioTrack.setStereoVolume(1.0f, 1.0f)
                audioTrack.play()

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

    private fun stopSirenAndVibration() {
        isAlarmPlaying = false
        sirenThread?.interrupt()
        sirenThread = null
        vibrator?.cancel()
    }

    private fun stopAnimations() {
        // এখানে অ্যানিমেশন বন্ধ করার জন্য কোড
        mainLayout.setBackgroundColor(0xFFFFFFFF.toInt())
        fakeGreenLine.visibility = View.GONE
    }

    private fun showUnlockedScreen() {
        setContentView(R.layout.activity_unlocked)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isAlarmPlaying) {
            val intent = intent
            startActivity(intent)
        }
    }

    override fun onBackPressed() {
        // কিছুই হবে না
    }

    override fun onDestroy() {
        super.onDestroy()
        stopSirenAndVibration()
    }
}
