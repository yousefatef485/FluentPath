package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log

private const val TAG = "AppCheckInit"

object AppCheckConfig {
    fun configureAppCheck(context: Context, intent: Intent? = null) {
        Log.d(TAG, "AppCheck providers bypassed for sideloaded release builds.")
    }
}

fun configureAppCheck(context: Context, intent: Intent? = null) {
    AppCheckConfig.configureAppCheck(context, intent)
}
