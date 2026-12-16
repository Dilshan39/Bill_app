package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.entities.UserSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserSettingsDao {
  @Query("SELECT * FROM user_settings WHERE id = :id LIMIT 1")
  fun observeSettings(id: String = UserSettingsEntity.DEFAULT_SETTINGS_ID): Flow<UserSettingsEntity?>

  @Query("SELECT * FROM user_settings WHERE id = :id LIMIT 1")
  suspend fun getSettings(id: String = UserSettingsEntity.DEFAULT_SETTINGS_ID): UserSettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(settings: UserSettingsEntity)
}
