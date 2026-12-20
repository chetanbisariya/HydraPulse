"""Local headless Chrome/Edge + Pillow rendering utilities for HydraPulse Play Store graphics."""

from __future__ import annotations

import base64
import shutil
import subprocess
import tempfile
import uuid
from pathlib import Path
from typing import Optional

from PIL import Image


def find_browser_executable() -> Optional[str]:
    candidates = [
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
    ]
    for path in candidates:
        if Path(path).is_file():
            return path
    for name in ("google-chrome", "chromium", "chrome", "msedge"):
        found = shutil.which(name)
        if found:
            return found
    return None


def image_to_data_uri(image_path: Path) -> str:
    data = image_path.read_bytes()
    b64 = base64.b64encode(data).decode("ascii")
    return f"data:image/png;base64,{b64}"


def render_html_to_png(
    html_content: str,
    output_path: Path,
    width: int,
    height: int,
    keep_alpha: bool = False,
) -> Path:
    """Render an HTML/SVG document cleanly at exact pixel dimensions using local headless Chrome/Edge."""
    browser = find_browser_executable()
    if not browser:
        raise RuntimeError(
            "Local Chrome/Edge executable not found. Install Chrome or Edge to render SVG/HTML graphics."
        )

    output_path.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="hydrapulse_render_") as tmp_dir:
        tmp_path = Path(tmp_dir)
        html_file = tmp_path / f"scene_{uuid.uuid4().hex[:8]}.html"
        raw_shot = tmp_path / "raw_shot.png"
        user_data_dir = tmp_path / "profile"
        html_file.write_text(html_content, encoding="utf-8")

        cmd = [
            browser,
            "--headless=new",
            "--disable-gpu",
            "--no-sandbox",
            "--disable-dev-shm-usage",
            "--hide-scrollbars",
            "--run-all-compositor-stages-before-draw",
            "--force-device-scale-factor=1",
            f"--user-data-dir={user_data_dir}",
            f"--window-size={width},{height}",
            f"--screenshot={raw_shot}",
            html_file.resolve().as_uri(),
        ]
        result = subprocess.run(cmd, capture_output=True, text=True, timeout=60)
        if not raw_shot.is_file():
            # Fallback to legacy --headless flag if --headless=new fails
            cmd[1] = "--headless"
            result = subprocess.run(cmd, capture_output=True, text=True, timeout=60)
        if not raw_shot.is_file():
            raise RuntimeError(
                f"Headless browser screenshot failed (code={result.returncode}): {result.stderr}"
            )

        with Image.open(raw_shot) as img:
            if img.size != (width, height):
                # Crop or resize cleanly to exact target dimensions
                if img.width >= width and img.height >= height:
                    img = img.crop((0, 0, width, height))
                else:
                    img = img.resize((width, height), Image.Resampling.LANCZOS)
            target_mode = "RGBA" if keep_alpha else "RGB"
            converted = img.convert(target_mode)
            converted.save(output_path, format="PNG", optimize=True)

    return output_path
