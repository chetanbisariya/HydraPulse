"""Generate 5 HydraPulse Google Play app icon concepts, editable SVG source, and Android adaptive icons."""

from __future__ import annotations

from pathlib import Path
from PIL import Image

from render_utils import render_html_to_png

PROJECT_ROOT = Path(__file__).resolve().parents[2]
ICON_DIR = PROJECT_ROOT / "Google_Play_Publishing" / "01_App_Icon"
VARIANTS_DIR = ICON_DIR / "icon_variants"
ANDROID_RES_DIR = ICON_DIR / "android_res"

# Full-bleed 512x512 SVGs: NO outer rounded corners, NO outer shadows, NO text.
# Core artwork stays inside the 66% central safe zone (x/y ~86..426) for circular/squircle adaptive masks.

SVG_MINIMALISTIC = """<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
  <rect width="512" height="512" fill="#00526E"/>
  <!-- Outer subtle safe-zone water ring -->
  <circle cx="256" cy="264" r="168" fill="#006783" opacity="0.45"/>
  <!-- Crisp geometric water droplet -->
  <path d="M256 106 C256 106 154 226 154 294 C154 350.3 199.7 396 256 396 C312.3 396 358 350.3 358 294 C358 226 256 106 256 106 Z"
        fill="#E0F7FF"/>
  <!-- Minimalist pulse wave ribbon -->
  <path d="M168 302 L208 302 L228 262 L252 336 L278 242 L298 302 L344 302"
        fill="none" stroke="#00526E" stroke-width="18" stroke-linecap="round" stroke-linejoin="round"/>
</svg>"""

SVG_PREMIUM_GRADIENT = """<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
  <defs>
    <linearGradient id="bgGrad" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#003347"/>
      <stop offset="52%" stop-color="#006783"/>
      <stop offset="100%" stop-color="#00898A"/>
    </linearGradient>
    <radialGradient id="bgGlow" cx="50%" cy="46%" r="55%">
      <stop offset="0%" stop-color="#38BDF8" stop-opacity="0.34"/>
      <stop offset="70%" stop-color="#006783" stop-opacity="0.06"/>
      <stop offset="100%" stop-color="#003347" stop-opacity="0"/>
    </radialGradient>
    <linearGradient id="dropGrad" x1="25%" y1="8%" x2="80%" y2="95%">
      <stop offset="0%" stop-color="#F0FAFF"/>
      <stop offset="45%" stop-color="#7DD3FC"/>
      <stop offset="100%" stop-color="#0284C7"/>
    </linearGradient>
    <linearGradient id="waveFill" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#0369A1" stop-opacity="0.28"/>
      <stop offset="100%" stop-color="#003B52" stop-opacity="0.45"/>
    </linearGradient>
    <clipPath id="dropClip">
      <path d="M256 100 C256 100 150 225 150 295 C150 353.5 197.5 401 256 401 C314.5 401 362 353.5 362 295 C362 225 256 100 256 100 Z"/>
    </clipPath>
  </defs>

  <!-- Full-bleed ocean gradient field -->
  <rect width="512" height="512" fill="url(#bgGrad)"/>
  <rect width="512" height="512" fill="url(#bgGlow)"/>

  <!-- Subtle concentric hydration halo rings -->
  <circle cx="256" cy="272" r="184" fill="none" stroke="#9CF1F0" stroke-opacity="0.14" stroke-width="2.5"/>
  <circle cx="256" cy="272" r="146" fill="none" stroke="#BDE9FF" stroke-opacity="0.18" stroke-width="2"/>

  <!-- Main luminous water droplet -->
  <path d="M256 100 C256 100 150 225 150 295 C150 353.5 197.5 401 256 401 C314.5 401 362 353.5 362 295 C362 225 256 100 256 100 Z"
        fill="url(#dropGrad)"/>

  <!-- Internal fluid wave crest clipped inside droplet -->
  <g clip-path="url(#dropClip)">
    <path d="M136 296 Q196 266 256 296 T376 296 L376 420 L136 420 Z" fill="url(#waveFill)"/>
    <path d="M136 318 Q196 292 256 318 T376 318 L376 420 L136 420 Z" fill="#003E56" opacity="0.28"/>
    <!-- Specular water highlight on upper-left shoulder -->
    <path d="M190 278 C190 238 220 185 240 155 C218 205 212 246 218 282 C221 296 190 298 190 278 Z"
          fill="#FFFFFF" opacity="0.65"/>
  </g>

  <!-- Crisp pulse wave line across droplet core -->
  <path d="M168 302 L206 302 L226 264 L250 338 L276 244 L296 302 L344 302"
        fill="none" stroke="#FFFFFF" stroke-width="15" stroke-linecap="round" stroke-linejoin="round"/>
</svg>"""

SVG_FLAT_DESIGN = """<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
  <defs>
    <clipPath id="flatDropClip">
      <path d="M256 102 C256 102 152 224 152 294 C152 351.4 198.6 398 256 398 C313.4 398 360 351.4 360 294 C360 224 256 102 256 102 Z"/>
    </clipPath>
  </defs>
  <rect width="512" height="512" fill="#004D64"/>
  <!-- Diagonal subtle two-tone background -->
  <polygon points="0,512 512,180 512,512" fill="#003C50"/>
  <!-- Flat sky-blue droplet -->
  <path d="M256 102 C256 102 152 224 152 294 C152 351.4 198.6 398 256 398 C313.4 398 360 351.4 360 294 C360 224 256 102 256 102 Z"
        fill="#66D3FF"/>
  <!-- Duotone flat lower wave split -->
  <g clip-path="url(#flatDropClip)">
    <rect x="140" y="286" width="240" height="130" fill="#0284C7"/>
    <path d="M140 286 Q198 264 256 286 T372 286 L372 320 L140 320 Z" fill="#38BDF8"/>
  </g>
  <!-- Crisp flat pulse glyph -->
  <path d="M170 298 L208 298 L228 262 L252 332 L276 244 L296 298 L342 298"
        fill="none" stroke="#F6FAFD" stroke-width="16" stroke-linecap="round" stroke-linejoin="round"/>
</svg>"""

SVG_THREE_DIMENSIONAL = """<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
  <defs>
    <radialGradient id="studioBg" cx="50%" cy="42%" r="68%">
      <stop offset="0%" stop-color="#0E6C88"/>
      <stop offset="65%" stop-color="#063F54"/>
      <stop offset="100%" stop-color="#032635"/>
    </radialGradient>
    <radialGradient id="orb3d" cx="38%" cy="32%" r="68%">
      <stop offset="0%" stop-color="#FFFFFF"/>
      <stop offset="28%" stop-color="#A5E8FF"/>
      <stop offset="68%" stop-color="#0EA5E9"/>
      <stop offset="100%" stop-color="#004C66"/>
    </radialGradient>
    <linearGradient id="rimLight" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#FFFFFF" stop-opacity="0.85"/>
      <stop offset="50%" stop-color="#66D3FF" stop-opacity="0.25"/>
      <stop offset="100%" stop-color="#002D3E" stop-opacity="0.7"/>
    </linearGradient>
    <clipPath id="drop3dClip">
      <path d="M256 102 C256 102 150 226 150 296 C150 354.5 197.5 402 256 402 C314.5 402 362 354.5 362 296 C362 226 256 102 256 102 Z"/>
    </clipPath>
  </defs>

  <rect width="512" height="512" fill="url(#studioBg)"/>
  <!-- Sculpted inner backdrop ring -->
  <circle cx="256" cy="272" r="172" fill="#042E3F" stroke="#38BDF8" stroke-opacity="0.25" stroke-width="3"/>

  <!-- 3D droplet volume -->
  <path d="M256 102 C256 102 150 226 150 296 C150 354.5 197.5 402 256 402 C314.5 402 362 354.5 362 296 C362 226 256 102 256 102 Z"
        fill="url(#orb3d)" stroke="url(#rimLight)" stroke-width="4"/>

  <g clip-path="url(#drop3dClip)">
    <!-- Lower deep caustic reflection -->
    <ellipse cx="256" cy="368" rx="95" ry="42" fill="#7FE8FF" opacity="0.32"/>
    <!-- Glossy glass specular arc -->
    <ellipse cx="212" cy="235" rx="22" ry="52" transform="rotate(24 212 235)" fill="#FFFFFF" opacity="0.65"/>
    <circle cx="194" cy="296" r="10" fill="#FFFFFF" opacity="0.5"/>
  </g>

  <!-- Embossed white 3D pulse ribbon -->
  <path d="M170 302 L208 302 L228 264 L252 336 L276 244 L296 302 L342 302"
        fill="none" stroke="#003E56" stroke-opacity="0.35" stroke-width="18" stroke-linecap="round" stroke-linejoin="round" transform="translate(0,4)"/>
  <path d="M170 302 L208 302 L228 264 L252 336 L276 244 L296 302 L342 302"
        fill="none" stroke="#FFFFFF" stroke-width="15" stroke-linecap="round" stroke-linejoin="round"/>
</svg>"""

SVG_FUTURISTIC = """<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">
  <defs>
    <radialGradient id="cyberBg" cx="50%" cy="50%" r="70%">
      <stop offset="0%" stop-color="#0B2D3D"/>
      <stop offset="65%" stop-color="#071923"/>
      <stop offset="100%" stop-color="#040D13"/>
    </radialGradient>
    <linearGradient id="neonCyan" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#66D3FF"/>
      <stop offset="50%" stop-color="#22D3EE"/>
      <stop offset="100%" stop-color="#2DD4BF"/>
    </linearGradient>
    <linearGradient id="coreFill" x1="50%" y1="0%" x2="50%" y2="100%">
      <stop offset="0%" stop-color="#22D3EE" stop-opacity="0.24"/>
      <stop offset="100%" stop-color="#0284C7" stop-opacity="0.58"/>
    </linearGradient>
  </defs>

  <rect width="512" height="512" fill="url(#cyberBg)"/>
  <!-- Precision telemetry arc rings -->
  <circle cx="256" cy="264" r="176" fill="none" stroke="#22D3EE" stroke-opacity="0.22" stroke-width="3" stroke-dasharray="18 12"/>
  <circle cx="256" cy="264" r="154" fill="none" stroke="#2DD4BF" stroke-opacity="0.35" stroke-width="2"/>

  <!-- Translucent neon droplet with glowing stroke -->
  <path d="M256 106 C256 106 154 226 154 294 C154 350.3 199.7 396 256 396 C312.3 396 358 350.3 358 294 C358 226 256 106 256 106 Z"
        fill="url(#coreFill)" stroke="url(#neonCyan)" stroke-width="10"/>

  <!-- Inner precision pulse crest -->
  <path d="M168 300 L206 300 L228 260 L252 338 L278 242 L298 300 L344 300"
        fill="none" stroke="#E0F7FF" stroke-width="13" stroke-linecap="round" stroke-linejoin="round"/>
  <!-- Digital core node -->
  <circle cx="256" cy="186" r="8" fill="#9CF1F0"/>
</svg>"""

# Foreground-only SVG on transparent background for adaptive mipmap PNG generation
SVG_ADAPTIVE_FOREGROUND = """<svg xmlns="http://www.w3.org/2000/svg" width="432" height="432" viewBox="0 0 512 512">
  <defs>
    <linearGradient id="fgDrop" x1="25%" y1="8%" x2="80%" y2="95%">
      <stop offset="0%" stop-color="#F0FAFF"/>
      <stop offset="45%" stop-color="#7DD3FC"/>
      <stop offset="100%" stop-color="#0284C7"/>
    </linearGradient>
    <clipPath id="fgClip">
      <path d="M256 118 C256 118 164 228 164 290 C164 340.8 205.2 382 256 382 C306.8 382 348 340.8 348 290 C348 228 256 118 256 118 Z"/>
    </clipPath>
  </defs>
  <path d="M256 118 C256 118 164 228 164 290 C164 340.8 205.2 382 256 382 C306.8 382 348 340.8 348 290 C348 228 256 118 256 118 Z"
        fill="url(#fgDrop)"/>
  <g clip-path="url(#fgClip)">
    <path d="M150 292 Q203 266 256 292 T362 292 L362 396 L150 396 Z" fill="#003E56" opacity="0.32"/>
    <path d="M198 274 C198 238 224 192 242 166 C222 210 218 246 222 278 C225 290 198 292 198 274 Z"
          fill="#FFFFFF" opacity="0.65"/>
  </g>
  <path d="M180 296 L212 296 L230 264 L252 328 L274 248 L292 296 L332 296"
        fill="none" stroke="#FFFFFF" stroke-width="13" stroke-linecap="round" stroke-linejoin="round"/>
</svg>"""


def wrap_svg_html(svg: str, bg: str = "transparent") -> str:
    return f"""<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<style>
  html, body {{
    margin: 0;
    padding: 0;
    width: 100%;
    height: 100%;
    overflow: hidden;
    background: {bg};
  }}
  svg {{
    display: block;
    width: 100%;
    height: 100%;
  }}
</style>
</head>
<body>{svg}</body>
</html>"""


def write_android_adaptive_resources(final_icon_png: Path) -> None:
    """Generate adaptive icon XMLs (with monochrome) and all required Android density mipmap PNGs."""
    mipmap_v26 = ANDROID_RES_DIR / "mipmap-anydpi-v26"
    drawable_dir = ANDROID_RES_DIR / "drawable"
    values_dir = ANDROID_RES_DIR / "values"
    for d in (mipmap_v26, drawable_dir, values_dir):
        d.mkdir(parents=True, exist_ok=True)

    launcher_xml = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
"""
    (mipmap_v26 / "ic_launcher.xml").write_text(launcher_xml, encoding="utf-8")
    (mipmap_v26 / "ic_launcher_round.xml").write_text(launcher_xml, encoding="utf-8")

    (values_dir / "colors.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n'
        '    <color name="ic_launcher_background">#00526E</color>\n</resources>\n',
        encoding="utf-8",
    )

    bg_xml = """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient
                android:endX="108"
                android:endY="108"
                android:startX="0"
                android:startY="0"
                android:type="linear">
                <item android:color="#FF003347" android:offset="0.0" />
                <item android:color="#FF006783" android:offset="0.55" />
                <item android:color="#FF00898A" android:offset="1.0" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
"""
    fg_xml = """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#7DD3FC"
        android:pathData="M54,23 C54,23 32,48 32,63 C32,75.15 41.85,85 54,85 C66.15,85 76,75.15 76,63 C76,48 54,23 54,23 Z" />
    <path
        android:fillColor="#E0F7FF"
        android:pathData="M43,60 C43,52 48,43 51,39 C47,48 47,56 49,62 C50,65 43,64 43,60 Z" />
    <path
        android:pathData="M37,63 L45,63 L49,55 L54,71 L59,51 L63,63 L71,63"
        android:strokeColor="#FFFFFFFF"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:strokeWidth="3.2" />
</vector>
"""
    mono_xml = """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#FF000000"
        android:pathData="M54,23 C54,23 32,48 32,63 C32,75.15 41.85,85 54,85 C66.15,85 76,75.15 76,63 C76,48 54,23 54,23 Z" />
    <path
        android:pathData="M37,63 L45,63 L49,55 L54,71 L59,51 L63,63 L71,63"
        android:strokeColor="#FFFFFFFF"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:strokeWidth="3.4" />
</vector>
"""
    (drawable_dir / "ic_launcher_background.xml").write_text(bg_xml, encoding="utf-8")
    (drawable_dir / "ic_launcher_foreground.xml").write_text(fg_xml, encoding="utf-8")
    (drawable_dir / "ic_launcher_monochrome.xml").write_text(mono_xml, encoding="utf-8")

    # Render adaptive foreground PNG for mipmap densities
    fg_432 = ANDROID_RES_DIR / "_fg_432.png"
    render_html_to_png(wrap_svg_html(SVG_ADAPTIVE_FOREGROUND, "transparent"), fg_432, 432, 432, keep_alpha=True)

    densities = {
        "mdpi": (48, 108),
        "hdpi": (72, 162),
        "xhdpi": (96, 216),
        "xxhdpi": (144, 324),
        "xxxhdpi": (192, 432),
    }
    with Image.open(final_icon_png) as base_icon, Image.open(fg_432) as fg_img:
        for density, (legacy_px, adaptive_px) in densities.items():
            out_dir = ANDROID_RES_DIR / f"mipmap-{density}"
            out_dir.mkdir(parents=True, exist_ok=True)
            base_icon.resize((legacy_px, legacy_px), Image.Resampling.LANCZOS).save(
                out_dir / "ic_launcher.png", format="PNG", optimize=True
            )
            base_icon.resize((legacy_px, legacy_px), Image.Resampling.LANCZOS).save(
                out_dir / "ic_launcher_round.png", format="PNG", optimize=True
            )
            fg_img.resize((adaptive_px, adaptive_px), Image.Resampling.LANCZOS).save(
                out_dir / "ic_launcher_foreground.png", format="PNG", optimize=True
            )
    fg_432.unlink(missing_ok=True)


def main() -> None:
    ICON_DIR.mkdir(parents=True, exist_ok=True)
    VARIANTS_DIR.mkdir(parents=True, exist_ok=True)

    variants = {
        "minimalistic": SVG_MINIMALISTIC,
        "premium_gradient": SVG_PREMIUM_GRADIENT,
        "flat_design": SVG_FLAT_DESIGN,
        "three_dimensional": SVG_THREE_DIMENSIONAL,
        "futuristic": SVG_FUTURISTIC,
    }

    for name, svg in variants.items():
        out_png = VARIANTS_DIR / f"{name}.png"
        render_html_to_png(wrap_svg_html(svg, "transparent"), out_png, 512, 512, keep_alpha=True)
        print(f"Generated variant: {out_png} ({out_png.stat().st_size // 1024} KB)")

    # Select premium_gradient as the winning HydraPulse store icon
    winning_svg = SVG_PREMIUM_GRADIENT
    (ICON_DIR / "icon_source.svg").write_text(winning_svg, encoding="utf-8")
    final_icon = ICON_DIR / "icon_512x512.png"
    render_html_to_png(wrap_svg_html(winning_svg, "transparent"), final_icon, 512, 512, keep_alpha=True)
    print(f"Selected final icon: {final_icon} ({final_icon.stat().st_size // 1024} KB)")

    write_android_adaptive_resources(final_icon)
    print(f"Generated adaptive icon XMLs and mipmap densities in {ANDROID_RES_DIR}")


if __name__ == "__main__":
    main()
