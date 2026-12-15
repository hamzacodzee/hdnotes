package com.hd.notes

import android.app.Application
import androidx.room.withTransaction
import com.hd.notes.data.local.NotesDatabase
import com.hd.notes.data.repository.NoteRepositoryImpl
import com.hd.notes.data.security.AesGcmNoteCrypto
import com.hd.notes.data.security.AndroidKeystoreKeyProvider
import com.hd.notes.data.security.NoteCrypto
import com.hd.notes.domain.repository.NoteRepository
import com.hd.notes.widget.WidgetRefreshManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application class providing lightweight dependency graph for encrypted local note storage.
 */
class HdNotesApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: NotesDatabase by lazy {
        NotesDatabase.create(this)
    }

    val noteCrypto: NoteCrypto by lazy {
        AesGcmNoteCrypto(AndroidKeystoreKeyProvider())
    }

    private val noteRepositoryImpl: NoteRepositoryImpl by lazy {
        NoteRepositoryImpl(
            noteDao = database.noteDao(),
            noteVersionDao = database.noteVersionDao(),
            crypto = noteCrypto,
            runInTransaction = { block -> database.withTransaction { block() } },
            onNotesChanged = { noteId ->
                runCatching {
                    WidgetRefreshManager.refreshWidgets(this@HdNotesApplication, noteId)
                }
            }
        )
    }

    val noteRepository: NoteRepository
        get() = noteRepositoryImpl

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            runCatching {
                noteRepositoryImpl.migratePlaintextDataIfNeeded()
            }
        }
    }
}
