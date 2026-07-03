package com.tvbox.app

import android.app.Activity
import android.os.Bundle
import androidx.media3.common.util.UnstableApi

@UnstableApi
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)
    }
}