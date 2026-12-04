package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log

object AppCheckConfig {
    fun configureAppCheck(context: Context, intent: Intent? = null) {
        Log.d("AppCheckInit", "AppCheck bypassed")
    }
}

fun configureAppCheck(context: Context, intent: Intent? = null) {
    AppCheckConfig.configureAppCheck(context, intent)
}
