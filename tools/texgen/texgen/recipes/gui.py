"""GUI textures: the original GUI art recoloured into the new palette, so every region stays where the screens'
code expects it. The originals live in tools/texgen/sources/gui.

Neutral greys are mapped through a ramp: the light vanilla panel greys become the cool casing panels, the mid grey
of slots and fields becomes a mid slate, and the vanilla greens become the cyan accent. Other colours (cable
colours, the ink spectrum, the circuit board's traces) are kept.
"""

from pathlib import Path

from PIL import Image

from .. import palette as P
from ..canvas import Canvas
from ..registry import RECIPES, texture
from .items import module

SOURCES = Path(__file__).resolve().parents[2] / "sources"

# (grey value, new colour) control points; values in between are interpolated.
GREY_RAMP = [
    (0, (8, 10, 13)),
    (55, (66, 73, 83)),     # #373737: slot shadows
    (85, (86, 94, 105)),    # #555555
    (139, (122, 131, 143)),  # #8b8b8b: slots and fields, a mid slate
    (150, (140, 148, 158)),
    (183, (178, 185, 194)),
    (198, (213, 218, 224)),  # #c6c6c6: the panel
    (255, (244, 247, 250)),  # highlights
]


def _grey(v):
    for (v0, c0), (v1, c1) in zip(GREY_RAMP, GREY_RAMP[1:]):
        if v <= v1:
            t = (v - v0) / (v1 - v0)
            return tuple(round(c0[k] + (c1[k] - c0[k]) * t) for k in range(3))
    return GREY_RAMP[-1][1]


def recolour(px):
    r, g, b, a = px
    if a == 0:
        return px
    if max(r, g, b) - min(r, g, b) <= 8:
        return _grey((r + g + b) // 3) + (a,)
    if g > r + 20 and g > b + 20 and abs(r - b) <= 24:
        # Vanilla-style greens become the cyan accent.
        return (round(r * 0.55), g, min(255, round(g * 1.02)), a)
    return px


def _recipe(source):
    def make(_):
        img = Image.open(source).convert("RGBA")
        out = Image.new("RGBA", img.size)
        out.putdata([recolour(p) for p in img.get_flattened_data()]
                    if hasattr(img, "get_flattened_data") else [recolour(p) for p in img.getdata()])
        c = Canvas(img.width, img.height)
        c.img = out
        return c
    return make


for _path in sorted((SOURCES / "gui").rglob("*.png")):
    texture("gui/" + _path.relative_to(SOURCES / "gui").with_suffix("").as_posix())(_recipe(_path))


# --- slot icons: ghosts of the new item textures, drawn in empty slots -------------------------------------------

SLOT_ICONS = {
    "card": "item/card_base",
    "component_bus": "item/component_bus_0",
    "container": "item/upgrade_container_0",
    "cpu": "item/cpu0",
    "eeprom": "item/eeprom",
    "floppy": "item/floppy_disk_white",
    "hdd": "item/hard_disk_drive_0",
    "memory": "item/memory_0",
    "rack_mountable": "item/server_0",
    "tablet": "item/tablet_off",
    "tool": "item/wrench",
}
GHOST_ALPHA = 72


def ghost(img):
    """A greyscale, translucent version of an item icon (its first animation frame)."""
    img = img.crop((0, 0, 16, 16))
    out = Canvas()
    for y in range(16):
        for x in range(16):
            r, g, b, a = img.getpixel((x, y))
            if a:
                v = round(0.3 * r + 0.59 * g + 0.11 * b)
                out.px(x, y, (v, v, v, GHOST_ALPHA))
    return out


def _icon(item):
    def make(_):
        fn, index = RECIPES[item]
        return ghost(fn(index).img)
    return make


for _name, _item in SLOT_ICONS.items():
    texture(f"gui/icons/{_name}")(_icon(_item))


@texture("gui/icons/upgrade")
def upgrade_icon(_):
    c = module()
    c.pattern(5, 4, ["..##..", ".####.", "##..##", "..##..", ".####.", "##..##"], {"#": P.PANEL_HI})
    return ghost(c.img)
