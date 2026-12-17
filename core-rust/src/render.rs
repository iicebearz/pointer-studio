//! Render satu TYPE ke bitmap RGBA premultiplied: raster -> opacity -> rotasi -> hotspot (TECH-STACK 7.3).
use crate::glyph::{self, Look};
use resvg::tiny_skia::{FilterQuality, Pixmap, PixmapPaint, Transform};
use resvg::usvg;
use serde::Deserialize;

#[derive(Deserialize, Debug, Clone)]
#[serde(rename_all = "camelCase")]
pub struct Spec {
    #[serde(rename = "type")]
    pub ty: i32,
    /// "system" (glyph generik, untuk tile), "preset", "aosp", atau "upload"
    #[serde(default = "d_src")]
    pub src: String,
    pub shape: Option<String>,
    #[serde(default = "d_color")]
    pub color: String,
    /// [isi, outline] hex; hanya dipakai untuk preset (Auto-tema)
    pub auto_colors: Option<[String; 2]>,
    pub size_px: u32,
    #[serde(default = "d_100")]
    pub opacity_percent: u32,
    #[serde(default)]
    pub rotation_deg: i32,
    /// fraksi 0..1
    #[serde(default = "d_hot")]
    pub hot: [f32; 2],
}
fn d_src() -> String { "system".into() }
fn d_color() -> String { "charcoal".into() }
fn d_100() -> u32 { 100 }
fn d_hot() -> [f32; 2] { [0.5, 0.5] }

pub struct Rendered {
    pub w: u32,
    pub h: u32,
    pub hot: (i32, i32),
    pub rgba: Vec<u8>,
}

fn raster_svg(tree: &usvg::Tree, s: u32) -> Result<Pixmap, String> {
    let mut pm = Pixmap::new(s, s).ok_or("ukuran tidak valid")?;
    let size = tree.size();
    let k = s as f32 / size.width().max(size.height());
    let (dx, dy) = ((s as f32 - size.width() * k) / 2.0, (s as f32 - size.height() * k) / 2.0);
    resvg::render(tree, Transform::from_scale(k, k).post_translate(dx, dy), &mut pm.as_mut());
    Ok(pm)
}

fn raster_upload(bytes: &[u8], s: u32) -> Result<Pixmap, String> {
    if crate::validate::validate(bytes) != crate::validate::OK {
        return Err("gambar upload tidak valid".into());
    }
    if let Ok(tree) = usvg::Tree::from_data(bytes, &usvg::Options::default()) {
        return raster_svg(&tree, s);
    }
    let img = image::load_from_memory(bytes).map_err(|e| e.to_string())?.to_rgba8();
    let (w, h) = img.dimensions();
    let mut data = img.into_raw();
    for p in data.chunks_mut(4) {
        let a = p[3] as u32;
        for c in &mut p[..3] { *c = ((*c as u32 * a + 127) / 255) as u8; }
    }
    let src = Pixmap::from_vec(data, resvg::tiny_skia::IntSize::from_wh(w, h).ok_or("ukuran 0")?).ok_or("piksel tidak valid")?;
    let k = s as f32 / w.max(h) as f32;
    let mut pm = Pixmap::new(s, s).ok_or("ukuran tidak valid")?;
    let t = Transform::from_scale(k, k).post_translate((s as f32 - w as f32 * k) / 2.0, (s as f32 - h as f32 * k) / 2.0);
    pm.draw_pixmap(0, 0, src.as_ref(), &PixmapPaint { quality: FilterQuality::Bilinear, ..Default::default() }, t, None);
    Ok(pm)
}

pub fn render(spec: &Spec, upload: Option<&[u8]>) -> Result<Rendered, String> {
    let s = spec.size_px.clamp(1, 1024);
    let mut base = if spec.src == "upload" {
        raster_upload(upload.ok_or("upload tanpa byte gambar")?, s)?
    } else if spec.src == "aosp" {
        let key = spec.shape.as_deref().unwrap_or("arrow");
        let svg = crate::aosp::svg(key).ok_or_else(|| format!("preset AOSP tidak dikenal: {key}"))?;
        let tree = usvg::Tree::from_str(svg, &usvg::Options::default()).map_err(|e| e.to_string())?;
        raster_svg(&tree, s)?
    } else {
        let preset = if spec.src == "preset" { Some(spec.shape.as_deref().unwrap_or("arrow")) } else { None };
        let auto = spec.auto_colors.as_ref().filter(|_| preset.is_some()).map(|a| (a[0].as_str(), a[1].as_str()));
        let svg = glyph::svg(&Look { ty: spec.ty, preset, color: &spec.color, auto })?;
        let tree = usvg::Tree::from_str(&svg, &usvg::Options::default()).map_err(|e| e.to_string())?;
        raster_svg(&tree, s)?
    };

    // opacity: premultiplied -> skala semua kanal
    let op = spec.opacity_percent.min(100);
    if op < 100 {
        for b in base.data_mut() { *b = ((*b as u32 * op + 50) / 100) as u8; }
    }

    let deg = spec.rotation_deg.rem_euclid(360);
    let th = (deg as f64).to_radians();
    let sf = s as f64;
    let (sin, cos) = (th.sin(), th.cos());
    let (pm, out) = if deg == 0 {
        (base, s)
    } else {
        let out = ((sf * (cos.abs() + sin.abs())) - 1e-6).ceil() as u32; // epsilon: 90 deg tidak boleh jadi S+1
        let mut pm = Pixmap::new(out, out).ok_or("ukuran tidak valid")?;
        let off = (out as f32 - s as f32) / 2.0;
        let q = if deg % 90 == 0 { FilterQuality::Nearest } else { FilterQuality::Bilinear };
        let t = Transform::from_rotate_at(deg as f32, out as f32 / 2.0, out as f32 / 2.0).pre_translate(off, off);
        pm.draw_pixmap(0, 0, base.as_ref(), &PixmapPaint { quality: q, ..Default::default() }, t, None);
        (pm, out)
    };

    // hotspot: putar relatif ke pusat, lalu bulatkan dan klem ke [0, w-1] x [0, h-1]
    let (rx, ry) = (spec.hot[0] as f64 * sf - sf / 2.0, spec.hot[1] as f64 * sf - sf / 2.0);
    let (hx, hy) = (rx * cos - ry * sin + out as f64 / 2.0, rx * sin + ry * cos + out as f64 / 2.0);
    let clamp = |v: f64| (v.round() as i64).clamp(0, out as i64 - 1) as i32;
    Ok(Rendered { w: out, h: out, hot: (clamp(hx), clamp(hy)), rgba: pm.take() })
}
