package com.hd.notes.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.hd.notes.data.local.dao.NoteDao
import com.hd.notes.data.local.entity.NoteEntity

/**
 * Local Room database for hdnotes.
 */
@Database(
    entities = [NoteEntity::class],
    version = 1,
    exportSchema = true
)
abstract class NotesDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao

    companion object {
        private const val DATABASE_NAME = "hdnotes.db"

        fun create(context: Context): NotesDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                NotesDatabase::class.java,
                DATABASE_NAME
            ).build()
        }
    }
}

