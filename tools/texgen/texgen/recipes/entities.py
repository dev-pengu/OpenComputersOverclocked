"""Entity and model textures with fixed UV layouts: the robot, the drone (also the hover boots' armour model) and
the robot upgrades' boxes."""

from .. import palette as P
from ..canvas import Canvas
from ..registry import texture


def box_uv(c, u, v, w, h, d, top, bottom, sides):
    """Fill a box-unwrapped cube's regions (Minecraft's texOffs layout): top/bottom w x d, then the sides h tall."""
    c.rect(u + d, v, u + d + w - 1, v + d - 1, top)
    c.rect(u + d + w, v, u + d + 2 * w - 1, v + d - 1, bottom)
    c.rect(u, v + d, u + 2 * (w + d) - 1, v + d + h - 1, sides)


def box_faces(u, v, w, h, d):
    """The texture rectangles (x0, y0, x1, y1, inclusive) of a box-unwrapped cube's faces. 'front' is the -z face."""
    return {
        "top": (u + d, v, u + d + w - 1, v + d - 1),
        "bottom": (u + d + w, v, u + d + 2 * w - 1, v + d - 1),
        "right": (u, v + d, u + d - 1, v + d + h - 1),
        "front": (u + d, v + d, u + d + w - 1, v + d + h - 1),
        "left": (u + d + w, v + d, u + 2 * d + w - 1, v + d + h - 1),
        "back": (u + 2 * d + w, v + d, u + 2 * d + 2 * w - 1, v + d + h - 1),
    }


def panel_face(c, box, seam=True):
    x0, y0, x1, y1 = box
    c.rect(x0, y0, x1, y1, P.PANEL)
    c.hline(x0, x1, y0, P.PANEL_HI)
    c.vline(x0, y0, y1, P.PANEL_HI)
    c.hline(x0, x1, y1, P.PANEL_LO)
    c.vline(x1, y0, y1, P.PANEL_LO)
    if seam and x1 - x0 > 4 and y1 - y0 > 4:
        c.outline(x0, y0, x1, y1, P.PANEL_DEEP)


# --- robot: 64x64, see RobotRenderer.createModel ------------------------------------------------------------------

@texture("block/robot")
def robot(_):
    c = Canvas(64, 64)
    # Body 10x7x10 at (0, 0).
    body = box_faces(0, 0, 10, 7, 10)
    for face in ("top", "right", "left", "front", "back"):
        panel_face(c, body[face])
    c.rect(*body["bottom"], P.FRAME)
    x0, y0, x1, y1 = body["top"]
    c.ring(x0 + 3, y0 + 3, x1 - 3, y1 - 3, P.PANEL_LO)  # service hatch
    for face in ("right", "left"):
        x0, y0, x1, y1 = body[face]
        for y in (y0 + 2, y0 + 4):
            c.hline(x0 + 2, x1 - 2, y, P.FRAME_LO)  # vents
        c.hline(x0 + 1, x1 - 1, y1 - 1, P.GLOW_LO)  # accent stripe
    x0, y0, x1, y1 = body["front"]
    c.sunken(x0 + 2, y0 + 1, x1 - 2, y0 + 4, P.FRAME, P.FRAME_LO, P.PANEL_HI)  # chest panel
    c.hline(x0 + 3, x1 - 3, y0 + 2, P.FRAME_LO)  # status strip (lit by the chest layer)
    c.px(x1 - 1, y0 + 1, P.RECESS)
    c.hline(x0 + 2, x1 - 2, y1 - 1, P.PANEL_LO)
    x0, y0, x1, y1 = body["back"]
    for y in (y0 + 1, y0 + 4):  # mounting rails for the upgrades
        c.hline(x0 + 1, x1 - 1, y, P.PANEL_DEEP)
    # Head 8x3x4 at (0, 18): a visor with two lenses.
    head = box_faces(0, 18, 8, 3, 4)
    for face in ("top", "right", "left", "back"):
        panel_face(c, head[face], seam=False)
    c.rect(*head["bottom"], P.FRAME)
    x0, y0, x1, y1 = head["front"]
    c.rect(x0, y0, x1, y1, P.FRAME)
    for lx in (x0 + 1, x0 + 5):
        c.rect(lx, y0, lx + 1, y1, P.VOID)
        c.px(lx, y0, P.FRAME_HI)
    c.hline(x0, x1, y0, P.FRAME_HI)
    # Neck 2x2x2 at (28, 18).
    for box in box_faces(28, 18, 2, 2, 2).values():
        c.rect(*box, P.FRAME)
    # Hover pods 3x2x10 at (0, 26).
    pod = box_faces(0, 26, 3, 2, 10)
    for face in ("top", "right", "left"):
        panel_face(c, pod[face], seam=False)
    c.rect(*pod["bottom"], P.FRAME)
    c.rect(*pod["front"], P.FRAME_LO)
    c.rect(*pod["back"], P.FRAME)
    for face in ("right", "left"):
        x0, y0, x1, y1 = pod[face]
        c.hline(x0 + 1, x1 - 1, y1, P.FRAME_HI)
    # Thrusters 2x1x8 at (40, 8): dark nozzles.
    for name, box in box_faces(40, 8, 2, 1, 8).items():
        c.rect(*box, P.FRAME_LO)
    x0, y0, x1, y1 = box_faces(40, 8, 2, 1, 8)["bottom"]
    for y in range(y0, y1 + 1, 2):
        c.hline(x0, x1, y, P.RECESS)
    # Light layers, tinted with the robot's light colour.
    eyes = box_faces(40, 0, 8, 3, 4)["front"]
    for lx in (eyes[0] + 1, eyes[0] + 5):
        c.rect(lx, eyes[1], lx + 1, eyes[3], (190, 190, 190, 255))
        c.rect(lx, eyes[1] + 1, lx + 1, eyes[1] + 1, (255, 255, 255, 255))
    thrust = box_faces(40, 18, 2, 1, 8)
    x0, y0, x1, y1 = thrust["bottom"]
    for y in range(y0, y1 + 1):
        c.hline(x0, x1, y, (255, 255, 255, 255) if y % 2 else (200, 200, 200, 255))
    for face in ("right", "left", "front", "back"):
        c.rect(*thrust[face], (150, 150, 150, 255))
    x0, y0, x1, y1 = box_faces(0, 46, 10, 7, 10)["front"]
    c.hline(x0 + 3, x1 - 3, y0 + 2, (255, 255, 255, 255))
    c.px(x1 - 1, y0 + 1, (255, 255, 255, 255))
    return c


# --- drone: 64x32, see DroneRenderer.createModel -----------------------------------------------------------------

@texture("entity/drone")
def drone(_):
    c = Canvas(64, 32)
    # Body plate 6x1x6 at (0, 1): a light hull with a sensor ring.
    box_uv(c, 0, 1, 6, 1, 6, P.PANEL, P.FRAME, P.PANEL_LO)
    c.outline(6, 1, 11, 6, P.PANEL_DEEP)
    c.hline(6, 10, 1, P.PANEL_HI)
    c.ring(7, 2, 10, 5, P.FRAME)
    c.rect(8, 3, 9, 4, P.GLOW_LO)
    c.ring(13, 2, 16, 5, P.FRAME_HI)
    # Lower hull 4x1x4 at (0, 17) and the sensor core 2x1x2 at (0, 23).
    box_uv(c, 0, 17, 4, 1, 4, P.PANEL_LO, P.FRAME, P.FRAME_HI)
    box_uv(c, 0, 23, 2, 1, 2, P.FRAME, P.GLOW_LO, P.FRAME_LO)
    c.px(4, 23, P.GLOW_MID)
    # Rotor flaps 6x1x6 at (0, 9): a light rim around a dark rotor well.
    box_uv(c, 0, 9, 6, 1, 6, P.PANEL, P.FRAME, P.PANEL_LO)
    c.outline(6, 9, 11, 14, P.PANEL_LO)
    c.hline(6, 10, 9, P.PANEL_HI)
    c.rect(7, 10, 10, 13, P.FRAME_LO)
    c.pixels(((7, 10), (10, 13)), P.FRAME)
    c.pixels(((8, 11), (9, 12)), P.PANEL_DEEP)  # rotor blades
    c.rect(13, 10, 16, 13, P.FRAME_LO)
    # Rotor pins 1x3x1 at (0, 27).
    box_uv(c, 0, 27, 1, 3, 1, P.PANEL_DEEP, P.PANEL_DEEP, P.FRAME_HI)
    # Light layer 6x1x6 at (24, 0): a ring over each rotor well, tinted with the light colour.
    c.ring(31, 1, 34, 4, P.TRIM_HI)
    c.ring(37, 1, 40, 4, P.TRIM_HI)
    return c


# --- robot upgrades: 32x32, front (0,0), active front (16,0), sides (0,16), top and bottom (16,16) -------------

def module_face(c, x0, y0):
    c.outline(x0, y0, x0 + 15, y0 + 15, P.FRAME)
    c.raised(x0 + 1, y0 + 1, x0 + 14, y0 + 14, P.PANEL, P.PANEL_HI, P.PANEL_DEEP)


@texture("model/upgrade_crafting")
def upgrade_crafting(_):
    c = Canvas(32, 32)
    for x0, y0 in ((0, 0), (16, 0), (0, 16), (16, 16)):
        module_face(c, x0, y0)
    # A 3x3 crafting grid on the front and top.
    for x0, y0 in ((0, 0), (16, 0), (16, 16)):
        c.sunken(x0 + 3, y0 + 3, x0 + 12, y0 + 12, P.FRAME, P.FRAME_LO, P.PANEL_HI)
        for i in range(3):
            for j in range(3):
                c.rect(x0 + 4 + i * 3, y0 + 4 + j * 3, x0 + 5 + i * 3, y0 + 5 + j * 3, P.FRAME_HI)
    c.vent(3, 21, 12, 26)
    return c


@texture("model/upgrade_generator")
def upgrade_generator(_):
    c = Canvas(32, 32)
    for x0, y0 in ((0, 0), (16, 0), (0, 16), (16, 16)):
        module_face(c, x0, y0)
    # Combustion window: dark when idle, glowing while burning.
    for x0, lit in ((0, False), (16, True)):
        c.sunken(x0 + 3, 3, x0 + 12, 12, P.FRAME, P.FRAME_LO, P.PANEL_HI)
        for x in range(x0 + 4, x0 + 12, 2):
            c.vline(x, 4, 11, P.FRAME_HI)
        if lit:
            for x in range(x0 + 5, x0 + 12, 2):
                c.vline(x, 4, 11, P.LED_AMBER)
                c.vline(x, 8, 11, (255, 236, 170, 255))
    c.vent(3, 19, 12, 28)
    c.grille(19, 19, 28, 28)
    return c


@texture("model/upgrade_inventory")
def upgrade_inventory(_):
    c = Canvas(32, 32)
    for x0, y0 in ((0, 0), (16, 0), (0, 16), (16, 16)):
        module_face(c, x0, y0)
    # A storage drawer: a seam, a handle and a fill indicator.
    for x0 in (0, 16):
        c.hline(x0 + 2, x0 + 13, 6, P.PANEL_DEEP)
        c.raised(x0 + 6, 8, x0 + 9, 9, P.FRAME_HI, P.PANEL_LO, P.FRAME_LO)
        c.hline(x0 + 4, x0 + 11, 12, P.FRAME)
        c.hline(x0 + 4, x0 + 7, 12, P.GLOW_MID)
    c.hline(2, 13, 22, P.PANEL_DEEP)
    c.outline(19, 19, 28, 28, P.PANEL_LO)
    return c
