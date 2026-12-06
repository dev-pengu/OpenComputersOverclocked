"""Block textures. Overlays named *_on / *_activity / *_error are emissive light layers (transparent elsewhere);
*_trim layers are neutral masks the game tints with the tier colour."""

from .. import palette as P
from ..canvas import Canvas
from ..registry import texture

TRIM_ROW = 13  # Where the tier trim stripe runs on case and screen sides.


# --- shared surfaces ---------------------------------------------------------------------------------------------

@texture("block/generic_side")
def generic_side(_):
    c = Canvas()
    c.panel()
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.screw(x, y)
    return c


@texture("block/generic_top")
def generic_top(_):
    c = Canvas()
    c.panel()
    c.sunken(4, 4, 11, 11, P.PANEL_MID, P.PANEL_HI, P.PANEL_LO)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.screw(x, y)
    return c


def trim_groove(c, y=TRIM_ROW):
    """The groove the tinted trim stripe sits in, so the untinted texture still reads without the overlay."""
    c.hline(1, 14, y, P.PANEL_LO)


def trim_mask(y=TRIM_ROW):
    c = Canvas()
    c.hline(1, 14, y, P.TRIM)
    c.px(1, y, P.TRIM_HI)
    c.px(14, y, P.TRIM_LO)
    return c


# --- computer case -----------------------------------------------------------------------------------------------

@texture("block/case_side")
def case_side(_):
    c = Canvas()
    c.panel()
    # Side intake: recessed slots that glow faintly while the computer runs.
    for y in (3, 5, 7, 9):
        c.hline(4, 11, y, P.RECESS)
        c.hline(4, 11, y + 1, P.PANEL_HI)
    trim_groove(c)
    return c


@texture("block/case_side_on")
def case_side_on(_):
    c = Canvas()
    for y in (3, 5, 7, 9):
        c.hline(5, 10, y, P.GLOW_LO)
        c.px(7, y, P.GLOW_MID)
        c.px(8, y, P.GLOW_MID)
    return c


@texture("block/case_side_trim", "block/case_front_trim", "block/case_back_trim")
def case_trim(_):
    return trim_mask()


@texture("block/case_front")
def case_front(_):
    c = Canvas()
    c.panel()
    # Smoked-glass front plate.
    c.sunken(2, 2, 13, 11, P.FRAME, P.FRAME_LO, P.FRAME_HI)
    # Two drive bays.
    for y in (3, 6):
        c.raised(3, y, 12, y + 1, P.FRAME_HI, P.PANEL_DEEP, P.FRAME_LO)
        c.hline(5, 10, y + 1, P.VOID)
    # Power button with a light ring, status LED pits.
    c.pattern(3, 9, [".r.", "rbr", ".r."], {"r": P.FRAME_LO, "b": P.PANEL_LO})
    c.px(9, 10, P.RECESS)
    c.px(11, 10, P.RECESS)
    trim_groove(c)
    return c


@texture("block/case_front_on")
def case_front_on(_):
    c = Canvas()
    c.pattern(3, 9, [".g.", "g.g", ".g."], {"g": P.GLOW_MID})
    c.px(4, 10, P.GLOW_HI)
    c.px(9, 10, P.LED_GREEN)
    return c


@texture("block/case_front_activity")
def case_front_activity(_):
    c = Canvas()
    c.px(11, 10, P.LED_AMBER)
    return c


@texture("block/case_front_error")
def case_front_error(_):
    c = Canvas()
    c.pattern(3, 9, [".r.", "r.r", ".r."], {"r": P.LED_RED_LO})
    c.px(9, 10, P.LED_RED)
    return c


@texture("block/case_back")
def case_back(_):
    c = Canvas()
    c.panel()
    # PSU fan.
    c.grille(2, 2, 8, 8)
    # I/O shield: a dark plate with ports.
    c.sunken(10, 2, 13, 11, P.FRAME, P.FRAME_LO, P.PANEL_HI)
    for y in (3, 5, 7, 9):
        c.hline(11, 12, y, P.VOID)
    # Expansion slot covers.
    for x in (3, 5, 7):
        c.vline(x, 10, 11, P.PANEL_DEEP)
    trim_groove(c)
    return c


@texture("block/case_back_on")
def case_back_on(_):
    c = Canvas()
    for y in (3, 5, 7, 9):
        c.px(11, y, P.LED_GREEN_LO if y != 3 else P.LED_GREEN)
    for x, y in ((4, 4), (6, 4), (5, 5), (4, 6), (6, 6)):
        c.px(x, y, P.GLOW_LO)
    return c


@texture("block/case_top")
def case_top(_):
    c = Canvas()
    c.panel()
    c.grille(3, 3, 12, 12)
    return c


# --- disk drive --------------------------------------------------------------------------------------------------

@texture("block/disk_drive_side")
def disk_drive_side(_):
    return generic_side(None)


@texture("block/disk_drive_front")
def disk_drive_front(_):
    c = Canvas()
    c.panel()
    # The floppy is drawn sticking out of the slot at row 4-5.
    c.sunken(2, 2, 13, 8, P.FRAME, P.FRAME_LO, P.FRAME_HI)
    c.hline(3, 12, 4, P.VOID)
    c.hline(3, 12, 5, P.FRAME_LO)
    c.raised(10, 6, 12, 7, P.PANEL_LO, P.PANEL, P.FRAME_LO)  # eject button
    c.px(4, 7, P.RECESS)
    c.vent(4, 11, 11, 12)
    return c


@texture("block/disk_drive_front_activity")
def disk_drive_front_activity(_):
    c = Canvas()
    c.px(4, 7, P.LED_GREEN)
    c.hline(5, 10, 4, P.GLOW_LO)
    return c
