#!/usr/bin/env python3
"""Verify native iOS and Android endpoint path sets stay aligned."""

from __future__ import annotations

import re
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]

# Android supports direct username/password sign-in for Hermes Dashboard. The
# dashboard session endpoints are intentionally not part of the iOS client API.
ANDROID_ONLY_AUTH_PATHS = {
    "/api/auth/me",
    "/api/auth/providers",
    "/api/status",
    "/auth/logout",
    "/auth/password-login",
}


def normalize_dynamic_path(path: str) -> str:
    path = re.sub(r"\\\([^)]*\)", "{param}", path)
    return re.sub(r"\$\{[^}]*\}|\$[A-Za-z_][A-Za-z0-9_]*", "{param}", path)


def paths_from_ios() -> set[str]:
    text = (ROOT / "HermesGo" / "Networking" / "Endpoints.swift").read_text(encoding="utf-8")
    return {normalize_dynamic_path(path) for path in re.findall(r'return\s+"(/[^"]+)"', text)}


def paths_from_android() -> set[str]:
    text = (ROOT / "android" / "app" / "src" / "main" / "java" / "com" / "uzairansar" / "hermesgo" / "core" / "network" / "Endpoint.kt").read_text(encoding="utf-8")
    return {normalize_dynamic_path(path) for path in re.findall(r'Endpoint\(\s*"(/[^"]+)"', text)}


def report_delta(left_name: str, left: set[str], right_name: str, right: set[str]) -> bool:
    ok = True
    missing = sorted(left - right)
    extra = sorted(right - left)
    if missing:
        ok = False
        print(f"{right_name} is missing paths from {left_name}:")
        for path in missing:
            print(f"  - {path}")
    if extra:
        ok = False
        print(f"{right_name} has paths not present in {left_name}:")
        for path in extra:
            print(f"  - {path}")
    return ok


def main() -> int:
    ios = paths_from_ios()
    android = paths_from_android()
    android_common = android - ANDROID_ONLY_AUTH_PATHS

    ok = True
    missing_auth_paths = sorted(ANDROID_ONLY_AUTH_PATHS - android)
    if missing_auth_paths:
        ok = False
        print("Android is missing required Dashboard username/password auth paths:")
        for path in missing_auth_paths:
            print(f"  - {path}")
    ok &= report_delta("iOS", ios, "Android", android_common)
    ok &= report_delta("Android", android_common, "iOS", ios)

    if ok:
        print(f"Endpoint parity OK: {len(ios)} shared paths ({len(ANDROID_ONLY_AUTH_PATHS)} Android-only auth paths)")
        return 0
    return 1


if __name__ == "__main__":
    sys.exit(main())
