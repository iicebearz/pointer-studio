package com.iicebearz.pointerstudio.model

import androidx.annotation.StringRes
import com.iicebearz.pointerstudio.R

/** 23 int unik (22 bergambar + TYPE_NULL). Default dan Arrow sama-sama 1000: satu tile. */
data class PType(val int: Int, @StringRes val labelRes: Int, val constant: String, val topLeft: Boolean = false)
data class PointerGroup(@StringRes val labelRes: Int, val types: List<PType>)
data class TesterItem(val type: Int, @StringRes val labelRes: Int)

object PointerTypes {
    val groups: List<PointerGroup> = listOf(
        PointerGroup(R.string.group_basic, listOf(PType(1000, R.string.type_arrow, "TYPE_ARROW", true), PType(0, R.string.type_null, "TYPE_NULL", true))),
        PointerGroup(R.string.group_actions, listOf(
            PType(1002, R.string.type_hand, "TYPE_HAND", true), PType(1020, R.string.type_grab, "TYPE_GRAB"), PType(1021, R.string.type_grabbing, "TYPE_GRABBING"),
            PType(1010, R.string.type_alias, "TYPE_ALIAS", true), PType(1011, R.string.type_copy, "TYPE_COPY", true), PType(1012, R.string.type_no_drop, "TYPE_NO_DROP"),
            PType(1001, R.string.type_context_menu, "TYPE_CONTEXT_MENU", true), PType(1003, R.string.type_help, "TYPE_HELP", true),
        )),
        PointerGroup(R.string.group_text, listOf(
            PType(1008, R.string.type_text, "TYPE_TEXT"), PType(1009, R.string.type_vertical_text, "TYPE_VERTICAL_TEXT"),
            PType(1022, R.string.type_handwriting, "TYPE_HANDWRITING"), PType(1006, R.string.type_cell, "TYPE_CELL"), PType(1007, R.string.type_crosshair, "TYPE_CROSSHAIR"),
        )),
        PointerGroup(R.string.group_resize, listOf(
            PType(1014, R.string.type_horizontal, "TYPE_HORIZONTAL_DOUBLE_ARROW"), PType(1015, R.string.type_vertical, "TYPE_VERTICAL_DOUBLE_ARROW"),
            PType(1016, R.string.type_diagonal_ne_sw, "TYPE_TOP_RIGHT_DIAGONAL_DOUBLE_ARROW"), PType(1017, R.string.type_diagonal_nw_se, "TYPE_TOP_LEFT_DIAGONAL_DOUBLE_ARROW"),
        )),
        PointerGroup(R.string.group_other, listOf(
            PType(1013, R.string.type_all_scroll, "TYPE_ALL_SCROLL"), PType(1004, R.string.type_wait, "TYPE_WAIT"),
            PType(1018, R.string.type_zoom_in, "TYPE_ZOOM_IN"), PType(1019, R.string.type_zoom_out, "TYPE_ZOOM_OUT"),
        )),
    )
    val all: List<PType> = groups.flatMap { it.types }
    private val byInt = all.associateBy { it.int }
    fun of(t: Int): PType = byInt.getValue(t)

    /** Titik awal rancangan (bukan hotspot sistem resmi) [uji]. */
    fun hotInit(t: Int): Pair<Float, Float> = if (of(t).topLeft) 0.16f to 0.12f else 0.5f to 0.5f

    /** Menu uji kursor Canvas: label resource -> typeInt. */
    val tester: List<TesterItem> = listOf(
        TesterItem(1000, R.string.type_arrow), TesterItem(1020, R.string.tester_grab_hand),
        TesterItem(1008, R.string.type_text), TesterItem(1009, R.string.type_vertical_text),
        TesterItem(1022, R.string.type_handwriting), TesterItem(1003, R.string.type_help),
        TesterItem(1006, R.string.type_cell), TesterItem(1011, R.string.type_copy),
        TesterItem(1012, R.string.tester_drop), TesterItem(1014, R.string.tester_resize),
        TesterItem(1013, R.string.type_all_scroll), TesterItem(1004, R.string.type_wait),
        TesterItem(1018, R.string.type_zoom_in), TesterItem(1019, R.string.type_zoom_out),
    )
}

data class PresetShape(val id: String, @StringRes val labelRes: Int)

/** 12 preset bentuk (id sama dengan core Rust) dan 3 varian warna. */
object Presets {
    val shapes: List<PresetShape> = listOf(
        PresetShape("arrow", R.string.preset_arrow), PresetShape("ring", R.string.preset_ring), PresetShape("blob", R.string.preset_blob),
        PresetShape("tri", R.string.preset_tri), PresetShape("chev", R.string.preset_chev), PresetShape("dia", R.string.preset_dia),
        PresetShape("point", R.string.preset_point), PresetShape("open", R.string.preset_open), PresetShape("glove", R.string.preset_glove),
        PresetShape("neutral", R.string.preset_neutral), PresetShape("smile", R.string.preset_smile), PresetShape("sleepy", R.string.preset_sleepy),
    )
    val handShapes = setOf("point", "open", "glove", "neutral", "smile", "sleepy")
    val colors = listOf("charcoal", "cream", "taupe")
    fun forType(t: Int) = if (t in listOf(1002, 1020, 1021)) shapes.filter { it.id in handShapes } else shapes

    /** Satu kursor AOSP (Apache-2.0) yang cocok untuk setiap TYPE bergambar; hotspot dari metadata asli (24x24). */
    data class Aosp(val key: String, val hx: Float, val hy: Float)

    private fun a(key: String, x: Float, y: Float) = Aosp(key, x / 24f, y / 24f)
    val aospForType: Map<Int, Aosp> = mapOf(
        1000 to a("arrow", 4.5f, 3.5f),
        1002 to a("hand", 9.5f, 2.5f),
        1020 to a("grab", 9.5f, 4.5f),
        1021 to a("grabbing", 8.5f, 7.5f),
        1010 to a("alias", 11.5f, 11.5f),
        1011 to a("copy", 8.5f, 7.5f),
        1012 to a("nodrop", 8.5f, 7.5f),
        1001 to a("context_menu", 4.5f, 3.5f),
        1003 to a("help", 4.5f, 3.5f),
        1008 to a("text", 12f, 11f),
        1009 to a("vertical_text", 12f, 12f),
        1022 to a("handwriting", 8.25f, 23.75f),
        1006 to a("cell", 12f, 12f),
        1007 to a("crosshair", 12f, 12f),
        1014 to a("horizontal_double_arrow", 12f, 12f),
        1015 to a("vertical_double_arrow", 12f, 12f),
        1016 to a("top_right_diagonal_double_arrow", 12f, 12f),
        1017 to a("top_left_diagonal_double_arrow", 12f, 12f),
        1013 to a("all_scroll", 12f, 12f),
        1004 to a("wait", 12f, 12f),
        1018 to a("zoom_in", 10.5f, 9.5f),
        1019 to a("zoom_out", 10.5f, 9.5f),
    )
    fun aosp(t: Int): Aosp? = aospForType[t]
}
