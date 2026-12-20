"""Generate 8 Play Store phone marketing screenshots (1080x1920, 24-bit PNG, no alpha) from real captures."""

from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path

from render_utils import image_to_data_uri, render_html_to_png

PROJECT_ROOT = Path(__file__).resolve().parents[2]
PUB_DIR = PROJECT_ROOT / "Google_Play_Publishing"
SCREENSHOTS_DIR = PUB_DIR / "03_Screenshots"
RAW_DIR = SCREENSHOTS_DIR / "Raw_Screenshots"
PHONE_OUT = SCREENSHOTS_DIR / "Phone"


@dataclass(frozen=True)
class MarketingSlide:
    index: int
    raw_filename: str
    eyebrow: str
    headline: str
    subheadline: str
    theme_variant: str  # ocean | aqua | slate | teal


PHONE_SLIDES = [
    MarketingSlide(
        index=1,
        raw_filename="phone_01_dashboard.png",
        eyebrow="100% OFFLINE • ZERO CLOUD",
        headline="Stay Perfectly\nHydrated Every Day",
        subheadline="Real-time fluid wave gauge, quick-add presets & total privacy.",
        theme_variant="ocean",
    ),
    MarketingSlide(
        index=2,
        raw_filename="phone_02_dashboard_ai_logs.png",
        eyebrow="MAIN DASHBOARD",
        headline="Live Pacing &\nInstant Intake Logs",
        subheadline="Track Momentum score, repeat drinks in one tap & see effective mL.",
        theme_variant="aqua",
    ),
    MarketingSlide(
        index=3,
        raw_filename="phone_04_calculator.png",
        eyebrow="SCIENTIFIC TARGETS",
        headline="Built Around Your\nBody & Climate",
        subheadline="Adjusts for weight, workouts, heat stress & hardware step count.",
        theme_variant="teal",
    ),
    MarketingSlide(
        index=4,
        raw_filename="phone_05_reminders.png",
        eyebrow="SMART REMINDERS",
        headline="Adaptive Alerts\nBefore Bedtime",
        subheadline="AI Cadence Advisor spaces refills neatly inside your wake window.",
        theme_variant="ocean",
    ),
    MarketingSlide(
        index=5,
        raw_filename="phone_03_ai_coach.png",
        eyebrow="ON-DEVICE HYDRAAI",
        headline="Your Personal AI\nHydration Coach",
        subheadline="Sweat-loss recovery, coffee pairing & natural-language drink logging.",
        theme_variant="slate",
    ),
    MarketingSlide(
        index=6,
        raw_filename="phone_08_settings_dark.png",
        eyebrow="PERSONALISATION",
        headline="13 Languages.\nSleek Dark Mode.",
        subheadline="Custom containers, Metric/Imperial units & local JSON/CSV export.",
        theme_variant="slate",
    ),
    MarketingSlide(
        index=7,
        raw_filename="phone_06_history_charts.png",
        eyebrow="HABIT ANALYTICS",
        headline="Spot Trends &\nProtect Your Streak",
        subheadline="30-day AI pattern insights with interactive bar charts.",
        theme_variant="aqua",
    ),
    MarketingSlide(
        index=8,
        raw_filename="phone_07_history_heatmap.png",
        eyebrow="COMPLETE EXPERIENCE",
        headline="Master Long-Term\nConsistency",
        subheadline="28-day goal heatmap & beverage hydration efficiency breakdown.",
        theme_variant="teal",
    ),
]


THEME_STYLES = {
    "ocean": {
        "bg": "linear-gradient(165deg, #003145 0%, #006783 55%, #008B8C 100%)",
        "title": "#FFFFFF",
        "accent": "#7DD3FC",
        "sub": "rgba(235, 248, 255, 0.88)",
        "pill_bg": "rgba(255, 255, 255, 0.14)",
        "pill_border": "rgba(189, 233, 255, 0.35)",
        "pill_text": "#E0F7FF",
        "frame_border": "rgba(125, 211, 252, 0.42)",
        "wave": "#66D3FF",
    },
    "aqua": {
        "bg": "linear-gradient(165deg, #EDF8FD 0%, #CFEFFF 58%, #B2E4FA 100%)",
        "title": "#062A3A",
        "accent": "#006783",
        "sub": "#284B5C",
        "pill_bg": "#FFFFFF",
        "pill_border": "#9BD9F2",
        "pill_text": "#006783",
        "frame_border": "rgba(0, 103, 131, 0.25)",
        "wave": "#006783",
    },
    "teal": {
        "bg": "linear-gradient(165deg, #004248 0%, #006A6A 55%, #0A8496 100%)",
        "title": "#FFFFFF",
        "accent": "#9CF1F0",
        "sub": "rgba(236, 253, 252, 0.88)",
        "pill_bg": "rgba(255, 255, 255, 0.14)",
        "pill_border": "rgba(156, 241, 240, 0.36)",
        "pill_text": "#E6FFFE",
        "frame_border": "rgba(156, 241, 240, 0.42)",
        "wave": "#9CF1F0",
    },
    "slate": {
        "bg": "radial-gradient(circle at 50% 24%, #0E3B4F 0%, #081A24 58%, #040D13 100%)",
        "title": "#F5FBFF",
        "accent": "#66D3FF",
        "sub": "#B3CEDC",
        "pill_bg": "rgba(102, 211, 255, 0.14)",
        "pill_border": "rgba(102, 211, 255, 0.38)",
        "pill_text": "#7DD3FC",
        "frame_border": "rgba(102, 211, 255, 0.45)",
        "wave": "#22D3EE",
    },
}


def build_phone_slide_html(slide: MarketingSlide, shot_uri: str, width: int = 1080, height: int = 1920) -> str:
    t = THEME_STYLES[slide.theme_variant]
    headline_html = "<br/>".join(slide.headline.split("\n"))
    return f"""<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: {width}px;
    height: {height}px;
    overflow: hidden;
    font-family: "Segoe UI", "Roboto", Arial, sans-serif;
    background: {t['bg']};
  }}
  .page {{
    position: relative;
    width: {width}px;
    height: {height}px;
    padding: 84px 72px 0 72px;
    display: flex;
    flex-direction: column;
    align-items: center;
  }}
  .deco {{
    position: absolute;
    inset: 0;
    z-index: 0;
    pointer-events: none;
  }}
  .header {{
    position: relative;
    z-index: 2;
    width: 100%;
    text-align: center;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 22px;
  }}
  .eyebrow {{
    display: inline-block;
    background: {t['pill_bg']};
    border: 2px solid {t['pill_border']};
    color: {t['pill_text']};
    padding: 10px 26px;
    border-radius: 999px;
    font-size: 23px;
    font-weight: 700;
    letter-spacing: 1.8px;
    text-transform: uppercase;
  }}
  h1 {{
    font-size: 74px;
    line-height: 1.09;
    font-weight: 800;
    letter-spacing: -1.1px;
    color: {t['title']};
  }}
  .sub {{
    font-size: 31px;
    line-height: 1.38;
    font-weight: 500;
    color: {t['sub']};
    max-width: 880px;
  }}
  .device-wrap {{
    position: relative;
    z-index: 2;
    margin-top: 56px;
    width: 720px;
    height: 1520px;
    display: flex;
    justify-content: center;
  }}
  .device-bezel {{
    position: relative;
    width: 684px;
    height: 1500px;
    background: #0A141B;
    border-radius: 68px;
    padding: 18px;
    border: 4px solid {t['frame_border']};
    box-shadow: 0 40px 90px rgba(0, 12, 22, 0.42);
    overflow: hidden;
  }}
  .speaker-pill {{
    position: absolute;
    top: 28px;
    left: 50%;
    transform: translateX(-50%);
    width: 112px;
    height: 10px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.16);
    z-index: 4;
  }}
  .screen-img {{
    width: 100%;
    height: 100%;
    border-radius: 52px;
    object-fit: cover;
    object-position: top center;
    display: block;
  }}
</style>
</head>
<body>
  <div class="page">
    <svg class="deco" viewBox="0 0 {width} {height}" width="{width}" height="{height}">
      <circle cx="540" cy="1120" r="480" fill="{t['wave']}" opacity="0.10"/>
      <circle cx="540" cy="1120" r="360" fill="none" stroke="{t['wave']}" stroke-opacity="0.16" stroke-width="3"/>
      <path d="M0 1620 Q270 1530 540 1620 T1080 1580 L1080 1920 L0 1920 Z" fill="{t['wave']}" opacity="0.10"/>
    </svg>
    <div class="header">
      <div class="eyebrow">{slide.eyebrow}</div>
      <h1>{headline_html}</h1>
      <p class="sub">{slide.subheadline}</p>
    </div>
    <div class="device-wrap">
      <div class="device-bezel">
        <div class="speaker-pill"></div>
        <img class="screen-img" src="{shot_uri}" alt="HydraPulse screen {slide.index}"/>
      </div>
    </div>
  </div>
</body>
</html>"""


def process_category(prefix: str, out_dir: Path, width: int, height: int) -> int:
    generated = 0
    for slide in PHONE_SLIDES:
        raw_name = slide.raw_filename.replace("phone_", f"{prefix}_", 1)
        raw_path = RAW_DIR / raw_name
        if not raw_path.is_file():
            continue
        out_path = out_dir / f"screenshot_{slide.index:02d}.png"
        html = build_phone_slide_html(slide, image_to_data_uri(raw_path), width=width, height=height)
        render_html_to_png(html, out_path, width, height, keep_alpha=False)
        print(f"Generated {prefix} slide: {out_path.name} ({out_path.stat().st_size // 1024} KB)")
        generated += 1
    return generated


def main() -> None:
    PHONE_OUT.mkdir(parents=True, exist_ok=True)
    phone_count = process_category("phone", PHONE_OUT, 1080, 1920)
    print(f"Phone marketing screenshots generated: {phone_count}/8")

    # Automatically process Tablet 7", Tablet 10", and Foldable raw captures if present
    t7_count = process_category("tablet_7", SCREENSHOTS_DIR / "Tablet_7_Inch", 1200, 1920)
    t10_count = process_category("tablet_10", SCREENSHOTS_DIR / "Tablet_10_Inch", 1600, 2560)
    fold_count = process_category("foldable", SCREENSHOTS_DIR / "Foldable", 1800, 1800)
    if t7_count == 0:
        print("Skipped Tablet_7_Inch marketing generation (no genuine tablet_7 raw screenshots present).")
    if t10_count == 0:
        print("Skipped Tablet_10_Inch marketing generation (no genuine tablet_10 raw screenshots present).")
    if fold_count == 0:
        print("Skipped Foldable marketing generation (no genuine foldable raw screenshots present).")


if __name__ == "__main__":
    main()
