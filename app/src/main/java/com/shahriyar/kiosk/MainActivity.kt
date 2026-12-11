package com.shahriyar.kiosk

import android.os.Bundle
import android.view.WindowManager
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // ১. স্ক্রিন সবসময় জাগিয়ে রাখা (Sleep হবে না)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        
        // ২. স্ক্রিনের ব্রাইটনেস সর্বোচ্চ (100%) করে দেওয়া
        window.attributes = window.attributes.apply {
            screenBrightness = 1.0f
        }

        // ৩. স্ট্যাটাস বার এবং নেভিগেশন বার (Immersive Mode) হাইড করা
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        // টেক্সট ভিউ তৈরি (পরে এটার জায়গায় পাসওয়ার্ড স্ক্রিন আসবে)
        val textView = TextView(this).apply {
            text = "Kiosk App চালু হয়েছে।\nপরবর্তী ধাপে পাসওয়ার্ড স্ক্রিন যোগ হবে।"
            textSize = 20f
            setPadding(48, 48, 48, 48)
        }
        setContentView(textView)
    }

    // ৪. অ্যাপ থেকে বের হওয়া বা ব্যাকগ্রাউন্ডে পাঠানো বন্ধ করা
    override fun onPause() {
        super.onPause()
        // অ্যাপ মিনিমাইজ হওয়া বন্ধ করতে
    }

    override fun onBackPressed() {
        // ব্যাক বাটন চাপলে কিছুই হবে না (Kiosk মোড)
    }
}
