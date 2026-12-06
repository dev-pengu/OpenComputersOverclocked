"""A small pixel canvas with the drawing primitives the texture recipes share.

Coordinates are inclusive pixel boxes (x0, y0, x1, y1), as you'd count them in a 16x16 editor.
"""

from PIL import Image

from . import palette as P


class Canvas:
    def __init__(self, w=16, h=16, fill=P.CLEAR):
        self.img = Image.new("RGBA", (w, h), fill)
        self.w, self.h = w, h

    # --- raw pixels ------------------------------------------------------------------------------------------------

    def px(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.img.putpixel((x, y), c)

    def get(self, x, y):
        return self.img.getpixel((x, y))

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.px(x, y, c)

    def hline(self, x0, x1, y, c):
        self.rect(x0, y, x1, y, c)

    def vline(self, x, y0, y1, c):
        self.rect(x, y0, x, y1, c)

    def outline(self, x0, y0, x1, y1, c):
        self.hline(x0, x1, y0, c)
        self.hline(x0, x1, y1, c)
        self.vline(x0, y0, y1, c)
        self.vline(x1, y0, y1, c)

    def pixels(self, pts, c):
        for x, y in pts:
            self.px(x, y, c)

    def pattern(self, x0, y0, rows, colors):
        """Stamp a small pixel pattern; each row is a string, each character a key into colors ('.' is skipped)."""
        for dy, row in enumerate(rows):
            for dx, ch in enumerate(row):
                if ch != ".":
                    self.px(x0 + dx, y0 + dy, colors[ch])

    # --- shaded shapes ---------------------------------------------------------------------------------------------

    def raised(self, x0, y0, x1, y1, base, hi, lo):
        """A raised box: lit top/left edges, shadowed bottom/right edges."""
        self.rect(x0, y0, x1, y1, base)
        self.hline(x0, x1 - 1, y0, hi)
        self.vline(x0, y0, y1 - 1, hi)
        self.hline(x0 + 1, x1, y1, lo)
        self.vline(x1, y0 + 1, y1, lo)

    def sunken(self, x0, y0, x1, y1, base, hi, lo):
        """A recess: the inverse of raised (shadow inside the top/left lip, light on the bottom/right lip)."""
        self.raised(x0, y0, x1, y1, base, lo, hi)

    def panel(self, x0=0, y0=0, x1=15, y1=15):
        """The light brushed casing panel with a graphite seam around it."""
        self.outline(x0, y0, x1, y1, P.FRAME)
        self.raised(x0 + 1, y0 + 1, x1 - 1, y1 - 1, P.PANEL, P.PANEL_HI, P.PANEL_LO)
        # Brushed-metal streaks: a few deterministic, very soft horizontal runs.
        for y in range(y0 + 3, y1 - 1, 3):
            off = (y * 5) % 4
            self.hline(x0 + 2 + off, min(x1 - 2, x0 + 6 + off), y, P.PANEL_MID)

    def vent(self, x0, y0, x1, y1, step=2):
        """Horizontal vent slots inside a box."""
        for y in range(y0, y1 + 1, step):
            self.hline(x0, x1, y, P.RECESS)
            if y + 1 <= y1:
                self.hline(x0, x1, y + 1, P.PANEL_LO)

    def grille(self, x0, y0, x1, y1):
        """A perforated dot grille."""
        self.sunken(x0, y0, x1, y1, P.FRAME_LO, P.PANEL_HI, P.PANEL_DEEP)
        for y in range(y0 + 1, y1):
            for x in range(x0 + 1, x1):
                if (x + y) % 2 == 0:
                    self.px(x, y, P.VOID)

    def blit(self, other, x=0, y=0):
        """Composite another canvas on top of this one."""
        self.img.alpha_composite(other.img, (x, y))

    def glyph(self, x, y, ch, c):
        """A 3x5 pixel letter or digit."""
        for dy, row in enumerate(GLYPHS[ch]):
            for dx, bit in enumerate(row):
                if bit == "#":
                    self.px(x + dx, y + dy, c)

    def ring(self, x0, y0, x1, y1, c):
        """A rectangle outline without its corner pixels (a rounded look)."""
        self.hline(x0 + 1, x1 - 1, y0, c)
        self.hline(x0 + 1, x1 - 1, y1, c)
        self.vline(x0, y0 + 1, y1 - 1, c)
        self.vline(x1, y0 + 1, y1 - 1, c)

    def screw(self, x, y):
        self.px(x, y, P.PANEL_DEEP)

    def led(self, x, y, c, w=1, h=1):
        self.rect(x, y, x + w - 1, y + h - 1, c)

    # --- output ----------------------------------------------------------------------------------------------------

    def save(self, path):
        path.parent.mkdir(parents=True, exist_ok=True)
        self.img.save(path, optimize=True)


GLYPHS = {
    "N": ["#.#", "###", "###", "#.#", "#.#"],
    "S": [".##", "#..", ".#.", "..#", "##."],
    "E": ["###", "#..", "##.", "#..", "###"],
    "W": ["#.#", "#.#", "###", "###", "#.#"],
    "U": ["#.#", "#.#", "#.#", "#.#", "###"],
    "D": ["##.", "#.#", "#.#", "#.#", "##."],
    "+": ["...", ".#.", "###", ".#.", "..."],
    "-": ["...", "...", "###", "...", "..."],
}


def strip(n, draw, w=16, h=16):
    """An animation strip of n frames: draw(canvas, frame) is called for each frame."""
    parts = []
    for i in range(n):
        c = Canvas(w, h)
        draw(c, i)
        parts.append(c)
    out = Canvas(w, h * n)
    for i, part in enumerate(parts):
        out.img.paste(part.img, (0, i * h))
    return out
