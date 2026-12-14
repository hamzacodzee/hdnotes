package com.hd.notes

import android.app.Application
import com.hd.notes.data.local.NotesDatabase
import com.hd.notes.data.repository.NoteRepositoryImpl
import com.hd.notes.domain.repository.NoteRepository

/**
 * Application class providing lightweight dependency graph for local note storage.
 */
class HdNotesApplication : Application() {

    val database: NotesDatabase by lazy {
        NotesDatabase.create(this)
    }

    val noteRepository: NoteRepository by lazy {
        NoteRepositoryImpl(database.noteDao())
    }
}

