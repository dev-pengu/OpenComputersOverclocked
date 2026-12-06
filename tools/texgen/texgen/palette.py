"""The shared palette. Every texture draws from these names, so retuning a colour here re-skins the whole set.

Light comes from the top-left: highlights on top/left edges, shadows on bottom/right edges.
"""


def rgb(hex_str, a=255):
    h = hex_str.lstrip("#")
    return int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a


CLEAR = (0, 0, 0, 0)

# Light casing panels (the dominant surface of blocks).
PANEL_HI = rgb("#EEF1F4")
PANEL = rgb("#D5DAE0")
PANEL_MID = rgb("#C2C8D0")
PANEL_LO = rgb("#A7AFB9")
PANEL_DEEP = rgb("#8A939F")

# Graphite frames, bezels and recesses.
FRAME_HI = rgb("#525A65")
FRAME = rgb("#3B424C")
FRAME_LO = rgb("#2B3139")
RECESS = rgb("#1C2026")
VOID = rgb("#111418")

# Signature accent (cyan glow): trims, active lights, screens.
GLOW_HI = rgb("#C8FDFF")
GLOW = rgb("#5FF0FF")
GLOW_MID = rgb("#25BFDD")
GLOW_LO = rgb("#147C9C")

# Status LEDs.
LED_GREEN = rgb("#6BFF8A")
LED_GREEN_LO = rgb("#2FAF52")
LED_RED = rgb("#FF5A5A")
LED_RED_LO = rgb("#B02A35")
LED_AMBER = rgb("#FFC24A")
LED_BLUE = rgb("#6AB8FF")

# Circuit boards.
PCB_HI = rgb("#3F5A50")
PCB = rgb("#2C423B")
PCB_LO = rgb("#1E2E29")
CONTACT_HI = rgb("#FFE79A")
CONTACT = rgb("#E2B84C")
CONTACT_LO = rgb("#A47F2A")

# Tier accents: these match the in-game tier colours (iron, gold, diamond, creative).
TIERS = [
    (rgb("#D9DEE3"), rgb("#A9B1BA"), rgb("#7D8691")),
    (rgb("#FFE58A"), rgb("#F2C14E"), rgb("#B98A26")),
    (rgb("#A8FBFF"), rgb("#4FE0E8"), rgb("#2A9DB0")),
    (rgb("#F2A8F7"), rgb("#C354CD"), rgb("#86308F")),
]

# Neutral ramp written to tint masks; the game multiplies it by the tier colour.
TRIM_HI = rgb("#FFFFFF")
TRIM = rgb("#E2E2E2")
TRIM_LO = rgb("#B4B4B4")

# Vanilla dye colours (floppy shells and the like): (highlight, base, shadow).
DYES = {
    "white": ("#FFFFFF", "#E4E8EC", "#B8BEC6"),
    "orange": ("#FFB25E", "#F2852A", "#B35A14"),
    "magenta": ("#F28DE6", "#C74EBD", "#8C2F86"),
    "light_blue": ("#9EE0FF", "#5CB8E6", "#3383AD"),
    "yellow": ("#FFF08A", "#F5D23D", "#B8961C"),
    "lime": ("#B9F56B", "#80C71F", "#558A12"),
    "pink": ("#FFC4DA", "#F38BAA", "#B85C7B"),
    "gray": ("#7A828C", "#575E67", "#3B4047"),
    "light_gray": ("#C7CCD2", "#9DA3AA", "#6E747B"),
    "cyan": ("#5FD6D6", "#169C9C", "#0E6A6A"),
    "purple": ("#B583E8", "#8932B8", "#5E2185"),
    "blue": ("#6C82E8", "#3C44AA", "#272D78"),
    "brown": ("#B07E55", "#835432", "#5A3720"),
    "green": ("#8BB04A", "#5E7C16", "#3E520E"),
    "red": ("#E8605A", "#B02E26", "#781E19"),
    "black": ("#3A3D45", "#1D1D21", "#0E0E11"),
}


def dye(name):
    return tuple(rgb(c) for c in DYES[name])
