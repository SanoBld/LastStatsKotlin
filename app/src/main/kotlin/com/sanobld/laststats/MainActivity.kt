package com.sanobld.laststats

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AndroidPlatform.activity = this
        setContent { App() }
    }

    override fun onDestroy() {
        if (AndroidPlatform.activity === this) AndroidPlatform.activity = null
        super.onDestroy()
    }
}
