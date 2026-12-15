package com.hd.notes.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hd.notes.data.local.dao.NoteDao
import com.hd.notes.data.local.dao.NoteVersionDao
import com.hd.notes.data.local.entity.NoteEntity
import com.hd.notes.data.local.entity.NoteVersionEntity

/**
 * Local Room database for hdnotes.
 */
@Database(
    entities = [NoteEntity::class, NoteVersionEntity::class],
    version = 3,
    exportSchema = true
)
abstract class NotesDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun noteVersionDao(): NoteVersionDao

    companion object {
        private const val DATABASE_NAME = "hdnotes.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_versions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `noteId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `isChecklist` INTEGER NOT NULL,
                        `checklistJson` TEXT NOT NULL,
                        `noteCreatedAt` INTEGER NOT NULL,
                        `noteUpdatedAt` INTEGER NOT NULL,
                        `savedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_note_versions_noteId` ON `note_versions` (`noteId`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `notes` ADD COLUMN `colorKey` TEXT NOT NULL DEFAULT 'default'"
                )
                db.execSQL(
                    "ALTER TABLE `note_versions` ADD COLUMN `colorKey` TEXT NOT NULL DEFAULT 'default'"
                )
            }
        }

        fun create(context: Context): NotesDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                NotesDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
        }
    }
}
