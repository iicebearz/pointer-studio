//! Menyusun SVG 32x32 untuk satu TYPE. Port setia dari fungsi svg() di pointer-studio.html.
//! Semua bentuk digambar sendiri; tanpa karakter atau merek pihak ketiga.

const HAND: &str = "M12 4h5v11l8 2v6l-3 6H12l-6-9 2-2 4 3Z";
const OPEN: &str = "M8 8h4v7h1V4h4v11h1V6h4v10h1v-6h4v13l-4 6H12l-7-9 2-2 3 3Z";
const ARROW: &str = "M5 3V26L11 20L15 29L20 27L16 18H24Z";
const HEAD: &str = "M4 4L15 7A11 11 0 1 1 7 15Z";
const GRABBING: &str = "M8 14h17v9l-4 6h-9l-4-7Z";

/// (path utama, path tambahan tanpa isi)
pub fn preset(id: &str) -> Option<(String, Option<&'static str>)> {
    let glove = format!("{HAND}M11 30h15v1H11Z");
    Some(match id {
        "arrow" => (ARROW.into(), None),
        "ring" => ("M5 5a11 11 0 1 0 .1 0M10 10a4 4 0 1 0 .1 0".into(), None),
        "blob" => ("M5 4C16 3 29 12 26 21S14 31 8 25S2 5 5 4Z".into(), None),
        "tri" => ("M5 3L27 19L5 27Z".into(), None),
        "chev" => ("M4 4L28 12L18 16L14 28Z".into(), None),
        "dia" => ("M4 4L23 10L22 22L10 23Z".into(), None),
        "point" => (HAND.into(), None),
        "open" => (OPEN.into(), None),
        "glove" => (glove, None),
        "neutral" => (HEAD.into(), Some("M14 17h.1M22 17h.1M15 23h6")),
        "smile" => (HEAD.into(), Some("M14 17h.1M22 17h.1M14 22q4 4 8 0")),
        "sleepy" => (HEAD.into(), Some("M12 17h4M20 17h4M16 23h4")),
        _ => return None,
    })
}

fn glyph_path(t: i32) -> Option<&'static str> {
    Some(match t {
        1008 => "M11 5h10M11 27h10M16 5v22",
        1009 => "M5 11v10M27 11v10M5 16h22",
        1022 => "M6 26l2-7L21 6l5 5L13 24Z",
        1006 => "M16 6v20M6 16h20",
        1007 => "M16 3v26M3 16h26",
        1012 => "M16 5a11 11 0 1 0 .1 0M8 8l16 16",
        1013 => "M16 4v24M4 16h24M12 8l4-4 4 4M12 24l4 4 4-4M8 12l-4 4 4 4M24 12l4 4-4 4",
        1004 => "M16 5a11 11 0 1 1-11 11",
        1018 => "M14 4a10 10 0 1 0 .1 0M21 21l7 7M9 14h10M14 9v10",
        1019 => "M14 4a10 10 0 1 0 .1 0M21 21l7 7M9 14h10",
        _ => return None,
    })
}
fn resize_deg(t: i32) -> Option<i32> {
    Some(match t { 1014 => 0, 1015 => 90, 1016 => -45, 1017 => 45, _ => return None })
}
fn badge(t: i32) -> Option<&'static str> {
    Some(match t {
        1001 => "M19 20h6M19 23h6M19 26h6",
        1003 => "M20 21a2 2 0 1 1 2 2v1M22 27h.1",
        1010 => "M19 26q0-5 7-4M23 19l3 3-3 3",
        1011 => "M22 19v8M18 23h8",
        _ => return None, // 1012 sengaja tanpa lencana (sama seperti pratinjau)
    })
}

fn path_o(d: &str, fill: &str, stroke: &str, w: f32) -> String {
    format!(r#"<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{w}" stroke-linejoin="round" stroke-linecap="round"/>"#)
}
fn line(d: &str, f: &str, o: &str) -> String {
    path_o(d, "none", o, 5.5) + &path_o(d, "none", f, 2.5)
}

pub struct Look<'a> {
    pub ty: i32,
    pub preset: Option<&'a str>,
    pub color: &'a str,
    pub auto: Option<(&'a str, &'a str)>,
}

fn variant(color: &str) -> (&'static str, &'static str) {
    match color {
        "cream" => ("#F5F3EF", "#1C1C1E"),
        "taupe" => ("#9E8C84", "#1C1C1E"),
        _ => ("#1C1C1E", "#F5F3EF"),
    }
}

pub fn svg(l: &Look) -> Result<String, String> {
    let wrap = |b: String| format!(r#"<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32">{b}</svg>"#);
    if l.ty == 0 {
        return Ok(wrap(line(glyph_path(1012).unwrap(), "#67645F", "#F5F3EF")));
    }
    let (f, o) = match (l.preset, l.auto) {
        (Some(_), Some(a)) => a,
        (Some(_), None) => variant(l.color),
        _ => variant("charcoal"),
    };
    let p = match l.preset {
        Some(id) => Some(preset(id).ok_or_else(|| format!("bentuk tidak dikenal: {id}"))?),
        None => None,
    };
    let shape = |p: &(String, Option<&str>)| {
        path_o(&p.0, f, o, 2.0) + &p.1.map(|e| path_o(e, "none", o, 2.0)).unwrap_or_default()
    };
    let glyph = match (glyph_path(l.ty), resize_deg(l.ty)) {
        (Some(g), _) => line(g, f, o),
        (None, Some(d)) => format!(
            r#"<g transform="rotate({d} 16 16)">{}</g>"#,
            line("M4 16h24M9 11l-5 5 5 5M23 11l5 5-5 5", f, o)
        ),
        _ => String::new(),
    };
    let mut body = if !glyph.is_empty() {
        let badge_shape = p.as_ref().map(|p| format!(r#"<g transform="translate(18 18) scale(.42)">{}</g>"#, shape(p))).unwrap_or_default();
        glyph + &badge_shape
    } else if let Some(p) = &p {
        shape(p)
    } else {
        let d = match l.ty { 1002 => HAND, 1020 => OPEN, 1021 => GRABBING, _ => ARROW };
        path_o(d, f, o, 2.0)
    };
    if let Some(b) = badge(l.ty) {
        body += &format!(r#"<circle cx="22" cy="23" r="8" fill="{o}"/>"#);
        body += &path_o(b, "none", f, 2.0);
    }
    Ok(wrap(body))
}
