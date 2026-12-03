"""Visible smoke checks on a running emulator; never selects a physical phone."""
import os
import pathlib
import re
import subprocess
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parents[1]
OUT = ROOT / ".superpowers/sdd/android-v1"
OUT.mkdir(parents=True, exist_ok=True)
serials = subprocess.check_output(["adb", "devices"], text=True)
available = [line.split()[0] for line in serials.splitlines() if line.startswith("emulator-") and line.endswith("\tdevice")]
SERIAL = os.environ.get("CHESS_EMULATOR_SERIAL") or available[0]
assert SERIAL in available, "Select a running emulator"


def adb(*args):
    return subprocess.check_output(["adb", "-s", SERIAL, *args], text=True)


def state():
    adb("shell", "uiautomator", "dump", "/sdcard/chess-ui.xml")
    return ET.fromstring(adb("shell", "cat", "/sdcard/chess-ui.xml"))


def tap(text, substring=False):
    for _ in range(7):
        tree = state()
        for node in tree.iter("node"):
            value = node.get("text", "")
            if text.startswith(("看参考视频", "复制链接")):
                value = node.get("content-desc", "")
            if (text in value if substring else text == value):
                x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
                if x2 > x1 and y2 > y1 and y1 > 65:
                    adb("shell", "input", "tap", str((x1+x2)//2), str((y1+y2)//2))
                    print("Tapped:", value, flush=True)
                    return
        adb("shell", "input", "swipe", "540", "1850", "540", "750", "350")
    raise RuntimeError("Visible text not found: " + text)


def capture(name):
    state()
    output = ROOT / "docs/screenshots" / (name + ".png")
    with output.open("wb") as file:
        subprocess.run(["adb", "-s", SERIAL, "exec-out", "screencap", "-p"], stdout=file, check=True)


def video(title, part, bvid="BV1aqhR6sEVi"):
    tap("看参考视频 · " + title)
    activity = adb("shell", "dumpsys", "activity", "activities")
    (OUT / f"video-part-{part}.txt").write_text(activity)
    assert "com.android.chrome" in activity
    assert bvid in activity and f"p={part}" in activity
    print(f"External browser received Bilibili p={part}", flush=True)
    adb("shell", "input", "keyevent", "4")
    tree = state()
    assert any("战术课程" in node.get("text", "") for node in tree.iter("node")) or any("参考课程" in node.get("text", "") for node in tree.iter("node"))
    print("Returned to course", flush=True)


if __name__ == "__main__":
    tap("按主题学", substring=True)
    tap("双攻：一子，两处威胁")
    capture("course-fork")
    tap("参考视频")
    video("第 3 集 · 击双捉双", 3)
    video("第 4 集 · 击双捉双", 4)
    tap("‹ 返回")
    tap("牵制：它真的能动吗？")
    tap("参考视频")
    video("第 7 集 · 牵制", 7)
    try:
        adb("shell", "pm", "disable-user", "--user", "0", "com.android.chrome")
        tap("看参考视频 · 第 7 集 · 牵制")
        tap("暂时没有应用能打开", substring=True)
        tree = state()
        assert any("暂时没有应用能打开" in node.get("text", "") for node in tree.iter("node"))
        tap("复制链接 · 第 7 集 · 牵制")
        capture("video-fallback")
        print("Missing-browser feedback and copy-link button verified", flush=True)
    finally:
        adb("shell", "pm", "enable", "com.android.chrome")
