"""Machine and peripheral blocks. Overlay textures (*_on, *_activity, *_error, *_light) are drawn emissive by models
or block entity renderers and are transparent outside their lights."""

import math

from .. import palette as P
from ..canvas import Canvas, strip
from ..registry import texture
from .blocks import generic_side, generic_top


def plate(c, x0, y0, x1, y1):
    """A dark graphite inset plate, the 'tech' part of a face."""
    c.sunken(x0, y0, x1, y1, P.FRAME, P.FRAME_LO, P.PANEL_HI)


def glow_level(i, n, lo=P.GLOW_LO, mid=P.GLOW_MID, hi=P.GLOW):
    """Pulse colour for frame i of n (a smooth triangle wave)."""
    t = 1 - abs((i / n) * 2 - 1)
    return lo if t < 0.34 else mid if t < 0.67 else hi


def mix(a, b, t):
    return tuple(int(a[k] + (b[k] - a[k]) * t) for k in range(3)) + (255,)


# --- adapter -----------------------------------------------------------------------------------------------------

@texture("block/adapter_side")
def adapter_side(_):
    c = Canvas()
    c.panel()
    plate(c, 4, 4, 11, 11)
    c.raised(6, 6, 9, 9, P.FRAME_HI, P.PANEL_LO, P.RECESS)
    c.pixels(((7, 7), (8, 8)), P.FRAME_LO)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.screw(x, y)
    return c


@texture("block/adapter_top")
def adapter_top(_):
    c = generic_top(None)
    c.rect(6, 6, 9, 9, P.FRAME)
    c.px(7, 7, P.GLOW_LO)
    return c


@texture("block/adapter_on", animation={"frametime": 2})
def adapter_on(_):
    def frame(c, i):
        col = glow_level(i, 12)
        c.ring(4, 4, 11, 11, col)
        c.rect(7, 7, 8, 8, P.GLOW_HI if col == P.GLOW else P.GLOW_MID)
    return strip(12, frame)


# --- assembler (side texture: rows 0-6 top box, 7-8 the narrow middle, 9-15 bottom box) --------------------------

@texture("block/assembler_side")
def assembler_side(_):
    c = Canvas()
    # Upper body with an observation window.
    c.outline(0, 0, 15, 6, P.FRAME)
    c.raised(1, 1, 14, 5, P.PANEL, P.PANEL_HI, P.PANEL_LO)
    plate(c, 3, 2, 12, 4)
    # The assembly core.
    c.rect(0, 7, 15, 8, P.FRAME_LO)
    c.hline(2, 13, 7, P.FRAME_HI)
    # Base with intake vents.
    c.outline(0, 9, 15, 15, P.FRAME)
    c.raised(1, 10, 14, 14, P.PANEL, P.PANEL_HI, P.PANEL_LO)
    for x in range(3, 13, 2):
        c.vline(x, 11, 13, P.RECESS)
    return c


@texture("block/assembler_side_on")
def assembler_side_on(_):
    c = Canvas()
    c.hline(4, 11, 3, P.GLOW_LO)
    c.hline(6, 9, 3, P.GLOW_MID)
    return c


@texture("block/assembler_side_assembling", animation={"frametime": 2})
def assembler_side_assembling(_):
    def frame(c, i):
        for x in range(2, 14):
            d = abs(x - 2 - i)
            col = P.GLOW_HI if d == 0 else P.GLOW if d == 1 else P.GLOW_MID if d < 4 else P.GLOW_LO
            c.vline(x, 7, 8, col)
    return strip(12, frame)


@texture("block/assembler_top")
def assembler_top(_):
    c = Canvas()
    c.panel()
    plate(c, 3, 3, 12, 12)
    # Fabrication bed grid.
    for i in range(5, 11, 2):
        c.hline(4, 11, i, P.FRAME_HI)
        c.vline(i, 4, 11, P.FRAME_HI)
    return c


@texture("block/assembler_top_on")
def assembler_top_on(_):
    c = Canvas()
    c.ring(3, 3, 12, 12, P.GLOW_MID)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        c.px(x, y, P.GLOW_LO)
    return c


# --- cable (tinted with the cable's colour: keep it light and neutral) ---------------------------------------------

@texture("block/cable_part")
def cable_part(_):
    c = Canvas(fill=P.PANEL)
    for y in range(16):
        for x in range(16):
            if (x + y) % 4 == 0:
                c.px(x, y, P.PANEL_LO)
            elif (x + y) % 4 == 1:
                c.px(x, y, P.PANEL_HI)
    return c


@texture("block/cable_cap")
def cable_cap(_):
    c = Canvas(fill=P.PANEL_HI)
    c.ring(5, 5, 10, 10, P.PANEL_LO)
    c.rect(7, 7, 8, 8, P.PANEL_DEEP)
    return c


# --- capacitor ---------------------------------------------------------------------------------------------------

@texture("block/capacitor_side")
def capacitor_side(_):
    c = Canvas()
    c.panel()
    plate(c, 3, 2, 12, 13)
    # Cell bank.
    for x in (4, 7, 10):
        c.raised(x, 3, x + 1, 12, P.PANEL_LO, P.PANEL, P.FRAME_LO)
        c.hline(x, x + 1, 4, P.LED_AMBER)
    return c


@texture("block/capacitor_top")
def capacitor_top(_):
    c = Canvas()
    c.panel()
    c.raised(3, 3, 6, 6, P.FRAME, P.FRAME_HI, P.RECESS)
    c.raised(9, 3, 12, 6, P.FRAME, P.FRAME_HI, P.RECESS)
    c.glyph(3, 9, "-", P.LED_AMBER)
    c.glyph(9, 9, "+", P.LED_AMBER)
    return c


@texture("block/carpeted_capacitor_top")
def carpeted_capacitor_top(_):
    c = Canvas(fill=P.PANEL)
    # Woven carpet.
    for y in range(16):
        for x in range(16):
            c.px(x, y, P.PANEL_HI if (x // 2 + y // 2) % 2 == 0 else P.PANEL_MID)
    c.outline(0, 0, 15, 15, P.PANEL_LO)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        c.rect(x - 1, y - 1, x, y, P.FRAME)
        c.px(x - 1, y - 1, P.LED_AMBER)
    return c


# --- chamelium (tinted; also the texture of 3D prints) ------------------------------------------------------------

@texture("block/chamelium_block")
def chamelium_block(_):
    c = Canvas(fill=P.PANEL_HI)
    for y in range(16):
        for x in range(16):
            n = (x * 7 + y * 13 + (x * y) % 5) % 9
            if n == 0:
                c.px(x, y, P.PANEL)
            elif n == 4:
                c.px(x, y, (255, 255, 255, 255))
    return c


# --- charger -----------------------------------------------------------------------------------------------------

BOLT = ["...##", "..##.", ".####", "..##.", ".##..", "##..."]


@texture("block/charger_front")
def charger_front(_):
    c = Canvas()
    c.panel()
    plate(c, 3, 2, 12, 13)
    c.pattern(5, 4, BOLT, {"#": P.FRAME_HI})
    # The level meter the renderer fills from the bottom.
    c.vline(11, 3, 12, P.RECESS)
    return c


@texture("block/charger_front_on")
def charger_front_on(_):
    c = Canvas()
    for y in range(3, 13):
        c.px(11, y, P.LED_GREEN if y < 6 else P.GLOW if y < 10 else P.GLOW_MID)
    c.pattern(5, 4, BOLT, {"#": P.GLOW})
    return c


@texture("block/charger_side")
def charger_side(_):
    c = Canvas()
    c.panel()
    plate(c, 4, 3, 11, 12)
    for y in range(4, 12, 2):
        c.hline(5, 10, y, P.CONTACT_LO)  # the coil
    return c


@texture("block/charger_side_on", animation={"frametime": 2})
def charger_side_on(_):
    def frame(c, i):
        for k, y in enumerate(range(4, 12, 2)):
            phase = (i - k * 3) % 14
            col = P.GLOW_HI if phase == 0 else P.GLOW if phase < 3 else P.GLOW_MID if phase < 6 else P.GLOW_LO
            c.hline(5, 10, y, col)
    return strip(14, frame)


# --- creative generator ------------------------------------------------------------------------------------------

@texture("block/creative_rf_generator")
def creative_rf_generator(_):
    hi, mid, lo = P.TIERS[3]
    c = Canvas()
    c.outline(0, 0, 15, 15, P.FRAME)
    c.raised(1, 1, 14, 14, mid, hi, lo)
    plate(c, 3, 3, 12, 12)
    c.pattern(5, 5, BOLT, {"#": P.LED_AMBER})
    return c


# --- disassembler ------------------------------------------------------------------------------------------------

@texture("block/disassembler_side")
def disassembler_side(_):
    c = Canvas()
    c.panel()
    plate(c, 2, 3, 13, 12)
    # Shredder teeth.
    for x in range(3, 13, 3):
        c.pattern(x, 5, ["##", ".#", "##", "#.", "##"], {"#": P.PANEL_DEEP})
    c.hline(2, 13, 14, P.LED_RED_LO)
    return c


@texture("block/disassembler_side_on", animation={"frametime": 3, "frames": [0, 3, 1, 2, 0, 3, 4, 2, 3, 4, 0, 2]})
def disassembler_side_on(_):
    def frame(c, i):
        for x in range(3, 13, 3):
            y = 5 + (x + i * 2) % 5
            c.hline(x, x + 1, y, P.LED_AMBER if (x + i) % 2 else P.LED_RED)
        c.hline(2, 13, 14, P.LED_RED if i % 2 else P.LED_RED_LO)
    return strip(5, frame)


@texture("block/disassembler_top")
def disassembler_top(_):
    c = Canvas()
    c.panel()
    plate(c, 2, 2, 13, 13)
    # Two counter-rotating cutters.
    for cx in (5, 10):
        c.pattern(cx - 2, 5, [".#.#.", "#...#", "..#..", "#...#", ".#.#."], {"#": P.PANEL_DEEP})
    return c


@texture("block/disassembler_top_on", animation={"frametime": 3})
def disassembler_top_on(_):
    spokes = [[(0, -2), (0, 2)], [(1, -1), (-1, 1)], [(-2, 0), (2, 0)], [(-1, -1), (1, 1)]]

    def frame(c, i):
        for k, cx in enumerate((5, 10)):
            for dx, dy in spokes[(i if k == 0 else -i) % 4]:
                c.px(cx + dx, 7 + dy, P.LED_AMBER)
            c.px(cx, 7, P.LED_RED)
    return strip(4, frame)


# --- geolyzer ----------------------------------------------------------------------------------------------------

@texture("block/geolyzer_side")
def geolyzer_side(_):
    c = Canvas()
    c.panel()
    plate(c, 1, 10, 14, 13)
    for x in range(3, 13, 3):
        c.hline(x, x + 1, 11, P.FRAME_HI)
    c.hline(4, 11, 4, P.PANEL_LO)
    c.hline(4, 11, 5, P.PANEL_HI)
    return c


@texture("block/geolyzer_top")
def geolyzer_top(_):
    c = Canvas()
    c.panel()
    plate(c, 2, 2, 13, 13)
    c.ring(4, 4, 11, 11, P.FRAME_HI)
    c.ring(6, 6, 9, 9, P.FRAME_HI)
    c.rect(7, 7, 8, 8, P.RECESS)
    return c


@texture("block/geolyzer_top_on", animation={"frametime": 2})
def geolyzer_top_on(_):
    def frame(c, i):
        angle = i / 14 * 2 * math.pi
        for r in range(1, 6):
            x = round(7.5 + math.cos(angle) * r)
            y = round(7.5 + math.sin(angle) * r)
            c.px(x, y, P.GLOW if r > 2 else P.GLOW_HI)
            x2 = round(7.5 + math.cos(angle - 0.45) * r)
            y2 = round(7.5 + math.sin(angle - 0.45) * r)
            if c.get(x2, y2)[3] == 0:
                c.px(x2, y2, P.GLOW_LO)
        c.rect(7, 7, 8, 8, P.GLOW_MID)
    return strip(14, frame)


# --- hologram projector (only the lower half of the side texture is used) ----------------------------------------

@texture("block/hologram_side")
def hologram_side(_):
    c = Canvas()
    c.outline(0, 8, 15, 15, P.FRAME)
    c.raised(1, 9, 14, 14, P.PANEL, P.PANEL_HI, P.PANEL_LO)
    c.hline(2, 13, 10, P.GLOW_MID)
    c.hline(3, 12, 13, P.PANEL_DEEP)
    return c


@texture("block/hologram_top_0", "block/hologram_top_1")
def hologram_top(t):
    hi, mid, lo = P.TIERS[t]
    c = Canvas()
    c.outline(0, 0, 15, 15, P.FRAME)
    c.raised(1, 1, 14, 14, P.PANEL, P.PANEL_HI, P.PANEL_LO)
    c.rect(2, 2, 13, 13, mid)
    c.hline(2, 13, 2, hi)
    c.vline(13, 2, 13, lo)
    plate(c, 3, 3, 12, 12)
    # Emitter matrix: the second tier has twice the emitters.
    step = 3 if t == 0 else 2
    for y in range(5, 11, step):
        for x in range(5, 11, step):
            c.px(x, y, P.GLOW_MID)
    c.rect(7, 7, 8, 8, P.GLOW)
    return c


# --- keyboard: plate top from (1,4) to (15,12), raised keys on it; plate sides use pixel (0,0), key sides (0,1) ------

# (u, v, width) of each key's top; must match KEYBOARD_KEYS in the datagen BlockModels.
KEYBOARD_KEYS = [(2, 5, 1), (4, 5, 1), (6, 5, 1), (8, 5, 1), (10, 5, 1), (12, 5, 1),
                 (3, 7, 1), (5, 7, 1), (7, 7, 1), (9, 7, 1), (12, 7, 1),
                 (2, 9, 1), (4, 9, 5), (11, 9, 1), (12, 9, 1), (13, 9, 1)]
ARROW_KEYS = {(12, 7), (11, 9), (12, 9), (13, 9)}


@texture("block/keyboard")
def keyboard(_):
    c = Canvas()
    c.px(0, 0, P.FRAME)
    c.px(0, 1, P.PANEL_MID)
    c.rect(1, 4, 14, 11, P.FRAME_LO)
    c.outline(1, 4, 14, 11, P.FRAME)
    for u, v, w in KEYBOARD_KEYS:
        arrow = (u, v) in ARROW_KEYS
        c.hline(u, u + w - 1, v, P.GLOW_MID if arrow else P.PANEL_HI)
    return c


# --- microcontroller ---------------------------------------------------------------------------------------------

@texture("block/microcontroller_front")
def microcontroller_front(_):
    c = Canvas()
    c.panel()
    plate(c, 4, 3, 11, 9)
    c.raised(6, 5, 9, 7, P.FRAME_HI, P.PANEL_LO, P.RECESS)
    c.px(5, 12, P.RECESS)
    c.px(7, 12, P.RECESS)
    c.hline(9, 11, 12, P.PANEL_LO)
    return c


@texture("block/microcontroller_front_light")
def microcontroller_front_light(_):
    c = Canvas()
    c.px(5, 12, P.LED_GREEN_LO)
    return c


@texture("block/microcontroller_front_on")
def microcontroller_front_on(_):
    c = Canvas()
    c.px(5, 12, P.LED_GREEN)
    c.hline(7, 8, 6, P.GLOW)
    c.px(6, 6, P.GLOW_MID)
    c.px(9, 6, P.GLOW_MID)
    return c


@texture("block/microcontroller_front_error")
def microcontroller_front_error(_):
    c = Canvas()
    c.px(7, 12, P.LED_RED)
    c.hline(7, 8, 6, P.LED_RED_LO)
    return c


@texture("block/microcontroller_side")
def microcontroller_side(_):
    c = generic_side(None)
    c.hline(4, 11, 7, P.RECESS)
    c.hline(4, 11, 8, P.PANEL_HI)
    return c


@texture("block/microcontroller_top")
def microcontroller_top(_):
    c = Canvas()
    c.panel()
    c.grille(5, 5, 10, 10)
    return c


# --- motion sensor -----------------------------------------------------------------------------------------------

def lens(c, x0, y0, size):
    """A dark glass dome with a highlight."""
    x1, y1 = x0 + size - 1, y0 + size - 1
    c.rect(x0 + 1, y0, x1 - 1, y1, P.FRAME_LO)
    c.rect(x0, y0 + 1, x1, y1 - 1, P.FRAME_LO)
    c.ring(x0, y0, x1, y1, P.FRAME)
    c.px(x0 + 1, y0 + 1, P.GLOW_LO)
    c.px(x0 + 2, y0 + 1, P.FRAME_HI)
    c.px(x0 + 1, y0 + 2, P.FRAME_HI)


@texture("block/motion_sensor_side")
def motion_sensor_side(_):
    c = Canvas()
    c.panel()
    lens(c, 4, 4, 8)
    c.px(7, 7, P.LED_RED_LO)
    return c


@texture("block/motion_sensor_top")
def motion_sensor_top(_):
    c = Canvas()
    c.panel()
    lens(c, 3, 3, 10)
    return c


# --- net splitter (bars 5 px thick, plugs 5-11) -------------------------------------------------------------------

@texture("block/net_splitter_side")
def net_splitter_side(_):
    c = Canvas(fill=P.PANEL)
    c.outline(0, 0, 15, 15, P.FRAME)
    for y in range(1, 15):
        c.px(1, y, P.PANEL_HI)
        c.px(14, y, P.PANEL_LO)
    c.raised(5, 5, 10, 10, P.FRAME, P.FRAME_HI, P.RECESS)
    c.rect(7, 7, 8, 8, P.VOID)
    return c


@texture("block/net_splitter_top")
def net_splitter_top(_):
    c = net_splitter_side(None)
    c.pixels(((2, 2), (13, 2), (2, 13), (13, 13)), P.PANEL_DEEP)
    return c


@texture("block/net_splitter_on")
def net_splitter_on(_):
    c = Canvas()
    c.ring(5, 5, 10, 10, P.GLOW_MID)
    c.rect(7, 7, 8, 8, P.GLOW)
    return c


# --- power -------------------------------------------------------------------------------------------------------

@texture("block/power_acceptor_side")
def power_acceptor_side(_):
    c = Canvas()
    c.panel()
    plate(c, 3, 3, 12, 12)
    # Socket.
    c.ring(5, 5, 10, 10, P.LED_AMBER)
    c.rect(6, 6, 9, 9, P.RECESS)
    c.vline(7, 7, 8, P.CONTACT)
    c.vline(8, 7, 8, P.CONTACT_LO)
    return c


def bus_lines(c, col):
    for y in (4, 7, 10):
        c.hline(3, 12, y, col)
    c.vline(3, 4, 10, col)
    c.vline(12, 4, 10, col)


@texture("block/power_distributor_side")
def power_distributor_side(_):
    c = Canvas()
    c.panel()
    plate(c, 2, 3, 13, 11)
    bus_lines(c, P.FRAME_HI)
    return c


@texture("block/power_distributor_side_on", animation={"frametime": 2})
def power_distributor_side_on(_):
    def frame(c, i):
        bus_lines(c, mix(P.LED_AMBER, P.FRAME_HI, 0.55))
        # Charge packets travelling along the bus.
        for k, y in enumerate((4, 7, 10)):
            x = 3 + (i + k * 4) % 14
            if x <= 12:
                c.px(x, y, P.LED_AMBER)
                if x - 1 >= 3:
                    c.px(x - 1, y, mix(P.LED_AMBER, P.FRAME_HI, 0.3))
    return strip(14, frame)


@texture("block/power_distributor_top")
def power_distributor_top(_):
    c = Canvas()
    c.panel()
    plate(c, 3, 3, 12, 12)
    c.ring(5, 5, 10, 10, P.FRAME_HI)
    c.rect(7, 7, 8, 8, P.FRAME_HI)
    return c


@texture("block/power_distributor_top_on")
def power_distributor_top_on(_):
    c = Canvas()
    c.ring(5, 5, 10, 10, P.LED_AMBER)
    c.rect(7, 7, 8, 8, (255, 236, 170, 255))
    return c


# --- printer (base 0-8, corner posts, a top frame 13-16) ----------------------------------------------------------

@texture("block/printer_side")
def printer_side(_):
    c = Canvas()
    # Upper frame (rows 0-2) and posts (cols 0-2, 13-15).
    c.rect(0, 0, 15, 2, P.FRAME)
    c.hline(0, 15, 0, P.FRAME_HI)
    c.rect(0, 0, 2, 7, P.FRAME)
    c.rect(13, 0, 15, 7, P.FRAME)
    c.vline(1, 1, 7, P.FRAME_HI)
    c.vline(14, 1, 7, P.FRAME_HI)
    c.hline(3, 12, 1, P.GLOW_LO)  # print head rail
    # Base.
    c.outline(0, 8, 15, 15, P.FRAME)
    c.raised(1, 9, 14, 14, P.PANEL, P.PANEL_HI, P.PANEL_LO)
    plate(c, 3, 10, 12, 12)
    c.hline(4, 11, 11, P.GLOW_MID)
    return c


@texture("block/printer_top")
def printer_top(_):
    c = Canvas()
    c.rect(0, 0, 15, 15, P.FRAME)
    c.outline(0, 0, 15, 15, P.FRAME_LO)
    # The build plate, seen through the frame.
    c.rect(3, 3, 12, 12, P.PANEL_MID)
    for i in range(3, 13, 3):
        c.hline(3, 12, i, P.PANEL_LO)
        c.vline(i, 3, 12, P.PANEL_LO)
    c.hline(3, 12, 7, P.GLOW_MID)  # print head gantry
    c.px(8, 7, P.GLOW_HI)
    return c


# --- rack and mountables (mountable strips: rows 2-4, 5-7, 8-10, 11-13; columns 1-14) ------------------------------

SLOT_ROWS = (2, 5, 8, 11)


@texture("block/rack_side")
def rack_side(_):
    c = generic_side(None)
    for y in range(4, 12, 2):
        c.hline(5, 10, y, P.PANEL_LO)
    return c


@texture("block/rack_front")
def rack_front(_):
    c = Canvas()
    c.panel()
    for y in SLOT_ROWS:
        blank_strip(c, y)
    return c


def blank_strip(c, y):
    c.rect(1, y, 14, y + 2, P.FRAME)
    c.hline(1, 14, y, P.FRAME_HI)
    c.hline(1, 14, y + 2, P.FRAME_LO)
    c.px(2, y + 1, P.PANEL_DEEP)
    c.px(13, y + 1, P.PANEL_DEEP)


def strips(draw):
    c = Canvas()
    for y in SLOT_ROWS:
        draw(c, y)
    return c


def server_strip(c, y):
    c.rect(1, y, 14, y + 2, P.PANEL)
    c.hline(1, 14, y, P.PANEL_HI)
    c.hline(1, 14, y + 2, P.PANEL_LO)
    c.rect(3, y + 1, 9, y + 1, P.FRAME)  # drive bays
    c.px(6, y + 1, P.FRAME_LO)
    c.pixels(((11, y + 1), (12, y + 1), (13, y + 1)), P.FRAME_LO)  # LED pits


@texture("block/server_front")
def server_front(_):
    return strips(server_strip)


@texture("block/server_front_on")
def server_front_on(_):
    return strips(lambda c, y: c.px(11, y + 1, P.LED_GREEN))


@texture("block/server_front_error")
def server_front_error(_):
    return strips(lambda c, y: c.px(11, y + 1, P.LED_RED))


@texture("block/server_front_activity")
def server_front_activity(_):
    return strips(lambda c, y: c.px(12, y + 1, P.LED_AMBER))


@texture("block/server_front_network_activity")
def server_front_network_activity(_):
    return strips(lambda c, y: c.px(13, y + 1, P.LED_BLUE))


def drive_strip(c, y):
    c.rect(1, y, 14, y + 2, P.PANEL)
    c.hline(1, 14, y, P.PANEL_HI)
    c.hline(1, 14, y + 2, P.PANEL_LO)
    c.hline(2, 13, y + 1, P.VOID)  # disk slot, centred under the inserted floppy
    c.px(14, y + 1, P.FRAME_LO)


@texture("block/disk_drive_mountable")
def disk_drive_mountable(_):
    return strips(drive_strip)


@texture("block/disk_drive_mountable_activity")
def disk_drive_mountable_activity(_):
    return strips(lambda c, y: c.px(14, y + 1, P.LED_GREEN))


def terminal_strip(c, y):
    c.rect(1, y, 14, y + 2, P.PANEL)
    c.hline(1, 14, y, P.PANEL_HI)
    c.hline(1, 14, y + 2, P.PANEL_LO)
    c.hline(3, 9, y + 1, P.FRAME_LO)  # status display
    c.pixels(((11, y + 1), (13, y + 1)), P.FRAME_LO)


@texture("block/terminal_server_front")
def terminal_server_front(_):
    return strips(terminal_strip)


@texture("block/terminal_server_front_on")
def terminal_server_front_on(_):
    def light(c, y):
        c.hline(3, 9, y + 1, P.GLOW_LO)
        c.hline(3, 5, y + 1, P.GLOW_MID)
        c.px(11, y + 1, P.LED_GREEN)
    return strips(light)


@texture("block/terminal_server_front_presence")
def terminal_server_front_presence(_):
    return strips(lambda c, y: c.px(13, y + 1, P.LED_BLUE))


# --- RAID (three bays: columns 2-5, 6-9, 10-13) --------------------------------------------------------------------

RAID_BAYS = (2, 6, 10)


@texture("block/raid_front")
def raid_front(_):
    c = Canvas()
    c.panel()
    for x in RAID_BAYS:
        c.sunken(x, 2, x + 3, 13, P.FRAME, P.FRAME_LO, P.PANEL_HI)
        c.raised(x + 1, 3, x + 2, 10, P.PANEL_LO, P.PANEL, P.FRAME_LO)
        c.px(x + 1, 12, P.RECESS)
    return c


@texture("block/raid_front_activity")
def raid_front_activity(_):
    c = Canvas()
    for x in RAID_BAYS:
        c.px(x + 1, 12, P.LED_GREEN)
        c.px(x + 2, 12, P.LED_GREEN_LO)
    return c


@texture("block/raid_front_error")
def raid_front_error(_):
    c = Canvas()
    for x in RAID_BAYS:
        c.px(x + 1, 12, P.LED_RED)
        c.px(x + 2, 12, P.LED_RED_LO)
    return c


@texture("block/raid_side")
def raid_side(_):
    c = generic_side(None)
    for y in (4, 6, 8, 10):
        c.hline(4, 11, y, P.PANEL_LO)
    return c


# --- redstone I/O: each face is labelled with the world side it faces ---------------------------------------------

REDSTONE = P.rgb("#E0322D")
REDSTONE_HI = P.rgb("#FF6A55")
REDSTONE_LO = P.rgb("#8E1A1A")


@texture(*(f"block/redstone_io_{side}" for side in ("north", "south", "east", "west", "top", "bottom")))
def redstone_io(i):
    letter = "NSEWUD"[i]
    c = Canvas()
    c.panel()
    plate(c, 4, 4, 11, 11)
    c.raised(5, 5, 10, 10, REDSTONE, REDSTONE_HI, REDSTONE_LO)
    c.rect(7, 7, 8, 8, REDSTONE_HI)
    c.glyph(1, 1, letter, P.FRAME_HI)
    return c


# --- relay -------------------------------------------------------------------------------------------------------

@texture("block/relay_side")
def relay_side(_):
    c = Canvas()
    c.panel()
    plate(c, 3, 4, 12, 11)
    for x in (4, 7, 10):  # network ports
        c.raised(x, 6, x + 1, 9, P.FRAME_LO, P.FRAME_HI, P.VOID)
    c.hline(4, 11, 13, P.PANEL_LO)
    return c


@texture("block/relay_side_on")
def relay_side_on(_):
    c = Canvas()
    for x in (4, 7, 10):
        c.px(x, 5, P.LED_GREEN)
        c.px(x + 1, 5, P.LED_AMBER)
    return c


@texture("block/relay_top")
def relay_top(_):
    c = Canvas()
    c.panel()
    c.ring(4, 4, 11, 11, P.PANEL_LO)
    c.rect(6, 6, 9, 9, P.FRAME)
    c.rect(7, 7, 8, 8, P.GLOW_LO)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.screw(x, y)
    return c


# --- transposer (a cage: corners, bars, a core inset by 1) -------------------------------------------------------

@texture("block/transposer_side")
def transposer_side(_):
    c = Canvas(fill=P.FRAME)
    c.outline(0, 0, 15, 15, P.FRAME_LO)
    # Corner blocks.
    for x0, y0 in ((0, 0), (9, 0), (0, 9), (9, 9)):
        c.raised(x0 + 1 if x0 == 0 else x0, y0 + 1 if y0 == 0 else y0, x0 + 6, y0 + 6, P.PANEL, P.PANEL_HI,
                 P.PANEL_LO)
    # Core: the item transfer plate.
    c.rect(5, 5, 10, 10, P.FRAME_LO)
    c.ring(5, 5, 10, 10, P.FRAME_HI)
    c.rect(7, 7, 8, 8, P.RECESS)
    return c


@texture("block/transposer_top")
def transposer_top(_):
    return transposer_side(None)


@texture("block/transposer_on")
def transposer_on(_):
    c = Canvas()
    c.ring(5, 5, 10, 10, P.GLOW_MID)
    c.rect(7, 7, 8, 8, P.GLOW)
    return c


# --- waypoint ----------------------------------------------------------------------------------------------------

@texture("block/waypoint_front")
def waypoint_front(_):
    c = Canvas()
    c.panel()
    plate(c, 2, 2, 13, 13)
    # Beacon emitter.
    c.ring(5, 5, 10, 10, P.GLOW_MID)
    c.rect(6, 6, 9, 9, P.GLOW_LO)
    c.rect(7, 7, 8, 8, P.GLOW_HI)
    return c


@texture("block/waypoint_back")
def waypoint_back(_):
    c = generic_side(None)
    c.grille(5, 5, 10, 10)
    return c


@texture("block/waypoint_side")
def waypoint_side(_):
    c = generic_side(None)
    c.hline(1, 14, 7, P.GLOW_LO)
    c.hline(1, 14, 8, P.PANEL_LO)
    return c


@texture("block/waypoint_top")
def waypoint_top(_):
    return waypoint_side(None)
