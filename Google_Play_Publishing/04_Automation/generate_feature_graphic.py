"""Generate 3 HydraPulse Google Play feature graphic variants (1024x500, 24-bit PNG, no alpha)."""

from __future__ import annotations

import shutil
from pathlib import Path

from render_utils import image_to_data_uri, render_html_to_png

PROJECT_ROOT = Path(__file__).resolve().parents[2]
PUB_DIR = PROJECT_ROOT / "Google_Play_Publishing"
FEATURE_DIR = PUB_DIR / "02_Feature_Graphic"
VARIANTS_DIR = FEATURE_DIR / "variants"
ICON_PATH = PUB_DIR / "01_App_Icon" / "icon_512x512.png"
RAW_DIR = PUB_DIR / "03_Screenshots" / "Raw_Screenshots"


def build_variant_01(icon_uri: str, dash_uri: str) -> str:
    """Variant 01 (Selected Winner): Ocean Gradient Brand + Real Dashboard Showcase."""
    return f"""<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1024px;
    height: 500px;
    overflow: hidden;
    font-family: "Segoe UI", "Roboto", Arial, sans-serif;
    background: linear-gradient(125deg, #00293B 0%, #005B76 52%, #008289 100%);
    color: #FFFFFF;
  }}
  .canvas {{
    position: relative;
    width: 1024px;
    height: 500px;
    padding: 46px 56px;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }}
  .wave-bg {{
    position: absolute;
    inset: 0;
    pointer-events: none;
    z-index: 0;
  }}
  .left {{
    position: relative;
    z-index: 2;
    width: 560px;
    display: flex;
    flex-direction: column;
    gap: 18px;
  }}
  .brand-row {{
    display: flex;
    align-items: center;
    gap: 16px;
  }}
  .app-icon {{
    width: 68px;
    height: 68px;
    border-radius: 16px;
    box-shadow: 0 10px 24px rgba(0, 15, 25, 0.38);
  }}
  .brand-name {{
    font-size: 26px;
    font-weight: 700;
    letter-spacing: 0.3px;
    color: #E0F7FF;
  }}
  .brand-tag {{
    font-size: 13px;
    font-weight: 600;
    letter-spacing: 1.1px;
    text-transform: uppercase;
    color: #7DD3FC;
    margin-top: 2px;
  }}
  h1 {{
    font-size: 46px;
    line-height: 1.12;
    font-weight: 800;
    letter-spacing: -0.6px;
    color: #FFFFFF;
  }}
  h1 span {{
    color: #7DD3FC;
  }}
  .subtitle {{
    font-size: 19px;
    line-height: 1.42;
    color: rgba(240, 250, 255, 0.88);
    max-width: 520px;
  }}
  .pills {{
    display: flex;
    gap: 10px;
    margin-top: 4px;
  }}
  .pill {{
    background: rgba(255, 255, 255, 0.13);
    border: 1px solid rgba(189, 233, 255, 0.32);
    border-radius: 999px;
    padding: 8px 15px;
    font-size: 13.5px;
    font-weight: 600;
    color: #E6F8FF;
    letter-spacing: 0.2px;
  }}
  .right {{
    position: relative;
    z-index: 2;
    width: 310px;
    height: 440px;
    display: flex;
    align-items: flex-start;
    justify-content: center;
    padding-top: 12px;
  }}
  .phone-frame {{
    width: 266px;
    height: 530px;
    background: #0B1922;
    border-radius: 36px;
    padding: 10px;
    border: 2px solid rgba(125, 211, 252, 0.38);
    box-shadow: 0 24px 52px rgba(0, 12, 20, 0.55);
    transform: rotate(-3deg) translateY(14px);
    overflow: hidden;
  }}
  .phone-screen {{
    width: 100%;
    height: 100%;
    border-radius: 26px;
    object-fit: cover;
    object-position: top center;
    display: block;
  }}
</style>
</head>
<body>
  <div class="canvas">
    <svg class="wave-bg" viewBox="0 0 1024 500" width="1024" height="500">
      <circle cx="845" cy="250" r="245" fill="#38BDF8" opacity="0.12"/>
      <circle cx="845" cy="250" r="180" fill="#7DD3FC" opacity="0.10"/>
      <path d="M0 410 Q240 355 480 415 T1024 385 L1024 500 L0 500 Z" fill="#001F2B" opacity="0.34"/>
      <path d="M0 445 Q280 400 560 450 T1024 425 L1024 500 L0 500 Z" fill="#66D3FF" opacity="0.10"/>
    </svg>
    <div class="left">
      <div class="brand-row">
        <img class="app-icon" src="{icon_uri}" alt="HydraPulse icon"/>
        <div>
          <div class="brand-name">HydraPulse</div>
          <div class="brand-tag">100% Offline Hydration Coach</div>
        </div>
      </div>
      <h1>Smart Hydration.<br/><span>Built on Science.</span></h1>
      <p class="subtitle">Personalized daily water goals, beverage efficiency tracking &amp; on-device AI coaching.</p>
      <div class="pills">
        <div class="pill">Zero Cloud</div>
        <div class="pill">HydraAI Coach</div>
        <div class="pill">Smart Reminders</div>
      </div>
    </div>
    <div class="right">
      <div class="phone-frame">
        <img class="phone-screen" src="{dash_uri}" alt="HydraPulse dashboard"/>
      </div>
    </div>
  </div>
</body>
</html>"""


def build_variant_02(icon_uri: str, dash_uri: str, ai_uri: str) -> str:
    """Variant 02: Crisp Light Aqua Material 3 Split Showcase."""
    return f"""<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1024px;
    height: 500px;
    overflow: hidden;
    font-family: "Segoe UI", "Roboto", Arial, sans-serif;
    background: linear-gradient(135deg, #F4FAFD 0%, #D9F2FF 55%, #BCE8F7 100%);
    color: #0B2532;
  }}
  .canvas {{
    position: relative;
    width: 1024px;
    height: 500px;
    padding: 48px 54px;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }}
  .deco {{ position: absolute; inset: 0; z-index: 0; }}
  .left {{
    position: relative;
    z-index: 2;
    width: 500px;
    display: flex;
    flex-direction: column;
    gap: 16px;
  }}
  .chip {{
    display: inline-flex;
    align-items: center;
    gap: 10px;
    width: fit-content;
    background: #FFFFFF;
    border: 1px solid #A4DDF4;
    border-radius: 999px;
    padding: 6px 16px 6px 8px;
    box-shadow: 0 6px 18px rgba(0, 103, 131, 0.10);
  }}
  .chip img {{ width: 32px; height: 32px; border-radius: 8px; }}
  .chip span {{ font-size: 14px; font-weight: 700; color: #006783; }}
  h1 {{
    font-size: 46px;
    line-height: 1.1;
    font-weight: 800;
    letter-spacing: -0.7px;
    color: #062A3A;
  }}
  h1 span {{ color: #006783; }}
  p {{
    font-size: 19px;
    line-height: 1.44;
    color: #294B5C;
  }}
  .right {{
    position: relative;
    z-index: 2;
    width: 400px;
    height: 440px;
  }}
  .frame {{
    position: absolute;
    width: 225px;
    height: 455px;
    background: #0F202B;
    border-radius: 30px;
    padding: 8px;
    box-shadow: 0 22px 44px rgba(0, 62, 86, 0.24);
    overflow: hidden;
  }}
  .frame img {{
    width: 100%;
    height: 100%;
    border-radius: 22px;
    object-fit: cover;
    object-position: top center;
  }}
  .f1 {{ left: 10px; top: 26px; transform: rotate(-5deg); z-index: 3; }}
  .f2 {{ right: 6px; top: 52px; transform: rotate(5deg); z-index: 2; }}
</style>
</head>
<body>
  <div class="canvas">
    <svg class="deco" viewBox="0 0 1024 500" width="1024" height="500">
      <circle cx="820" cy="280" r="240" fill="#006783" opacity="0.08"/>
      <path d="M0 430 Q300 375 620 435 T1024 410 L1024 500 L0 500 Z" fill="#006783" opacity="0.09"/>
    </svg>
    <div class="left">
      <div class="chip">
        <img src="{icon_uri}" alt="HydraPulse"/>
        <span>HydraPulse • Offline Wellness</span>
      </div>
      <h1>Every Sip Counts.<br/><span>Stay Ahead.</span></h1>
      <p>Animated hydration gauge, custom drink containers, 28-day heatmaps &amp; 13 languages—all offline.</p>
    </div>
    <div class="right">
      <div class="frame f2"><img src="{ai_uri}" alt="HydraAI Coach"/></div>
      <div class="frame f1"><img src="{dash_uri}" alt="Dashboard"/></div>
    </div>
  </div>
</body>
</html>"""


def build_variant_03(icon_uri: str, dark_uri: str) -> str:
    """Variant 03: Midnight Futuristic Telemetry Theme."""
    return f"""<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    width: 1024px;
    height: 500px;
    overflow: hidden;
    font-family: "Segoe UI", "Roboto", Arial, sans-serif;
    background: radial-gradient(circle at 78% 48%, #0E3E52 0%, #071923 60%, #040D13 100%);
    color: #ECF8FF;
  }}
  .canvas {{
    position: relative;
    width: 1024px;
    height: 500px;
    padding: 46px 56px;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }}
  .bg {{ position: absolute; inset: 0; z-index: 0; }}
  .left {{
    position: relative;
    z-index: 2;
    width: 560px;
    display: flex;
    flex-direction: column;
    gap: 16px;
  }}
  .kicker {{
    display: inline-flex;
    align-items: center;
    gap: 10px;
    font-size: 14px;
    font-weight: 700;
    letter-spacing: 1.2px;
    text-transform: uppercase;
    color: #2DD4BF;
  }}
  .kicker img {{ width: 38px; height: 38px; border-radius: 10px; }}
  h1 {{
    font-size: 46px;
    line-height: 1.12;
    font-weight: 800;
    letter-spacing: -0.5px;
  }}
  h1 span {{ color: #66D3FF; }}
  p {{
    font-size: 18.5px;
    line-height: 1.44;
    color: #B6D3E2;
  }}
  .stats {{
    display: flex;
    gap: 14px;
    margin-top: 4px;
  }}
  .stat {{
    background: rgba(102, 211, 255, 0.10);
    border: 1px solid rgba(102, 211, 255, 0.28);
    border-radius: 14px;
    padding: 10px 16px;
  }}
  .stat strong {{ display: block; font-size: 18px; color: #66D3FF; }}
  .stat span {{ font-size: 12.5px; color: #A6C3D2; }}
  .right {{
    position: relative;
    z-index: 2;
    width: 300px;
    height: 440px;
    display: flex;
    justify-content: center;
  }}
  .phone {{
    width: 262px;
    height: 520px;
    background: #0B1922;
    border-radius: 34px;
    padding: 9px;
    border: 2px solid rgba(45, 212, 191, 0.45);
    box-shadow: 0 24px 50px rgba(0, 0, 0, 0.65);
    transform: translateY(18px);
    overflow: hidden;
  }}
  .phone img {{
    width: 100%;
    height: 100%;
    border-radius: 25px;
    object-fit: cover;
    object-position: top center;
  }}
</style>
</head>
<body>
  <div class="canvas">
    <svg class="bg" viewBox="0 0 1024 500" width="1024" height="500">
      <path d="M0 390 L180 390 L220 330 L260 440 L300 305 L335 390 L1024 390" fill="none" stroke="#22D3EE" stroke-opacity="0.18" stroke-width="3"/>
      <circle cx="820" cy="250" r="215" fill="none" stroke="#2DD4BF" stroke-opacity="0.18" stroke-width="2" stroke-dasharray="10 8"/>
    </svg>
    <div class="left">
      <div class="kicker">
        <img src="{icon_uri}" alt="HydraPulse"/>
        <span>HydraPulse • Dark &amp; Dynamic Theme</span>
      </div>
      <h1>Precision Hydration.<br/><span>Zero Compromises.</span></h1>
      <p>Track effective beverage hydration, optimize reminders with HydraAI &amp; export backups locally.</p>
      <div class="stats">
        <div class="stat"><strong>8 Beverages</strong><span>Effective hydration</span></div>
        <div class="stat"><strong>13 Languages</strong><span>Full local UI</span></div>
        <div class="stat"><strong>100% Private</strong><span>No internet needed</span></div>
      </div>
    </div>
    <div class="right">
      <div class="phone"><img src="{dark_uri}" alt="HydraPulse dark mode"/></div>
    </div>
  </div>
</body>
</html>"""


def main() -> None:
    FEATURE_DIR.mkdir(parents=True, exist_ok=True)
    VARIANTS_DIR.mkdir(parents=True, exist_ok=True)

    icon_uri = image_to_data_uri(ICON_PATH)
    dash_path = RAW_DIR / "phone_01_dashboard.png"
    ai_path = RAW_DIR / "phone_03_ai_coach.png"
    dark_path = RAW_DIR / "phone_08_settings_dark.png"

    for req in (ICON_PATH, dash_path, ai_path, dark_path):
        if not req.is_file():
            raise FileNotFoundError(f"Required input asset missing: {req}")

    dash_uri = image_to_data_uri(dash_path)
    ai_uri = image_to_data_uri(ai_path)
    dark_uri = image_to_data_uri(dark_path)

    v1 = VARIANTS_DIR / "variant_01.png"
    v2 = VARIANTS_DIR / "variant_02.png"
    v3 = VARIANTS_DIR / "variant_03.png"

    render_html_to_png(build_variant_01(icon_uri, dash_uri), v1, 1024, 500, keep_alpha=False)
    render_html_to_png(build_variant_02(icon_uri, dash_uri, ai_uri), v2, 1024, 500, keep_alpha=False)
    render_html_to_png(build_variant_03(icon_uri, dark_uri), v3, 1024, 500, keep_alpha=False)

    final_fg = FEATURE_DIR / "feature_graphic.png"
    shutil.copy2(v1, final_fg)
    print(f"Generated 3 variants and selected {final_fg} ({final_fg.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    main()
