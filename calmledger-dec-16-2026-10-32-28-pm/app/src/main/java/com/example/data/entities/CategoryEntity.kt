package com.example.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.CategoryKind
import com.example.domain.SyncStatus
import java.util.UUID

@Entity(
  tableName = "categories",
  indices =
    [
      Index(value = ["kind", "is_deleted"]),
      Index(value = ["name", "kind"], unique = true),
    ],
)
data class CategoryEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val name: String,
  val kind: CategoryKind,
  @ColumnInfo(name = "icon_key") val iconKey: String,
  @ColumnInfo(name = "color_hex") val colorHex: Long,
  @ColumnInfo(name = "is_system") val isSystem: Boolean = false,
  @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
  @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
  @ColumnInfo(name = "updated_at_millis") val updatedAtMillis: Long,
  @ColumnInfo(name = "sync_status") val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
)
