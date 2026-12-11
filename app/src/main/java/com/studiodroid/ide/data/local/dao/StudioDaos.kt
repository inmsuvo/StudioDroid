package com.studiodroid.ide.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.studiodroid.ide.data.local.entity.DiagnosticEntity
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.data.local.entity.RecentFileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY lastOpenedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity): Long

    @Update
    suspend fun update(project: ProjectEntity)

    @Delete
    suspend fun delete(project: ProjectEntity)
}

@Dao
interface RecentFileDao {
    @Query("SELECT * FROM recent_files WHERE projectId = :projectId ORDER BY isPinned DESC, lastOpenedAt DESC")
    fun observeForProject(projectId: Long): Flow<List<RecentFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(file: RecentFileEntity): Long

    @Query("DELETE FROM recent_files WHERE projectId = :projectId AND relativePath = :relativePath")
    suspend fun deleteByPath(projectId: Long, relativePath: String)
}

@Dao
interface DiagnosticDao {
    @Query("SELECT * FROM diagnostics WHERE projectId = :projectId ORDER BY severity ASC, relativePath ASC, line ASC")
    fun observeForProject(projectId: Long): Flow<List<DiagnosticEntity>>

    @Query("SELECT * FROM diagnostics WHERE projectId = :projectId AND relativePath = :relativePath ORDER BY line ASC, column ASC")
    fun observeForFile(projectId: Long, relativePath: String): Flow<List<DiagnosticEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DiagnosticEntity>)

    @Query("DELETE FROM diagnostics WHERE projectId = :projectId AND source = :source")
    suspend fun clearBySource(projectId: Long, source: String)

    @Query("DELETE FROM diagnostics WHERE projectId = :projectId AND relativePath = :relativePath AND source = :source")
    suspend fun clearForFileBySource(projectId: Long, relativePath: String, source: String)
}
