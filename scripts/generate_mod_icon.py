#!/usr/bin/env python3
"""Carbon Admin Mod icin 128x128 sik piksel-art mod ikonu (icon.png) uretir."""

from __future__ import annotations

import math
import struct
import zlib
from pathlib import Path


def encode_png_rgba(width: int, height: int, pixels: list[tuple[int, int, int, int]]) -> bytes:
    def chunk(ctype: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(ctype + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + ctype + data + struct.pack(">I", crc)

    raw = bytearray()
    for y in range(height):
        raw.append(0)
        row = y * width
        for x in range(width):
            r, g, b, a = pixels[row + x]
            raw.extend((r & 255, g & 255, b & 255, a & 255))

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    return (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
        + chunk(b"IEND", b"")
    )


def build_icon() -> bytes:
    size = 128
    pixels: list[tuple[int, int, int, int]] = []
    for y in range(size):
        for x in range(size):
            cx, cy = x - 63.5, y - 63.5
            dist = math.hypot(cx, cy)
            # Koyu karbon-siber arka plan
            bg = max(0.0, 1.0 - dist / 78.0)
            r = int(12 + 20 * bg)
            g = int(16 + 34 * bg)
            b = int(26 + 52 * bg)

            # Radar halkalari
            if abs(dist - 46.0) <= 1.4 or abs(dist - 30.0) <= 1.1:
                r, g, b = 0, 185, 225
            elif (abs(cx) <= 1.0 and abs(cy) <= 50) or (abs(cy) <= 1.0 and abs(cx) <= 50):
                r, g, b = min(255, r + 35), min(255, g + 75), min(255, b + 95)

            # Dis kalkan cercevesi
            if x in range(8, 13) or x in range(115, 120) or y in range(8, 13) or y in range(115, 120):
                if 8 <= x <= 119 and 8 <= y <= 119:
                    r, g, b = 0, 245, 255

            # Merkezde parlayan kalkan / C-Admin amblemi
            shield = abs(cx) * 1.1 + abs(cy) * 0.9
            if shield <= 17.0:
                r, g, b = 0, 255, 170
            elif shield <= 21.0:
                r, g, b = 255, 215, 0

            # Radar noktalari (sandik altin, dusman kirmizi)
            if math.hypot(x - 86, y - 40) <= 4.2:
                r, g, b = 255, 215, 0
            elif math.hypot(x - 42, y - 82) <= 4.2:
                r, g, b = 255, 50, 80

            pixels.append((r, g, b, 255))

    return encode_png_rgba(size, size, pixels)


if __name__ == "__main__":
    out = Path(__file__).resolve().parent / "generated_icon.png"
    out.write_bytes(build_icon())
    print(f"Ikon uretildi: {out}")
