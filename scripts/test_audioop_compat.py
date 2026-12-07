#!/usr/bin/env python3
from __future__ import annotations

import importlib.util
import sys
from pathlib import Path

module_path = Path(__file__).resolve().parents[1] / "app/src/main/python/audioop.py"
spec = importlib.util.spec_from_file_location("demon_audioop", module_path)
assert spec and spec.loader
audioop = importlib.util.module_from_spec(spec)
spec.loader.exec_module(audioop)

sample = (1200).to_bytes(2, sys.byteorder, signed=True)
assert int.from_bytes(audioop.mul(sample, 2, 2.0), sys.byteorder, signed=True) == 2400
peak = (30000).to_bytes(2, sys.byteorder, signed=True)
assert int.from_bytes(audioop.mul(peak, 2, 2.0), sys.byteorder, signed=True) == 32767
negative = (-1200).to_bytes(2, sys.byteorder, signed=True)
assert int.from_bytes(audioop.mul(negative, 2, 0.5), sys.byteorder, signed=True) == -600

for width, fragment in ((2, b"\x00"), (5, b"12345")):
    try:
        audioop.mul(fragment, width, 1.0)
    except audioop.error:
        pass
    else:
        raise AssertionError("invalid sample width/length was accepted")

print("audioop compatibility tests passed")
