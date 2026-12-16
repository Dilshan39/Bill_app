package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entities.CategoryEntity
import com.example.domain.CategoryKind
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
  @Query("SELECT * FROM categories WHERE is_deleted = 0 ORDER BY sort_order ASC, name ASC")
  fun observeAllActive(): Flow<List<CategoryEntity>>

  @Query(
    "SELECT * FROM categories WHERE kind = :kind AND is_deleted = 0 ORDER BY sort_order ASC, name ASC"
  )
  fun observeByKind(kind: CategoryKind): Flow<List<CategoryEntity>>

  @Query("SELECT COUNT(*) FROM categories WHERE is_deleted = 0")
  fun observeActiveCount(): Flow<Int>

  @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): CategoryEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAllIgnore(categories: List<CategoryEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(category: CategoryEntity)

  @Update suspend fun update(category: CategoryEntity)
}
