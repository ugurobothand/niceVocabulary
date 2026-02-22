package com.ant.nice.vocabulary

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    @Transaction
    @Query("SELECT * FROM CategoryEntity WHERE parentId IS NULL")
    fun getParentCategoriesWithSubCategories(): Flow<List<CategoryWithSubCategories>>

    @Insert
    suspend fun insertCategory(category: CategoryEntity)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("SELECT * FROM WordEntity WHERE categoryId = :id")
    fun getWords(id: Int): Flow<List<WordEntity>>

    @Query("SELECT * FROM WordEntity ORDER BY categoryId, id")
    fun getAllWords(): Flow<List<WordEntity>>

    @Insert
    suspend fun insertWord(word: WordEntity)

    @Delete
    suspend fun deleteWord(word: WordEntity)
}