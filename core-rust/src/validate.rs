use resvg::usvg;

pub const OK: i32 = 0;
pub const EMPTY: i32 = 1;
pub const UNSUPPORTED: i32 = 2;
pub const DECODE_FAILED: i32 = 3;
pub const TOO_LARGE: i32 = 4;
pub const MAX_SIDE: u32 = 256;

fn is_svg(b: &[u8]) -> bool {
    let head = String::from_utf8_lossy(&b[..b.len().min(512)]);
    let t = head.trim_start();
    t.starts_with("<svg") || t.starts_with("<?xml")
}

/// 0 = valid. PNG/WebP/SVG, sisi terpanjang <= 256 px.
pub fn validate(bytes: &[u8]) -> i32 {
    if bytes.is_empty() {
        return EMPTY;
    }
    let side = if is_svg(bytes) {
        match usvg::Tree::from_data(bytes, &usvg::Options::default()) {
            Ok(t) => t.size().width().max(t.size().height()).ceil() as u32,
            Err(_) => return DECODE_FAILED,
        }
    } else {
        match image::guess_format(bytes) {
            Ok(image::ImageFormat::Png) | Ok(image::ImageFormat::WebP) => {}
            _ => return UNSUPPORTED,
        }
        match image::ImageReader::new(std::io::Cursor::new(bytes)).with_guessed_format().map(|r| r.into_dimensions()) {
            Ok(Ok((w, h))) => w.max(h),
            _ => return DECODE_FAILED,
        }
    };
    if side > MAX_SIDE { TOO_LARGE } else { OK }
}
