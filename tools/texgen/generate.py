#!/usr/bin/env python3
"""Generate the mod's textures from the recipes in texgen/recipes.

    python3 tools/texgen/generate.py                 # write into the mod's textures folder
    python3 tools/texgen/generate.py --out DIR       # write somewhere else (e.g. to compare)
    python3 tools/texgen/generate.py --preview FILE  # also render a preview sheet (before/after with --compare DIR)

PNGs under tools/texgen/overrides/<same relative path> replace the generated texture of the same name, for
textures that read better hand-drawn. Requires Pillow.
"""

import argparse
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

from PIL import Image  # noqa: E402

from texgen import preview, recipes  # noqa: E402,F401
from texgen.registry import ANIMATIONS, RECIPES  # noqa: E402

REPO = HERE.parent.parent
TEXTURES = REPO / "src/main/resources/assets/oc_overclocked/textures"
OVERRIDES = HERE / "overrides"


def render_all():
    out = {}
    for name, (fn, index) in sorted(RECIPES.items()):
        override = OVERRIDES / f"{name}.png"
        out[name] = Image.open(override).convert("RGBA") if override.exists() else fn(index).img
    return out


def write(textures, out_dir):
    for name, img in textures.items():
        path = out_dir / f"{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        img.save(path, optimize=True)
        meta = path.with_name(path.name + ".mcmeta")
        if name in ANIMATIONS:
            meta.write_text(json.dumps({"animation": ANIMATIONS[name]}, indent=2) + "\n")
        elif meta.exists():
            meta.unlink()


def old_textures(folder):
    old = {}
    for path in folder.rglob("*.png"):
        old[path.relative_to(folder).with_suffix("").as_posix()] = Image.open(path).convert("RGBA")
    return old


TIER_TINTS = [(0xAB, 0xAB, 0xAB), (0xFF, 0xFF, 0x66), (0x66, 0xFF, 0xFF), (0xC3, 0x54, 0xCD)]


# Blocks shown as 3D previews: (label, top, north (front), east (side), lights, tier tint for *_trim layers).
PREVIEW_BLOCKS = [
    ("case t1", "block/case_top", "block/case_front", "block/case_side",
     ("block/case_front_on", "block/case_side_on", "block/case_front_activity"), 0),
    ("case t2", "block/case_top", "block/case_front", "block/case_side", ("block/case_front_on",), 1),
    ("case t3", "block/case_top", "block/case_front", "block/case_side", ("block/case_side_on",), 2),
    ("case creative", "block/case_top", "block/case_front", "block/case_side", ("block/case_front_error",), 3),
    ("case back", "block/case_top", "block/case_back", "block/case_side", ("block/case_back_on",), 2),
    ("screen t1", "block/screen/b", "block/screen/f2", "block/screen/b2", (), 0),
    ("screen t2", "block/screen/b", "block/screen/f2", "block/screen/b2", (), 1),
    ("screen t3", "block/screen/b", "block/screen/f2", "block/screen/b2", (), 2),
    ("disk drive", "block/generic_top", "block/disk_drive_front", "block/disk_drive_side",
     ("block/disk_drive_front_activity",), None),
    ("raid", "block/generic_top", "block/raid_front", "block/raid_side", ("block/raid_front_activity",), None),
    ("rack", "block/generic_top", "block/server_front", "block/rack_side", ("block/server_front_on",), None),
    ("microcontroller", "block/microcontroller_top", "block/microcontroller_front", "block/microcontroller_side",
     ("block/microcontroller_front_on",), None),
    ("adapter", "block/adapter_top", "block/adapter_side", "block/adapter_side", ("block/adapter_on",), None),
    ("capacitor", "block/capacitor_top", "block/capacitor_side", "block/capacitor_side", (), None),
    ("carpeted cap.", "block/carpeted_capacitor_top", "block/capacitor_side", "block/capacitor_side", (), None),
    ("charger", "block/generic_top", "block/charger_front", "block/charger_side",
     ("block/charger_front_on", "block/charger_side_on"), None),
    ("disassembler", "block/disassembler_top", "block/disassembler_side", "block/disassembler_side",
     ("block/disassembler_side_on", "block/disassembler_top_on"), None),
    ("geolyzer", "block/geolyzer_top", "block/geolyzer_side", "block/geolyzer_side", ("block/geolyzer_top_on",),
     None),
    ("hologram t2", "block/hologram_top_1", "block/hologram_side", "block/hologram_side", (), None),
    ("motion sensor", "block/motion_sensor_top", "block/motion_sensor_side", "block/motion_sensor_side", (), None),
    ("power conv.", "block/generic_top", "block/power_acceptor_side", "block/power_acceptor_side", (), None),
    ("distributor", "block/power_distributor_top", "block/power_distributor_side",
     "block/power_distributor_side", ("block/power_distributor_side_on", "block/power_distributor_top_on"), None),
    ("redstone i/o", "block/redstone_io_top", "block/redstone_io_north", "block/redstone_io_east", (), None),
    ("relay", "block/relay_top", "block/relay_side", "block/relay_side", ("block/relay_side_on",), None),
    ("transposer", "block/transposer_top", "block/transposer_side", "block/transposer_side", (), None),
    ("waypoint", "block/waypoint_top", "block/waypoint_front", "block/waypoint_side", (), None),
    ("creative gen.", "block/creative_rf_generator", "block/creative_rf_generator",
     "block/creative_rf_generator", (), None),
    ("chamelium", "block/chamelium_block", "block/chamelium_block", "block/chamelium_block", (), None),
]


def preview_sheet(new, path, compare):
    old = old_textures(compare)

    def block(textures, top, north, east, overlays, tint, trim):
        ov = lambda n: [o for o in overlays if o.startswith(n + "_") or o == n]  # noqa: E731

        def f(n):
            if tint is None:
                return preview.face(textures, n, ov(n))
            if trim:
                return preview.face(textures, n, ov(n), f"{n}_trim", TIER_TINTS[tint])
            return preview.face(textures, n, ov(n), base_tint=TIER_TINTS[tint])

        return preview.iso(f(top), f(north), f(east), size=64)

    sections = [("Blocks - new", [(label, block(new, *spec, True)) for label, *spec in PREVIEW_BLOCKS]),
                ("Blocks - old", [(label, block(old, *spec, False)) for label, *spec in PREVIEW_BLOCKS
                                  if all(n in old for n in spec[:3])])]
    for folder in ("block", "item"):
        names = [n for n in sorted(new) if n.split("/")[0] == folder and not n.endswith("_trim")
                 and not n.startswith("block/screen/")]
        sections.append((f"{folder} textures", [(n.split("/")[-1], preview.upscale(new[n], 4)) for n in names]))
    screens = [n for n in sorted(new) if n.startswith("block/screen/") and not n.endswith("_trim")]
    sections.append(("screen tiles", [(n.split("/")[-1], preview.upscale(new[n], 4)) for n in screens]))
    preview.sheet([s for s in sections if s[1]], path)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--out", type=Path, default=None, help="output textures folder (default: the mod's)")
    parser.add_argument("--preview", type=Path, default=None, help="render a preview sheet to this PNG")
    parser.add_argument("--compare", type=Path, default=TEXTURES,
                        help="textures folder the preview compares against (default: the mod's)")
    parser.add_argument("--dry-run", action="store_true", help="render without writing textures")
    args = parser.parse_args()

    new = render_all()
    if not args.dry_run:
        write(new, args.out or TEXTURES)
        print(f"wrote {len(new)} textures to {args.out or TEXTURES}")
    if args.preview:
        preview_sheet(new, args.preview, args.compare)
        print(f"preview: {args.preview}")


if __name__ == "__main__":
    main()
