package com.example.util

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val CRASH_TAG = "GlobalErrorHandler"

object GlobalErrorHandler {
    private val _lastRecoverableError = MutableStateFlow<String?>(null)
    val lastRecoverableError: StateFlow<String?> = _lastRecoverableError.asStateFlow()

    val coroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable is CancellationException) return@CoroutineExceptionHandler
        Log.e(CRASH_TAG, "Caught coroutine error safely: ${throwable.message}", throwable)
        _lastRecoverableError.value = throwable.localizedMessage ?: "Unexpected background error"
    }

    fun reportError(throwable: Throwable, contextLabel: String = "") {
        if (throwable is CancellationException) return
        Log.e(CRASH_TAG, "Error [$contextLabel]: ${throwable.message}", throwable)
        _lastRecoverableError.value = throwable.localizedMessage ?: "An unexpected error occurred"
    }

    fun clearError() {
        _lastRecoverableError.value = null
    }
}

@Composable
fun ErrorBoundary(
    errorMessage: String?,
    onRetry: () -> Unit,
    content: @Composable () -> Unit
) {
    if (errorMessage != null) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "حدث خطأ غير متوقع وتمت حمايتك من إغلاق التطبيق",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(onClick = onRetry) {
                    Text("إعادة المحاولة · Retry")
                }
            }
        }
    } else {
        content()
    }
}
