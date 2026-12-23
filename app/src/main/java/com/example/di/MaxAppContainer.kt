package com.example.di

import android.content.Context
import com.example.core.audio.AudioStorageManager
import com.example.core.database.MaxDatabase
import com.example.core.datastore.MaxPreferencesRepository
import com.example.core.memory.MaxMemoryEngine
import com.example.data.repository.ActionRepository
import com.example.data.repository.AiGatewayRepository
import com.example.data.repository.BackupRepository
import com.example.data.repository.ExportRepository
import com.example.data.repository.FocusRepository
import com.example.data.repository.MaxAssistantRepository
import com.example.data.repository.MaxIntelligenceRepository
import com.example.data.repository.NoteRepository
import com.example.services.alarm_scheduler.AlarmScheduler

/**
 * Simple Constructor Injection container with lazy initialization
 * so app startup stays fast and avoids loading unused services eagerly.
 */
class MaxAppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: MaxDatabase by lazy { MaxDatabase.getInstance(appContext) }
    val preferencesRepository: MaxPreferencesRepository by lazy { MaxPreferencesRepository(appContext) }
    val audioStorageManager: AudioStorageManager by lazy { AudioStorageManager(appContext) }
    val alarmScheduler: AlarmScheduler by lazy { AlarmScheduler(appContext, database.actionDao()) }
    val aiGatewayRepository: AiGatewayRepository by lazy {
        AiGatewayRepository(preferencesRepository = preferencesRepository)
    }
    val assistantRepository: MaxAssistantRepository by lazy {
        MaxAssistantRepository(preferencesRepository = preferencesRepository)
    }
    val memoryEngine: MaxMemoryEngine by lazy { MaxMemoryEngine(database.memoryEngineDao()) }
    val intelligenceRepository: MaxIntelligenceRepository by lazy {
        MaxIntelligenceRepository(
            max2Dao = database.max2Dao(),
            noteDao = database.noteDao(),
            actionDao = database.actionDao(),
            memoryEngine = memoryEngine,
        )
    }

    val noteRepository: NoteRepository by lazy {
        NoteRepository(
            context = appContext,
            noteDao = database.noteDao(),
            actionDao = database.actionDao(),
            storageManager = audioStorageManager,
        )
    }

    val actionRepository: ActionRepository by lazy {
        ActionRepository(
            actionDao = database.actionDao(),
            noteDao = database.noteDao(),
            alarmScheduler = alarmScheduler,
        )
    }

    val exportRepository: ExportRepository by lazy {
        ExportRepository(
            context = appContext,
            storageManager = audioStorageManager,
        )
    }

    val focusRepository: FocusRepository by lazy {
        FocusRepository(focusSessionDao = database.focusSessionDao())
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepository(
            context = appContext,
            database = database,
            preferencesRepository = preferencesRepository,
        )
    }

    val appCommandEngine: com.example.data.repository.MaxAppCommandEngine by lazy {
        com.example.data.repository.MaxAppCommandEngine(
            actionRepository = actionRepository,
            noteRepository = noteRepository,
            focusRepository = focusRepository,
            memoryEngine = memoryEngine,
            preferencesRepository = preferencesRepository,
        )
    }
}
