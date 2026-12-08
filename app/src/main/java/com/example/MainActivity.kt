package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.di.AppContainer
import com.example.ui.ThreadVaultApp
import com.example.ui.viewmodel.ThreadVaultViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { AppContainer(applicationContext) }
    private val viewModel: ThreadVaultViewModel by viewModels {
        ThreadVaultViewModel.Factory(appContainer)
    }

    private val pendingSharedUris = MutableStateFlow<List<Uri>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractSharedImageUris(intent)

        setContent {
            val sharedUris by pendingSharedUris.collectAsStateWithLifecycle()
            ThreadVaultApp(
                viewModel = viewModel,
                sharedUrisEvent = sharedUris,
                onConsumeSharedUris = { pendingSharedUris.value = emptyList() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedImageUris(intent)
    }

    private fun extractSharedImageUris(intent: Intent?) {
        if (intent == null) return
        val collected = mutableListOf<Uri>()
        when (intent.action) {
            Intent.ACTION_SEND -> {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let {
                    collected += it
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let {
                    collected += it
                }
            }
        }
        if (collected.isEmpty() && intent.clipData != null) {
            val clip = intent.clipData!!
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i).uri?.let { collected += it }
            }
        }
        if (collected.isNotEmpty()) {
            pendingSharedUris.value = collected.distinct()
        }
    }
}
