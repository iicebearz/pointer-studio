//! Batas FFI. Tidak ada panic yang lolos ke JVM (catch_unwind); galat = null / kode galat.
use crate::{render, speed, validate, Spec};
use jni::objects::{JByteArray, JIntArray, JObject, JString};
use jni::sys::{jboolean, jbyteArray, jint};
use jni::JNIEnv;
use std::panic::{catch_unwind, AssertUnwindSafe};

fn render_inner(env: &mut JNIEnv, spec: &JString, image: &JByteArray, out: &JIntArray) -> Result<jbyteArray, String> {
    let json: String = env.get_string(spec).map_err(|e| e.to_string())?.into();
    let spec: Spec = serde_json::from_str(&json).map_err(|e| e.to_string())?;
    let up = if image.is_null() { None } else { Some(env.convert_byte_array(image).map_err(|e| e.to_string())?) };
    let r = render::render(&spec, up.as_deref())?;
    env.set_int_array_region(out, 0, &[r.w as i32, r.h as i32, r.hot.0, r.hot.1]).map_err(|e| e.to_string())?;
    Ok(env.byte_array_from_slice(&r.rgba).map_err(|e| e.to_string())?.into_raw())
}

/// Mengembalikan piksel RGBA premultiplied; outInfo = [w, h, hotspotXpx, hotspotYpx]. null bila galat.
#[no_mangle]
pub extern "system" fn Java_com_iicebearz_pointerstudio_core_PointerCore_render(
    mut env: JNIEnv, _this: JObject, spec: JString, image: JByteArray, out: JIntArray,
) -> jbyteArray {
    catch_unwind(AssertUnwindSafe(|| render_inner(&mut env, &spec, &image, &out)))
        .ok()
        .and_then(|r| r.ok())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_iicebearz_pointerstudio_core_PointerCore_mapSpeed(
    _env: JNIEnv, _this: JObject, sensitivity: jint, dpi: jint, accel_on: jboolean, level: jint,
) -> jint {
    catch_unwind(|| speed::map_speed(sensitivity, dpi, accel_on != 0, level)).unwrap_or(0)
}

/// 0 = valid; 1 kosong, 2 format tidak didukung, 3 gagal decode, 4 sisi > 256 px.
#[no_mangle]
pub extern "system" fn Java_com_iicebearz_pointerstudio_core_PointerCore_validateImage(
    env: JNIEnv, _this: JObject, bytes: JByteArray,
) -> jint {
    catch_unwind(AssertUnwindSafe(|| match env.convert_byte_array(&bytes) {
        Ok(b) => validate::validate(&b),
        Err(_) => validate::EMPTY,
    }))
    .unwrap_or(validate::DECODE_FAILED)
}
