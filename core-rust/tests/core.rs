use pointer_core::{render, speed, validate, Spec};

fn arrow(size: u32) -> Spec {
    serde_json::from_str(&format!(
        r#"{{"type":1000,"src":"preset","shape":"arrow","color":"taupe","sizePx":{size},"hot":[0.16,0.12]}}"#
    ))
    .unwrap()
}
fn px(r: &pointer_core::Rendered, x: u32, y: u32) -> [u8; 4] {
    let i = ((y * r.w + x) * 4) as usize;
    [r.rgba[i], r.rgba[i + 1], r.rgba[i + 2], r.rgba[i + 3]]
}
fn png(w: u32, h: u32) -> Vec<u8> {
    let img = image::RgbaImage::from_pixel(w, h, image::Rgba([200, 30, 30, 255]));
    let mut out = std::io::Cursor::new(Vec::new());
    img.write_to(&mut out, image::ImageFormat::Png).unwrap();
    out.into_inner()
}

// ---- speed ----
#[test]
fn speed_dpi_offsets() {
    assert_eq!(speed::map_speed(0, 1600, false, 5), 0);
    assert_eq!(speed::map_speed(0, 400, false, 5), -3);
    assert_eq!(speed::map_speed(0, 3200, false, 5), 3);
    assert_eq!(speed::map_speed(0, 1000, false, 5), -2); // -1.5 dibulatkan menjauhi nol
}
#[test]
fn speed_clamps_and_accel() {
    assert_eq!(speed::map_speed(7, 3200, false, 5), 7);
    assert_eq!(speed::map_speed(-7, 400, false, 5), -7);
    assert_eq!(speed::map_speed(0, 1600, true, 9), 2);
    assert_eq!(speed::map_speed(0, 1600, true, 1), -2);
    assert_eq!(speed::map_speed(0, 1600, true, 5), 0);
    assert_eq!(speed::map_speed(0, 1600, false, 10), 0); // accel OFF: level diabaikan
}

// ---- render ----
#[test]
fn render_size_and_hotspot() {
    let r = render(&arrow(32), None).unwrap();
    assert_eq!((r.w, r.h), (32, 32));
    assert_eq!(r.rgba.len(), 32 * 32 * 4);
    assert_eq!(r.hot, (5, 4)); // 0.16*32=5.12, 0.12*32=3.84
    assert!(px(&r, 8, 10)[3] > 0);
}
#[test]
fn render_opacity() {
    let mut s = arrow(32);
    s.opacity_percent = 50;
    let a = px(&render(&s, None).unwrap(), 8, 10)[3];
    assert!((126..=129).contains(&a), "alpha {a}");
}
#[test]
fn hotspot_edges_are_clamped() {
    for (hx, hy, e) in [(0.0, 0.0, (0, 0)), (1.0, 1.0, (0, 0))] {
        let mut s = arrow(1);
        s.hot = [hx, hy];
        assert_eq!(render(&s, None).unwrap().hot, e);
    }
    let mut s = arrow(32);
    s.hot = [1.0, 1.0];
    assert_eq!(render(&s, None).unwrap().hot, (31, 31));
    s.hot = [0.0, 0.0];
    assert_eq!(render(&s, None).unwrap().hot, (0, 0));
}
#[test]
fn rotation_90_moves_hotspot_and_pixels_clockwise() {
    let mut s = arrow(32);
    s.rotation_deg = 90;
    s.hot = [0.0, 0.0];
    let r = render(&s, None).unwrap();
    assert_eq!((r.w, r.h), (32, 32)); // tanpa pembesaran untuk kelipatan 90
    assert_eq!(r.hot, (31, 0)); // kiri-atas -> kanan-atas (searah jarum jam)
    assert!(px(&r, 21, 8)[3] > 0); // (8,10) -> (31-10, 8)
}
#[test]
fn rotation_45_grows_canvas() {
    let mut s = arrow(32);
    s.rotation_deg = 45;
    s.hot = [0.5, 0.5];
    let r = render(&s, None).unwrap();
    assert_eq!((r.w, r.h), (46, 46));
    assert_eq!(r.hot, (23, 23));
}
#[test]
fn auto_theme_colors_apply_to_preset() {
    let mut s = arrow(32);
    s.auto_colors = Some(["#2A3342".into(), "#DCE4F2".into()]);
    let p = px(&render(&s, None).unwrap(), 8, 10);
    assert_eq!(p, [0x2A, 0x33, 0x42, 255]);
}
#[test]
fn every_type_shape_color_renders() {
    let types = [0, 1000, 1002, 1020, 1021, 1010, 1011, 1012, 1001, 1003, 1008, 1009, 1022, 1006, 1007, 1014, 1015, 1016, 1017, 1013, 1004, 1018, 1019];
    assert_eq!(types.len(), 23);
    let shapes = ["arrow", "ring", "blob", "tri", "chev", "dia", "point", "open", "glove", "neutral", "smile", "sleepy"];
    for t in types {
        let r = render(&serde_json::from_str(&format!(r#"{{"type":{t},"src":"system","sizePx":48}}"#)).unwrap(), None).unwrap();
        assert!(r.rgba.chunks(4).any(|p| p[3] > 0), "type {t} kosong");
        if t == 0 { continue; }
        for sh in shapes {
            for c in ["charcoal", "cream", "taupe"] {
                let s: Spec = serde_json::from_str(&format!(r#"{{"type":{t},"src":"preset","shape":"{sh}","color":"{c}","sizePx":48}}"#)).unwrap();
                assert!(render(&s, None).is_ok(), "{t} {sh} {c}");
            }
        }
    }
}
#[test]
fn unknown_shape_is_error_not_panic() {
    let s: Spec = serde_json::from_str(r#"{"type":1000,"src":"preset","shape":"nope","color":"taupe","sizePx":32}"#).unwrap();
    assert!(render(&s, None).is_err());
}
#[test]
fn every_aosp_asset_renders() {
    let mut n = 0;
    for key in pointer_core::aosp::keys() {
        let s: Spec = serde_json::from_str(&format!(
            r#"{{"type":1000,"src":"aosp","shape":"{key}","sizePx":48,"hot":[0.25,0.2]}}"#
        ))
        .unwrap();
        let r = render(&s, None).unwrap_or_else(|e| panic!("{key}: {e}"));
        assert_eq!((r.w, r.h), (48, 48), "{key}");
        assert!(r.rgba.chunks(4).any(|p| p[3] > 0), "aset AOSP {key} kosong");
        assert!(r.rgba.chunks(4).any(|p| p[3] > 0 && p[..3] != [0, 0, 0]), "aset AOSP {key} tanpa warna asli");
        n += 1;
    }
    assert_eq!(n, 22);
    let bad: Spec = serde_json::from_str(r#"{"type":1000,"src":"aosp","shape":"nope","sizePx":32}"#).unwrap();
    assert!(render(&bad, None).is_err());
}
#[test]
fn upload_is_contained_in_square() {
    let s: Spec = serde_json::from_str(r#"{"type":1000,"src":"upload","sizePx":16,"hot":[0.5,0.5]}"#).unwrap();
    let r = render(&s, Some(&png(20, 10))).unwrap();
    assert_eq!((r.w, r.h), (16, 16));
    assert_eq!(px(&r, 8, 8), [200, 30, 30, 255]); // tengah terisi
    assert_eq!(px(&r, 8, 0)[3], 0); // contain: tepi atas kosong
    assert!(render(&s, None).is_err()); // upload tanpa byte = galat
}

// ---- validate ----
#[test]
fn validate_codes() {
    assert_eq!(validate::validate(&[]), 1);
    assert_eq!(validate::validate(b"bukan gambar"), 2);
    assert_eq!(validate::validate(&png(256, 10)), 0);
    assert_eq!(validate::validate(&png(257, 10)), 4);
    let svg = |w| format!(r#"<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="10"><rect width="5" height="5"/></svg>"#);
    assert_eq!(validate::validate(svg(100).as_bytes()), 0);
    assert_eq!(validate::validate(svg(300).as_bytes()), 4);
    assert_eq!(validate::validate(b"<svg"), 3);
}
