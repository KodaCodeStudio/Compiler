#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

use tao::{
    dpi::{LogicalPosition, LogicalSize},
    event::{Event, WindowEvent},
    event_loop::{ControlFlow, EventLoopBuilder, EventLoopProxy},
    window::{Window, WindowBuilder},
};
use wry::{PageLoadEvent, Rect, WebView, WebViewBuilder};

const BAR: f64 = 84.0;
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
const HOME: &str = r#"<body style="margin:0;height:100vh;display:grid;place-items:center;background:#0d0f1a">
<h1 style="font:300 72px 'Segoe UI',sans-serif;color:#eef;text-shadow:0 0 24px #7c6cff,0 0 70px #7c6cff">MiD</h1>"#;

enum Msg {
    Ui(String),
    Open(String),
    Title(u32, String),
    Url(u32, String),
}

struct Tab {
    id: u32,
    view: WebView,
    title: String,
    url: String,
}

fn rect(w: &Window, top: f64, height: Option<f64>) -> Rect {
    let s: LogicalSize<f64> = w.inner_size().to_logical(w.scale_factor());
    Rect {
        position: LogicalPosition::new(0.0, top).into(),
        size: LogicalSize::new(s.width, height.unwrap_or((s.height - top).max(0.0))).into(),
    }
}

#[allow(unused_mut)]
fn builder(w: &Window) -> WebViewBuilder<'_> {
    let mut b = WebViewBuilder::new_as_child(w);
    #[cfg(windows)]
    {
        use wry::WebViewBuilderExtWindows;
        let rules: Vec<String> = AD_HOSTS
            .iter()
            .flat_map(|h| [format!("MAP {h} 0.0.0.0"), format!("MAP *.{h} 0.0.0.0")])
            .collect();
        b = b.with_additional_browser_args(format!(
            "--disable-features=msWebOOUI,msPdfOOUI --enable-quic --host-resolver-rules=\"{}\"",
            rules.join(",")
        ));
    }
    b
}

fn new_tab(w: &Window, p: &EventLoopProxy<Msg>, id: u32, url: &str) -> wry::Result<Tab> {
    let (t, l, n) = (p.clone(), p.clone(), p.clone());
    let b = builder(w)
        .with_bounds(rect(w, BAR, None))
        .with_initialization_script(PAGE_JS)
        .with_document_title_changed_handler(move |s| {
            let _ = t.send_event(Msg::Title(id, s));
        })
        .with_on_page_load_handler(move |e, u| {
            if matches!(e, PageLoadEvent::Started) {
                let _ = l.send_event(Msg::Url(id, u));
            }
        })
        .with_new_window_req_handler(move |u| {
            let _ = n.send_event(Msg::Open(u));
            false
        });
    let view = if url.is_empty() { b.with_html(HOME) } else { b.with_url(url) }.build()?;
    Ok(Tab { id, view, title: "New tab".into(), url: url.into() })
}

fn sync(ui: &WebView, tabs: &[Tab], active: usize) {
    let list: Vec<_> = tabs.iter().map(|t| serde_json::json!({"id": t.id, "title": t.title})).collect();
    let url = &tabs[active].url;
    let url = if url.starts_with("http") { url.as_str() } else { "" };
    let state = serde_json::json!({"tabs": list, "active": tabs[active].id, "url": url});
    let _ = ui.evaluate_script(&format!("render({state})"));
}

fn show(tabs: &[Tab], active: usize) {
    for (i, t) in tabs.iter().enumerate() {
        let _ = t.view.set_visible(i == active);
    }
}

fn main() -> wry::Result<()> {
    let events = EventLoopBuilder::<Msg>::with_user_event().build();
    let proxy = events.create_proxy();
    let window = WindowBuilder::new()
        .with_title("MiD Browser")
        .with_inner_size(LogicalSize::new(1200.0, 800.0))
        .with_min_inner_size(LogicalSize::new(560.0, 400.0))
        .build(&events)
        .expect("window");

    let p = proxy.clone();
    let ui = builder(&window)
        .with_bounds(rect(&window, 0.0, Some(BAR)))
        .with_html(include_str!("ui.html"))
        .with_ipc_handler(move |r| {
            let _ = p.send_event(Msg::Ui(r.body().clone()));
        })
        .build()?;

    let mut tabs = vec![new_tab(&window, &proxy, 0, "")?];
    let (mut active, mut next) = (0usize, 1u32);

    events.run(move |event, _, flow| {
        *flow = ControlFlow::Wait;
        match event {
            Event::WindowEvent { event: WindowEvent::CloseRequested, .. } => *flow = ControlFlow::Exit,
            Event::WindowEvent { event: WindowEvent::Resized(_), .. } => {
                let _ = ui.set_bounds(rect(&window, 0.0, Some(BAR)));
                for t in &tabs {
                    let _ = t.view.set_bounds(rect(&window, BAR, None));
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
                        }
                    }
                    Msg::Ui(m) => {
                        let (cmd, arg) = m.split_once(' ').unwrap_or((&m, ""));
                        match cmd {
                            "go" => { let _ = tabs[active].view.load_url(arg); }
                            "back" => { let _ = tabs[active].view.evaluate_script("history.back()"); }
                            "forward" => { let _ = tabs[active].view.evaluate_script("history.forward()"); }
                            "reload" => { let _ = tabs[active].view.evaluate_script("location.reload()"); }
                            "new" => open = Some(String::new()),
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
                    if let Ok(t) = new_tab(&window, &proxy, next, &u) {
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
