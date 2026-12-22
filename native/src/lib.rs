use jni::objects::{JObject, JString};
use jni::sys::{jboolean, jfloat, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use std::fs;
use std::process::Command;
use std::thread;
use std::time::Duration;

fn read_cpu_counters() -> Option<(u64, u64)> {
    let data = fs::read_to_string("/proc/stat").ok()?;
    let line = data.lines().next()?;
    let mut values = line.split_whitespace();
    if values.next()? != "cpu" {
        return None;
    }
    let counters: Vec<u64> = values.filter_map(|v| v.parse::<u64>().ok()).collect();
    if counters.len() < 4 {
        return None;
    }
    let total = counters.iter().copied().sum::<u64>();
    let idle = counters.get(3).copied().unwrap_or(0)
        .saturating_add(counters.get(4).copied().unwrap_or(0));
    Some((total, idle))
}

fn cpu_percent() -> f32 {
    let Some((total_a, idle_a)) = read_cpu_counters() else { return 0.0; };
    thread::sleep(Duration::from_millis(180));
    let Some((total_b, idle_b)) = read_cpu_counters() else { return 0.0; };
    let total_delta = total_b.saturating_sub(total_a);
    let idle_delta = idle_b.saturating_sub(idle_a);
    if total_delta == 0 { return 0.0; }
    let busy = total_delta.saturating_sub(idle_delta);
    ((busy as f64 / total_delta as f64) * 100.0).clamp(0.0, 100.0) as f32
}

fn valid_component(value: &str) -> bool {
    let Some((package, class)) = value.split_once('/') else { return false; };
    if package.is_empty() || class.is_empty() || class.starts_with('/') {
        return false;
    }
    let valid = |part: &str| {
        part.chars().all(|c| c.is_ascii_alphanumeric() || c == '.' || c == '_' || c == '$')
    };
    package.contains('.') && valid(package) && valid(class) && !value.contains(' ')
}

fn root_is_available() -> bool {
    Command::new("su")
        .args(["-c", "id"])
        .output()
        .map(|output| output.status.success())
        .unwrap_or(false)
}

fn set_receiver(component: &str, enabled: bool) -> String {
    if !valid_component(component) {
        return "Invalid receiver identifier".to_string();
    }
    let command = if enabled {
        format!("pm enable --user 0 {component}")
    } else {
        format!("pm disable-user --user 0 {component}")
    };
    match Command::new("su").args(["-c", &command]).output() {
        Ok(output) if output.status.success() => "OK".to_string(),
        Ok(output) => {
            let detail = String::from_utf8_lossy(&output.stderr).trim().to_string();
            if detail.is_empty() { "Root command was rejected".to_string() } else { detail }
        }
        Err(error) => format!("Unable to start su: {error}"),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_kodacode_taskmanager_RustBridge_cpuPercent(
    _env: JNIEnv<'_>, _this: JObject<'_>
) -> jfloat {
    cpu_percent()
}

#[no_mangle]
pub extern "system" fn Java_com_kodacode_taskmanager_RustBridge_rootAvailable(
    _env: JNIEnv<'_>, _this: JObject<'_>
) -> jboolean {
    if root_is_available() { JNI_TRUE } else { JNI_FALSE }
}

#[no_mangle]
pub extern "system" fn Java_com_kodacode_taskmanager_RustBridge_setReceiverEnabled(
    mut env: JNIEnv<'_>,
    _this: JObject<'_>,
    component: JString<'_>,
    enabled: jboolean,
) -> jni::sys::jstring {
    let component_value: String = match env.get_string(&component) {
        Ok(value) => value.into(),
        Err(_) => return std::ptr::null_mut(),
    };
    let result = set_receiver(&component_value, enabled != JNI_FALSE);
    env.new_string(result)
        .map(|value| value.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[cfg(test)]
mod tests {
    use super::{read_cpu_counters, valid_component};

    #[test]
    fn accepts_a_component_name() {
        assert!(valid_component("com.example.app/com.example.app.BootReceiver"));
        assert!(valid_component("com.example.app/.BootReceiver"));
    }

    #[test]
    fn rejects_shell_metacharacters() {
        assert!(!valid_component("com.example.app/.Receiver;id"));
        assert!(!valid_component("com.example.app/.Receiver with-space"));
        assert!(!valid_component("com.example.app"));
    }

    #[test]
    fn reads_system_cpu_counters_when_available() {
        if std::path::Path::new("/proc/stat").exists() {
            assert!(read_cpu_counters().is_some());
        }
    }
}
