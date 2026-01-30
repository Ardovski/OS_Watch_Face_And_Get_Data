package com.ardovski.watchface

import android.os.Bundle
import android.widget.TextView
import androidx.activity.ComponentActivity

class WatchFaceConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val textView = TextView(this)
        textView.text = "Configuration\n(Coming Soon)"
        textView.textSize = 20f
        textView.setTextColor(android.graphics.Color.WHITE)
        textView.gravity = android.view.Gravity.CENTER
        
        setContentView(textView)
    }
}
