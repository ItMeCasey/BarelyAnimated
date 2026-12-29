"""Exports the Barely Animated icon (Option 2: waving character with glowing cyan joints)
to crisp pixel-art PNG sizes and an exact run-length encoded SVG.

Run from the repository root: python branding/source/make_icon.py
"""
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
SRC = ROOT / "icon" / "icon_32.png"
OUT = ROOT / "icon"
SIZES = (32, 128, 256, 512, 1024)


def write_svg(img: Image.Image, target: Path) -> int:
    w, h = img.size
    px = img.load()
    rects = []
    for y in range(h):
        x = 0
        while x < w:
            c = px[x, y]
            start = x
            while x < w and px[x, y] == c:
                x += 1
            if c[3] > 0:
                hex_c = f"#{c[0]:02x}{c[1]:02x}{c[2]:02x}"
                rects.append(
                    f'<rect x="{start}" y="{y}" width="{x - start}" height="1" fill="{hex_c}"/>'
                )
    svg = (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" shape-rendering="crispEdges">\n'
        + "\n".join(rects)
        + "\n</svg>\n"
    )
    target.write_text(svg, encoding="utf-8")
    return len(rects)


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    base = Image.open(SRC).convert("RGBA")
    for size in SIZES:
        if size == base.width and size == base.height:
            base.save(OUT / f"icon_{size}.png")
        else:
            base.resize((size, size), Image.NEAREST).save(OUT / f"icon_{size}.png")
    svg_path = OUT / "icon.svg"
    count = write_svg(base, svg_path)
    print(f"wrote {len(SIZES)} PNGs and {svg_path.name} ({base.width}x{base.height}, {count} rects)")


if __name__ == "__main__":
    main()
