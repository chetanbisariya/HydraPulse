"""Validate all HydraPulse Google Play assets, generate validation_report.json, image_alt_text.csv, and asset_preview.html."""

from __future__ import annotations

import csv
import html
import json
from dataclasses import dataclass, asdict
from pathlib import Path
from typing import Optional

from PIL import Image, ImageFilter, ImageStat

PROJECT_ROOT = Path(__file__).resolve().parents[2]
PUB_DIR = PROJECT_ROOT / "Google_Play_Publishing"
ICON_DIR = PUB_DIR / "01_App_Icon"
FEATURE_DIR = PUB_DIR / "02_Feature_Graphic"
SCREENSHOTS_DIR = PUB_DIR / "03_Screenshots"
RAW_DIR = SCREENSHOTS_DIR / "Raw_Screenshots"


@dataclass
class AssetCheck:
    relative_path: str
    category: str
    exists: bool
    width: int = 0
    height: int = 0
    file_format: str = ""
    color_mode: str = ""
    has_alpha: bool = False
    file_size_bytes: int = 0
    file_size_kb: float = 0.0
    aspect_ratio: str = ""
    sharpness_score: float = 0.0
    dhash: str = ""
    status: str = "FAIL"  # PASS | WARN | FAIL | BLOCKED
    issues: list[str] = None  # type: ignore[assignment]

    def __post_init__(self) -> None:
        if self.issues is None:
            self.issues = []


def compute_dhash(img: Image.Image, hash_size: int = 8) -> str:
    gray = img.convert("L").resize((hash_size + 1, hash_size), Image.Resampling.LANCZOS)
    pixels = list(gray.tobytes())
    bits = []
    for row in range(hash_size):
        offset = row * (hash_size + 1)
        for col in range(hash_size):
            bits.append("1" if pixels[offset + col] > pixels[offset + col + 1] else "0")
    return "".join(bits)


def hamming_distance(h1: str, h2: str) -> int:
    return sum(c1 != c2 for c1, c2 in zip(h1, h2))


def compute_sharpness(img: Image.Image) -> float:
    edges = img.convert("L").resize((360, 360), Image.Resampling.BILINEAR).filter(ImageFilter.FIND_EDGES)
    stat = ImageStat.Stat(edges)
    return round(float(stat.stddev[0]), 2)


def aspect_str(w: int, h: int) -> str:
    from math import gcd
    g = gcd(w, h)
    return f"{w // g}:{h // g}"


def inspect_png(
    path: Path,
    category: str,
    expected_size: Optional[tuple[int, int]] = None,
    require_alpha: Optional[bool] = None,
    max_bytes: int = 8 * 1024 * 1024,
    check_full_bleed_corners: bool = False,
) -> AssetCheck:
    rel = path.relative_to(PUB_DIR).as_posix()
    if not path.is_file():
        return AssetCheck(relative_path=rel, category=category, exists=False, status="FAIL", issues=["Missing file"])

    size_bytes = path.stat().st_size
    issues: list[str] = []
    with Image.open(path) as img:
        w, h = img.size
        fmt = img.format or ""
        mode = img.mode
        has_alpha = mode in ("RGBA", "LA", "PA") or ("transparency" in img.info)
        sharpness = compute_sharpness(img)
        dhash = compute_dhash(img)

        if fmt != "PNG":
            issues.append(f"Expected PNG format, got {fmt}")
        if expected_size and (w, h) != expected_size:
            issues.append(f"Expected {expected_size[0]}x{expected_size[1]}, got {w}x{h}")
        if require_alpha is True and mode != "RGBA":
            issues.append(f"Expected 32-bit RGBA PNG, got {mode}")
        if require_alpha is False and has_alpha:
            issues.append(f"Alpha transparency not allowed (mode={mode})")
        if size_bytes > max_bytes:
            issues.append(f"File size {size_bytes / 1024:.1f} KB exceeds limit {max_bytes / 1024:.1f} KB")
        if sharpness < 6.0:
            issues.append(f"Low visual detail / possible blank image (sharpness={sharpness})")

        if check_full_bleed_corners and mode == "RGBA":
            corners = [img.getpixel((0, 0))[3], img.getpixel((w - 1, 0))[3], img.getpixel((0, h - 1))[3], img.getpixel((w - 1, h - 1))[3]]
            if any(a < 250 for a in corners):
                issues.append(f"Outer corners have transparency {corners}; Play Store icons must be full-bleed square without rounded corners.")

    status = "PASS" if not issues else "FAIL"
    return AssetCheck(
        relative_path=rel,
        category=category,
        exists=True,
        width=w,
        height=h,
        file_format=fmt,
        color_mode=mode,
        has_alpha=has_alpha,
        file_size_bytes=size_bytes,
        file_size_kb=round(size_bytes / 1024.0, 1),
        aspect_ratio=aspect_str(w, h),
        sharpness_score=sharpness,
        dhash=dhash,
        status=status,
        issues=issues,
    )


def write_alt_text_csv() -> list[dict[str, str]]:
    rows = [
        ("01_App_Icon/icon_512x512.png", "App Icon", "HydraPulse app icon featuring a luminous cyan water droplet and white hydration pulse wave on an ocean-teal gradient."),
        ("02_Feature_Graphic/feature_graphic.png", "Feature Graphic", "HydraPulse banner showing its offline hydration coach value proposition next to the live animated fluid gauge dashboard."),
        ("03_Screenshots/Phone/screenshot_01.png", "Phone Screenshot 1", "HydraPulse Today screen showing animated water wave progress gauge, beverage multipliers, and quick-add drink presets."),
        ("03_Screenshots/Phone/screenshot_02.png", "Phone Screenshot 2", "HydraPulse dashboard highlighting the HydraAI Coach pacing card, Momentum score, and today's intake log entries."),
        ("03_Screenshots/Phone/screenshot_03.png", "Phone Screenshot 3", "HydraPulse scientific calculator computing daily water targets from body weight, workouts, climate, and step count."),
        ("03_Screenshots/Phone/screenshot_04.png", "Phone Screenshot 4", "HydraPulse Reminders screen with AI Cadence Advisor, wake-to-sleep window controls, and custom notification slots."),
        ("03_Screenshots/Phone/screenshot_05.png", "Phone Screenshot 5", "HydraAI on-device coach chat answering workout fluid loss with an instant Electrolyte Bottle quick-log action button."),
        ("03_Screenshots/Phone/screenshot_06.png", "Phone Screenshot 6", "HydraPulse Settings in dark mode displaying Metric/Imperial units, 13 languages, custom containers, and local export."),
        ("03_Screenshots/Phone/screenshot_07.png", "Phone Screenshot 7", "HydraPulse History screen displaying hydration streaks, AI Habit Insights, and interactive 7-day intake bar chart."),
        ("03_Screenshots/Phone/screenshot_08.png", "Phone Screenshot 8", "HydraPulse analytics displaying the 28-day goal heatmap and 30-day effective hydration breakdown by beverage type."),
    ]
    out_records: list[dict[str, str]] = []
    csv_path = PUB_DIR / "image_alt_text.csv"
    with csv_path.open("w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["file_path", "asset_type", "char_count", "alt_text"])
        for rel, asset_type, alt in rows:
            if len(alt) > 140:
                raise ValueError(f"Alt text exceeds 140 chars ({len(alt)}): {alt}")
            writer.writerow([rel, asset_type, len(alt), alt])
            out_records.append({"file_path": rel, "asset_type": asset_type, "char_count": str(len(alt)), "alt_text": alt})
    return out_records


def generate_html_dashboard(report: dict, alt_map: dict[str, str]) -> None:
    def card_html(item: dict, extra_frame: str = "") -> str:
        rel = item["relative_path"]
        status = item["status"]
        badge_cls = "pass" if status == "PASS" else ("warn" if status in ("WARN", "BLOCKED") else "fail")
        alt = html.escape(alt_map.get(rel, rel))
        issues = "<br/>".join(html.escape(i) for i in item.get("issues", []))
        meta = f'{item["width"]}×{item["height"]} • {item["color_mode"]} • {item["file_size_kb"]} KB'
        return f"""
        <article class="card {extra_frame}">
          <div class="thumb-wrap">
            <img src="{html.escape(rel)}" alt="{alt}" loading="lazy"/>
          </div>
          <div class="card-body">
            <div class="card-top">
              <span class="fname">{html.escape(Path(rel).name)}</span>
              <span class="badge {badge_cls}">{status}</span>
            </div>
            <div class="meta">{meta}</div>
            {f'<div class="issues">{issues}</div>' if issues else ''}
            <a class="dl-btn" href="{html.escape(rel)}" download>Download PNG</a>
          </div>
        </article>"""

    icons = [a for a in report["assets"] if a["category"].startswith("App Icon")]
    final_icon = next((a for a in icons if a["relative_path"] == "01_App_Icon/icon_512x512.png"), None)
    icon_variants = [a for a in icons if "icon_variants/" in a["relative_path"]]

    fg_assets = [a for a in report["assets"] if a["category"].startswith("Feature Graphic")]
    final_fg = next((a for a in fg_assets if a["relative_path"] == "02_Feature_Graphic/feature_graphic.png"), None)
    fg_variants = [a for a in fg_assets if "variants/" in a["relative_path"]]

    phone_shots = [a for a in report["assets"] if a["category"] == "Phone Screenshot"]
    t7_shots = [a for a in report["assets"] if a["category"] == "Tablet 7-Inch Screenshot"]
    t10_shots = [a for a in report["assets"] if a["category"] == "Tablet 10-Inch Screenshot"]
    fold_shots = [a for a in report["assets"] if a["category"] == "Foldable Screenshot"]

    blockers = report.get("device_coverage_blockers", [])
    summary = report["summary"]

    def device_gallery_or_blocker(title: str, items: list[dict], blocker_keyword: str, frame_cls: str) -> str:
        if items:
            cards = "".join(card_html(i, frame_cls) for i in items)
            return f'<section><h2>{title}</h2><div class="grid screenshots">{cards}</div></section>'
        msg = next((b for b in blockers if blocker_keyword.lower() in b.lower()), f"No genuine {title} captures available.")
        return f"""<section><h2>{title}</h2>
        <div class="blocker-box">
          <span class="badge warn">BLOCKED (NO FAKE SCREENSHOTS)</span>
          <p>{html.escape(msg)}</p>
          <p class="hint">Install the corresponding Android Emulator AVD system image and run <code>python 04_Automation/capture_screenshots.py</code> followed by <code>generate_marketing_images.py</code> and <code>validate_assets.py</code>.</p>
        </div></section>"""

    dashboard_html = f"""<!DOCTYPE html>
<html lang="en" data-theme="light">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width, initial-scale=1"/>
<title>HydraPulse — Google Play Store Asset Dashboard</title>
<style>
  :root {{
    --bg: #F4F9FC;
    --surface: #FFFFFF;
    --surface-2: #E8F4FA;
    --text: #10242E;
    --muted: #4A6572;
    --border: #CBE2EE;
    --primary: #006783;
    --primary-text: #FFFFFF;
    --pass-bg: #DCFCE7;
    --pass-fg: #166534;
    --warn-bg: #FEF3C7;
    --warn-fg: #92400E;
    --fail-bg: #FEE2E2;
    --fail-fg: #991B1B;
  }}
  [data-theme="dark"] {{
    --bg: #0B1419;
    --surface: #122028;
    --surface-2: #182C37;
    --text: #E2F1F8;
    --muted: #93B4C4;
    --border: #233E4D;
    --primary: #66D3FF;
    --primary-text: #002838;
    --pass-bg: #14532D;
    --pass-fg: #BBF7D0;
    --warn-bg: #78350F;
    --warn-fg: #FDE68A;
    --fail-bg: #7F1D1D;
    --fail-fg: #FECACA;
  }}
  * {{ box-sizing: border-box; }}
  body {{
    margin: 0;
    font-family: "Segoe UI", "Roboto", Arial, sans-serif;
    background: var(--bg);
    color: var(--text);
    line-height: 1.5;
  }}
  header {{
    position: sticky;
    top: 0;
    z-index: 20;
    background: var(--surface);
    border-bottom: 1px solid var(--border);
    padding: 16px 32px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 16px;
  }}
  .brand {{ display: flex; align-items: center; gap: 14px; }}
  .brand img {{ width: 44px; height: 44px; border-radius: 12px; }}
  .brand h1 {{ margin: 0; font-size: 20px; }}
  .brand p {{ margin: 0; font-size: 13px; color: var(--muted); }}
  .controls {{ display: flex; align-items: center; gap: 12px; }}
  .theme-btn {{
    background: var(--surface-2);
    color: var(--text);
    border: 1px solid var(--border);
    border-radius: 999px;
    padding: 8px 16px;
    cursor: pointer;
    font-weight: 600;
  }}
  main {{ max-width: 1360px; margin: 0 auto; padding: 28px 24px 64px; }}
  .summary-grid {{
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
    gap: 14px;
    margin-bottom: 32px;
  }}
  .stat-card {{
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 16px;
    padding: 16px 18px;
  }}
  .stat-card .k {{ font-size: 12px; text-transform: uppercase; letter-spacing: 0.8px; color: var(--muted); font-weight: 700; }}
  .stat-card .v {{ font-size: 26px; font-weight: 800; margin-top: 4px; color: var(--primary); }}
  section {{ margin-bottom: 42px; }}
  h2 {{ font-size: 20px; margin: 0 0 16px; border-left: 4px solid var(--primary); padding-left: 12px; }}
  .grid {{ display: grid; gap: 18px; }}
  .grid.icons {{ grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); }}
  .grid.features {{ grid-template-columns: repeat(auto-fill, minmax(380px, 1fr)); }}
  .grid.screenshots {{ grid-template-columns: repeat(auto-fill, minmax(250px, 1fr)); }}
  .card {{
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 18px;
    overflow: hidden;
    display: flex;
    flex-direction: column;
  }}
  .thumb-wrap {{
    background: var(--surface-2);
    padding: 14px;
    display: flex;
    justify-content: center;
    align-items: center;
  }}
  .thumb-wrap img {{
    max-width: 100%;
    height: auto;
    border-radius: 10px;
    display: block;
  }}
  .phone-frame .thumb-wrap img {{
    border-radius: 18px;
    box-shadow: 0 12px 26px rgba(0, 0, 0, 0.22);
  }}
  .card-body {{ padding: 14px 16px; display: flex; flex-direction: column; gap: 8px; flex: 1; }}
  .card-top {{ display: flex; justify-content: space-between; align-items: center; gap: 8px; }}
  .fname {{ font-weight: 700; font-size: 14px; word-break: break-word; }}
  .meta {{ font-size: 12.5px; color: var(--muted); }}
  .issues {{ font-size: 12px; color: var(--fail-fg); background: var(--fail-bg); padding: 6px 8px; border-radius: 8px; }}
  .badge {{
    font-size: 11px;
    font-weight: 800;
    padding: 3px 9px;
    border-radius: 999px;
    white-space: nowrap;
  }}
  .badge.pass {{ background: var(--pass-bg); color: var(--pass-fg); }}
  .badge.warn {{ background: var(--warn-bg); color: var(--warn-fg); }}
  .badge.fail {{ background: var(--fail-bg); color: var(--fail-fg); }}
  .dl-btn {{
    margin-top: auto;
    display: inline-block;
    text-align: center;
    text-decoration: none;
    background: var(--primary);
    color: var(--primary-text);
    font-weight: 700;
    font-size: 13px;
    padding: 8px 12px;
    border-radius: 10px;
  }}
  .mask-row {{
    display: flex;
    flex-wrap: wrap;
    gap: 20px;
    align-items: center;
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 18px;
    padding: 18px;
    margin-bottom: 18px;
  }}
  .mask-sample {{ text-align: center; font-size: 12px; color: var(--muted); }}
  .mask-sample img {{ width: 96px; height: 96px; display: block; margin-bottom: 6px; }}
  .mask-squircle {{ border-radius: 22px; }}
  .mask-circle {{ border-radius: 50%; }}
  .mask-square {{ border-radius: 0; }}
  .blocker-box {{
    background: var(--surface);
    border: 1px dashed var(--border);
    border-radius: 16px;
    padding: 20px;
  }}
  .blocker-box .hint {{ color: var(--muted); font-size: 13px; margin-bottom: 0; }}
  code {{ background: var(--surface-2); padding: 2px 6px; border-radius: 6px; }}
</style>
</head>
<body>
<header>
  <div class="brand">
    <img src="01_App_Icon/icon_512x512.png" alt="HydraPulse"/>
    <div>
      <h1>HydraPulse — Google Play Graphics Dashboard</h1>
      <p>com.chetanbisariya.hydrapulse • Offline Validation &amp; Asset Preview</p>
    </div>
  </div>
  <div class="controls">
    <span class="badge {'pass' if summary['failed'] == 0 else 'fail'}">{summary['passed']}/{summary['total_checked']} Assets Passed</span>
    <button class="theme-btn" onclick="toggleTheme()">Toggle Dark / Light</button>
  </div>
</header>
<main>
  <div class="summary-grid">
    <div class="stat-card"><div class="k">Validated Assets</div><div class="v">{summary['passed']} / {summary['total_checked']}</div></div>
    <div class="stat-card"><div class="k">Phone Screenshots</div><div class="v">{len(phone_shots)} / 8</div></div>
    <div class="stat-card"><div class="k">Feature Graphics</div><div class="v">{len(fg_assets)}</div></div>
    <div class="stat-card"><div class="k">App Icon Concepts</div><div class="v">{len(icon_variants)} + Final</div></div>
  </div>

  <section>
    <h2>Final App Icon &amp; Adaptive Mask Previews</h2>
    <div class="mask-row">
      <div class="mask-sample"><img class="mask-square" src="01_App_Icon/icon_512x512.png" alt="Square"/>Full-bleed 512×512</div>
      <div class="mask-sample"><img class="mask-squircle" src="01_App_Icon/icon_512x512.png" alt="Play Squircle"/>Google Play Squircle</div>
      <div class="mask-sample"><img class="mask-circle" src="01_App_Icon/icon_512x512.png" alt="Circle"/>Pixel / Launcher Circle</div>
      <div>
        <strong>Editable Vector Source:</strong> <a href="01_App_Icon/icon_source.svg" download>icon_source.svg</a><br/>
        <span class="meta">Adaptive XMLs + mdpi–xxxhdpi densities generated in <code>01_App_Icon/android_res/</code></span>
      </div>
    </div>
    <div class="grid icons">
      {card_html(final_icon) if final_icon else ''}
      {''.join(card_html(v) for v in icon_variants)}
    </div>
  </section>

  <section>
    <h2>Feature Graphic (1024×500, 24-bit RGB PNG)</h2>
    <div class="grid features">
      {card_html(final_fg) if final_fg else ''}
      {''.join(card_html(v) for v in fg_variants)}
    </div>
  </section>

  <section>
    <h2>Phone Marketing Screenshots (1080×1920 Portrait)</h2>
    <div class="grid screenshots">
      {''.join(card_html(s, 'phone-frame') for s in phone_shots)}
    </div>
  </section>

  {device_gallery_or_blocker("7-Inch Tablet Screenshots", t7_shots, "7-inch Tablet", "tablet-frame")}
  {device_gallery_or_blocker("10-Inch Tablet Screenshots", t10_shots, "10-inch Tablet", "tablet-frame")}
  {device_gallery_or_blocker("Foldable Device Screenshots", fold_shots, "Foldable", "foldable-frame")}
</main>
<script>
  function toggleTheme() {{
    const root = document.documentElement;
    root.dataset.theme = root.dataset.theme === "dark" ? "light" : "dark";
  }}
</script>
</body>
</html>"""
    (PUB_DIR / "asset_preview.html").write_text(dashboard_html, encoding="utf-8")


def main() -> None:
    checks: list[AssetCheck] = []

    # 1. App Icons
    checks.append(
        inspect_png(
            ICON_DIR / "icon_512x512.png",
            "App Icon (Final)",
            expected_size=(512, 512),
            require_alpha=True,
            max_bytes=1024 * 1024,
            check_full_bleed_corners=True,
        )
    )
    for variant in sorted((ICON_DIR / "icon_variants").glob("*.png")):
        checks.append(
            inspect_png(
                variant,
                "App Icon Variant",
                expected_size=(512, 512),
                require_alpha=True,
                max_bytes=1024 * 1024,
                check_full_bleed_corners=True,
            )
        )

    # 2. Feature Graphics
    checks.append(
        inspect_png(
            FEATURE_DIR / "feature_graphic.png",
            "Feature Graphic (Final)",
            expected_size=(1024, 500),
            require_alpha=False,
            max_bytes=15 * 1024 * 1024,
        )
    )
    for variant in sorted((FEATURE_DIR / "variants").glob("*.png")):
        checks.append(
            inspect_png(
                variant,
                "Feature Graphic Variant",
                expected_size=(1024, 500),
                require_alpha=False,
                max_bytes=15 * 1024 * 1024,
            )
        )

    # 3. Phone Screenshots
    phone_checks: list[AssetCheck] = []
    for shot in sorted((SCREENSHOTS_DIR / "Phone").glob("*.png")):
        c = inspect_png(
            shot,
            "Phone Screenshot",
            expected_size=(1080, 1920),
            require_alpha=False,
            max_bytes=8 * 1024 * 1024,
        )
        phone_checks.append(c)
        checks.append(c)

    # Duplicate check across phone screenshots
    for i in range(len(phone_checks)):
        for j in range(i + 1, len(phone_checks)):
            if phone_checks[i].dhash and phone_checks[j].dhash:
                dist = hamming_distance(phone_checks[i].dhash, phone_checks[j].dhash)
                if dist <= 4:
                    phone_checks[j].issues.append(f"Potential duplicate of {phone_checks[i].relative_path} (dhash dist={dist})")
                    phone_checks[j].status = "FAIL"

    # 4. Tablet & Foldable screenshots if present
    for subdir, cat, expected in [
        (SCREENSHOTS_DIR / "Tablet_7_Inch", "Tablet 7-Inch Screenshot", (1200, 1920)),
        (SCREENSHOTS_DIR / "Tablet_10_Inch", "Tablet 10-Inch Screenshot", (1600, 2560)),
        (SCREENSHOTS_DIR / "Foldable", "Foldable Screenshot", None),
    ]:
        for shot in sorted(subdir.glob("*.png")):
            checks.append(inspect_png(shot, cat, expected_size=expected, require_alpha=False, max_bytes=8 * 1024 * 1024))

    manifest_path = RAW_DIR / "capture_manifest.json"
    blockers: list[str] = []
    if manifest_path.is_file():
        blockers = json.loads(manifest_path.read_text(encoding="utf-8")).get("blockers", [])

    alt_records = write_alt_text_csv()
    alt_map = {r["file_path"]: r["alt_text"] for r in alt_records}

    passed = sum(1 for c in checks if c.status == "PASS")
    failed = sum(1 for c in checks if c.status == "FAIL")

    report = {
        "package_name": "com.chetanbisariya.hydrapulse",
        "app_name": "HydraPulse",
        "summary": {
            "total_checked": len(checks),
            "passed": passed,
            "failed": failed,
            "svg_source_exists": (ICON_DIR / "icon_source.svg").is_file(),
            "phone_screenshot_count": len(phone_checks),
            "alt_text_entries": len(alt_records),
        },
        "device_coverage_blockers": blockers,
        "assets": [asdict(c) for c in checks],
    }

    report_path = PUB_DIR / "validation_report.json"
    report_path.write_text(json.dumps(report, indent=2), encoding="utf-8")
    generate_html_dashboard(report, alt_map)

    print(f"Validation complete: {passed}/{len(checks)} passed, {failed} failed.")
    if blockers:
        print(f"Device coverage blockers ({len(blockers)}):")
        for b in blockers:
            print(f"  - {b}")
    print(f"Report: {report_path}")
    print(f"Alt text CSV: {PUB_DIR / 'image_alt_text.csv'}")
    print(f"Preview Dashboard: {PUB_DIR / 'asset_preview.html'}")

    if failed > 0:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
