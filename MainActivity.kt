package com.shahriyar.kiosk

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val textView = TextView(this).apply {
            text = "Kiosk App চালু হয়েছে।\nপরবর্তী ধাপে পাসওয়ার্ড স্ক্রিন যোগ হবে।"
            textSize = 20f
            setPadding(48, 48, 48, 48)
        }
        setContentView(textView)
    }
}
