package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [BomProjectEntity::class, BomItemEntity::class, SearchHistoryEntity::class],
  version = 3,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun appDao(): AppDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `bom_projects` (
              `id` TEXT NOT NULL PRIMARY KEY,
              `name` TEXT NOT NULL,
              `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            INSERT OR IGNORE INTO `bom_projects` (`id`, `name`, `createdAt`)
            VALUES ('${UserPreferences.DEFAULT_BOM_PROJECT_ID}', 'General Parts', ${System.currentTimeMillis()})
            """.trimIndent()
          )
          db.execSQL(
            "ALTER TABLE `bom_items` ADD COLUMN `projectId` TEXT NOT NULL DEFAULT '${UserPreferences.DEFAULT_BOM_PROJECT_ID}'"
          )
          db.execSQL("ALTER TABLE `bom_items` ADD COLUMN `productId` TEXT NOT NULL DEFAULT ''")
          db.execSQL("ALTER TABLE `bom_items` ADD COLUMN `isPurchased` INTEGER NOT NULL DEFAULT 0")
          db.execSQL("UPDATE `bom_items` SET `productId` = `id` WHERE `productId` = ''")
        }
      }

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "electro_compare.db",
              )
              .addMigrations(MIGRATION_2_3)
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
