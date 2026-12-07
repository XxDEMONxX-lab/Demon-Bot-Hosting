"""Small audioop compatibility shim for discord.py's PCM volume helper.

discord.py 2.7.1 imports audioop at package import time, but Python 3.13+
removed it from the standard library. This app only needs audioop.mul(width=2).
Voice transport is not bundled, so this deliberately does not emulate the
rest of the historical audioop API.
"""
from __future__ import annotations

import math
import sys


class error(Exception):
    """Raised for invalid audioop arguments."""


def mul(fragment: bytes, width: int, factor: float) -> bytes:
    if width not in (1, 2, 3, 4):
        raise error("unsupported sample width")
    data = bytes(fragment)
    if len(data) % width:
        raise error("not a whole number of samples")
    try:
        multiplier = float(factor)
    except (TypeError, ValueError, OverflowError) as exc:
        raise TypeError("factor must be a real number") from exc
    if not math.isfinite(multiplier):
        raise OverflowError("factor must be finite")

    minimum = -(1 << (width * 8 - 1))
    maximum = (1 << (width * 8 - 1)) - 1
    result = bytearray(len(data))
    for offset in range(0, len(data), width):
        sample = int.from_bytes(data[offset : offset + width], sys.byteorder, signed=True)
        scaled = max(minimum, min(maximum, int(sample * multiplier)))
        result[offset : offset + width] = scaled.to_bytes(width, sys.byteorder, signed=True)
    return bytes(result)
