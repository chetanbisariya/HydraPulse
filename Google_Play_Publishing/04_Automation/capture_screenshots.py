"""Automated real-device / emulator screenshot capture for HydraPulse using ADB + UI Automator."""

from __future__ import annotations

import json
import os
import re
import shutil
import subprocess
import time
import xml.etree.ElementTree as ET
from dataclasses import dataclass, asdict
from pathlib import Path
from typing import Optional

from PIL import Image

PROJECT_ROOT = Path(__file__).resolve().parents[2]
SCREENSHOTS_ROOT = PROJECT_ROOT / "Google_Play_Publishing" / "03_Screenshots"
RAW_DIR = SCREENSHOTS_ROOT / "Raw_Screenshots"
PACKAGE_NAME = "com.chetanbisariya.hydrapulse"
MAIN_ACTIVITY = f"{PACKAGE_NAME}/.MainActivity"


def find_sdk_tool(relative_win: str, cli_name: str) -> Optional[str]:
    local_props = PROJECT_ROOT / "local.properties"
    if local_props.is_file():
        for line in local_props.read_text(encoding="utf-8", errors="ignore").splitlines():
            if line.startswith("sdk.dir="):
                raw_sdk = line.split("=", 1)[1].strip().replace("\\\\", "\\").replace("\\:", ":")
                candidate = Path(raw_sdk) / relative_win
                if candidate.is_file():
                    return str(candidate)
    default_sdk = Path.home() / "AppData" / "Local" / "Android" / "Sdk" / relative_win
    if default_sdk.is_file():
        return str(default_sdk)
    return shutil.which(cli_name)


ADB = find_sdk_tool(r"platform-tools\adb.exe", "adb")
EMULATOR = find_sdk_tool(r"emulator\emulator.exe", "emulator")


@dataclass
class DeviceInfo:
    serial: str
    model: str
    width_px: int
    height_px: int
    density: int
    smallest_width_dp: float
    category: str  # phone | tablet_7 | tablet_10 | foldable


def run_adb(serial: Optional[str], *args: str, timeout: int = 30) -> subprocess.CompletedProcess[str]:
    if not ADB:
        raise RuntimeError("ADB executable not found in Android SDK or PATH.")
    cmd = [ADB]
    if serial:
        cmd.extend(["-s", serial])
    cmd.extend(args)
    return subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)


def list_connected_devices() -> list[DeviceInfo]:
    if not ADB:
        return []
    res = run_adb(None, "devices", "-l")
    devices: list[DeviceInfo] = []
    for line in res.stdout.splitlines()[1:]:
        line = line.strip()
        if not line or "device " not in line:
            continue
        parts = line.split()
        serial = parts[0]
        model = next((p.split(":", 1)[1] for p in parts if p.startswith("model:")), serial)
        wm_size = run_adb(serial, "shell", "wm", "size").stdout
        wm_density = run_adb(serial, "shell", "wm", "density").stdout
        size_m = re.search(r"(\d+)x(\d+)", wm_size)
        dens_m = re.search(r"(\d+)", wm_density)
        w = int(size_m.group(1)) if size_m else 1080
        h = int(size_m.group(2)) if size_m else 1920
        d = int(dens_m.group(1)) if dens_m else 420
        sw_dp = min(w, h) * 160.0 / max(1, d)

        features = run_adb(serial, "shell", "pm", "list", "features").stdout
        if "android.hardware.sensor.hinge_angle" in features or (min(w, h) / max(w, h) > 0.72 and sw_dp >= 580):
            category = "foldable"
        elif sw_dp >= 720:
            category = "tablet_10"
        elif sw_dp >= 580:
            category = "tablet_7"
        else:
            category = "phone"

        devices.append(
            DeviceInfo(
                serial=serial,
                model=model,
                width_px=w,
                height_px=h,
                density=d,
                smallest_width_dp=round(sw_dp, 1),
                category=category,
            )
        )
    return devices


def list_avds() -> list[str]:
    if not EMULATOR:
        return []
    res = subprocess.run([EMULATOR, "-list-avds"], capture_output=True, text=True, timeout=15)
    return [line.strip() for line in res.stdout.splitlines() if line.strip()]


def dump_ui_xml(serial: str) -> ET.Element:
    run_adb(serial, "shell", "uiautomator", "dump", "/sdcard/hydrapulse_uidump.xml")
    local_xml = RAW_DIR / "_tmp_uidump.xml"
    run_adb(serial, "pull", "/sdcard/hydrapulse_uidump.xml", str(local_xml))
    tree = ET.parse(local_xml)
    local_xml.unlink(missing_ok=True)
    return tree.getroot()


def parse_bounds(bounds_str: str) -> tuple[int, int, int, int]:
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds_str)
    if not m:
        return (0, 0, 0, 0)
    return tuple(int(m.group(i)) for i in range(1, 5))  # type: ignore[return-value]


def find_node_center(
    root: ET.Element,
    *,
    text: Optional[str] = None,
    text_contains: Optional[str] = None,
    content_desc: Optional[str] = None,
    min_y: int = 0,
    max_y: int = 99999,
) -> Optional[tuple[int, int]]:
    for node in root.iter("node"):
        n_text = node.attrib.get("text", "")
        n_desc = node.attrib.get("content-desc", "")
        b = parse_bounds(node.attrib.get("bounds", ""))
        cy = (b[1] + b[3]) // 2
        if not (min_y <= cy <= max_y):
            continue
        matched = False
        if text is not None and n_text == text:
            matched = True
        elif text_contains is not None and text_contains.lower() in n_text.lower():
            matched = True
        elif content_desc is not None and n_desc == content_desc:
            matched = True
        if matched and (b[2] > b[0] and b[3] > b[1]):
            return ((b[0] + b[2]) // 2, cy)
    return None


def tap(serial: str, x: int, y: int, wait_sec: float = 0.8) -> None:
    run_adb(serial, "shell", "input", "tap", str(x), str(y))
    time.sleep(wait_sec)


def swipe(serial: str, x1: int, y1: int, x2: int, y2: int, duration_ms: int = 400, wait_sec: float = 0.8) -> None:
    run_adb(serial, "shell", "input", "swipe", str(x1), str(y1), str(x2), str(y2), str(duration_ms))
    time.sleep(wait_sec)


def capture_screencap(serial: str, out_path: Path) -> Path:
    out_path.parent.mkdir(parents=True, exist_ok=True)
    # Hide soft keyboard if open before capturing
    run_adb(serial, "shell", "input", "keyevent", "KEYCODE_ESCAPE")
    time.sleep(0.25)
    remote_tmp = "/sdcard/hydrapulse_cap.png"
    run_adb(serial, "shell", "screencap", "-p", remote_tmp)
    run_adb(serial, "pull", remote_tmp, str(out_path))
    run_adb(serial, "shell", "rm", "-f", remote_tmp)
    # Strip alpha to clean 24-bit RGB PNG
    with Image.open(out_path) as img:
        img.convert("RGB").save(out_path, format="PNG", optimize=True)
    print(f"Captured: {out_path.name} ({out_path.stat().st_size // 1024} KB)")
    return out_path


def tap_element(serial: str, *, text: Optional[str] = None, text_contains: Optional[str] = None, content_desc: Optional[str] = None, min_y: int = 0, max_y: int = 99999, wait_sec: float = 0.9) -> bool:
    root = dump_ui_xml(serial)
    pos = find_node_center(root, text=text, text_contains=text_contains, content_desc=content_desc, min_y=min_y, max_y=max_y)
    if not pos:
        return False
    tap(serial, pos[0], pos[1], wait_sec=wait_sec)
    return True


def capture_device_flow(device: DeviceInfo, prefix: str) -> list[str]:
    serial = device.serial
    w, h = device.width_px, device.height_px
    captured: list[str] = []

    # Fresh launch cleanly
    run_adb(serial, "shell", "am", "force-stop", PACKAGE_NAME)
    time.sleep(0.5)
    run_adb(serial, "shell", "am", "start", "-n", MAIN_ACTIVITY)
    time.sleep(2.2)

    # Dismiss notification permission dialog if Android prompts
    tap_element(serial, text="Allow", wait_sec=0.8)
    tap_element(serial, text="While using the app", wait_sec=0.8)

    # Ensure realistic intake on Today screen (avoid empty dashboard)
    root = dump_ui_xml(serial)
    if find_node_center(root, text_contains="No drinks logged yet") is not None:
        tap_element(serial, text="Bottle", wait_sec=0.6)
        tap_element(serial, text="Glass", wait_sec=2.6)  # wait past 2s toast

    # Wait briefly so any transient toast fades cleanly before capture
    time.sleep(2.2)

    # 1. Dashboard Top (Wave Gauge + Quick Add)
    p1 = RAW_DIR / f"{prefix}_01_dashboard.png"
    capture_screencap(serial, p1)
    captured.append(p1.name)

    # 2. Dashboard Scrolled (HydraAI Coach card + Today's Intake Log)
    swipe(serial, w // 2, int(h * 0.72), w // 2, int(h * 0.28), duration_ms=450, wait_sec=0.9)
    p2 = RAW_DIR / f"{prefix}_02_dashboard_ai_logs.png"
    capture_screencap(serial, p2)
    captured.append(p2.name)

    # Scroll back up gently
    swipe(serial, w // 2, int(h * 0.30), w // 2, int(h * 0.75), duration_ms=400, wait_sec=0.7)

    # 3. HydraAI Coach Sheet (with workout electrolyte coaching & 1-tap action)
    if tap_element(serial, content_desc="HydraAI Coach", wait_sec=1.0):
        tap_element(serial, text="Ran 45 min", wait_sec=0.9)
        p3 = RAW_DIR / f"{prefix}_03_ai_coach.png"
        capture_screencap(serial, p3)
        captured.append(p3.name)
        # Close bottom sheet cleanly
        tap_element(serial, content_desc="Close sheet", wait_sec=0.7)

    # 4. Calculator Tab
    if tap_element(serial, text="Calculator", min_y=int(h * 0.8), wait_sec=1.0):
        p4 = RAW_DIR / f"{prefix}_04_calculator.png"
        capture_screencap(serial, p4)
        captured.append(p4.name)

    # 5. Reminders Tab
    if tap_element(serial, text="Reminders", min_y=int(h * 0.8), wait_sec=1.0):
        p5 = RAW_DIR / f"{prefix}_05_reminders.png"
        capture_screencap(serial, p5)
        captured.append(p5.name)

    # 6. History Tab (Streaks + AI Habit Insights + Trend Chart)
    if tap_element(serial, text="History", min_y=int(h * 0.8), wait_sec=1.0):
        p6 = RAW_DIR / f"{prefix}_06_history_charts.png"
        capture_screencap(serial, p6)
        captured.append(p6.name)

        # 7. History Scrolled (28-Day Goal Heatmap + Beverage Breakdown)
        swipe(serial, w // 2, int(h * 0.75), w // 2, int(h * 0.25), duration_ms=450, wait_sec=0.9)
        p7 = RAW_DIR / f"{prefix}_07_history_heatmap.png"
        capture_screencap(serial, p7)
        captured.append(p7.name)

    # 8. Settings Tab + Dark Mode Showcase (and restore System theme afterward)
    if tap_element(serial, text="Settings", min_y=int(h * 0.8), wait_sec=1.0):
        tap_element(serial, text="Dark", wait_sec=0.8)
        p8 = RAW_DIR / f"{prefix}_08_settings_dark.png"
        capture_screencap(serial, p8)
        captured.append(p8.name)
        # Restore System theme so user's preferred theme remains intact
        tap_element(serial, text="System", wait_sec=0.5)

    return captured


def main() -> None:
    RAW_DIR.mkdir(parents=True, exist_ok=True)
    for folder in ("Phone", "Tablet_7_Inch", "Tablet_10_Inch", "Foldable"):
        (SCREENSHOTS_ROOT / folder).mkdir(parents=True, exist_ok=True)

    devices = list_connected_devices()
    avds = list_avds()
    manifest: dict[str, object] = {
        "adb_path": ADB,
        "emulator_path": EMULATOR,
        "available_avds": avds,
        "connected_devices": [asdict(d) for d in devices],
        "captured_by_category": {},
        "blockers": [],
    }

    captured_by_cat: dict[str, list[str]] = {}
    for dev in devices:
        print(f"Capturing genuine screenshots on {dev.category} ({dev.model}, {dev.width_px}x{dev.height_px})...")
        files = capture_device_flow(dev, dev.category)
        captured_by_cat[dev.category] = files

    manifest["captured_by_category"] = captured_by_cat

    blockers: list[str] = []
    for req_cat, label in [
        ("phone", "Phone"),
        ("tablet_7", "7-inch Tablet"),
        ("tablet_10", "10-inch Tablet"),
        ("foldable", "Foldable"),
    ]:
        if req_cat not in captured_by_cat:
            blockers.append(
                f"{label}: No connected {req_cat} device or Android emulator AVD available locally "
                f"(SDK system-images not installed; avds={avds})."
            )
    manifest["blockers"] = blockers

    manifest_path = RAW_DIR / "capture_manifest.json"
    manifest_path.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"Capture manifest written to {manifest_path}")
    for b in blockers:
        print(f"BLOCKER: {b}")


if __name__ == "__main__":
    main()
