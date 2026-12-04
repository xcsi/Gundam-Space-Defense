"""Trace a flat-colour sprite PNG into an Android VectorDrawable.

Usage: python3 vectorize.py input.png output.xml k [preview.png]
Each colour cluster becomes one filled path, stacked largest-first over a
silhouette, so the drawable keeps the sprite's look and proportions while
staying sharp at any size.
"""
import sys
import numpy as np
from PIL import Image
import potrace

UP = 8


def trace(mask):
    big = Image.fromarray((mask * 255).astype(np.uint8)).resize(
        (mask.shape[1] * UP, mask.shape[0] * UP), Image.BILINEAR)
    bm = potrace.Bitmap(np.array(big) <= 127)  # potracer traces False pixels
    plist = bm.trace(turdsize=40, alphamax=1.0, opticurve=True, opttolerance=0.3)
    parts = []
    for curve in plist:
        s = curve.start_point
        d = [f"M{s.x / UP:.2f},{s.y / UP:.2f}"]
        for seg in curve.segments:
            e = seg.end_point
            if seg.is_corner:
                c = seg.c
                d.append(f"L{c.x / UP:.2f},{c.y / UP:.2f}L{e.x / UP:.2f},{e.y / UP:.2f}")
            else:
                a, b = seg.c1, seg.c2
                d.append(f"C{a.x / UP:.2f},{a.y / UP:.2f} {b.x / UP:.2f},{b.y / UP:.2f} {e.x / UP:.2f},{e.y / UP:.2f}")
        d.append("Z")
        parts.append("".join(d))
    return "".join(parts)


def kmeans(pixels, k, iters=25):
    rng = np.random.default_rng(1)
    centers = pixels[rng.choice(len(pixels), k, replace=False)].astype(float)
    for _ in range(iters):
        dist = ((pixels[:, None, :] - centers[None]) ** 2).sum(-1)
        lab = dist.argmin(1)
        for i in range(k):
            if (lab == i).any():
                centers[i] = pixels[lab == i].mean(0)
    return centers, lab


def main():
    src, out, k = sys.argv[1], sys.argv[2], int(sys.argv[3])
    im = np.array(Image.open(src).convert("RGBA")).astype(float)
    h, w = im.shape[:2]
    alpha = im[..., 3] / 255.0
    opaque = alpha > 0.5
    rgb = im[..., :3][opaque]
    centers, lab = kmeans(rgb, k)
    labels = np.full((h, w), -1)
    labels[opaque] = lab
    areas = [(labels == i).sum() for i in range(k)]
    order = sorted(range(k), key=lambda i: -areas[i])
    paths = []
    sil_color = centers[order[0]]
    paths.append((sil_color, trace((alpha > 0.5).astype(float))))
    for i in order[1:]:
        m = (labels == i).astype(float)
        if m.sum() < 3:
            continue
        d = trace(m)
        if d:
            paths.append((centers[i], d))
    with open(out, "w") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n')
        f.write('<!-- Traced from the original Kenney sprite (CC0) ' + src.split("/")[-1] + ' -->\n')
        f.write(f'<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
                f'    android:width="{w}dp" android:height="{h}dp"\n'
                f'    android:viewportWidth="{w}" android:viewportHeight="{h}">\n')
        for c, d in paths:
            col = "#FF%02X%02X%02X" % tuple(int(round(v)) for v in c)
            f.write(f'    <path android:fillColor="{col}" android:fillType="evenOdd"\n        android:pathData="{d}" />\n')
        f.write('</vector>\n')
    print(out, len(paths), "paths")


if __name__ == "__main__":
    main()
