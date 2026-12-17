//! Pemetaan Sensitivity/DPI/Acceleration ke pointer speed Android (-7..7).
//! Rumus dpiOffset dan arti Level Acceleration berstatus [usul]; belum dikonfirmasi pemilik produk.

fn dpi_offset(dpi: i32) -> i32 {
    let d = dpi.clamp(400, 3200) as f64;
    let v = if d <= 1600.0 { -3.0 + 3.0 * (d - 400.0) / 1200.0 } else { 3.0 * (d - 1600.0) / 1600.0 };
    v.round() as i32
}

/// Level 1..10 -> -2..+2 (5 = netral). Hanya berlaku bila Acceleration ON. [usul]
fn accel_offset(on: bool, level: i32) -> i32 {
    if on { (level.clamp(1, 10) - 5) / 2 } else { 0 }
}

pub fn map_speed(sensitivity: i32, dpi: i32, accel_on: bool, accel_level: i32) -> i32 {
    (sensitivity + dpi_offset(dpi) + accel_offset(accel_on, accel_level)).clamp(-7, 7)
}
