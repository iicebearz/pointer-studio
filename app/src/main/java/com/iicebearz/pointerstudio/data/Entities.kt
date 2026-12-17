package com.iicebearz.pointerstudio.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.iicebearz.pointerstudio.model.PointerTypes

/** Kunci utama = int resmi PointerIcon.TYPE_*. Maksimum 23 baris. */
@Entity(tableName = "type_config", primaryKeys = ["typeInt"])
data class TypeConfig(
    val typeInt: Int,
    val enabled: Boolean = false,       // false = bawaan sistem; TYPE_NULL: true = sembunyikan
    val imageId: Long? = null,
    val hotspotX: Float = 0f,           // fraksi 0..1
    val hotspotY: Float = 0f,
    val sizeDp: Int? = null,            // null = ikut default global
    val opacityPercent: Int? = null,
    val rotationDeg: Int? = null,
    val followAutoTheme: Boolean = true,
    val rev: Long = 0,
) {
    companion object {
        fun blank(t: Int, rev: Long = 0): TypeConfig {
            val (hx, hy) = PointerTypes.hotInit(t)
            return TypeConfig(typeInt = t, hotspotX = hx, hotspotY = hy, rev = rev)
        }
    }
}

/** kind = PRESET (shape + color), AOSP (shape, warna asli) atau UPLOAD (fileName di filesDir/pointers/). Bukan blob. */
@Entity(tableName = "images")
data class ImageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val shape: String? = null,
    val color: String? = null,
    val fileName: String? = null,
)

@Entity(tableName = "settings")
data class GlobalSettings(
    @PrimaryKey val id: Int = 1,
    val sizeDp: Int = 48,
    val opacityPercent: Int = 100,
    val rotationDeg: Int = 0,
    val sensitivity: Int = 0,
    val dpi: Int = 1600,
    val accelOn: Boolean = false,
    val accelLevel: Int = 5,
    val autoTheme: Boolean = false,
)

fun TypeConfig.effSize(s: GlobalSettings) = sizeDp ?: s.sizeDp
fun TypeConfig.effOpacity(s: GlobalSettings) = opacityPercent ?: s.opacityPercent
fun TypeConfig.effRotation(s: GlobalSettings) = rotationDeg ?: s.rotationDeg

/** "Kustom" bila berbeda dari keadaan awal tipe. */
fun TypeConfig.isCustom(): Boolean {
    if (typeInt == 0) return enabled
    val (hx, hy) = PointerTypes.hotInit(typeInt)
    return enabled || sizeDp != null || opacityPercent != null || rotationDeg != null || !followAutoTheme ||
        hotspotX != hx || hotspotY != hy
}
