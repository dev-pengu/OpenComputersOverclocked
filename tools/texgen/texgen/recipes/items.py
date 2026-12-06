"""Item icons, built on a few shared bases: chips, expansion cards, upgrade modules and handheld devices."""

import math

from .. import palette as P
from ..canvas import Canvas, strip
from ..registry import texture

WHITE = (255, 255, 255, 255)
CREATIVE = 3


def tier(i):
    return P.TIERS[min(i, len(P.TIERS) - 1)]


def mix(a, b, t):
    return tuple(int(a[k] + (b[k] - a[k]) * t) for k in range(3)) + (255,)


# =================================================================================================================
# Chips
# =================================================================================================================

def chip(c, x0, y0, x1, y1, pins="tblr"):
    """A chip package with pins along the given sides."""
    if "t" in pins or "b" in pins:
        for x in range(x0 + 1, x1, 2):
            if "t" in pins:
                c.px(x, y0 - 1, P.PANEL_LO)
            if "b" in pins:
                c.px(x, y1 + 1, P.PANEL_LO)
    if "l" in pins or "r" in pins:
        for y in range(y0 + 1, y1, 2):
            if "l" in pins:
                c.px(x0 - 1, y, P.PANEL_LO)
            if "r" in pins:
                c.px(x1 + 1, y, P.PANEL_LO)
    c.raised(x0, y0, x1, y1, P.FRAME, P.FRAME_HI, P.RECESS)


@texture("item/cpu0", "item/cpu1", "item/cpu2")
def cpu(t):
    hi, mid, lo = tier(t)
    c = Canvas()
    chip(c, 2, 2, 13, 13)
    c.raised(4, 4, 11, 11, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
    c.raised(6, 6, 9, 9, mid, hi, lo)
    c.px(3, 3, mid)  # pin-1 marker
    return c


APU_FRAMES = [{"index": i, "time": 3} for i in (0, 1, 2, 3, 4, 5, 4, 3, 2, 1, 0)]


@texture("item/apu0", "item/apu1", "item/apu2", animation={"frametime": 1, "frames": APU_FRAMES})
def apu(t):
    hi, mid, lo = tier(t if t < 2 else CREATIVE)

    def frame(c, i):
        chip(c, 2, 2, 13, 13)
        c.raised(4, 4, 11, 11, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
        # A CPU core and a graphics core whose glow breathes.
        c.raised(5, 5, 7, 10, mid, hi, lo)
        glow = [P.GLOW_LO, P.GLOW_LO, P.GLOW_MID, P.GLOW_MID, P.GLOW, P.GLOW_HI][i]
        c.rect(8, 5, 10, 10, P.FRAME_LO)
        c.rect(9, 6, 9, 9, glow)
        c.px(3, 3, mid)
    return strip(6, frame)


@texture("item/microchip_0", "item/microchip_1", "item/microchip_2")
def microchip(t):
    hi, mid, lo = tier(t)
    c = Canvas()
    chip(c, 4, 5, 11, 10, pins="tb")
    c.hline(5, 10, 7, mid)
    c.px(5, 7, hi)
    c.px(10, 7, lo)
    c.px(5, 6, P.FRAME_HI)
    return c


@texture("item/alu")
def alu(_):
    c = Canvas()
    chip(c, 3, 3, 12, 12)
    c.glyph(4, 5, "+", P.GLOW)
    c.glyph(8, 5, "-", P.GLOW)
    return c


@texture("item/control_unit")
def control_unit(_):
    c = Canvas()
    chip(c, 3, 3, 12, 12)
    c.ring(5, 5, 10, 10, P.GLOW_MID)
    c.rect(7, 7, 8, 8, P.GLOW)
    return c


@texture("item/transistor")
def transistor(_):
    c = Canvas()
    c.rect(5, 3, 10, 8, P.FRAME)
    c.hline(6, 9, 3, P.FRAME_HI)
    c.rect(6, 2, 9, 2, P.FRAME_HI)
    c.hline(5, 10, 8, P.RECESS)
    for x in (6, 8, 9):  # three legs
        c.vline(x, 9, 13, P.PANEL_LO)
        c.px(x, 9, P.PANEL)
    return c


@texture("item/eeprom")
def eeprom(_):
    c = Canvas()
    chip(c, 3, 4, 12, 11, pins="tb")
    c.raised(5, 6, 10, 9, P.PANEL_HI, WHITE, P.PANEL_LO)
    c.hline(6, 9, 7, P.GLOW_MID)
    c.px(4, 5, P.PANEL_LO)
    return c


# =================================================================================================================
# Expansion cards: bracket on the left, board, gold edge connector
# =================================================================================================================

def card(board=P.FRAME, board_hi=P.FRAME_HI, board_lo=P.FRAME_LO):
    c = Canvas()
    c.vline(1, 2, 13, P.PANEL_HI)
    c.vline(2, 2, 13, P.PANEL_LO)
    c.px(1, 2, P.PANEL)
    c.raised(3, 4, 15, 12, board, board_hi, board_lo)
    for x in range(6, 14, 2):
        c.px(x, 13, P.CONTACT)
        c.px(x + 1, 13, P.CONTACT_LO)
    return c


def card_chip(c, x0=5, y0=6, x1=9, y1=10):
    c.raised(x0, y0, x1, y1, P.RECESS, P.FRAME_HI, P.VOID)


def tier_stripe(c, t, x=14):
    hi, mid, lo = tier(t)
    c.vline(x, 5, 11, mid)
    c.px(x, 5, hi)
    c.px(x, 11, lo)


@texture("item/card_base")
def card_base(_):
    c = card()
    c.hline(5, 13, 6, P.FRAME_LO)
    c.hline(5, 13, 10, P.FRAME_LO)
    return c


@texture("item/graphics_card_0", "item/graphics_card_1", "item/graphics_card_2")
def graphics_card(t):
    c = card()
    c.raised(5, 5, 13, 11, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
    c.pattern(7, 6, [".ab.", "abba", "abba", ".ab."], {"a": P.FRAME_LO, "b": P.FRAME})
    c.pixels(((8, 7), (9, 8)), P.FRAME_HI)
    tier_stripe(c, t, 12)
    c.vline(1, 6, 7, P.VOID)  # display port
    return c


@texture("item/network_card")
def network_card(_):
    c = card()
    card_chip(c)
    c.raised(10, 7, 13, 10, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)  # magnetics
    c.rect(0, 6, 1, 8, P.FRAME_LO)  # RJ45 port
    c.px(1, 9, P.LED_GREEN)
    return c


@texture("item/wireless_network_card_0", "item/wireless_network_card_1")
def wireless_card(t):
    c = card()
    card_chip(c)
    tier_stripe(c, t, 12)
    # Antenna on the bracket.
    c.vline(0, 0, 6, P.FRAME)
    c.px(0, 0, P.FRAME_HI)
    c.pattern(8, 5, ["..#", ".#.", "#.#"], {"#": P.GLOW_MID if t else P.GLOW_LO})
    return c


@texture("item/internet_card", animation={"frametime": 1, "frames": [
    {"index": i, "time": t} for i, t in ((0, 2), (1, 7), (0, 5), (1, 4), (0, 7), (1, 2), (0, 8), (1, 9), (0, 6),
                                         (1, 4))]})
def internet_card(_):
    def frame(c, i):
        c.blit(card())
        # A globe.
        c.pattern(6, 5, [".###.", "#.#.#", "#####", "#.#.#", ".###."],
                  {"#": P.GLOW_MID})
        c.px(8, 7, P.GLOW_HI)
        c.px(13, 6, P.LED_GREEN if i else P.LED_GREEN_LO)
        c.rect(0, 6, 1, 8, P.FRAME_LO)
    return strip(2, frame)


@texture("item/linked_card", animation={"frametime": 1, "frames": [{"index": i, "time": 3} for i in range(6)]})
def linked_card(_):
    purple = P.rgb("#C98CFF")
    purple_lo = P.rgb("#6E3BA8")

    def frame(c, i):
        c.blit(card())
        # Two entangled particles orbiting each other.
        a = i / 6 * 2 * math.pi
        for k in (0, 1):
            x = round(9 + math.cos(a + k * math.pi) * 2.5)
            y = round(8 + math.sin(a + k * math.pi) * 2)
            c.px(x, y, purple)
            x2 = round(9 + math.cos(a + k * math.pi - 0.8) * 2.5)
            y2 = round(8 + math.sin(a + k * math.pi - 0.8) * 2)
            if (x2, y2) != (x, y):
                c.px(x2, y2, purple_lo)
        c.px(9, 8, P.PANEL_HI)
    return strip(6, frame)


@texture("item/redstone_card_0", "item/redstone_card_1")
def redstone_card(t):
    red, red_hi, red_lo = P.rgb("#E0322D"), P.rgb("#FF6A55"), P.rgb("#8E1A1A")
    c = card()
    c.raised(5, 6, 9, 10, red, red_hi, red_lo)
    c.hline(10, 13, 8, red_lo)
    tier_stripe(c, t, 12)
    c.px(1, 7, red)
    return c


@texture("item/data_card_0", "item/data_card_1", "item/data_card_2",
         animation={"frametime": 1, "frames": [{"index": i, "time": 4} for i in range(8)]})
def data_card(t):
    def frame(c, i):
        c.blit(card())
        tier_stripe(c, t, 13)
        # Bits streaming through a hash core.
        c.raised(5, 6, 11, 10, P.RECESS, P.FRAME_HI, P.VOID)
        for k in range(3):
            x = 6 + (i + k * 3) % 5
            c.px(x, 7 + k % 2 * 2, P.GLOW if k != 1 else P.GLOW_MID)
        c.px(8, 8, P.GLOW_HI if i % 2 else P.GLOW_MID)
    return strip(8, frame)


@texture("item/debug_card")
def debug_card(_):
    hi, mid, lo = tier(CREATIVE)
    c = card(mid, hi, lo)
    card_chip(c, 5, 6, 10, 10)
    c.glyph(6, 6, "+", hi)
    return c


@texture("item/world_sensor_card")
def world_sensor_card(_):
    c = card()
    c.pattern(6, 5, [".###.", "#ggb#", "#gbb#", "#bbg#", ".###."],
                     {"#": P.FRAME_LO, "g": P.rgb("#6FCF5C"), "b": P.rgb("#4C8FE0")})
    c.px(12, 7, P.LED_GREEN)
    return c


@texture("item/component_bus_0", "item/component_bus_1", "item/component_bus_2", "item/component_bus_3")
def component_bus(t):
    c = card()
    for y in (6, 8, 10):
        c.hline(5, 12, y, P.CONTACT_LO)
    c.px(5, 6, P.CONTACT)
    tier_stripe(c, t, 13)
    return c


# =================================================================================================================
# Upgrade modules: a light module with an icon window and a tier stripe at the bottom
# =================================================================================================================

def module(t=None):
    c = Canvas()
    c.ring(1, 1, 14, 14, P.FRAME)
    c.raised(2, 2, 13, 13, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
    c.sunken(3, 3, 12, 11, P.FRAME, P.FRAME_LO, P.PANEL_HI)
    if t is not None:
        hi, mid, lo = tier(t)
        c.hline(3, 12, 13, mid)
        c.px(3, 13, hi)
        c.px(12, 13, lo)
    else:
        c.hline(4, 11, 13, P.PANEL_LO)
    return c


def icon(c, rows, colors, x0=4, y0=4):
    c.pattern(x0, y0, rows, colors)


GOLD = (P.CONTACT_HI, P.CONTACT, P.CONTACT_LO)
GREEN = (P.rgb("#9CFF7A"), P.rgb("#5BD13C"), P.rgb("#2E8A1F"))
BLUE = (P.rgb("#9CC8FF"), P.rgb("#4A8BE8"), P.rgb("#2A55A0"))
WOOD = (P.rgb("#C9A06A"), P.rgb("#9C7344"), P.rgb("#6B4C2A"))
EMERALD = (P.rgb("#7CFFB0"), P.rgb("#17DD62"), P.rgb("#0B8A3C"))


@texture("item/angel_upgrade")
def angel_upgrade(_):
    c = module()
    icon(c, [".hhhhhh.", "h......h", ".hhhhhh.", "........", "ww.ww.ww", ".wwwwww.", "..wwww..", "...ww..."],
         {"h": GOLD[1], "w": P.PANEL_HI})
    return c


@texture("item/battery_upgrade_0", "item/battery_upgrade_1", "item/battery_upgrade_2")
def battery_upgrade(t):
    c = module(t)
    c.rect(6, 4, 9, 10, P.PANEL_LO)
    c.hline(7, 8, 3, P.PANEL_LO)
    for k in range(t + 1):
        c.hline(7, 8, 9 - k * 2, P.LED_GREEN)
    c.outline(6, 4, 9, 10, P.PANEL_DEEP)
    return c


@texture("item/chunkloader_upgrade")
def chunkloader_upgrade(_):
    c = module()
    icon(c, ["..####..", ".#oooo#.", "#oohhoo#", "#ohhooo#", "#oooooo#", "#oooooo#", ".#oooo#.", "..####.."],
         {"#": P.GLOW_LO, "o": P.GLOW_MID, "h": P.GLOW_HI}, 4, 3)
    return c


@texture("item/crafting_upgrade")
def crafting_upgrade(_):
    c = module()
    for y in (4, 7):
        for x in (4, 7, 10):
            c.raised(x, y, x + 1, y + 1, WOOD[1], WOOD[0], WOOD[2])
    c.rect(4, 10, 11, 10, WOOD[2])
    return c


@texture("item/database_upgrade_0", "item/database_upgrade_1", "item/database_upgrade_2")
def database_upgrade(t):
    hi, mid, lo = tier(t)
    c = module(t)
    for y in (4, 6, 8):
        c.hline(5, 10, y, P.PANEL)
        c.hline(5, 10, y + 1, P.PANEL_LO)
        c.px(5, y, P.PANEL_HI)
    c.hline(5, 10, 10, P.PANEL_DEEP)
    c.px(9, 5, mid)
    return c


@texture("item/experience_upgrade")
def experience_upgrade(_):
    c = module()
    for x, y in ((5, 4), (9, 6), (5, 8)):
        c.rect(x, y, x + 1, y + 1, GREEN[1])
        c.px(x, y, GREEN[0])
        c.px(x + 1, y + 1, GREEN[2])
    return c


FLAME = ["...o....", "..oo....", "..ooo.o.", ".ooyoo.o", ".oyyyoo.", "oyyyyyo.", ".oyyyo..", "..ooo..."]


def flame(c, x0=4, y0=3, lit=True):
    colors = {"o": P.LED_AMBER if lit else P.FRAME_HI, "y": (255, 240, 170, 255) if lit else P.PANEL_LO}
    for y, row in enumerate(FLAME):
        for x, ch in enumerate(row):
            if ch in colors:
                c.px(x0 + x, y0 + y, colors[ch])


@texture("item/generator_upgrade")
def generator_upgrade(_):
    c = module()
    flame(c, 4, 3)
    return c


@texture("item/hover_upgrade_0", "item/hover_upgrade_1")
def hover_upgrade(t):
    c = module(t)
    for k, y in enumerate((4, 7)):
        c.pattern(5, y, ["..##..", ".####.", "##..##"], {"#": P.GLOW if k == 0 else P.GLOW_MID})
    return c


CHEST = ["########", "#wwwwww#", "#wwwwww#", "##gggg##", "#wwggww#", "#wwwwww#", "########"]


@texture("item/inventory_upgrade")
def inventory_upgrade(_):
    c = module()
    icon(c, CHEST, {"#": WOOD[2], "w": WOOD[1], "g": GOLD[1]}, 4, 4)
    return c


@texture("item/inventory_controller_upgrade")
def inventory_controller_upgrade(_):
    c = module()
    icon(c, CHEST, {"#": WOOD[2], "w": WOOD[1], "g": P.GLOW}, 4, 4)
    c.px(12, 3, P.GLOW)
    return c


@texture("item/leash_upgrade")
def leash_upgrade(_):
    c = module()
    icon(c, ["..####..", ".#....#.", ".#....#.", "..#..#..", "...##...", "...#....", "...#....", "..##...."],
         {"#": WOOD[0]}, 4, 3)
    return c


@texture("item/mfu", animation={"frametime": 4})
def mfu(_):
    def frame(c, i):
        c.blit(module())
        c.rect(7, 6, 8, 9, P.PANEL_LO)
        for k, x in enumerate((5, 4)):
            col = P.GLOW if (i + k) % 7 < 4 else P.GLOW_LO
            c.vline(x, 6, 9, col)
            c.vline(15 - x, 6, 9, col)
        c.px(7, 6, P.GLOW_HI if i % 2 else P.GLOW_MID)
    return strip(7, frame)


@texture("item/navigation_upgrade")
def navigation_upgrade(_):
    c = module()
    icon(c, ["..####..", ".#....#.", "#..r...#", "#..rr..#", "#..ww..#", "#...w..#", ".#....#.", "..####.."],
         {"#": GOLD[1], "r": P.LED_RED, "w": P.PANEL_HI}, 4, 3)
    return c


@texture("item/piston_upgrade")
def piston_upgrade(_):
    c = module()
    c.rect(4, 4, 11, 5, WOOD[1])
    c.hline(4, 11, 4, WOOD[0])
    c.rect(7, 6, 8, 8, P.PANEL_LO)
    c.rect(4, 9, 11, 10, P.PANEL_DEEP)
    return c


@texture("item/sign_upgrade")
def sign_upgrade(_):
    c = module()
    c.raised(4, 4, 11, 8, WOOD[1], WOOD[0], WOOD[2])
    c.hline(5, 9, 6, WOOD[2])
    c.vline(7, 9, 10, WOOD[2])
    c.vline(8, 9, 10, WOOD[2])
    return c


@texture("item/solar_generator_upgrade")
def solar_generator_upgrade(_):
    c = module()
    c.rect(4, 4, 11, 10, BLUE[2])
    for x in (4, 7, 10):
        for y in (4, 7):
            c.rect(x, y, x + 1, y + 1, BLUE[1])
            c.px(x, y, BLUE[0])
    return c


@texture("item/tank_upgrade")
def tank_upgrade(_):
    c = module()
    c.outline(5, 3, 10, 10, P.PANEL_LO)
    c.rect(6, 6, 9, 9, BLUE[1])
    c.hline(6, 9, 6, BLUE[0])
    return c


@texture("item/tank_controller_upgrade")
def tank_controller_upgrade(_):
    c = tank_upgrade(None)
    c.px(12, 3, P.GLOW)
    c.px(4, 5, P.GLOW_MID)
    c.px(11, 5, P.GLOW_MID)
    return c


@texture("item/tractor_beam_upgrade")
def tractor_beam_upgrade(_):
    c = module()
    icon(c, ["rr..bb", "rr..bb", "rr..bb", "rr..bb", "rrrbbb", ".rrbb."],
         {"r": P.LED_RED, "b": BLUE[1]}, 5, 4)
    c.hline(5, 6, 4, P.PANEL_HI)
    c.hline(9, 10, 4, P.PANEL_HI)
    return c


@texture("item/trading_upgrade")
def trading_upgrade(_):
    c = module()
    icon(c, ["...e...", "..eEe..", ".eEEEe.", "eEEhEEe", ".eEEEe.", "..eEe..", "...e..."],
         {"e": EMERALD[2], "E": EMERALD[1], "h": EMERALD[0]}, 4, 3)
    return c


@texture("item/card_container_0", "item/card_container_1", "item/card_container_2")
def card_container(t):
    c = module(t)
    c.vline(4, 4, 10, P.PANEL_HI)
    c.rect(5, 5, 11, 9, P.FRAME_HI)
    c.hline(6, 10, 10, P.CONTACT)
    return c


@texture("item/upgrade_container_0", "item/upgrade_container_1", "item/upgrade_container_2")
def upgrade_container(t):
    c = module(t)
    c.ring(5, 4, 10, 9, P.PANEL_LO)
    c.rect(6, 5, 9, 8, P.FRAME_HI)
    c.vline(7, 6, 7, P.GLOW_MID)
    return c


# =================================================================================================================
# Memory and storage
# =================================================================================================================

@texture(*(f"item/memory_{i}" for i in range(6)))
def memory(i):
    hi, mid, lo = tier(i // 2)
    c = Canvas()
    c.raised(0, 4, 15, 11, P.FRAME, P.FRAME_HI, P.FRAME_LO)
    # Heat spreader in the tier colour.
    c.raised(1, 5, 14, 9, mid, hi, lo)
    c.hline(3, 12, 7, lo)
    if i % 2:  # the half tiers get a second stripe
        c.hline(3, 12, 6, hi)
    # Contacts with the key notch.
    for x in range(1, 15):
        if x != 6:
            c.px(x, 11, P.CONTACT if x % 2 else P.CONTACT_LO)
    c.px(6, 11, P.CLEAR)
    return c


@texture("item/hard_disk_drive_0", "item/hard_disk_drive_1", "item/hard_disk_drive_2")
def hard_disk(t):
    hi, mid, lo = tier(t)
    c = Canvas()
    c.raised(2, 1, 13, 14, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
    c.outline(2, 1, 13, 14, P.FRAME)
    c.pattern(4, 3, ["..abba..", ".a....b.", "a..cc..b", "a..cc..b", ".a....b.", "..abba.."],
              {"a": P.PANEL_HI, "b": P.PANEL_LO, "c": P.PANEL_DEEP})
    c.raised(4, 10, 11, 12, mid, hi, lo)
    c.hline(5, 8, 11, hi)
    c.hline(5, 10, 15, P.FRAME)
    for x in (3, 12):
        c.px(x, 2, P.PANEL_DEEP)
        c.px(x, 13, P.PANEL_DEEP)
    return c


FLOPPY_COLORS = ("black", "red", "green", "brown", "blue", "purple", "cyan", "light_gray", "gray", "pink", "lime",
                 "yellow", "light_blue", "magenta", "orange", "white")


@texture(*(f"item/floppy_disk_{name}" for name in FLOPPY_COLORS))
def floppy(i):
    hi, mid, lo = P.dye(FLOPPY_COLORS[i])
    c = Canvas()
    c.raised(1, 1, 14, 14, mid, hi, lo)
    c.px(14, 1, P.CLEAR)
    c.px(13, 1, lo)
    c.px(14, 2, lo)
    c.raised(4, 1, 11, 5, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
    c.rect(8, 2, 9, 4, P.FRAME)
    c.raised(3, 8, 12, 14, P.PANEL_HI, WHITE, P.PANEL_LO)
    c.hline(4, 10, 10, P.PANEL_MID)
    c.hline(4, 8, 12, P.PANEL_MID)
    return c


@texture("item/disk")
def disk(_):
    c = Canvas()
    c.pattern(2, 2, ["....####....", "..##hhhh##..", ".#hhhhhhhh#.", ".#hhh##hhh#.", "#hhh#..#hhh#",
                     "#hhh#..#hhl#", "#hhhh##hhll#", ".#hhhhhhll#.", ".#hhhhhlll#.", "..##llll##..",
                     "....####...."], {"#": P.PANEL_DEEP, "h": P.PANEL_HI, "l": P.PANEL_MID})
    c.pixels(((4, 4), (5, 4), (4, 5)), WHITE)
    return c


# =================================================================================================================
# Servers, rack mountables and cases
# =================================================================================================================

@texture("item/server_0", "item/server_1", "item/server_2", "item/server_3")
def server(t):
    hi, mid, lo = tier(t)
    c = Canvas()
    c.raised(1, 3, 14, 12, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
    c.outline(1, 3, 14, 12, P.FRAME)
    for y in (5, 7, 9):
        c.hline(3, 9, y, P.FRAME)
        c.px(6, y, P.FRAME_LO)
    c.px(11, 5, P.LED_GREEN)
    c.px(12, 5, P.LED_AMBER)
    c.vline(13, 4, 11, mid)
    c.px(13, 4, hi)
    c.px(13, 11, lo)
    return c


@texture("item/terminal_server", animation={"frametime": 4})
def terminal_server(_):
    def frame(c, i):
        c.raised(1, 4, 14, 11, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
        c.outline(1, 4, 14, 11, P.FRAME)
        c.rect(3, 6, 9, 9, P.FRAME_LO)
        c.hline(4, 4 + i % 5, 7, P.GLOW_MID)
        c.px(11, 6, P.LED_GREEN)
        c.px(12, 6, P.LED_BLUE if i % 2 else P.FRAME_LO)
    return strip(6, frame)


@texture("item/disk_drive_mountable")
def disk_drive_mountable_item(_):
    c = Canvas()
    c.raised(1, 4, 14, 11, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
    c.outline(1, 4, 14, 11, P.FRAME)
    c.hline(3, 11, 7, P.VOID)
    c.hline(3, 11, 8, P.FRAME_LO)
    c.px(12, 9, P.LED_GREEN_LO)
    return c


def case_item(t, body):
    """The case items used in the assembler: a light shell open on top, tier stripe."""
    hi, mid, lo = tier(t)
    c = Canvas()
    body(c, (hi, mid, lo))
    return c


@texture("item/microcontroller_case_0", "item/microcontroller_case_1", "item/microcontroller_case_3")
def microcontroller_case(i):
    t = (0, 1, CREATIVE)[i]

    def body(c, col):
        c.ring(2, 2, 13, 13, P.FRAME)
        c.raised(3, 3, 12, 12, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
        c.sunken(5, 5, 10, 9, P.FRAME, P.FRAME_LO, P.PANEL_HI)
        c.hline(4, 11, 11, col[1])
        c.px(6, 7, P.GLOW_MID)
    return case_item(t, body)


@texture("item/drone_case_0", "item/drone_case_1", "item/drone_case_3")
def drone_case(i):
    t = (0, 1, CREATIVE)[i]

    def body(c, col):
        # Four rotor pods on arms around a core.
        for k in range(3, 6):
            for x, y in ((k, k), (15 - k, k), (k, 15 - k), (15 - k, 15 - k)):
                c.px(x, y, P.FRAME)
        for x, y in ((0, 0), (11, 0), (0, 11), (11, 11)):
            c.ring(x, y, x + 4, y + 4, P.FRAME)
            c.rect(x + 1, y + 1, x + 3, y + 3, P.FRAME_LO)
            c.px(x + 2, y + 2, P.PANEL_LO)
        c.ring(4, 4, 11, 11, P.FRAME)
        c.raised(5, 5, 10, 10, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
        c.rect(7, 7, 8, 8, col[1])
        c.px(7, 7, col[0])
    return case_item(t, body)


@texture("item/tablet_case_0", "item/tablet_case_1", "item/tablet_case_3")
def tablet_case(i):
    t = (0, 1, CREATIVE)[i]

    def body(c, col):
        c.ring(2, 1, 13, 14, P.FRAME)
        c.raised(3, 2, 12, 13, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
        c.rect(4, 3, 11, 10, P.PANEL_LO)  # the empty screen bay
        c.outline(4, 3, 11, 10, P.PANEL_DEEP)
        c.hline(6, 9, 12, col[1])
    return case_item(t, body)


# =================================================================================================================
# Handheld devices
# =================================================================================================================

def device(c, x0, y0, x1, y1):
    c.ring(x0, y0, x1, y1, P.FRAME)
    c.raised(x0 + 1, y0 + 1, x1 - 1, y1 - 1, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)


def display(c, x0, y0, x1, y1, on=True):
    c.rect(x0, y0, x1, y1, P.rgb("#161A20"))
    c.hline(x0, x1, y0, P.rgb("#0D1014"))
    if on:
        c.hline(x0 + 1, x0 + 2, y0 + 2, P.GLOW)
        c.hline(x0 + 1, x1 - 2, y0 + 4, P.GLOW_MID)
        if y1 - y0 >= 6:
            c.hline(x0 + 1, x1 - 4, y0 + 6, P.GLOW_LO)


@texture("item/tablet")
def tablet(_):
    c = Canvas()
    device(c, 1, 1, 14, 14)
    display(c, 3, 3, 12, 11)
    c.hline(6, 9, 13, P.PANEL_LO)
    return c


@texture("item/tablet_off")
def tablet_off(_):
    c = Canvas()
    device(c, 1, 1, 14, 14)
    display(c, 3, 3, 12, 11, on=False)
    c.hline(6, 9, 13, P.PANEL_LO)
    return c


@texture("item/tablet_on", animation={"frametime": 10, "frames": [0, 1]})
def tablet_on(_):
    def frame(c, i):
        c.blit(tablet_off(None))
        c.hline(4, 5, 5, P.GLOW)
        c.px(6, 5, P.GLOW_HI if i == 0 else P.rgb("#161A20"))  # cursor blink
        c.hline(4, 9, 7, P.GLOW_MID)
        c.hline(4, 7, 9, P.GLOW_LO)
    return strip(2, frame)


@texture("item/terminal")
def terminal(_):
    c = Canvas()
    device(c, 1, 2, 14, 14)
    display(c, 3, 4, 12, 8)
    for x in range(3, 13, 2):
        c.px(x, 10, P.PANEL_DEEP)
        c.px(x + 1, 12, P.PANEL_DEEP)
    c.vline(12, 0, 2, P.FRAME)  # antenna
    return c


@texture("item/terminal_off")
def terminal_off(_):
    c = terminal(None)
    display(c, 3, 4, 12, 8, on=False)
    return c


@texture("item/terminal_on", animation={"frametime": 10, "frames": [0, 1]})
def terminal_on(_):
    def frame(c, i):
        c.blit(terminal_off(None))
        c.hline(4, 5, 6, P.GLOW)
        c.px(6, 6, P.GLOW_HI if i == 0 else P.rgb("#161A20"))
        c.px(12, 0, P.LED_GREEN if i == 0 else P.LED_GREEN_LO)
    return strip(2, frame)


@texture("item/data_pad")
def data_pad(_):
    c = Canvas()
    device(c, 2, 1, 13, 14)
    display(c, 4, 3, 11, 11, on=False)
    for y in (4, 6, 8):
        c.hline(5, 10 if y != 8 else 8, y, P.GLOW_MID if y != 4 else P.GLOW)
    c.hline(6, 9, 13, P.PANEL_LO)
    return c


@texture("item/analyzer")
def analyzer(_):
    c = Canvas()
    device(c, 3, 1, 12, 14)
    display(c, 5, 3, 10, 7, on=False)
    c.pattern(5, 4, ["#.....", "##..#.", "..##.."], {"#": P.LED_GREEN})
    c.raised(6, 9, 9, 10, P.PANEL_LO, P.PANEL, P.FRAME_LO)
    c.px(5, 12, P.LED_GREEN)
    return c


@texture("item/debugger")
def debugger(_):
    hi, mid, lo = tier(CREATIVE)
    c = Canvas()
    c.ring(3, 1, 12, 14, P.FRAME)
    c.raised(4, 2, 11, 13, mid, hi, lo)
    display(c, 5, 3, 10, 7, on=False)
    c.glyph(6, 3, "+", hi)
    for y in (9, 11):
        for x in (5, 7, 9):
            c.px(x, y, hi)
    return c


@texture("item/texture_picker")
def texture_picker(_):
    c = Canvas()
    # An eyedropper with a colour swatch.
    for k in range(6):
        c.px(3 + k, 12 - k, P.PANEL_LO)
        c.px(4 + k, 12 - k, P.PANEL_HI)
    c.rect(9, 3, 12, 6, P.FRAME)
    c.raised(10, 2, 13, 5, P.FRAME_HI, P.PANEL_LO, P.FRAME_LO)
    c.pixels(((2, 13), (3, 13), (2, 12)), P.GLOW)
    return c


@texture("item/wrench")
def wrench(_):
    c = Canvas()
    for k in range(9):
        c.px(3 + k, 12 - k, P.PANEL)
        c.px(4 + k, 12 - k, P.PANEL_LO)
        c.px(3 + k, 11 - k, P.PANEL_HI)
    # Open jaw.
    c.pattern(10, 1, [".##..", "##.#.", "#..##", ".#.#.", "..#.."], {"#": P.PANEL_HI})
    c.pixels(((12, 3), (13, 3)), P.CLEAR)
    # Grip.
    for k in range(4):
        c.px(2 + k, 13 - k, P.GLOW_MID)
        c.px(3 + k, 13 - k, P.GLOW_LO)
    return c


@texture("item/nanomachines", animation={"frametime": 4})
def nanomachines(_):
    def frame(c, i):
        # A capsule with a swarm inside.
        c.ring(4, 1, 11, 14, P.FRAME)
        c.rect(5, 2, 10, 13, P.rgb("#20303A"))
        c.vline(5, 2, 13, P.rgb("#3A5866"))
        c.rect(5, 1, 10, 3, P.PANEL)
        c.hline(5, 10, 1, P.PANEL_HI)
        for k in range(5):
            x = 6 + (k * 2 + i) % 4
            y = 5 + (k * 3 + i * 2) % 8
            c.px(x, y, P.GLOW if k % 2 else P.GLOW_MID)
    return strip(6, frame)


@texture("item/pocket_generator", "item/pocket_generator_lit")
def pocket_generator(lit):
    c = Canvas()
    device(c, 2, 3, 13, 14)
    c.vline(5, 1, 3, P.FRAME)
    c.vline(10, 1, 3, P.FRAME)
    c.hline(5, 10, 1, P.FRAME)
    c.sunken(4, 5, 11, 12, P.FRAME, P.FRAME_LO, P.PANEL_HI)
    c.rect(5, 6, 10, 11, P.RECESS)
    if lit:
        flame(c, 4, 5)
        c.rect(5, 11, 10, 11, P.LED_AMBER)
    else:
        c.hline(5, 10, 11, P.FRAME_HI)
    return c


@texture("item/hover_boots")
def hover_boots(_):
    c = Canvas()
    # A sleek boot in profile: graphite shell, light armour plates, a thruster sole.
    c.pattern(2, 1, ["...#####....", "...#ppp#....", "...#ppp#....", "...#pPp#....", "...#ppp#....",
                     "...#ppp##...", "..#pppppp##.", ".#pppppppPp#", ".#ppppppppp#", "#pppppppppp#",
                     "############", ".s.s.s.s.s.."],
              {"#": P.FRAME, "p": P.PANEL, "P": P.PANEL_HI, "s": P.FRAME_HI})
    c.vline(6, 2, 7, P.PANEL_HI)
    c.hline(4, 9, 8, P.PANEL_HI)
    c.hline(3, 12, 10, P.PANEL_LO)
    return c


@texture("item/hover_boots_light")
def hover_boots_light(_):
    c = Canvas()
    # Tinted with the boots' colour, so neutral: an accent line and the thruster glow.
    c.vline(8, 2, 6, P.TRIM)
    c.hline(5, 11, 9, P.TRIM_HI)
    for x in (3, 5, 7, 9, 11):
        c.px(x, 12, P.TRIM_HI)
    return c


# =================================================================================================================
# Materials and crafting parts
# =================================================================================================================

@texture("item/acid")
def acid(_):
    c = Canvas()
    c.rect(6, 1, 9, 2, P.rgb("#8C6A44"))  # cork
    c.pattern(3, 3, ["..####..", "..#..#..", ".#....#.", "#......#", "#gggggg#", "#gggggg#", "#gggggg#",
                     "#gggggg#", ".#gggg#.", "..####.."],
              {"#": P.PANEL_HI, "g": GREEN[1]})
    c.hline(4, 9, 7, GREEN[0])
    c.pixels(((5, 9), (8, 10)), GREEN[0])
    return c


@texture("item/chamelium")
def chamelium(_):
    c = Canvas()
    c.pattern(2, 4, ["...######...", ".##hhhhhh##.", "#hhhhmmhhhh#", "#hhmmmmmmhh#", "#hmmmmmmmml#",
                     ".#mmmmmmll#.", "..##llll##..", "....####...."],
              {"#": P.PANEL_DEEP, "h": WHITE, "m": P.PANEL_HI, "l": P.PANEL})
    return c


@texture("item/raw_circuit_board")
def raw_circuit_board(_):
    c = Canvas()
    c.raised(2, 3, 13, 12, P.rgb("#9DB08C"), P.rgb("#B8C9A8"), P.rgb("#728468"))
    for x, y in ((4, 5), (11, 5), (4, 10), (11, 10)):
        c.px(x, y, P.rgb("#728468"))
    return c


@texture("item/circuit_board")
def circuit_board(_):
    c = Canvas()
    c.raised(2, 3, 13, 12, P.PCB, P.PCB_HI, P.PCB_LO)
    for x, y in ((4, 5), (11, 5), (4, 10), (11, 10)):
        c.px(x, y, P.CONTACT_LO)
    return c


@texture("item/printed_circuit_board")
def printed_circuit_board(_):
    c = circuit_board(None)
    c.hline(4, 9, 5, P.CONTACT)
    c.vline(9, 5, 8, P.CONTACT)
    c.hline(5, 11, 8, P.CONTACT_LO)
    c.vline(5, 8, 10, P.CONTACT_LO)
    c.rect(10, 9, 11, 10, P.RECESS)
    c.px(9, 5, P.CONTACT_HI)
    return c


@texture("item/cutting_wire")
def cutting_wire(_):
    c = Canvas()
    for x, y in ((2, 3), (11, 3)):
        c.raised(x, y, x + 2, y + 2, WOOD[1], WOOD[0], WOOD[2])
    pts = [(4, 5), (5, 7), (5, 9), (6, 11), (8, 12), (10, 11), (11, 9), (11, 7), (12, 5)]
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = max(abs(x1 - x0), abs(y1 - y0))
        for k in range(n + 1):
            c.px(round(x0 + (x1 - x0) * k / n), round(y0 + (y1 - y0) * k / n), P.PANEL_LO)
    return c


@texture("item/diamond_chip")
def diamond_chip(_):
    c = Canvas()
    c.pattern(5, 4, ["..##..", ".#hd#.", "#hhdd#", ".#hd#.", "..#d..", "...#.."],
              {"#": P.rgb("#1F9EAE"), "h": P.rgb("#C8FFFB"), "d": P.rgb("#4FE0E8")})
    return c


@texture("item/interweb")
def interweb(_):
    c = Canvas()
    for k in range(2, 14):
        c.px(k, k, P.GLOW_MID)
        c.px(15 - k, k, P.GLOW_MID)
        c.px(k, 8, P.GLOW_LO)
        c.px(8, k, P.GLOW_LO)
    c.ring(4, 4, 11, 11, P.GLOW_MID)
    c.ring(6, 6, 9, 9, P.GLOW)
    c.px(8, 8, P.GLOW_HI)
    return c


def cartridge(c, colors):
    c.ring(2, 3, 13, 13, P.FRAME)
    c.raised(3, 4, 12, 12, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)
    for k, col in enumerate(colors):
        c.rect(4 + k * 2, 6, 5 + k * 2, 10, col)
    c.hline(6, 9, 2, P.FRAME)


@texture("item/ink_cartridge")
def ink_cartridge(_):
    c = Canvas()
    cartridge(c, (P.rgb("#30D5E8"), P.rgb("#E840B0"), P.rgb("#F5D23D"), P.rgb("#2A2D33")))
    return c


@texture("item/ink_cartridge_empty")
def ink_cartridge_empty(_):
    c = Canvas()
    cartridge(c, (P.PANEL_LO,) * 4)
    return c


def keys(c, rows, x0, y0, highlight=()):
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch == "#":
                x, y = x0 + i * 3, y0 + j * 3
                hot = (i, j) in highlight
                c.raised(x, y, x + 1, y + 1, P.GLOW_MID if hot else P.PANEL, P.GLOW if hot else P.PANEL_HI,
                         P.GLOW_LO if hot else P.PANEL_DEEP)


@texture("item/button_group")
def button_group(_):
    c = Canvas()
    keys(c, ["####", "####"], 2, 5)
    return c


@texture("item/arrow_keys")
def arrow_keys(_):
    c = Canvas()
    keys(c, [".#.", "###"], 4, 5, highlight={(1, 0)})
    return c


@texture("item/num_pad")
def num_pad(_):
    c = Canvas()
    keys(c, ["###", "###", "###", "##."], 4, 2)
    return c
