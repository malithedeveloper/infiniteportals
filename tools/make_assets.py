"""Makes the pictures in .github/assets/ and the mod's icon out of the screenshots ReadmeShots takes in the game.

Run from the repository root:
    tools/headless.sh ./gradlew :1.21.4-fabric:runReadmeShots
    python3 tools/make_assets.py
Needs Pillow and the snapshot jar (python3 tools/snapshot/snapshot.py fetch), whose font sets the banner's title.
The results are committed, so a normal build never runs this.
"""
import io
import json
import zipfile
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SHOTS = ROOT / "versions/1.21.4-fabric/build/readmeshots/screenshots"
OUT = ROOT / ".github/assets"
ASSETS = ROOT / "src/main/resources/assets/infiniteportals"
SNAPSHOT = ROOT / ".snapshot/20w14infinite.jar"
# The worlds behind the portals of the first picture, in the order ReadmeShots builds them, then the hand-made ones.
WORLDS = ["dusk", "rust", "gold", "ocean", "jelly", "fleet", "shapes", "skygrid", "retro"]

BACKGROUND = (0x1E, 0x1E, 0x1E, 255)
WHITE = (0xFF, 0xFF, 0xFF)
# A lighter tone of the icon's portal ("hello world", color 0xD81388), so the word stays readable on the dark background.
PINK = (0xF2, 0x5C, 0xB8)


def glyphs():
    """The game's own font: each character of ascii.png, laid out as font/default.json says, with its advance."""
    with zipfile.ZipFile(SNAPSHOT) as jar:
        sheet = Image.open(io.BytesIO(jar.read("assets/minecraft/textures/font/ascii.png"))).convert("RGBA")
        providers = json.loads(jar.read("assets/minecraft/font/default.json"))["providers"]
    rows = next(p["chars"] for p in providers if p.get("file") == "minecraft:font/ascii.png")
    cell = sheet.width // 16
    found = {}
    for y, row in enumerate(rows):
        for x, char in enumerate(row):
            mask = sheet.crop((x * cell, y * cell, x * cell + cell, y * cell + cell)).getchannel("A")
            box = mask.getbbox()
            # As the game measures a glyph: up to its last column with a pixel in it, plus one column of space.
            found[char] = (mask, (box[2] if box else 0) + 1)
    found[" "] = (None, 4)  # the game gives the space a fixed advance of 4
    return found


def text(line, color, scale, font):
    """A line drawn as the game draws text with a shadow: a copy one pixel down and right in a quarter of the color, then the glyphs."""
    width = sum(font[char][1] for char in line)
    mask = Image.new("L", (width, 8))
    x = 0
    for char in line:
        glyph, advance = font[char]
        if glyph:
            mask.paste(glyph, (x, 0))
        x += advance
    image = Image.new("RGBA", (width + 1, 9), (0, 0, 0, 0))
    image.paste(tuple(c // 4 for c in color) + (255,), (1, 1), mask)
    image.paste(color + (255,), (0, 0), mask)
    return image.resize((image.width * scale, image.height * scale), Image.NEAREST)


def icon(size=512):
    """The lone portal of the icon shot, with the book thrown into it, cut square around its frame."""
    shot = Image.open(SHOTS / "icon.png").convert("RGBA")
    side = shot.height - 20
    left, top = (shot.width - side) // 2, (shot.height - side) // 2
    return shot.crop((left, top, left + side, top + side)).resize((size, size), Image.LANCZOS)


def banner(scale=12):
    font = glyphs()
    picture = icon(256)
    # "Port" takes the color of the icon's portal: it is the word that sets this mod apart from the snapshot's feature.
    first, second = text("Infinite Portals", WHITE, scale, font), text("Port", PINK, scale, font)
    line = 10 * scale
    gap = 40
    width = 20 + picture.width + 4 + gap + max(first.width, second.width) + 32
    height = picture.height + 48
    image = Image.new("RGBA", (width, height), BACKGROUND)
    # A black edge around the picture, as a frame.
    image.paste((0, 0, 0, 255), (16, 20, 24 + picture.width, 28 + picture.height))
    image.alpha_composite(picture, (20, 24))
    left = 24 + picture.width + gap
    top = (height - line - second.height) // 2
    image.alpha_composite(first, (left, top))
    image.alpha_composite(second, (left, top + line))
    return image


def photo(name, out):
    """A screenshot as a JPEG: the pictures are photos of the game, which PNG stores at five times the size."""
    Image.open(SHOTS / f"{name}.png").convert("RGB").save(out, quality=90, optimize=True)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    ASSETS.mkdir(parents=True, exist_ok=True)
    icon().save(OUT / "icon.png", optimize=True)
    icon(128).save(ASSETS / "icon.png", optimize=True)
    banner().save(OUT / "banner.png", optimize=True)
    photo("portals", OUT / "portals.jpg")
    for world in WORLDS:
        photo(world, OUT / f"world-{world}.jpg")


if __name__ == "__main__":
    main()
