package com.example.mediathememanager.data

import androidx.room.*
import com.example.mediathememanager.data.model.Node
import com.example.mediathememanager.data.model.Theme
import kotlinx.coroutines.flow.Flow

@Dao
interface ThemeDao {
    @Query("SELECT * FROM themes ORDER BY updatedAt DESC")
    suspend fun getAllThemes2(): List<Theme>

    @Query("SELECT * FROM themes ORDER BY updatedAt DESC")
    fun getAllThemes(): Flow<List<Theme>>

    @Query("SELECT * FROM themes ORDER BY updatedAt DESC LIMIT 5")
    fun getCommonThemes(): Flow<List<Theme>>

    @Query("SELECT * FROM themes WHERE id = :id")
    suspend fun getThemeById(id: Long): Theme?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTheme(theme: Theme): Long

    @Update
    suspend fun updateTheme(theme: Theme)

    @Delete
    suspend fun deleteTheme(theme: Theme)

    @Query("DELETE FROM themes WHERE id = :themeId")
    suspend fun deleteThemeById(themeId: Long)

    @Query("SELECT * FROM themes WHERE name = :name LIMIT 1")
    suspend fun getThemeByName(name: String): Theme?
}

@Dao
interface NodeDao {
    @Query("SELECT * FROM nodes WHERE themeId = :themeId ORDER BY createdAt ASC")
    fun getNodesByThemeId(themeId: Long): Flow<List<Node>>

    @Query("SELECT * FROM nodes WHERE themeId = :themeId ORDER BY createdAt ASC")
    fun getNodesByThemeId2(themeId: Long): List<Node>

    @Query("SELECT * FROM nodes WHERE parentId = :parentId ORDER BY createdAt ASC")
    fun getChildNodes(parentId: Long): Flow<List<Node>>

    @Query("SELECT * FROM nodes WHERE parentId = :parentId ORDER BY createdAt ASC")
    suspend fun getChildNodes2(parentId: Long): List<Node>

    @Query("SELECT * FROM nodes WHERE id = :id")
    suspend fun getNodeById(id: Long): Node?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNode(node: Node): Long

    @Update
    suspend fun updateNode(node: Node)

    @Delete
    suspend fun deleteNode(node: Node)

    @Query("DELETE FROM nodes WHERE id = :nodeId")
    suspend fun deleteNodeById(nodeId: Long)

    @Query("DELETE FROM nodes WHERE themeId = :themeId")
    suspend fun deleteNodesByThemeId(themeId: Long)

    @Query("SELECT * FROM nodes WHERE parentId = :parentId")
    suspend fun getAllChildNodes(parentId: Long): List<Node>

    @Query("SELECT * FROM nodes WHERE parentId = :parentId AND name = :name AND type = 'FOLDER' LIMIT 1")
    suspend fun getFolderByName(parentId: Long, name: String): Node?
}
