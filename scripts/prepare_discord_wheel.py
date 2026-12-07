#!/usr/bin/env python3
"""Fetch discord.py 2.7.1 and remove its Android-unavailable audioop-lts dependency.

The app supplies a narrowly-scoped audioop.mul compatibility module. Voice
transport is not enabled by this app (no bundled Opus/FFmpeg runtime).
"""
from __future__ import annotations

import argparse
import base64
import csv
import hashlib
import io
import json
import re
import urllib.request
import zipfile
from pathlib import Path

VERSION = "2.7.1"
WHEEL_NAME = "discord_py-2.7.1-py3-none-any.whl"
EXPECTED_SHA256 = "849dca2c63b171146f3a7f3f8acc04248098e9e620341b6d670319411641249e"
PYPI_JSON = f"https://pypi.org/pypi/discord.py/{VERSION}/json"


def fetch_wheel() -> bytes:
    request = urllib.request.Request(PYPI_JSON, headers={"User-Agent": "Demon-Bot-Hosting-build/1"})
    with urllib.request.urlopen(request, timeout=30) as response:
        release = json.load(response)

    matches = [item for item in release["urls"] if item["filename"] == WHEEL_NAME]
    if len(matches) != 1:
        raise RuntimeError(f"Expected exactly one PyPI file named {WHEEL_NAME}, found {len(matches)}")
    item = matches[0]
    if item["digests"]["sha256"] != EXPECTED_SHA256:
        raise RuntimeError("PyPI wheel SHA-256 differs from the reviewed discord.py 2.7.1 artifact")

    request = urllib.request.Request(item["url"], headers={"User-Agent": "Demon-Bot-Hosting-build/1"})
    with urllib.request.urlopen(request, timeout=60) as response:
        wheel = response.read()
    actual = hashlib.sha256(wheel).hexdigest()
    if actual != EXPECTED_SHA256:
        raise RuntimeError(f"discord.py wheel checksum mismatch: {actual}")
    return wheel


def patch_wheel(source: bytes) -> bytes:
    with zipfile.ZipFile(io.BytesIO(source), "r") as archive:
        entries = [(info, archive.read(info.filename)) for info in archive.infolist()]

    metadata_names = [name for info, _ in entries if (name := info.filename).endswith(".dist-info/METADATA")]
    if len(metadata_names) != 1:
        raise RuntimeError(f"Expected one wheel METADATA file, found {metadata_names}")
    metadata_name = metadata_names[0]

    patched_entries: list[tuple[zipfile.ZipInfo, bytes]] = []
    removed = 0
    for info, data in entries:
        if info.filename == metadata_name:
            metadata = data.decode("utf-8")
            metadata, removed = re.subn(
                r"(?im)^Requires-Dist: audioop-lts\\s*;[^\\r\\n]*(?:\\r?\\n|$)",
                "",
                metadata,
            )
            if removed != 1:
                raise RuntimeError(f"Expected one audioop-lts dependency marker, removed {removed}")
            if "audioop-lts" in metadata:
                raise RuntimeError("audioop-lts dependency remains in wheel metadata")
            data = metadata.encode("utf-8")
        if info.filename.endswith((".dist-info/RECORD.jws", ".dist-info/RECORD.p7s")):
            raise RuntimeError("Signed wheels are not supported by this metadata patcher")
        if not info.filename.endswith(".dist-info/RECORD"):
            patched_entries.append((info, data))

    record_name = next(info.filename for info, _ in entries if info.filename.endswith(".dist-info/RECORD"))
    record = io.StringIO(newline="")
    writer = csv.writer(record, lineterminator="\\n")
    for info, data in patched_entries:
        digest = base64.urlsafe_b64encode(hashlib.sha256(data).digest()).rstrip(b"=").decode("ascii")
        writer.writerow((info.filename, f"sha256={digest}", len(data)))
    writer.writerow((record_name, "", ""))

    with io.BytesIO() as output:
        with zipfile.ZipFile(output, "w") as patched:
            for info, data in patched_entries:
                patched.writestr(info, data)
            original_record = next(info for info, _ in entries if info.filename == record_name)
            patched.writestr(original_record, record.getvalue().encode("utf-8"))
        return output.getvalue()


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--output-dir", type=Path, required=True)
    args = parser.parse_args()

    args.output_dir.mkdir(parents=True, exist_ok=True)
    output = args.output_dir / WHEEL_NAME
    patched = patch_wheel(fetch_wheel())
    output.write_bytes(patched)
    print(f"Prepared {output} (audioop-lts omitted; audioop.mul shim is bundled in app source)")


if __name__ == "__main__":
    main()
