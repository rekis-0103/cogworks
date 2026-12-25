"""
Procedural generator for Cogworks original 16x16 pixel-art textures,
3D Minecraft JSON block models, and Minecraft 26.4 item_model definitions.
Uses only Python standard library (zero external dependencies).
"""

import json
import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PACK_DIR = os.path.join(ROOT, "cogworks-resourcepack", "src", "main", "pack")
ASSETS_DIR = os.path.join(PACK_DIR, "assets", "cogworks")


def write_png(path: str, width: int, height: int, pixels):
    """Write RGBA pixel matrix [y][x] = (r, g, b, a) to a PNG file using stdlib only."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = bytearray()
    for y in range(height):
        raw.append(0)  # filter type 0
        for x in range(width):
            r, g, b, a = pixels[y][x]
            raw.extend((r & 255, g & 255, b & 255, a & 255))

    def chunk(tag: bytes, data: bytes) -> bytes:
        crc = zlib.crc32(tag + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    compressed = zlib.compress(bytes(raw), level=9)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", compressed) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)


def write_json(path: str, data: dict):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def noise_hash(x: int, y: int, seed: int) -> int:
    n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return (n ^ (n >> 16)) & 0xFF


def clamp(v: int) -> int:
    return max(0, min(255, v))


def make_texture(fn, w=16, h=16):
    return [[fn(x, y) for x in range(w)] for y in range(h)]


def generate_textures():
    tex_block = os.path.join(ASSETS_DIR, "textures", "block")
    tex_item = os.path.join(ASSETS_DIR, "textures", "item")

    # 1. Andesite Alloy metal (speckled industrial steel-stone with rivets)
    def andesite_metal(x, y):
        border = x == 0 or y == 0 or x == 15 or y == 15
        rivet = (x in (2, 13)) and (y in (2, 13))
        n = (noise_hash(x, y, 1) % 24) - 12
        if rivet:
            return (175, 180, 184, 255)
        if border:
            return (clamp(78 + n // 2), clamp(82 + n // 2), clamp(86 + n // 2), 255)
        return (clamp(124 + n), clamp(128 + n), clamp(132 + n), 255)

    write_png(os.path.join(tex_block, "andesite_metal.png"), 16, 16, make_texture(andesite_metal))

    # 2. Oak timber (warm wood plank grain)
    def oak_timber(x, y):
        seam = y in (0, 8) or (y < 8 and x == 0) or (y >= 8 and x == 8)
        grain = (noise_hash(x // 2, y, 2) % 18) - 9
        if seam:
            return (110, 78, 44, 255)
        return (clamp(168 + grain), clamp(128 + grain), clamp(76 + grain), 255)

    write_png(os.path.join(tex_block, "oak_timber.png"), 16, 16, make_texture(oak_timber))

    # 3. Dark timber (walnut/spruce wood grain for large wheels/cogs)
    def dark_timber(x, y):
        seam = y in (0, 8) or (y < 8 and x == 0) or (y >= 8 and x == 8)
        grain = (noise_hash(x // 2, y, 3) % 16) - 8
        if seam:
            return (64, 42, 24, 255)
        return (clamp(112 + grain), clamp(76 + grain), clamp(44 + grain), 255)

    write_png(os.path.join(tex_block, "dark_timber.png"), 16, 16, make_texture(dark_timber))

    # 4. Brass plate (warm steampunk gold-brass with corner rivets)
    def brass_plate(x, y):
        border = x == 0 or y == 0 or x == 15 or y == 15
        rivet = (x in (2, 13)) and (y in (2, 13))
        sheen = ((x + y) % 8 == 0)
        n = (noise_hash(x, y, 4) % 16) - 8
        if rivet:
            return (245, 215, 118, 255)
        if border:
            return (148, 108, 34, 255)
        boost = 18 if sheen else 0
        return (clamp(212 + n + boost), clamp(168 + n + boost), clamp(64 + n), 255)

    write_png(os.path.join(tex_block, "brass_plate.png"), 16, 16, make_texture(brass_plate))

    # 5. Andesite Casing (wood interior with bolted dark andesite metal border)
    def andesite_casing(x, y):
        if x < 2 or x > 13 or y < 2 or y > 13:
            return andesite_metal(x, y)
        if (x in (2, 13)) and (y in (2, 13)):
            return (212, 168, 64, 255)  # brass corner bolts
        return oak_timber(x, y)

    write_png(os.path.join(tex_block, "andesite_casing.png"), 16, 16, make_texture(andesite_casing))

    # 6. Redstone indicator OFF & ON (for Clutch & Gearshift)
    def redstone_off(x, y):
        if x < 2 or x > 13 or y < 2 or y > 13:
            return andesite_metal(x, y)
        n = (noise_hash(x, y, 6) % 16) - 8
        return (clamp(110 + n), clamp(28 + n // 2), clamp(28 + n // 2), 255)

    def redstone_on(x, y):
        if x < 2 or x > 13 or y < 2 or y > 13:
            return brass_plate(x, y)
        n = (noise_hash(x, y, 7) % 20) - 10
        return (clamp(245 + n), clamp(48 + n), clamp(38 + n), 255)

    write_png(os.path.join(tex_block, "redstone_off.png"), 16, 16, make_texture(redstone_off))
    write_png(os.path.join(tex_block, "redstone_on.png"), 16, 16, make_texture(redstone_on))

    # 7. Creative Motor casing (royal purple + brass trim + bright magenta core)
    def creative_casing(x, y):
        if x < 2 or x > 13 or y < 2 or y > 13:
            return brass_plate(x, y)
        if 5 <= x <= 10 and 5 <= y <= 10:
            n = (noise_hash(x, y, 8) % 24) - 12
            return (clamp(216 + n), clamp(82 + n), clamp(238 + n), 255)
        n = (noise_hash(x, y, 9) % 16) - 8
        return (clamp(88 + n), clamp(42 + n), clamp(128 + n), 255)

    write_png(os.path.join(tex_block, "creative_casing.png"), 16, 16, make_texture(creative_casing))

    # 8. Millstone carved stone
    def millstone_stone(x, y):
        groove = (x % 4 == 0) or (y % 4 == 0)
        n = (noise_hash(x, y, 10) % 20) - 10
        base = 104 if groove else 142
        return (clamp(base + n), clamp(base + n), clamp(base - 2 + n), 255)

    write_png(os.path.join(tex_block, "millstone_stone.png"), 16, 16, make_texture(millstone_stone))

    # --- 2D Item Icons ---

    # 9. Andesite Alloy ingot icon
    def item_alloy(x, y):
        if 3 <= x <= 12 and 5 <= y <= 11:
            if (x == 3 and y == 5) or (x == 12 and y == 5) or (x == 3 and y == 11) or (x == 12 and y == 11):
                return (0, 0, 0, 0)
            edge = x in (3, 12) or y in (5, 11)
            n = (noise_hash(x, y, 11) % 22) - 11
            if edge:
                return (68, 72, 76, 255)
            hi = 28 if y in (6, 7) else 0
            return (clamp(132 + n + hi), clamp(138 + n + hi), clamp(142 + n + hi), 255)
        return (0, 0, 0, 0)

    write_png(os.path.join(tex_item, "andesite_alloy.png"), 16, 16, make_texture(item_alloy))

    # 10. Brass Wrench icon (diagonal wrench with brass head & wooden handle)
    def item_wrench(x, y):
        # Diagonal handle from bottom-left (2,13) to (9,6)
        if 2 <= x <= 9 and abs((15 - x) - y) <= 1 and y >= 6:
            return (156, 108, 56, 255) if (x + y) % 2 == 0 else (126, 82, 40, 255)
        # Brass wrench head top-right around (11,4)
        dx, dy = x - 11, y - 4
        dist = math.hypot(dx, dy)
        if 1.4 <= dist <= 3.6:
            # Notch opening facing top-right
            if dx > 0.5 and dy < -0.5:
                return (0, 0, 0, 0)
            return (230, 186, 68, 255) if dist < 2.7 else (164, 120, 32, 255)
        return (0, 0, 0, 0)

    write_png(os.path.join(tex_item, "wrench.png"), 16, 16, make_texture(item_wrench))

    # 11. Engineer's Goggles icon (brass frames + cyan lenses + leather strap)
    def item_goggles(x, y):
        # Strap
        if y in (6, 7) and (1 <= x <= 2 or 13 <= x <= 14 or 7 <= x <= 8):
            return (112, 68, 36, 255)
        # Left lens centered at (4.5, 7.5), right lens at (11.5, 7.5)
        for cx in (4.5, 11.5):
            d = math.hypot(x - cx, y - 7.5)
            if d <= 1.8:
                # Cyan glass lens with white specular pixel
                if x in (4, 11) and y == 6:
                    return (220, 252, 255, 255)
                return (74, 198, 224, 255)
            if d <= 2.8:
                return (222, 176, 62, 255)
        return (0, 0, 0, 0)

    write_png(os.path.join(tex_item, "engineers_goggles.png"), 16, 16, make_texture(item_goggles))


def cube(frm, to, tex_key, rot=None):
    elem = {
        "from": frm,
        "to": to,
        "faces": {
            face: {"texture": f"#{tex_key}"}
            for face in ("north", "south", "east", "west", "up", "down")
        },
    }
    if rot is not None:
        elem["rotation"] = rot
    return elem


def std_block_display():
    return {
        "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
        "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
        "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
    }


def generate_models():
    m_block = os.path.join(ASSETS_DIR, "models", "block")
    m_item = os.path.join(ASSETS_DIR, "models", "item")

    # 1. SHAFT (centered along Y axis: 4x16x4 with brass collars)
    write_json(os.path.join(m_block, "shaft.json"), {
        "textures": {
            "metal": "cogworks:block/andesite_metal",
            "brass": "cogworks:block/brass_plate",
        },
        "display": std_block_display(),
        "elements": [
            cube([6, 0, 6], [10, 16, 10], "metal"),
            cube([5.5, 1.5, 5.5], [10.5, 3, 10.5], "brass"),
            cube([5.5, 13, 5.5], [10.5, 14.5, 10.5], "brass"),
        ],
    })

    # 2. COGWHEEL (central shaft + octagonal wooden disc + 8 teeth around Y axis)
    cog_elems = [
        cube([6, 0, 6], [10, 16, 10], "metal"),
        cube([3, 6, 3], [13, 10, 13], "wood"),
        cube([3, 6, 3], [13, 10, 13], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
        # 4 cardinal teeth + 4 rotated 45 deg
        cube([6.5, 6.2, 0.5], [9.5, 9.8, 15.5], "wood"),
        cube([0.5, 6.2, 6.5], [15.5, 9.8, 9.5], "wood"),
        cube([6.5, 6.2, 0.5], [9.5, 9.8, 15.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
        cube([0.5, 6.2, 6.5], [15.5, 9.8, 9.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
        # Brass hub ring
        cube([5, 5.5, 5], [11, 10.5, 11], "brass"),
    ]
    write_json(os.path.join(m_block, "cogwheel.json"), {
        "textures": {
            "metal": "cogworks:block/andesite_metal",
            "wood": "cogworks:block/oak_timber",
            "brass": "cogworks:block/brass_plate",
        },
        "display": std_block_display(),
        "elements": cog_elems,
    })

    # 3. LARGE COGWHEEL (wider dark timber rim + brass hub + 12 teeth)
    large_cog_elems = [
        cube([6, 0, 6], [10, 16, 10], "metal"),
        cube([4.5, 5.2, 4.5], [11.5, 10.8, 11.5], "brass"),
        # Spokes + outer wheel body
        cube([1.5, 6, 1.5], [14.5, 10, 14.5], "wood"),
        cube([1.5, 6, 1.5], [14.5, 10, 14.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
        # Teeth extending out to edges (renderer also scales Large Cogwheel to 1.35x in XZ!)
        cube([6.5, 6.3, -1.5], [9.5, 9.7, 17.5], "wood"),
        cube([-1.5, 6.3, 6.5], [17.5, 9.7, 9.5], "wood"),
        cube([6.5, 6.3, -1.5], [9.5, 9.7, 17.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
        cube([-1.5, 6.3, 6.5], [17.5, 9.7, 9.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
        cube([6.5, 6.3, -1.5], [9.5, 9.7, 17.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 22.5}),
        cube([-1.5, 6.3, 6.5], [17.5, 9.7, 9.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 22.5}),
        cube([6.5, 6.3, -1.5], [9.5, 9.7, 17.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": -22.5}),
        cube([-1.5, 6.3, 6.5], [17.5, 9.7, 9.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": -22.5}),
    ]
    write_json(os.path.join(m_block, "large_cogwheel.json"), {
        "textures": {
            "metal": "cogworks:block/andesite_metal",
            "wood": "cogworks:block/dark_timber",
            "brass": "cogworks:block/brass_plate",
        },
        "display": std_block_display(),
        "elements": large_cog_elems,
    })

    # 4. WATER WHEEL (shaft + spokes + 8 paddles + side rims)
    def make_water_wheel(wood_tex: str):
        elems = [
            cube([6, 0, 6], [10, 16, 10], "metal"),
            cube([4.5, 3, 4.5], [11.5, 13, 11.5], "brass"),
            # Cross spokes
            cube([7, 4, 0], [9, 12, 16], "wood"),
            cube([0, 4, 7], [16, 12, 9], "wood"),
            cube([7, 4, 0], [9, 12, 16], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
            cube([0, 4, 7], [16, 12, 9], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
            # Side rings (top & bottom rims)
            cube([1, 2, 1], [15, 3.8, 15], "wood"),
            cube([1, 12.2, 1], [15, 14, 15], "wood"),
            cube([1, 2, 1], [15, 3.8, 15], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
            cube([1, 12.2, 1], [15, 14, 15], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
            # Outer scoops / paddles
            cube([6, 3, -1], [10, 13, 1], "wood"),
            cube([6, 3, 15], [10, 13, 17], "wood"),
            cube([-1, 3, 6], [1, 13, 10], "wood"),
            cube([15, 3, 6], [17, 13, 10], "wood"),
        ]
        return {
            "textures": {
                "metal": "cogworks:block/andesite_metal",
                "wood": wood_tex,
                "brass": "cogworks:block/brass_plate",
            },
            "display": std_block_display(),
            "elements": elems,
        }

    write_json(os.path.join(m_block, "water_wheel.json"), make_water_wheel("cogworks:block/oak_timber"))
    write_json(os.path.join(m_block, "large_water_wheel.json"), make_water_wheel("cogworks:block/dark_timber"))

    # 5. HAND CRANK
    write_json(os.path.join(m_block, "hand_crank.json"), {
        "textures": {
            "metal": "cogworks:block/andesite_metal",
            "wood": "cogworks:block/oak_timber",
            "brass": "cogworks:block/brass_plate",
        },
        "display": std_block_display(),
        "elements": [
            cube([6, 0, 6], [10, 8, 10], "metal"),
            cube([6, 6, 6], [15, 9, 10], "wood"),
            cube([12.5, 9, 6.5], [15.5, 15, 9.5], "brass"),
        ],
    })

    # 6. GEARBOX & VERTICAL GEARBOX (open-frame cage so you can see the spinning gear inside!)
    def make_cage_housing(frame_tex: str, accent_tex: str):
        # 12 outer beams forming an open frame cube (thickness 2.5px)
        t = 2.5
        e = 16.0 - t
        return {
            "textures": {"frame": frame_tex, "accent": accent_tex},
            "display": std_block_display(),
            "elements": [
                # 4 vertical pillars
                cube([0, 0, 0], [t, 16, t], "frame"),
                cube([e, 0, 0], [16, 16, t], "frame"),
                cube([0, 0, e], [t, 16, 16], "frame"),
                cube([e, 0, e], [16, 16, 16], "frame"),
                # 4 bottom rails
                cube([t, 0, 0], [e, t, t], "frame"),
                cube([t, 0, e], [e, t, 16], "frame"),
                cube([0, 0, t], [t, t, e], "frame"),
                cube([e, 0, t], [16, t, e], "frame"),
                # 4 top rails
                cube([t, e, 0], [e, 16, t], "frame"),
                cube([t, e, e], [e, 16, 16], "frame"),
                cube([0, e, t], [t, 16, e], "frame"),
                cube([e, e, t], [16, 16, e], "frame"),
                # Solid top & bottom caps on Y axis (ports are on X/Z faces!)
                cube([t, 0.5, t], [e, 2.5, e], "accent"),
                cube([t, 13.5, t], [e, 15.5, e], "accent"),
            ],
        }

    write_json(os.path.join(m_block, "gearbox.json"), make_cage_housing("cogworks:block/andesite_casing", "cogworks:block/oak_timber"))
    write_json(os.path.join(m_block, "vertical_gearbox.json"), make_cage_housing("cogworks:block/andesite_casing", "cogworks:block/dark_timber"))

    # 7. CLUTCH & GEARSHIFT (unpowered + powered variants)
    def make_redstone_housing(band_tex: str, trim_tex: str):
        return {
            "textures": {
                "casing": "cogworks:block/andesite_casing",
                "band": band_tex,
                "trim": trim_tex,
            },
            "display": std_block_display(),
            "elements": [
                cube([1, 1.5, 1], [15, 14.5, 15], "casing"),
                cube([0.5, 5, 0.5], [15.5, 11, 15.5], "band"),
                cube([4.5, 0.2, 4.5], [11.5, 15.8, 11.5], "trim"),
            ],
        }

    write_json(os.path.join(m_block, "clutch.json"), make_redstone_housing("cogworks:block/redstone_off", "cogworks:block/andesite_metal"))
    write_json(os.path.join(m_block, "clutch_powered.json"), make_redstone_housing("cogworks:block/redstone_on", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "gearshift.json"), make_redstone_housing("cogworks:block/redstone_off", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "gearshift_powered.json"), make_redstone_housing("cogworks:block/redstone_on", "cogworks:block/brass_plate"))

    # 8. CREATIVE MOTOR
    write_json(os.path.join(m_block, "creative_motor.json"), {
        "textures": {
            "casing": "cogworks:block/creative_casing",
            "brass": "cogworks:block/brass_plate",
        },
        "display": std_block_display(),
        "elements": [
            cube([1, 1, 1], [15, 15, 15], "casing"),
            cube([4, 0, 4], [12, 16, 12], "brass"),
        ],
    })

    # 9. MILLSTONE (static carved stone basin + rotating upper grinding wheel!)
    write_json(os.path.join(m_block, "millstone.json"), {
        "textures": {
            "stone": "cogworks:block/millstone_stone",
            "wood": "cogworks:block/oak_timber",
            "metal": "cogworks:block/andesite_metal",
        },
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 7, 15], "stone"),
            cube([0.5, 0, 0.5], [15.5, 2, 15.5], "metal"),
            cube([2, 12, 2], [14, 15, 14], "wood"),
        ],
    })
    write_json(os.path.join(m_block, "millstone_rotor.json"), {
        "textures": {
            "stone": "cogworks:block/millstone_stone",
            "brass": "cogworks:block/brass_plate",
            "metal": "cogworks:block/andesite_metal",
        },
        "display": std_block_display(),
        "elements": [
            cube([2, 7, 2], [14, 12.2, 14], "stone"),
            cube([6, 0, 6], [10, 14, 10], "metal"),
            cube([1, 8.5, 7], [15, 10.5, 9], "brass"),
            cube([7, 8.5, 1], [9, 10.5, 15], "brass"),
        ],
    })

    # --- 2D Item Models ---
    for item_id in ("andesite_alloy", "wrench", "engineers_goggles"):
        write_json(os.path.join(m_item, f"{item_id}.json"), {
            "parent": "minecraft:item/generated",
            "textures": {
                "layer0": f"cogworks:item/{item_id}",
            },
        })


def generate_item_definitions():
    items_dir = os.path.join(ASSETS_DIR, "items")

    block_models = [
        "shaft",
        "cogwheel",
        "large_cogwheel",
        "water_wheel",
        "large_water_wheel",
        "hand_crank",
        "gearbox",
        "vertical_gearbox",
        "clutch",
        "clutch_powered",
        "gearshift",
        "gearshift_powered",
        "creative_motor",
        "millstone",
        "millstone_rotor",
    ]
    item_models = [
        "andesite_alloy",
        "wrench",
        "engineers_goggles",
    ]

    for name in block_models:
        write_json(os.path.join(items_dir, f"{name}.json"), {
            "model": {
                "type": "minecraft:model",
                "model": f"cogworks:block/{name}",
            }
        })

    for name in item_models:
        write_json(os.path.join(items_dir, f"{name}.json"), {
            "model": {
                "type": "minecraft:model",
                "model": f"cogworks:item/{name}",
            }
        })


if __name__ == "__main__":
    generate_textures()
    generate_models()
    generate_item_definitions()
    print(f"Generated Cogworks resource pack assets in {ASSETS_DIR}")
