package com.hd.notes.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.hd.notes.data.local.entity.NoteVersionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [NoteVersionEntity].
 */
@Dao
interface NoteVersionDao {

    @Query("SELECT * FROM note_versions WHERE noteId = :noteId ORDER BY savedAt DESC, id DESC LIMIT 3")
    fun observeVersionsForNote(noteId: Long): Flow<List<NoteVersionEntity>>

    @Query("SELECT * FROM note_versions WHERE noteId = :noteId ORDER BY savedAt DESC, id DESC")
    suspend fun getVersionsForNote(noteId: Long): List<NoteVersionEntity>

    @Query("SELECT * FROM note_versions")
    suspend fun getAllVersionsSnapshot(): List<NoteVersionEntity>

    @Update
    suspend fun updateVersion(version: NoteVersionEntity)

    @Query("SELECT * FROM note_versions WHERE id = :versionId LIMIT 1")
    suspend fun getVersionById(versionId: Long): NoteVersionEntity?

    @Insert
    suspend fun insertVersion(version: NoteVersionEntity): Long

    @Insert
    suspend fun insertVersions(versions: List<NoteVersionEntity>)

    @Query(
        """
        DELETE FROM note_versions 
        WHERE noteId = :noteId 
        AND id NOT IN (
            SELECT id FROM note_versions 
            WHERE noteId = :noteId 
            ORDER BY savedAt DESC, id DESC 
            LIMIT :maxCount
        )
        """
    )
    suspend fun pruneOldVersions(noteId: Long, maxCount: Int = 3)
}

