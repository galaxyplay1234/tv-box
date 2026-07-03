package com.tvbox.app

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val text = TextView(this)
        text.text = "TV Box\n\nCarregando..."
        text.textSize = 22f
        text.gravity = android.view.Gravity.CENTER

        setContentView(text)
    }
}