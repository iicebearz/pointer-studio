package com.iicebearz.pointerstudio.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PointerDao {
    @Query("SELECT * FROM type_config") fun observeTypes(): Flow<List<TypeConfig>>
    @Query("SELECT * FROM type_config") fun allTypes(): List<TypeConfig>
    @Query("SELECT * FROM type_config WHERE typeInt = :t") fun type(t: Int): TypeConfig?
    @Upsert fun upsert(c: TypeConfig)
    @Query("DELETE FROM type_config") fun clearTypes()

    @Query("SELECT * FROM settings WHERE id = 1") fun observeSettings(): Flow<GlobalSettings?>
    @Query("SELECT * FROM settings WHERE id = 1") fun settings(): GlobalSettings?
    @Upsert fun upsertSettings(s: GlobalSettings)

    @Query("SELECT * FROM images") fun observeImages(): Flow<List<ImageEntity>>
    @Query("SELECT * FROM images WHERE id = :id") fun image(id: Long): ImageEntity?
    @Query("SELECT * FROM images WHERE kind = 'PRESET' AND shape = :shape AND color = :color LIMIT 1")
    fun preset(shape: String, color: String): ImageEntity?
    @Query("SELECT * FROM images WHERE kind = 'AOSP' AND shape = :shape LIMIT 1")
    fun aospPreset(shape: String): ImageEntity?
    @Insert fun insertImage(i: ImageEntity): Long
}

@Database(entities = [TypeConfig::class, ImageEntity::class, GlobalSettings::class], version = 1, exportSchema = true)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): PointerDao

    companion object {
        @Volatile private var inst: AppDb? = null
        // Tanpa fallbackToDestructiveMigration. Sebelum rilis pertama, ubah skema v1 langsung; sesudahnya buat Migration bernomor.
        fun get(ctx: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext, AppDb::class.java, "pointer.db").build().also { inst = it }
        }
    }
}
