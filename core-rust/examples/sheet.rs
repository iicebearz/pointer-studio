//! Lembar kontak 23 TYPE (system) + 12 preset, untuk pemeriksaan visual: cargo run --example sheet -- out.png
use pointer_core::{render, Spec};
fn main() {
    let out = std::env::args().nth(1).unwrap_or("sheet.png".into());
    let types = [1000, 0, 1002, 1020, 1021, 1010, 1011, 1012, 1001, 1003, 1008, 1009, 1022, 1006, 1007, 1014, 1015, 1016, 1017, 1013, 1004, 1018, 1019];
    let shapes = ["arrow", "ring", "blob", "tri", "chev", "dia", "point", "open", "glove", "neutral", "smile", "sleepy"];
    let cell = 80u32;
    let (cols, rows) = (12u32, 4u32);
    let mut img = image::RgbaImage::from_pixel(cols * cell, rows * cell, image::Rgba([239, 236, 230, 255]));
    let mut put = |i: u32, json: String| {
        let r = render(&serde_json::from_str::<Spec>(&json).unwrap(), None).unwrap();
        let (cx, cy) = ((i % cols) * cell + 8, (i / cols) * cell + 8);
        for y in 0..r.h { for x in 0..r.w {
            let k = ((y * r.w + x) * 4) as usize; let a = r.rgba[k + 3] as u32;
            let dst = img.get_pixel_mut(cx + x, cy + y);
            for c in 0..3 { dst[c] = (r.rgba[k + c] as u32 + dst[c] as u32 * (255 - a) / 255) as u8; }
        } }
    };
    for (i, t) in types.iter().enumerate() { put(i as u32, format!(r#"{{"type":{t},"src":"system","sizePx":64}}"#)); }
    for (i, s) in shapes.iter().enumerate() { put(24 + i as u32, format!(r#"{{"type":1000,"src":"preset","shape":"{s}","color":"taupe","sizePx":64}}"#)); }
    for (i, s) in shapes.iter().enumerate() { put(36 + i as u32, format!(r#"{{"type":1008,"src":"preset","shape":"{s}","color":"charcoal","sizePx":64}}"#)); }
    img.save(out).unwrap();
}
