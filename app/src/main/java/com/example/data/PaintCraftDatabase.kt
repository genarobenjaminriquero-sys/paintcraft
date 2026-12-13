package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface WorldDao {
    @Query("SELECT * FROM worlds ORDER BY lastPlayedAt DESC")
    fun observeWorlds(): Flow<List<WorldEntity>>

    @Query("SELECT * FROM worlds WHERE id = :id LIMIT 1")
    suspend fun getWorld(id: String): WorldEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorld(world: WorldEntity)

    @Query("DELETE FROM worlds WHERE id = :id")
    suspend fun deleteWorld(id: String)
}

@Dao
interface CustomAssetDao {
    @Query("SELECT * FROM custom_assets ORDER BY createdAt DESC")
    fun observeAssets(): Flow<List<CustomAssetEntity>>

    @Query("SELECT * FROM custom_assets")
    suspend fun getAllAssetsOnce(): List<CustomAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAsset(asset: CustomAssetEntity)

    @Query("DELETE FROM custom_assets WHERE id = :id")
    suspend fun deleteAsset(id: String)
}

@Dao
interface ScriptProgramDao {
    @Query("SELECT * FROM script_programs ORDER BY updatedAt DESC")
    fun observeScripts(): Flow<List<ScriptProgramEntity>>

    @Query("SELECT * FROM script_programs")
    suspend fun getAllScriptsOnce(): List<ScriptProgramEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScript(script: ScriptProgramEntity)

    @Query("DELETE FROM script_programs WHERE id = :id")
    suspend fun deleteScript(id: String)
}

@Database(
    entities = [WorldEntity::class, CustomAssetEntity::class, ScriptProgramEntity::class],
    version = 2,
    exportSchema = false
)
abstract class PaintCraftDatabase : RoomDatabase() {
    abstract fun worldDao(): WorldDao
    abstract fun customAssetDao(): CustomAssetDao
    abstract fun scriptProgramDao(): ScriptProgramDao

    companion object {
        @Volatile
        private var INSTANCE: PaintCraftDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE worlds ADD COLUMN armorJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE worlds ADD COLUMN tombsJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        fun getInstance(context: Context): PaintCraftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PaintCraftDatabase::class.java,
                    "paintcraft_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
