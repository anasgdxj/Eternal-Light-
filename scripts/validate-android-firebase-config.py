#!/usr/bin/env python3
"""Validate the Android Firebase client config without printing credentials."""

from __future__ import annotations

import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CONFIG_PATH = ROOT / "app" / "google-services.json"
GRADLE_PATH = ROOT / "app" / "build.gradle.kts"


def fail(message: str) -> None:
    raise SystemExit(f"Firebase configuration validation failed: {message}")


def main() -> None:
    if not CONFIG_PATH.is_file() or CONFIG_PATH.stat().st_size == 0:
        fail("app/google-services.json is missing or empty.")

    try:
        config = json.loads(CONFIG_PATH.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as error:
        fail(f"app/google-services.json is invalid JSON ({type(error).__name__}).")

    project = config.get("project_info") or {}
    project_id = project.get("project_id")
    project_number = str(project.get("project_number") or "")
    clients = config.get("client") or []
    if not project_id or not project_number or not clients:
        fail("project_info or client entries are incomplete.")

    gradle = GRADLE_PATH.read_text(encoding="utf-8")
    package_match = re.search(r'applicationId\\s*=\\s*"([^"]+)"', gradle)
    if not package_match:
        fail("applicationId could not be read from app/build.gradle.kts.")
    package_name = package_match.group(1)

    matching = []
    for client in clients:
        info = client.get("client_info") or {}
        android = info.get("android_client_info") or {}
        if android.get("package_name") == package_name:
            matching.append((client, info))

    if len(matching) != 1:
        fail(f"expected exactly one Firebase client for {package_name}; found {len(matching)}.")

    client, info = matching[0]
    app_id = info.get("mobilesdk_app_id") or ""
    expected_prefix = f"1:{project_number}:android:"
    if not app_id.startswith(expected_prefix):
        fail("mobilesdk_app_id does not match the Firebase project number.")

    api_keys = client.get("api_key") or []
    if not any(isinstance(item.get("current_key"), str) and item["current_key"].strip()
               for item in api_keys if isinstance(item, dict)):
        fail("Firebase Android client API key is missing.")

    print(
        "Android Firebase client configuration validated "
        f"(project={project_id}, package={package_name})."
    )


if __name__ == "__main__":
    main()
