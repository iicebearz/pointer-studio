//! Preset AOSP Cursors (Apache-2.0). SVG scalable asli, warna asli, tanpa modifikasi path.
//! Sumber: AOSP `frameworks/base/libs/hwui/tests/common/cursors_scalable` (lihat NOTICE di assets).

const PRESETS: &[(&str, &str)] = &[
    ("arrow", include_str!("../assets/presets/aosp/arrow.svg")),
    ("hand", include_str!("../assets/presets/aosp/hand.svg")),
    ("grab", include_str!("../assets/presets/aosp/grab.svg")),
    ("grabbing", include_str!("../assets/presets/aosp/grabbing.svg")),
    ("alias", include_str!("../assets/presets/aosp/alias.svg")),
    ("copy", include_str!("../assets/presets/aosp/copy.svg")),
    ("nodrop", include_str!("../assets/presets/aosp/nodrop.svg")),
    ("context_menu", include_str!("../assets/presets/aosp/context_menu.svg")),
    ("help", include_str!("../assets/presets/aosp/help.svg")),
    ("text", include_str!("../assets/presets/aosp/text.svg")),
    ("vertical_text", include_str!("../assets/presets/aosp/vertical_text.svg")),
    ("handwriting", include_str!("../assets/presets/aosp/handwriting.svg")),
    ("cell", include_str!("../assets/presets/aosp/cell.svg")),
    ("crosshair", include_str!("../assets/presets/aosp/crosshair.svg")),
    ("horizontal_double_arrow", include_str!("../assets/presets/aosp/horizontal_double_arrow.svg")),
    ("vertical_double_arrow", include_str!("../assets/presets/aosp/vertical_double_arrow.svg")),
    ("top_right_diagonal_double_arrow", include_str!("../assets/presets/aosp/top_right_diagonal_double_arrow.svg")),
    ("top_left_diagonal_double_arrow", include_str!("../assets/presets/aosp/top_left_diagonal_double_arrow.svg")),
    ("all_scroll", include_str!("../assets/presets/aosp/all_scroll.svg")),
    ("wait", include_str!("../assets/presets/aosp/wait.svg")),
    ("zoom_in", include_str!("../assets/presets/aosp/zoom_in.svg")),
    ("zoom_out", include_str!("../assets/presets/aosp/zoom_out.svg")),
];

pub fn svg(key: &str) -> Option<&'static str> {
    PRESETS.iter().find(|(id, _)| *id == key).map(|(_, svg)| *svg)
}

pub fn keys() -> impl Iterator<Item = &'static str> {
    PRESETS.iter().map(|(id, _)| *id)
}
