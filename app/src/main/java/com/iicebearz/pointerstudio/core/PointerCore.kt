package com.iicebearz.pointerstudio.core

/** Jembatan JNI ke libpointer_core.so. Hanya dimuat di proses app, tidak pernah di system_server. */
object PointerCore {
    init { System.loadLibrary("pointer_core") }

    /** RGBA premultiplied; outInfo = [width, height, hotspotXpx, hotspotYpx]. null bila galat. */
    external fun render(specJson: String, image: ByteArray?, outInfo: IntArray): ByteArray?

    /** Pointer speed Android, -7..7. */
    external fun mapSpeed(sensitivity: Int, dpiEquivalent: Int, accelOn: Boolean, accelLevel: Int): Int

    /** 0 valid; 1 kosong; 2 format tidak didukung; 3 gagal decode; 4 sisi terpanjang > 256 px. */
    external fun validateImage(bytes: ByteArray): Int
}
