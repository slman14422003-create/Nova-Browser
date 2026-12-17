use adblock::lists::ParseOptions;
use adblock::request::Request;
use adblock::{Engine, FilterSet};
use jni::objects::{JObject, JString};
use jni::sys::{jboolean, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use std::panic::{catch_unwind, AssertUnwindSafe};
use std::sync::RwLock;

static ENGINE: RwLock<Option<Engine>> = RwLock::new(None);

fn text(env: &mut JNIEnv, value: &JString) -> String {
    env.get_string(value).map(|s| s.into()).unwrap_or_default()
}

fn flag(value: bool) -> jboolean {
    if value { JNI_TRUE } else { JNI_FALSE }
}

fn install(engine: Engine) -> bool {
    match ENGINE.write() {
        Ok(mut slot) => {
            *slot = Some(engine);
            true
        }
        Err(_) => false,
    }
}

#[no_mangle]
pub extern "system" fn Java_com_nova_browser_AdblockNative_restore<'l>(
    mut env: JNIEnv<'l>,
    _this: JObject<'l>,
    cache: JString<'l>,
) -> jboolean {
    let path = text(&mut env, &cache);
    flag(catch_unwind(|| {
        let Ok(bytes) = std::fs::read(&path) else { return false };
        let mut engine = Engine::default();
        engine.deserialize(&bytes).is_ok() && install(engine)
    })
    .unwrap_or(false))
}

#[no_mangle]
pub extern "system" fn Java_com_nova_browser_AdblockNative_compile<'l>(
    mut env: JNIEnv<'l>,
    _this: JObject<'l>,
    rules: JString<'l>,
    cache: JString<'l>,
) -> jboolean {
    let rules = text(&mut env, &rules);
    let path = text(&mut env, &cache);
    flag(catch_unwind(move || {
        let mut set = FilterSet::new(false);
        set.add_filter_list(rules, ParseOptions::default());
        let engine = Engine::new_with_filter_set(set);
        let temp = format!("{path}.tmp");
        if std::fs::write(&temp, engine.serialize()).is_ok() {
            let _ = std::fs::rename(&temp, &path);
        }
        install(engine)
    })
    .unwrap_or(false))
}

#[no_mangle]
pub extern "system" fn Java_com_nova_browser_AdblockNative_matches<'l>(
    mut env: JNIEnv<'l>,
    _this: JObject<'l>,
    url: JString<'l>,
    source: JString<'l>,
    kind: JString<'l>,
    method: JString<'l>,
) -> jboolean {
    let url = text(&mut env, &url);
    let source = text(&mut env, &source);
    let kind = text(&mut env, &kind);
    let method = text(&mut env, &method);
    flag(catch_unwind(AssertUnwindSafe(|| {
        let Ok(slot) = ENGINE.read() else { return false };
        let Some(engine) = slot.as_ref() else { return false };
        let Ok(request) = Request::new(&url, &source, &kind, &method) else { return false };
        engine.check_network_request(&request).should_block()
    }))
    .unwrap_or(false))
}

#[no_mangle]
pub extern "system" fn Java_com_nova_browser_AdblockNative_styles<'l>(
    mut env: JNIEnv<'l>,
    _this: JObject<'l>,
    url: JString<'l>,
) -> jstring {
    let url = text(&mut env, &url);
    let css = catch_unwind(AssertUnwindSafe(|| {
        let Ok(slot) = ENGINE.read() else { return String::new() };
        let Some(engine) = slot.as_ref() else { return String::new() };
        engine
            .url_cosmetic_resources(&url)
            .hide_selectors
            .iter()
            .take(3000)
            .map(|selector| format!("{selector}{{display:none!important}}\n"))
            .collect()
    }))
    .unwrap_or_default();
    env.new_string(css)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}
