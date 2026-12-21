"""Draws the urGameForge logo and writes it in the formats the packagers, windows and web pages need.

Run from the repository root with Pillow installed:  python tools/make_icons.py

The logo is a white anvil under an orange spark on the editor's blue (the web editor's accent gradient), in a rounded
square. One shape list feeds both the raster icons and the SVG, so they always match.

Outputs (all generated; the script is the source):
  editor-desktop/packaging/icons/urgameforge.ico   Windows executables and installer (16 to 256 px)
  editor-desktop/packaging/icons/urgameforge.png   Linux package (512 px)
  editor-desktop/packaging/icons/urgameforge.icns  macOS app bundle
  editor-desktop/packaging/icons/urgameforge.svg   vector master, for documents and the web
  editor-desktop/src/main/resources/urgameforge-icon-{32,64,128,256}.png   editor window, taskbar and header logo
  engine-desktop/src/main/resources/urgameforge-icon-{32,64,128,256}.png   default window icon of a game
  engine-babylon/public/urgameforge-logo.svg       web player and editor: favicon and header logo
"""
import os
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SUPERSAMPLE = 1024
"""Corner radius of the rounded square, as a fraction of its side."""
CORNER = 0.22
"""Gradient from the top-left to the bottom-right corner: the web editor's .studio-logo colours (#3d7bff, #2a4fb8)."""
TOP = (61, 123, 255)
BOTTOM = (34, 62, 150)
WHITE = (250, 250, 252)
SPARK = (255, 150, 40)
EMBER = (255, 196, 92)
WINDOW_SIZES = (32, 64, 128, 256)
ICO_SIZES = (16, 24, 32, 48, 64, 128, 256)
BASE_NAME = "urgameforge"

# The anvil, in unit coordinates (0..1 of the square, y down): horn on the left, flat face, waist and a wide foot.
ANVIL = [
    (0.10, 0.45), (0.30, 0.41), (0.88, 0.41), (0.88, 0.55), (0.72, 0.57), (0.63, 0.65), (0.66, 0.73),
    (0.79, 0.75), (0.79, 0.84), (0.27, 0.84), (0.27, 0.75), (0.40, 0.73), (0.43, 0.65), (0.36, 0.57),
    (0.24, 0.51),
]
# A four-pointed spark above the face, and two small embers flying off it.
SPARK_CENTER, SPARK_OUTER, SPARK_INNER = (0.60, 0.24), 0.12, 0.035
EMBERS = [((0.78, 0.17), 0.028), ((0.42, 0.15), 0.022)]


def spark_points():
    """The spark's eight corners: tips up, right, down and left, with the waist points between them."""
    cx, cy = SPARK_CENTER
    o, i = SPARK_OUTER, SPARK_INNER
    return [(cx, cy - o), (cx + i, cy - i), (cx + o, cy), (cx + i, cy + i),
            (cx, cy + o), (cx - i, cy + i), (cx - o, cy), (cx - i, cy - i)]


def draw(size=SUPERSAMPLE):
    """The logo as an RGBA image of size x size pixels."""
    image = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    gradient = Image.new("RGBA", (size, size))
    pixels = gradient.load()
    for y in range(size):
        for x in range(size):
            t = (x + y) / (2 * (size - 1))
            pixels[x, y] = tuple(int(TOP[c] + (BOTTOM[c] - TOP[c]) * t) for c in range(3)) + (255,)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size - 1, size - 1), radius=int(size * CORNER), fill=255)
    image.paste(gradient, (0, 0), mask)

    d = ImageDraw.Draw(image)
    d.polygon([(x * size, y * size) for x, y in ANVIL], fill=WHITE)
    d.polygon([(x * size, y * size) for x, y in spark_points()], fill=SPARK)
    for (cx, cy), r in EMBERS:
        d.ellipse(((cx - r) * size, (cy - r) * size, (cx + r) * size, (cy + r) * size), fill=EMBER)
    return image


def svg():
    """The same logo as an SVG document on a 100 x 100 view box."""
    def hex_of(rgb):
        return "#%02x%02x%02x" % rgb

    def points(shape):
        return " ".join("%g,%g" % (round(x * 100, 2), round(y * 100, 2)) for x, y in shape)

    embers = "".join('<circle cx="%g" cy="%g" r="%g" fill="%s"/>' % (round(cx * 100, 2), round(cy * 100, 2), round(r * 100, 2), hex_of(EMBER))
                     for (cx, cy), r in EMBERS)
    return ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" role="img" aria-label="urGameForge">'
            '<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1">'
            '<stop offset="0" stop-color="%s"/><stop offset="1" stop-color="%s"/></linearGradient></defs>'
            '<rect width="100" height="100" rx="%g" fill="url(#g)"/>'
            '<polygon points="%s" fill="%s"/>'
            '<polygon points="%s" fill="%s"/>%s</svg>\n') % (
        hex_of(TOP), hex_of(BOTTOM), CORNER * 100, points(ANVIL), hex_of(WHITE), points(spark_points()), hex_of(SPARK), embers)


def main():
    master = draw()

    icons = os.path.join(ROOT, "editor-desktop", "packaging", "icons")
    os.makedirs(icons, exist_ok=True)
    master.resize((256, 256), Image.LANCZOS).save(
        os.path.join(icons, BASE_NAME + ".ico"), format="ICO", sizes=[(s, s) for s in ICO_SIZES])
    master.resize((512, 512), Image.LANCZOS).save(os.path.join(icons, BASE_NAME + ".png"))
    master.resize((1024, 1024), Image.LANCZOS).save(os.path.join(icons, BASE_NAME + ".icns"), format="ICNS")
    vector = svg()
    with open(os.path.join(icons, BASE_NAME + ".svg"), "w", encoding="utf-8", newline="\n") as out:
        out.write(vector)
    with open(os.path.join(ROOT, "engine-babylon", "public", BASE_NAME + "-logo.svg"), "w", encoding="utf-8", newline="\n") as out:
        out.write(vector)

    for module in ("editor-desktop", "engine-desktop"):
        resources = os.path.join(ROOT, module, "src", "main", "resources")
        os.makedirs(resources, exist_ok=True)
        for size in WINDOW_SIZES:
            master.resize((size, size), Image.LANCZOS).save(os.path.join(resources, "%s-icon-%d.png" % (BASE_NAME, size)))
    print("icons written")


if __name__ == "__main__":
    sys.exit(main())
