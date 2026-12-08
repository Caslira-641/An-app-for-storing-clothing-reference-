package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.ai.AiRepository
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.backup.BackupManager
import com.example.data.local.PreferencesRepository
import com.example.data.local.ThreadVaultDatabase
import com.example.data.media.ImageProcessor
import com.example.data.repository.CloudSyncRepository
import com.example.data.repository.LocalOnlyCloudSyncRepository
import com.example.data.repository.ReferenceRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: ThreadVaultDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            ThreadVaultDatabase::class.java,
            "threadvault.db"
        ).build()
    }

    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(appContext)
    }

    val imageProcessor: ImageProcessor by lazy {
        ImageProcessor(appContext)
    }

    val aiRepository: AiRepository by lazy {
        PlaceholderAiRepository(imageProcessor)
    }

    val referenceRepository: ReferenceRepository by lazy {
        ReferenceRepository(
            db = database,
            imageProcessor = imageProcessor,
            aiRepository = aiRepository,
            prefsRepo = preferencesRepository
        )
    }

    val cloudSyncRepository: CloudSyncRepository by lazy {
        LocalOnlyCloudSyncRepository()
    }

    val backupManager: BackupManager by lazy {
        BackupManager(
            context = appContext,
            db = database,
            imageProcessor = imageProcessor
        )
    }
}
