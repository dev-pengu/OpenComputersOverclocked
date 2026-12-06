"""Screen tiles. A multi-block screen is assembled from 16x16 tiles that each know which of their edges are on the
outside of the whole screen. Front tiles (f*) have a 2 px bezel on those edges (the text renderer keeps 2.25 px clear)
and a *_trim mask the game tints with the tier colour; back tiles (b*) are used on the back and the sides.

Tile names: "" single, h{t,m,b} a horizontal strip (left end, middle, right end), v{t,m,b} a vertical strip (top,
middle, bottom), {t,m,b}{l,m,r} a grid cell. A "2" suffix marks the bottom-row variant.
"""

from .. import palette as P
from ..canvas import Canvas
from ..registry import texture

EDGES = {
    "": "tblr",
    "ht": "tbl", "hm": "tb", "hb": "tbr",
    "vt": "tlr", "vm": "lr", "vb": "blr",
    "tl": "tl", "tm": "t", "tr": "tr",
    "ml": "l", "mm": "", "mr": "r",
    "bl": "bl", "bm": "b", "br": "br",
}

BOTTOM_ROW = ("", "hb", "hm", "ht", "vb", "bl", "bm", "br")

GLASS = P.rgb("#161A20")
GLASS_EDGE = P.rgb("#0D1014")


def _names(prefix):
    for key in EDGES:
        yield f"{prefix}{key}", key
        if key in BOTTOM_ROW:
            yield f"{prefix}{key}2", key


def _bezel_box(edges):
    """The glass area: inside the 2 px bezel on outer edges, reaching the tile edge elsewhere."""
    return (2 if "l" in edges else 0, 2 if "t" in edges else 0,
            13 if "r" in edges else 15, 13 if "b" in edges else 15)


def front(key, chin):
    edges = EDGES[key]
    c = Canvas(fill=P.PANEL)
    # Outer pixel of the bezel: lit on top/left, shaded bottom/right.
    if "t" in edges:
        c.hline(0, 15, 0, P.PANEL_HI)
    if "l" in edges:
        c.vline(0, 0, 15, P.PANEL_HI)
    if "b" in edges:
        c.hline(0, 15, 15, P.PANEL_LO)
    if "r" in edges:
        c.vline(15, 0, 15, P.PANEL_LO)
    # Trim groove (tinted by the overlay).
    x0, y0, x1, y1 = _bezel_box(edges)
    if "t" in edges:
        c.hline(x0 - 1 if "l" in edges else 0, x1 + 1 if "r" in edges else 15, 1, P.PANEL_MID)
    if "b" in edges:
        c.hline(x0 - 1 if "l" in edges else 0, x1 + 1 if "r" in edges else 15, 14, P.PANEL_MID)
    if "l" in edges:
        c.vline(1, y0 - 1 if "t" in edges else 0, y1 + 1 if "b" in edges else 15, P.PANEL_MID)
    if "r" in edges:
        c.vline(14, y0 - 1 if "t" in edges else 0, y1 + 1 if "b" in edges else 15, P.PANEL_MID)
    # Glass, with an inner shadow along the bezel.
    c.rect(x0, y0, x1, y1, GLASS)
    if "t" in edges:
        c.hline(x0, x1, y0, GLASS_EDGE)
    if "l" in edges:
        c.vline(x0, y0, y1, GLASS_EDGE)
    # Power LED at the bottom right corner of the whole screen.
    if chin and "b" in edges and "r" in edges:
        c.px(12, 15, P.FRAME_LO)
    return c


def front_trim(key):
    edges = EDGES[key]
    c = Canvas()
    x0, y0, x1, y1 = _bezel_box(edges)
    left = x0 - 1 if "l" in edges else 0
    right = x1 + 1 if "r" in edges else 15
    top = y0 - 1 if "t" in edges else 0
    bottom = y1 + 1 if "b" in edges else 15
    if "t" in edges:
        c.hline(left, right, 1, P.TRIM_HI)
    if "b" in edges:
        c.hline(left, right, 14, P.TRIM_LO)
    if "l" in edges:
        c.vline(1, top, bottom, P.TRIM_HI)
    if "r" in edges:
        c.vline(14, top, bottom, P.TRIM_LO)
    return c


def back(key):
    edges = EDGES[key]
    c = Canvas(fill=P.PANEL)
    # Vent slots running across tiles, stopping short of the outer edges.
    x0 = 3 if "l" in edges else 0
    x1 = 12 if "r" in edges else 15
    for y in range(3 if "t" in edges else 1, 13 if "b" in edges else 15, 3):
        c.hline(x0, x1, y, P.PANEL_LO)
        c.hline(x0, x1, y + 1, P.PANEL_HI)
    # Seams on the outside.
    if "t" in edges:
        c.hline(0, 15, 0, P.FRAME)
        c.hline(0, 15, 1, P.PANEL_HI)
    if "b" in edges:
        c.hline(0, 15, 15, P.FRAME)
        c.hline(0, 15, 14, P.PANEL_LO)
    if "l" in edges:
        c.vline(0, 0, 15, P.FRAME)
        c.vline(1, 1 if "t" in edges else 0, 14 if "b" in edges else 15, P.PANEL_HI)
    if "r" in edges:
        c.vline(15, 0, 15, P.FRAME)
        c.vline(14, 1 if "t" in edges else 0, 14 if "b" in edges else 15, P.PANEL_LO)
    return c


for _name, _key in _names("f"):
    texture(f"block/screen/{_name}")(lambda _, k=_key, chin=_name.endswith("2") or _key == "": front(k, chin))
    texture(f"block/screen/{_name}_trim")(lambda _, k=_key: front_trim(k))

for _name, _key in _names("b"):
    texture(f"block/screen/{_name}")(lambda _, k=_key: back(k))


@texture("block/screen/up_indicator")
def up_indicator(_):
    c = Canvas()
    arrow = ["......##......", ".....####.....", "....######....", "...########...", "..##########..",
             ".############.", "....######....", "....######....", "....######....", "....######...."]
    for y, row in enumerate(arrow):
        for x, ch in enumerate(row):
            if ch == "#":
                c.px(x + 1, y + 3, (95, 240, 255, 170))
    for y, row in enumerate(arrow):
        for x, ch in enumerate(row):
            if ch == "#" and (y == 0 or arrow[y - 1][x] != "#"):
                c.px(x + 1, y + 3, (200, 253, 255, 220))
    return c
