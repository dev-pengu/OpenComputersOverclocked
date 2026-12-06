"""Preview sheets: before/after icon grids and isometric block renders with emissive and trim layers applied."""

from PIL import Image, ImageDraw

SCALE = 6
BG = (46, 50, 58, 255)
TEXT = (225, 228, 232, 255)


def _load(textures, name):
    img = textures.get(name)
    if img is None:
        return None
    img = img.convert("RGBA")
    return img.crop((0, 0, img.width, img.width))  # first animation frame


def _tint(img, color):
    r, g, b = color
    px = img.load()
    out = img.copy()
    opx = out.load()
    for y in range(img.height):
        for x in range(img.width):
            pr, pg, pb, pa = px[x, y]
            opx[x, y] = (pr * r // 255, pg * g // 255, pb * b // 255, pa)
    return out


def tint_whole(img, color):
    return _tint(img, color)


def face(textures, base, overlays=(), trim=None, tint=None, base_tint=None):
    """Composite one block face: base, then the tier-tinted trim, then emissive overlays."""
    img = _load(textures, base)
    if img is None:
        return Image.new("RGBA", (16, 16), (255, 0, 255, 255))
    if base_tint:
        img = _tint(img, base_tint)
    if trim and textures.get(trim) is not None and tint:
        img.alpha_composite(_tint(_load(textures, trim), tint))
    for name in overlays:
        ov = _load(textures, name)
        if ov is not None:
            img.alpha_composite(ov)
    return img


def iso(top, left, right, size=96):
    """Render a cube from three 16x16 faces (north face on the left, east face on the right)."""
    w = size * 0.866
    h = size * 0.5
    W, H = int(2 * w) + 2, int(2 * h + size) + 2
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    cx = W / 2
    T, R, B, L = (cx, 0), (cx + w, h), (cx, 2 * h), (cx - w, h)
    faces = [
        (top, T, (R[0] - T[0], R[1] - T[1]), (L[0] - T[0], L[1] - T[1]), 1.0),
        (left, L, (B[0] - L[0], B[1] - L[1]), (0, size), 0.82),
        (right, B, (R[0] - B[0], R[1] - B[1]), (0, size), 0.64),
    ]
    opx = out.load()
    for tex, origin, du, dv, shade in faces:
        tpx = tex.load()
        det = du[0] * dv[1] - du[1] * dv[0]
        for y in range(H):
            for x in range(W):
                px_, py_ = x + 0.5 - origin[0], y + 0.5 - origin[1]
                u = (px_ * dv[1] - py_ * dv[0]) / det
                v = (du[0] * py_ - du[1] * px_) / det
                if 0 <= u < 1 and 0 <= v < 1:
                    r, g, b, a = tpx[min(15, int(u * 16)), min(15, int(v * 16))]
                    if a:
                        opx[x, y] = (int(r * shade), int(g * shade), int(b * shade), 255)
    return out


def sheet(sections, out_path):
    """sections: list of (title, [(label, image)]) rendered as labelled rows."""
    pad, label_h, title_h, cols = 8, 12, 20, 14
    rows = []
    for title, items in sections:
        cell_w = max(img.width for _, img in items) + pad
        cell_h = max(img.height for _, img in items) + label_h + pad
        n_rows = (len(items) + cols - 1) // cols
        rows.append((title, items, cell_w, cell_h, n_rows))
    width = max(min(len(items), cols) * cw for _, items, cw, _, _ in rows) + pad * 2
    height = sum(title_h + ch * nr for _, _, _, ch, nr in rows) + pad * 2
    out = Image.new("RGBA", (width, height), BG)
    d = ImageDraw.Draw(out)
    y = pad
    for title, items, cw, ch, _ in rows:
        d.text((pad, y + 4), title, fill=TEXT)
        y += title_h
        for i, (label, img) in enumerate(items):
            x = pad + (i % cols) * cw
            yy = y + (i // cols) * ch
            out.alpha_composite(img, (x, yy))
            d.text((x, yy + img.height + 1), label[:18], fill=TEXT)
        y += ch * ((len(items) + cols - 1) // cols)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out.save(out_path)


def upscale(img, scale=SCALE):
    img = img.crop((0, 0, img.width, min(img.height, img.width)))  # first animation frame
    return img.resize((img.width * scale, img.height * scale), Image.NEAREST)
