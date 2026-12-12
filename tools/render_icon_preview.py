#!/usr/bin/env python3
"""Render A2EL launcher icon preview from the BUILT APK's vector pathData.

Input is NOT the source XML and NOT hand-drawn coordinates: this script runs
`aapt2 dump xmltree` on the APK, extracts the foreground vector paths
(pathData + fill/stroke colors) and the background gradient, converts every
path command (M/L/C/a/Z) to polylines using the SVG endpoint-to-center arc
parameterization (SVG 1.1 F.6.5), and rasterizes with PIL.

Usage: render_icon_preview.py <apk> <out_png>
Output: 3-panel 432px-per-panel preview:
  1) foreground alone on gray
  2) foreground + gradient background, circle mask
  3) foreground + gradient background, rounded-square mask
"""
import math
import re
import subprocess
import sys

from PIL import Image, ImageDraw

SIZE = 432          # px per panel; viewport is 108 units -> scale 4
SCALE = SIZE / 108.0


def dump(apk, resfile):
    return subprocess.run(
        ["aapt2", "dump", "xmltree", apk, "--file", resfile],
        capture_output=True, text=True, check=True).stdout


def find_foreground(apk):
    """Locate the 108x108 vector (launcher foreground) inside the APK."""
    listing = subprocess.run(["unzip", "-l", apk], capture_output=True,
                             text=True, check=True).stdout
    for name in re.findall(r"(res/\S+\.xml)", listing):
        try:
            out = dump(apk, name)
        except subprocess.CalledProcessError:
            continue
        if "viewportWidth" in out and "=108" in out and "pathData" in out:
            return name, out
    raise SystemExit("foreground vector not found in APK")


def find_gradient(apk):
    listing = subprocess.run(["unzip", "-l", apk], capture_output=True,
                             text=True, check=True).stdout
    for name in re.findall(r"(res/\S+\.xml)", listing):
        try:
            out = dump(apk, name)
        except subprocess.CalledProcessError:
            continue
        m = re.search(r"startColor\(0x[0-9a-f]+\)=#([0-9a-f]{8}).*?"
                      r"endColor\(0x[0-9a-f]+\)=#([0-9a-f]{8})", out, re.S)
        if m:
            return name, m.group(1), m.group(2)
    raise SystemExit("background gradient not found in APK")


def argb(hex8):
    a, r, g, b = (int(hex8[i:i + 2], 16) for i in (0, 2, 4, 6))
    return (r, g, b, a)


def parse_paths(xmltree):
    paths = []
    for block in re.split(r"E: path ", xmltree)[1:]:
        d = re.search(r'pathData\(0x[0-9a-f]+\)="([^"]+)"', block)
        if not d:
            continue
        fill = re.search(r"fillColor\(0x[0-9a-f]+\)=#([0-9a-f]{8})", block)
        stroke = re.search(r"strokeColor\(0x[0-9a-f]+\)=#([0-9a-f]{8})", block)
        sw = re.search(r"strokeWidth\(0x[0-9a-f]+\)=([0-9.]+)", block)
        paths.append({
            "d": d.group(1),
            "fill": argb(fill.group(1)) if fill else None,
            "stroke": argb(stroke.group(1)) if stroke else None,
            "strokeWidth": float(sw.group(1)) if sw else 0.0,
        })
    return paths


# ---------- pathData -> polyline ----------

TOKEN = re.compile(r"[MLCaZz]|[-+]?\d*\.?\d+(?:[eE][-+]?\d+)?")


def arc_points(x1, y1, rx, ry, phi_deg, large_arc, sweep, x2, y2, n=48):
    """SVG endpoint -> center parameterization (spec F.6.5), returns points."""
    if rx == 0 or ry == 0 or (x1 == x2 and y1 == y2):
        return [(x2, y2)]
    phi = math.radians(phi_deg % 360)
    cos_p, sin_p = math.cos(phi), math.sin(phi)
    dx, dy = (x1 - x2) / 2.0, (y1 - y2) / 2.0
    x1p = cos_p * dx + sin_p * dy
    y1p = -sin_p * dx + cos_p * dy
    rx, ry = abs(rx), abs(ry)
    lam = x1p * x1p / (rx * rx) + y1p * y1p / (ry * ry)
    if lam > 1:
        s = math.sqrt(lam)
        rx *= s
        ry *= s
    num = rx * rx * ry * ry - rx * rx * y1p * y1p - ry * ry * x1p * x1p
    den = rx * rx * y1p * y1p + ry * ry * x1p * x1p
    co = math.sqrt(max(0.0, num / den)) if den else 0.0
    if large_arc == sweep:
        co = -co
    cxp = co * rx * y1p / ry
    cyp = -co * ry * x1p / rx
    cx = cos_p * cxp - sin_p * cyp + (x1 + x2) / 2.0
    cy = sin_p * cxp + cos_p * cyp + (y1 + y2) / 2.0

    def angle(ux, uy, vx, vy):
        d = math.sqrt((ux * ux + uy * uy) * (vx * vx + vy * vy))
        a = math.acos(max(-1.0, min(1.0, (ux * vx + uy * vy) / d)))
        return -a if ux * vy - uy * vx < 0 else a

    ux, uy = (x1p - cxp) / rx, (y1p - cyp) / ry
    vx, vy = (-x1p - cxp) / rx, (-y1p - cyp) / ry
    theta1 = angle(1, 0, ux, uy)
    dtheta = angle(ux, uy, vx, vy)
    if not sweep and dtheta > 0:
        dtheta -= 2 * math.pi
    elif sweep and dtheta < 0:
        dtheta += 2 * math.pi
    pts = []
    for i in range(1, n + 1):
        t = theta1 + dtheta * i / n
        ex, ey = rx * math.cos(t), ry * math.sin(t)
        pts.append((cos_p * ex - sin_p * ey + cx,
                    sin_p * ex + cos_p * ey + cy))
    return pts


def cubic(p0, p1, p2, p3, n=32):
    pts = []
    for i in range(1, n + 1):
        t = i / n
        mt = 1 - t
        x = mt**3 * p0[0] + 3 * mt * mt * t * p1[0] + 3 * mt * t * t * p2[0] + t**3 * p3[0]
        y = mt**3 * p0[1] + 3 * mt * mt * t * p1[1] + 3 * mt * t * t * p2[1] + t**3 * p3[1]
        pts.append((x, y))
    return pts


def path_to_points(d):
    tokens = TOKEN.findall(d)
    pts, cur, start, i = [], (0.0, 0.0), (0.0, 0.0), 0
    cmd = None
    while i < len(tokens):
        tok = tokens[i]
        if tok in "MLCaZz":
            cmd = tok
            i += 1
            if cmd in "Zz":
                pts.append(start)
                cur = start
                continue
        if cmd == "M":
            cur = (float(tokens[i]), float(tokens[i + 1])); i += 2
            start = cur
            pts.append(cur)
            cmd = "L"
        elif cmd == "L":
            cur = (float(tokens[i]), float(tokens[i + 1])); i += 2
            pts.append(cur)
        elif cmd == "C":
            p1 = (float(tokens[i]), float(tokens[i + 1]))
            p2 = (float(tokens[i + 2]), float(tokens[i + 3]))
            p3 = (float(tokens[i + 4]), float(tokens[i + 5])); i += 6
            pts += cubic(cur, p1, p2, p3)
            cur = p3
        elif cmd == "a":
            rx, ry, phi = float(tokens[i]), float(tokens[i + 1]), float(tokens[i + 2])
            laf, sf = int(float(tokens[i + 3])), int(float(tokens[i + 4]))
            end = (cur[0] + float(tokens[i + 5]), cur[1] + float(tokens[i + 6])); i += 7
            pts += arc_points(cur[0], cur[1], rx, ry, phi, laf, sf, end[0], end[1])
            cur = end
        else:
            raise ValueError(f"unsupported token {tok!r} in {d!r}")
    return [(x * SCALE, y * SCALE) for x, y in pts]


# ---------- rasterize ----------

def draw_foreground(img, paths):
    dr = ImageDraw.Draw(img, "RGBA")
    for p in paths:
        pts = path_to_points(p["d"])
        if p["fill"] and p["fill"][3] > 0:
            dr.polygon(pts, fill=p["fill"])
        if p["stroke"] and p["stroke"][3] > 0 and p["strokeWidth"] > 0:
            w = max(1, round(p["strokeWidth"] * SCALE))
            dr.line(pts, fill=p["stroke"], width=w, joint="curve")
            r = w / 2
            for x, y in pts[::8] + pts[-1:]:
                dr.ellipse([x - r, y - r, x + r, y + r], fill=p["stroke"])
    return img


def gradient_bg(c1, c2):
    img = Image.new("RGBA", (SIZE, SIZE))
    px = img.load()
    for y in range(SIZE):
        for x in range(SIZE):
            t = (x + y) / (2 * (SIZE - 1))  # 135-degree diagonal approx
            px[x, y] = tuple(round(c1[i] + (c2[i] - c1[i]) * t) for i in range(3)) + (255,)
    return img


def apply_mask(img, kind):
    mask = Image.new("L", (SIZE, SIZE), 0)
    dr = ImageDraw.Draw(mask)
    if kind == "circle":
        dr.ellipse([0, 0, SIZE - 1, SIZE - 1], fill=255)
    else:
        dr.rounded_rectangle([0, 0, SIZE - 1, SIZE - 1], radius=SIZE // 5, fill=255)
    out = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    return out


def main():
    apk, out_png = sys.argv[1], sys.argv[2]
    fg_name, fg_dump = find_foreground(apk)
    bg_name, start, end = find_gradient(apk)
    print(f"foreground vector in APK: {fg_name}")
    print(f"background gradient in APK: {bg_name} #{start} -> #{end}")
    paths = parse_paths(fg_dump)
    for p in paths:
        print(f"  pathData={p['d']!r} fill={p['fill']} stroke={p['stroke']} sw={p['strokeWidth']}")

    gray = Image.new("RGBA", (SIZE, SIZE), (128, 128, 128, 255))
    panel1 = draw_foreground(gray, paths)

    bg = gradient_bg(argb(start), argb(end))
    comp = draw_foreground(bg.copy(), paths)
    panel2 = apply_mask(comp, "circle")
    panel3 = apply_mask(comp, "rounded")

    canvas = Image.new("RGBA", (SIZE * 3 + 32, SIZE + 16), (32, 32, 32, 255))
    canvas.paste(panel1, (8, 8))
    canvas.paste(panel2, (SIZE + 16, 8), panel2)
    canvas.paste(panel3, (SIZE * 2 + 24, 8), panel3)
    canvas.convert("RGB").save(out_png)
    print(f"wrote {out_png} ({canvas.size[0]}x{canvas.size[1]})")


if __name__ == "__main__":
    main()
