#!/usr/bin/env python3
"""Optional desktop companion; uses authorized Android Platform Tools, no root."""
import argparse
import pathlib
import re
import subprocess
import sys

def adb(*args):
    p = subprocess.run(["adb", *args], text=True, capture_output=True, check=True)
    if p.stderr.strip():
        print(p.stderr.strip(), file=sys.stderr)
    return p.stdout

def main():
    p = argparse.ArgumentParser(description=__doc__)
    sub = p.add_subparsers(dest="action", required=True)
    mode = sub.add_parser("mode", help="Request Android Game Mode for a supported installed game")
    mode.add_argument("package")
    mode.add_argument("profile", choices=["standard", "performance", "battery"])
    sub.add_parser("begin", help="Clear and enable SurfaceFlinger timing stats")
    end = sub.add_parser("end", help="Save raw timing stats and disable collection")
    end.add_argument("output", type=pathlib.Path)
    a = p.parse_args()
    if a.action == "mode":
        if not re.fullmatch(r"[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z0-9_]+)+", a.package):
            p.error("Expected an Android package name")
        print(adb("shell", "cmd", "game", "mode", a.profile, a.package))
        print("Request sent; confirm support and selected mode in device Game Dashboard, then restart the game. No FPS guarantee.")
    elif a.action == "begin":
        print(adb("shell", "dumpsys", "SurfaceFlinger", "--timestats", "-clear", "-enable"))
        print("Play a repeatable scene. Run end when finished; this capture includes other displayed surfaces.")
    else:
        try:
            raw = adb("shell", "dumpsys", "SurfaceFlinger", "--timestats", "-dump")
            with a.output.open("x", encoding="utf-8") as f:
                f.write(raw)
            print("Saved", a.output, "- locate the actual game layer, not display/compositor refresh.")
        finally:
            print(adb("shell", "dumpsys", "SurfaceFlinger", "--timestats", "-disable"))

if __name__ == "__main__":
    try:
        main()
    except (OSError, subprocess.CalledProcessError) as e:
        print("ADB or file operation failed:", e, file=sys.stderr)
        if isinstance(e, subprocess.CalledProcessError):
            print(e.stdout, e.stderr, file=sys.stderr)
        sys.exit(1)
