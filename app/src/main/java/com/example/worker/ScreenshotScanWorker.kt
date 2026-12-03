package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MonoSaveApplication
import kotlinx.coroutines.flow.first

class ScreenshotScanWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MonoSaveApplication ?: return Result.failure()
        val prefs = app.preferencesManager.preferencesFlow.first()
        if (prefs.linkedFolderUris.isEmpty()) return Result.success()
        app.repository.scanLinkedFolders(
            folderUris = prefs.linkedFolderUris,
            ocrEnabled = prefs.ocrEnabled,
            autoCategorize = prefs.autoCategorizeEnabled,
        )
        return Result.success()
    }
}
