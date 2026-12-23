#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

use tao::{
    dpi::{LogicalPosition, LogicalSize},
    event::{Event, WindowEvent},
    event_loop::{ControlFlow, EventLoopBuilder, EventLoopProxy},
    window::{Icon, Window, WindowBuilder},
};
use std::{borrow::Cow, path::PathBuf};
use wry::{http::Response, PageLoadEvent, Rect, WebContext, WebView, WebViewBuilder};

const TOP: f64 = 86.0;
const NAV: f64 = 48.0;
const SIDE: f64 = 210.0;
const AD_HOSTS: &[&str] = &[
    "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
    "google-analytics.com", "adnxs.com", "adsrvr.org", "amazon-adsystem.com", "taboola.com",
    "outbrain.com", "criteo.com", "criteo.net", "pubmatic.com", "rubiconproject.com", "openx.net",
    "scorecardresearch.com", "quantserve.com", "moatads.com", "popads.net", "propellerads.com",
    "adform.net", "smartadserver.com", "hotjar.com", "mgid.com",
];
// Hides leftover ad boxes and lazy-loads images and frames.
const PAGE_JS: &str = r#"
addEventListener('DOMContentLoaded', () => {
  const s = document.createElement('style');
  s.textContent = 'ins.adsbygoogle,[id^="google_ads"],[id^="div-gpt-ad"],.ad-banner,.ad-container,.advertisement{display:none!important}';
  document.head.appendChild(s);
  document.querySelectorAll('img:not([loading]),iframe:not([loading])').forEach(e => {
    if (e.getBoundingClientRect().top > innerHeight * 2) e.loading = 'lazy';
  });
});
"#;
const HOME: &str = r##"<meta charset="utf-8"><title>New tab</title><body style="margin:0;height:100vh;display:grid;place-items:center;background:#0d0f1a;font-family:'Segoe UI',sans-serif;color:#eef">
<h1 style="font-weight:300;font-size:72px;text-shadow:0 0 24px #3b8cff,0 0 70px #3b8cff">MiD</h1>
<small style="position:fixed;right:16px;bottom:12px;opacity:.55">by Muhammad Taimoor</small>"##;

enum Msg {
    Ui(String),
    Open(String),
    Title(u32, String),
    Url(u32, String),
    Done(u32),
}

struct Tab {
    id: u32,
    view: WebView,
    title: String,
    url: String,
    loading: bool,
}

fn page_rect(w: &Window, side: bool) -> Rect {
    let s: LogicalSize<f64> = w.inner_size().to_logical(w.scale_factor());
    let (x, y) = if side { (SIDE, NAV) } else { (0.0, TOP) };
    Rect {
        position: LogicalPosition::new(x, y).into(),
        size: LogicalSize::new((s.width - x).max(0.0), (s.height - y).max(0.0)).into(),
    }
}

fn full_rect(w: &Window) -> Rect {
    Rect { position: LogicalPosition::new(0.0, 0.0).into(), size: w.inner_size().into() }
}

// One fixed profile folder: cookies, logins and cache survive restarts and app updates.
fn profile() -> PathBuf {
    let base = std::env::var_os("LOCALAPPDATA")
        .or_else(|| std::env::var_os("HOME"))
        .map(PathBuf::from)
        .unwrap_or_else(std::env::temp_dir);
    base.join("MiD Browser")
}

#[allow(unused_mut)]
fn builder<'a>(w: &'a Window, ctx: &'a mut WebContext) -> WebViewBuilder<'a> {
    let mut b = WebViewBuilder::new_as_child(w).with_web_context(ctx);
    #[cfg(windows)]
    {
        use wry::WebViewBuilderExtWindows;
        let rules: Vec<String> = AD_HOSTS
            .iter()
            .flat_map(|h| [format!("MAP {h} 0.0.0.0"), format!("MAP *.{h} 0.0.0.0")])
            .collect();
        b = b.with_additional_browser_args(format!(
            "--disable-features=msWebOOUI,msPdfOOUI --enable-quic --enable-gpu-rasterization --enable-zero-copy --disk-cache-size=536870912 --host-resolver-rules=\"{}\"",
            rules.join(",")
        ));
    }
    b
}

fn new_tab(w: &Window, ctx: &mut WebContext, p: &EventLoopProxy<Msg>, id: u32, url: &str, side: bool) -> wry::Result<Tab> {
    let (t, l, n) = (p.clone(), p.clone(), p.clone());
    let b = builder(w, ctx)
        .with_bounds(page_rect(w, side))
        .with_initialization_script(PAGE_JS)
        .with_document_title_changed_handler(move |s| {
            let _ = t.send_event(Msg::Title(id, s));
        })
        .with_on_page_load_handler(move |e, u| {
            let _ = l.send_event(match e {
                PageLoadEvent::Started => Msg::Url(id, u),
                PageLoadEvent::Finished => Msg::Done(id),
            });
        })
        .with_new_window_req_handler(move |u| {
            let _ = n.send_event(Msg::Open(u));
            false
        });
    let view = if url.is_empty() { b.with_html(HOME) } else { b.with_url(url) }.build()?;
    Ok(Tab { id, view, title: "New tab".into(), url: url.into(), loading: !url.is_empty() })
}

fn quote(s: &str) -> String {
    let mut o = String::from("\"");
    for c in s.chars() {
        match c {
            '"' | '\\' => { o.push('\\'); o.push(c); }
            c if c < ' ' || c == '\u{2028}' || c == '\u{2029}' => o.push_str(&format!("\\u{:04x}", c as u32)),
            c => o.push(c),
        }
    }
    o.push('"');
    o
}

fn sync(ui: &WebView, tabs: &[Tab], active: usize) {
    let list: Vec<String> = tabs
        .iter()
        .map(|t| {
            let url = if t.url.starts_with("http") { t.url.as_str() } else { "" };
            format!("{{\"id\":{},\"title\":{},\"url\":{},\"loading\":{}}}", t.id, quote(&t.title), quote(url), t.loading)
        })
        .collect();
    let _ = ui.evaluate_script(&format!("render([{}],{})", list.join(","), tabs[active].id));
}

fn show(tabs: &[Tab], active: usize) {
    for (i, t) in tabs.iter().enumerate() {
        let _ = t.view.set_visible(i == active);
    }
    let _ = tabs[active].view.focus();
}

fn icon() -> Option<Icon> {
    let mut px = Vec::with_capacity(64 * 64 * 4);
    for y in 0..64 {
        for x in 0..64 {
            let d = ((x as f32 - 31.5).powi(2) + (y as f32 - 31.5).powi(2)).sqrt();
            let a = if d < 10.0 || (20.0..28.0).contains(&d) { 255 } else { 0 };
            px.extend_from_slice(&[59, 140, 255, a]);
        }
    }
    Icon::from_rgba(px, 64, 64).ok()
}

fn main() -> wry::Result<()> {
    let events = EventLoopBuilder::<Msg>::with_user_event().build();
    let proxy = events.create_proxy();
    let window = WindowBuilder::new()
        .with_title("MiD Browser")
        .with_window_icon(icon())
        .with_inner_size(LogicalSize::new(1200.0, 800.0))
        .with_min_inner_size(LogicalSize::new(560.0, 400.0))
        .build(&events)
        .expect("window");

    let mut ctx = WebContext::new(Some(profile()));
    let p = proxy.clone();
    let ui = builder(&window, &mut ctx)
        .with_bounds(full_rect(&window))
        .with_custom_protocol("mid".into(), |_| {
            Response::builder()
                .header("Content-Type", "text/html; charset=utf-8")
                .body(Cow::Borrowed(&include_bytes!("ui.html")[..]))
                .expect("ui")
        })
        .with_url("mid://localhost/")
        .with_ipc_handler(move |r| {
            let _ = p.send_event(Msg::Ui(r.body().clone()));
        })
        .build()?;

    let mut side = false;
    let mut zoom = 1.0;
    let mut tabs = vec![new_tab(&window, &mut ctx, &proxy, 0, "", side)?];
    let (mut active, mut next) = (0usize, 1u32);

    events.run(move |event, _, flow| {
        *flow = ControlFlow::Wait;
        match event {
            Event::WindowEvent { event: WindowEvent::CloseRequested, .. } => *flow = ControlFlow::Exit,
            Event::WindowEvent { event: WindowEvent::Resized(_), .. } => {
                let _ = ui.set_bounds(full_rect(&window));
                for t in &tabs {
                    let _ = t.view.set_bounds(page_rect(&window, side));
                }
            }
            Event::UserEvent(msg) => {
                let mut open = None;
                match msg {
                    Msg::Open(u) => open = Some(u),
                    Msg::Title(id, s) => {
                        if let Some(t) = tabs.iter_mut().find(|t| t.id == id) {
                            if !s.is_empty() { t.title = s; }
                        }
                    }
                    Msg::Url(id, u) => {
                        if let Some(t) = tabs.iter_mut().find(|t| t.id == id) {
                            t.url = u;
                            t.loading = true;
                        }
                    }
                    Msg::Done(id) => {
                        if let Some(t) = tabs.iter_mut().find(|t| t.id == id) {
                            t.loading = false;
                        }
                    }
                    Msg::Ui(m) => {
                        let (cmd, arg) = m.split_once(' ').unwrap_or((&m, ""));
                        match cmd {
                            "go" => { let _ = tabs[active].view.load_url(arg); }
                            "back" => { let _ = tabs[active].view.evaluate_script("history.back()"); }
                            "forward" => { let _ = tabs[active].view.evaluate_script("history.forward()"); }
                            "reload" => { let _ = tabs[active].view.evaluate_script("location.reload()"); }
                            "new" => open = Some(arg.to_string()),
                            "home" => {
                                if let Ok(t) = new_tab(&window, &mut ctx, &proxy, next, "", side) {
                                    tabs[active] = t;
                                    next += 1;
                                    show(&tabs, active);
                                }
                            }
                            "stop" => {
                                let _ = tabs[active].view.evaluate_script("stop()");
                                tabs[active].loading = false;
                            }
                            "zoom" => {
                                zoom = if arg == "0" { 1.0 } else { (zoom + arg.parse::<f64>().unwrap_or(0.0)).clamp(0.5, 3.0) };
                                let _ = tabs[active].view.zoom(zoom);
                            }
                            "layout" => {
                                side = arg == "side";
                                for t in &tabs {
                                    let _ = t.view.set_bounds(page_rect(&window, side));
                                }
                            }
                            "ready" => {}
                            "select" => {
                                if let Some(i) = tabs.iter().position(|t| Some(t.id) == arg.parse().ok()) {
                                    active = i;
                                    show(&tabs, active);
                                }
                            }
                            "close" => {
                                if let Some(i) = tabs.iter().position(|t| Some(t.id) == arg.parse().ok()) {
                                    tabs.remove(i);
                                    if tabs.is_empty() {
                                        *flow = ControlFlow::Exit;
                                        return;
                                    }
                                    if i < active || active == tabs.len() { active -= 1; }
                                    show(&tabs, active);
                                }
                            }
                            _ => {}
                        }
                    }
                }
                if let Some(u) = open {
                    if let Ok(t) = new_tab(&window, &mut ctx, &proxy, next, &u, side) {
                        tabs.push(t);
                        next += 1;
                        active = tabs.len() - 1;
                        show(&tabs, active);
                    }
                }
                sync(&ui, &tabs, active);
            }
            _ => {}
        }
    });
}
