package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.ui.MonoSaveApp
import com.example.ui.MonoSaveViewModel
import com.example.worker.ReminderWorker

class MainActivity : FragmentActivity() {

    private val viewModel: MonoSaveViewModel by viewModels()
    private var pendingOpenItemId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderWorker.ensureChannel(this)

        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                    Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                    else -> Unit
                }
            },
        )

        handleIncomingIntent(intent)

        setContent {
            MonoSaveApp(
                viewModel = viewModel,
                pendingOpenItemId = pendingOpenItemId,
                onConsumedOpenItemId = { pendingOpenItemId = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        val reminderItemId = intent.getStringExtra(ReminderWorker.EXTRA_OPEN_ITEM_ID)
        if (!reminderItemId.isNullOrBlank()) {
            pendingOpenItemId = reminderItemId
            return
        }

        when (intent.action) {
            "com.aistudio.monosave.ACTION_QUICK_SAVE" -> {
                viewModel.openQuickSave()
            }
            "com.aistudio.monosave.ACTION_SCAN_MEDIA" -> {
                viewModel.scanLinkedFolders()
            }
            Intent.ACTION_PROCESS_TEXT -> {
                val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
                if (!text.isNullOrBlank()) {
                    viewModel.openQuickSave(prefillText = text)
                }
            }
            Intent.ACTION_SEND -> {
                val type = intent.type.orEmpty()
                if (type.startsWith("text/")) {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                        ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
                    if (!sharedText.isNullOrBlank()) {
                        viewModel.openQuickSave(prefillText = sharedText)
                    }
                } else if (type.startsWith("image/") || type.startsWith("video/")) {
                    val uri = extractStreamUri(intent)
                    if (uri != null) {
                        viewModel.importSharedImages(listOf(uri))
                    }
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = extractMultipleStreamUris(intent)
                if (uris.isNotEmpty()) {
                    viewModel.importSharedImages(uris)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractStreamUri(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    @Suppress("DEPRECATION")
    private fun extractMultipleStreamUris(intent: Intent): List<Uri> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        }
    }
}
