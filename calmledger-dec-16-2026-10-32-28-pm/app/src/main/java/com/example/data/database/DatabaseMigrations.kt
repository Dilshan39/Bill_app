package com.example.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Registry of explicit Room schema migrations.
 * CalmLedger never uses destructive migration fallbacks so user financial records are always preserved.
 */
object DatabaseMigrations {
  val MIGRATION_1_2: Migration =
    object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE bills ADD COLUMN contact_name TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE bills ADD COLUMN contact_phone TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE bills ADD COLUMN custom_interval_days INTEGER")

        db.execSQL("ALTER TABLE bill_cycles ADD COLUMN cycle_number INTEGER NOT NULL DEFAULT 1")

        db.execSQL(
          "ALTER TABLE debts ADD COLUMN debt_category TEXT NOT NULL DEFAULT 'PERSONAL_LOAN'"
        )
        db.execSQL(
          "ALTER TABLE debts ADD COLUMN paid_amount_minor INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL("ALTER TABLE debts ADD COLUMN contact_number TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE debts ADD COLUMN installment_amount_minor INTEGER")
        db.execSQL(
          "UPDATE debts SET paid_amount_minor = MAX(0, principal_amount_minor - remaining_amount_minor)"
        )

        // Upgrade system bill category names and seed the full Phase 03 bill taxonomy safely
        db.execSQL(
          "UPDATE categories SET name = 'Shop Rent', icon_key = 'storefront', sort_order = 1 WHERE id = 'cat_bill_housing'"
        )
        db.execSQL(
          "UPDATE categories SET name = 'Electricity', icon_key = 'bolt', sort_order = 2 WHERE id = 'cat_bill_utilities'"
        )
        db.execSQL(
          "UPDATE categories SET name = 'Internet', icon_key = 'wifi', sort_order = 4 WHERE id = 'cat_bill_connectivity'"
        )

        val now = System.currentTimeMillis()
        DatabaseDefaults.defaultCategories(now).forEach { cat ->
          db.execSQL(
            """
            INSERT OR IGNORE INTO categories
              (id, name, kind, icon_key, color_hex, is_system, sort_order, created_at_millis, updated_at_millis, sync_status, is_deleted)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            arrayOf<Any>(
              cat.id,
              cat.name,
              cat.kind.name,
              cat.iconKey,
              cat.colorHex,
              if (cat.isSystem) 1 else 0,
              cat.sortOrder,
              cat.createdAtMillis,
              cat.updatedAtMillis,
              cat.syncStatus.name,
              if (cat.isDeleted) 1 else 0,
            ),
          )
        }
      }
    }

  val MIGRATION_2_3: Migration =
    object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `daily_saving_records` (
            `id` TEXT NOT NULL,
            `date_key` TEXT NOT NULL,
            `amount_minor` INTEGER NOT NULL,
            `currency_code` TEXT NOT NULL,
            `recorded_at_epoch_millis` INTEGER NOT NULL,
            `note` TEXT NOT NULL,
            `created_at_millis` INTEGER NOT NULL,
            `updated_at_millis` INTEGER NOT NULL,
            `sync_status` TEXT NOT NULL,
            `is_deleted` INTEGER NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_daily_saving_records_date_key_is_deleted` ON `daily_saving_records` (`date_key`, `is_deleted`)"
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_daily_saving_records_recorded_at_epoch_millis` ON `daily_saving_records` (`recorded_at_epoch_millis`)"
        )
      }
    }

  val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
}
