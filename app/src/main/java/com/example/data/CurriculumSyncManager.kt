package com.example.data

import android.content.Context

class CurriculumSyncManager(private val context: Context) {
    suspend fun syncCurriculumIfNeeded(force: Boolean = false): Result<Unit> = Result.success(Unit)
    suspend fun syncAll(): Result<Unit> = Result.success(Unit)
}
