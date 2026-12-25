"""
Procedural generator for Gearhaven / Cogworks 100% original 16x16 pixel-art textures,
3D Minecraft JSON block models, and Minecraft 26.3 item_model definitions.
Inspired by Create Mod (by simibubi & The Create Team) — zero external assets copied.
Uses Python stdlib only.
"""

import json
import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PACK_DIR = os.path.join(ROOT, "resource-pack", "src", "main", "pack")
ASSETS_DIR = os.path.join(PACK_DIR, "assets", "cogworks")


def write_png(path: str, width: int, height: int, pixels):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = bytearray()
    for y in range(height):
        raw.append(0)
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

    # === 1. Block Material Textures (100% Original) ===
    def andesite_metal(x, y):
        border = x == 0 or y == 0 or x == 15 or y == 15
        rivet = (x in (2, 13)) and (y in (2, 13))
        n = (noise_hash(x, y, 1) % 24) - 12
        if rivet:
            return (175, 180, 184, 255)
        if border:
            return (clamp(78 + n // 2), clamp(82 + n // 2), clamp(86 + n // 2), 255)
        return (clamp(124 + n), clamp(128 + n), clamp(132 + n), 255)

    def forged_iron(x, y):
        border = x == 0 or y == 0 or x == 15 or y == 15
        n = (noise_hash(x, y, 21) % 18) - 9
        if border:
            return (46, 50, 56, 255)
        return (clamp(74 + n), clamp(78 + n), clamp(84 + n), 255)

    def oak_timber(x, y):
        seam = y in (0, 8) or (y < 8 and x == 0) or (y >= 8 and x == 8)
        grain = (noise_hash(x // 2, y, 2) % 18) - 9
        if seam:
            return (110, 78, 44, 255)
        return (clamp(168 + grain), clamp(128 + grain), clamp(76 + grain), 255)

    def dark_timber(x, y):
        seam = y in (0, 8) or (y < 8 and x == 0) or (y >= 8 and x == 8)
        grain = (noise_hash(x // 2, y, 3) % 16) - 8
        if seam:
            return (64, 42, 24, 255)
        return (clamp(112 + grain), clamp(76 + grain), clamp(44 + grain), 255)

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

    def copper_plate(x, y):
        border = x == 0 or y == 0 or x == 15 or y == 15
        rivet = (x in (2, 13)) and (y in (2, 13))
        n = (noise_hash(x, y, 5) % 18) - 9
        if rivet:
            return (236, 152, 106, 255)
        if border:
            return (132, 68, 42, 255)
        return (clamp(198 + n), clamp(114 + n), clamp(72 + n), 255)

    def railway_plate(x, y):
        border = x == 0 or y == 0 or x == 15 or y == 15
        rivet = (x in (2, 13)) and (y in (2, 13))
        n = (noise_hash(x, y, 12) % 16) - 8
        if rivet:
            return (196, 162, 74, 255)
        if border:
            return (36, 30, 44, 255)
        return (clamp(62 + n), clamp(56 + n), clamp(74 + n), 255)

    def andesite_casing(x, y):
        if x < 2 or x > 13 or y < 2 or y > 13:
            return andesite_metal(x, y)
        if (x in (2, 13)) and (y in (2, 13)):
            return (212, 168, 64, 255)
        return oak_timber(x, y)

    def copper_casing(x, y):
        if x < 2 or x > 13 or y < 2 or y > 13:
            return copper_plate(x, y)
        return dark_timber(x, y)

    def brass_casing(x, y):
        if x < 2 or x > 13 or y < 2 or y > 13:
            return brass_plate(x, y)
        return dark_timber(x, y)

    def railway_casing(x, y):
        if x < 2 or x > 13 or y < 2 or y > 13:
            return brass_plate(x, y)
        return railway_plate(x, y)

    def belt_rubber(x, y):
        stripe = (y % 4 == 0)
        n = (noise_hash(x, y, 14) % 12) - 6
        base = 34 if stripe else 52
        return (clamp(base + n), clamp(base + n), clamp(base + 4 + n), 255)

    def sail_canvas(x, y):
        border = x == 0 or y == 0 or x == 15 or y == 15
        weave = ((x + y) % 2 == 0)
        if border:
            return oak_timber(x, y)
        n = (noise_hash(x, y, 15) % 12) - 6
        base = 238 if weave else 224
        return (clamp(base + n), clamp(base - 4 + n), clamp(base - 14 + n), 255)

    def glass_tank(x, y):
        border = x == 0 or y == 0 or x == 15 or y == 15
        if border:
            return copper_plate(x, y)
        glint = (x + y) in (5, 6, 18)
        if glint:
            return (220, 245, 255, 220)
        return (160, 215, 232, 145)

    def blaze_fire(x, y):
        border = x < 2 or x > 13 or y < 2 or y > 13
        if border:
            return forged_iron(x, y)
        n = (noise_hash(x, y, 16) % 36) - 18
        return (clamp(242 + n // 2), clamp(146 + n), clamp(32 + n // 2), 255)

    def gauge_face(x, y):
        if x < 2 or x > 13 or y < 2 or y > 13:
            return brass_plate(x, y)
        if abs(x - 8) <= 1 and 3 <= y <= 8:
            return (215, 42, 42, 255)
        n = (noise_hash(x, y, 17) % 10) - 5
        return (clamp(238 + n), clamp(232 + n), clamp(210 + n), 255)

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

    def creative_casing(x, y):
        if x < 2 or x > 13 or y < 2 or y > 13:
            return brass_plate(x, y)
        if 5 <= x <= 10 and 5 <= y <= 10:
            n = (noise_hash(x, y, 8) % 24) - 12
            return (clamp(216 + n), clamp(82 + n), clamp(238 + n), 255)
        n = (noise_hash(x, y, 9) % 16) - 8
        return (clamp(88 + n), clamp(42 + n), clamp(128 + n), 255)

    def millstone_stone(x, y):
        groove = (x % 4 == 0) or (y % 4 == 0)
        n = (noise_hash(x, y, 10) % 20) - 10
        base = 104 if groove else 142
        return (clamp(base + n), clamp(base + n), clamp(base - 2 + n), 255)

    def goggles_lens(x, y):
        border = x == 0 or y == 0 or x == 15 or y == 15
        if border:
            return (44, 138, 168, 255)
        glint = (x + y) in (5, 6, 7)
        if glint:
            return (212, 248, 255, 255)
        n = (noise_hash(x, y, 41) % 16) - 8
        return (clamp(76 + n), clamp(198 + n), clamp(226 + n), 255)

    block_textures = {
        "andesite_metal": andesite_metal,
        "forged_iron": forged_iron,
        "oak_timber": oak_timber,
        "dark_timber": dark_timber,
        "brass_plate": brass_plate,
        "copper_plate": copper_plate,
        "railway_plate": railway_plate,
        "andesite_casing": andesite_casing,
        "copper_casing": copper_casing,
        "brass_casing": brass_casing,
        "railway_casing": railway_casing,
        "belt_rubber": belt_rubber,
        "sail_canvas": sail_canvas,
        "glass_tank": glass_tank,
        "blaze_fire": blaze_fire,
        "gauge_face": gauge_face,
        "redstone_off": redstone_off,
        "redstone_on": redstone_on,
        "creative_casing": creative_casing,
        "millstone_stone": millstone_stone,
        "goggles_lens": goggles_lens,
    }
    for name, fn in block_textures.items():
        write_png(os.path.join(tex_block, f"{name}.png"), 16, 16, make_texture(fn))

    # === 2. 2D Item Icon Generators ===
    def make_ingot(base_rgb, edge_rgb, seed):
        def fn(x, y):
            if 3 <= x <= 12 and 5 <= y <= 11:
                if (x in (3, 12)) and (y in (5, 11)):
                    return (0, 0, 0, 0)
                if x in (3, 12) or y in (5, 11):
                    return (*edge_rgb, 255)
                hi = 28 if y in (6, 7) else 0
                n = (noise_hash(x, y, seed) % 20) - 10
                return (clamp(base_rgb[0] + n + hi), clamp(base_rgb[1] + n + hi), clamp(base_rgb[2] + n + hi), 255)
            return (0, 0, 0, 0)
        return fn

    def make_nugget(base_rgb, edge_rgb, seed):
        def fn(x, y):
            d = math.hypot((x - 7.5) * 1.15, (y - 8.0) * 1.0)
            if d <= 2.6:
                hi = 25 if x + y < 14 else 0
                n = (noise_hash(x, y, seed) % 20) - 10
                return (clamp(base_rgb[0] + n + hi), clamp(base_rgb[1] + n + hi), clamp(base_rgb[2] + n + hi), 255)
            if d <= 3.5:
                return (*edge_rgb, 255)
            return (0, 0, 0, 0)
        return fn

    def make_clump(base_rgb, seed):
        def fn(x, y):
            d = math.hypot((x - 7.5) * 0.9, (y - 8.0) * 1.05)
            if d <= 4.6:
                n = (noise_hash(x, y, seed) % 34) - 17
                hi = 30 if (x + y < 13) else -15
                return (clamp(base_rgb[0] + n + hi), clamp(base_rgb[1] + n + hi), clamp(base_rgb[2] + n + hi), 255)
            if d <= 5.5:
                return (58, 58, 62, 255)
            return (0, 0, 0, 0)
        return fn

    def make_sheet(base_rgb, edge_rgb, seed):
        def fn(x, y):
            if 2 <= x <= 13 and 3 <= y <= 12:
                if (x in (2, 13)) and (y in (3, 12)):
                    return (0, 0, 0, 0)
                if x in (2, 13) or y in (3, 12):
                    return (*edge_rgb, 255)
                rivet = (x in (4, 11)) and (y in (5, 10))
                if rivet:
                    return (clamp(base_rgb[0] + 35), clamp(base_rgb[1] + 35), clamp(base_rgb[2] + 35), 255)
                sheen = 22 if (x + y) in (11, 12, 16) else 0
                n = (noise_hash(x, y, seed) % 14) - 7
                return (clamp(base_rgb[0] + n + sheen), clamp(base_rgb[1] + n + sheen), clamp(base_rgb[2] + n + sheen), 255)
            return (0, 0, 0, 0)
        return fn

    def make_powder(base_rgb, seed):
        def fn(x, y):
            d = math.hypot((x - 7.5) * 0.85, (y - 9.0) * 1.2)
            if d <= 4.4:
                n = (noise_hash(x, y, seed) % 40) - 20
                return (clamp(base_rgb[0] + n), clamp(base_rgb[1] + n), clamp(base_rgb[2] + n), 255)
            if d <= 5.2 and (noise_hash(x, y, seed + 1) % 3 != 0):
                return (clamp(base_rgb[0] - 40), clamp(base_rgb[1] - 40), clamp(base_rgb[2] - 40), 255)
            return (0, 0, 0, 0)
        return fn

    def make_crystal(base_rgb, hi_rgb, seed):
        def fn(x, y):
            if abs(x - 7.5) * 1.6 + abs(y - 7.5) * 0.9 <= 5.5:
                n = (noise_hash(x, y, seed) % 24) - 12
                if x < 8 and y < 8:
                    return (clamp(hi_rgb[0] + n), clamp(hi_rgb[1] + n), clamp(hi_rgb[2] + n), 255)
                return (clamp(base_rgb[0] + n), clamp(base_rgb[1] + n), clamp(base_rgb[2] + n), 255)
            return (0, 0, 0, 0)
        return fn

    def item_wrench(x, y):
        if 2 <= x <= 9 and abs((15 - x) - y) <= 1 and y >= 6:
            return (156, 108, 56, 255) if (x + y) % 2 == 0 else (126, 82, 40, 255)
        dx, dy = x - 11, y - 4
        dist = math.hypot(dx, dy)
        if 1.4 <= dist <= 3.6:
            if dx > 0.5 and dy < -0.5:
                return (0, 0, 0, 0)
            return (230, 186, 68, 255) if dist < 2.7 else (164, 120, 32, 255)
        return (0, 0, 0, 0)

    def item_goggles(x, y):
        if y in (6, 7) and (1 <= x <= 2 or 13 <= x <= 14 or 7 <= x <= 8):
            return (112, 68, 36, 255)
        for cx in (4.5, 11.5):
            d = math.hypot(x - cx, y - 7.5)
            if d <= 1.8:
                if x in (4, 11) and y == 6:
                    return (220, 252, 255, 255)
                return (74, 198, 224, 255)
            if d <= 2.8:
                return (222, 176, 62, 255)
        return (0, 0, 0, 0)

    def item_electron_tube(x, y):
        if 5 <= x <= 10 and 3 <= y <= 10:
            if x in (5, 10) or y == 3:
                return (180, 44, 72, 255)
            if x == 6 and 4 <= y <= 8:
                return (255, 168, 192, 255)
            return (235, 62, 96, 255)
        if 4 <= x <= 11 and 11 <= y <= 13:
            return (120, 126, 134, 255)
        return (0, 0, 0, 0)

    def item_precision_mechanism(x, y):
        d = math.hypot(x - 7.5, y - 7.5)
        if 1.4 <= d <= 5.8:
            if (x == 7 or x == 8 or y == 7 or y == 8) or d >= 4.2:
                return (236, 188, 64, 255)
            return (162, 118, 34, 255)
        if d < 1.4:
            return (92, 96, 104, 255)
        return (0, 0, 0, 0)

    def item_propeller(x, y):
        if 6 <= x <= 9 and 6 <= y <= 9:
            return (110, 114, 120, 255)
        if (6 <= x <= 9 and (1 <= y <= 5 or 10 <= y <= 14)) or (6 <= y <= 9 and (1 <= x <= 5 or 10 <= x <= 14)):
            return (192, 198, 206, 255)
        return (0, 0, 0, 0)

    def item_whisk(x, y):
        if 7 <= x <= 8 and 2 <= y <= 6:
            return (112, 116, 122, 255)
        if 4 <= x <= 11 and 7 <= y <= 14 and (x in (4, 7, 8, 11) or y in (7, 14)):
            return (198, 202, 208, 255)
        return (0, 0, 0, 0)

    def item_brass_hand(x, y):
        if 5 <= x <= 10 and 7 <= y <= 13:
            return (226, 178, 66, 255)
        if y in (3, 4, 5, 6) and x in (5, 7, 9, 11):
            return (242, 202, 88, 255)
        return (0, 0, 0, 0)

    def item_blaze_cake(x, y):
        if 3 <= x <= 12 and 8 <= y <= 13:
            return (168, 72, 42, 255)
        if 3 <= x <= 12 and 5 <= y <= 7:
            return (252, 204, 62, 255)
        if 6 <= x <= 9 and 2 <= y <= 4:
            return (255, 112, 34, 255)
        return (0, 0, 0, 0)

    def item_builders_tea(x, y):
        if 5 <= x <= 10 and 5 <= y <= 13:
            if y <= 7:
                return (245, 232, 208, 255)
            return (196, 118, 56, 255)
        if 11 <= x <= 12 and 7 <= y <= 11:
            return (180, 140, 92, 255)
        return (0, 0, 0, 0)

    def item_super_glue(x, y):
        if 5 <= x <= 10 and 5 <= y <= 13:
            return (82, 212, 98, 255) if y >= 8 else (218, 224, 228, 255)
        if 7 <= x <= 8 and 2 <= y <= 4:
            return (228, 188, 66, 255)
        return (0, 0, 0, 0)

    def item_potato_cannon(x, y):
        if 2 <= x <= 12 and abs((14 - x) - y) <= 1:
            return (206, 118, 72, 255) if x > 5 else (142, 92, 48, 255)
        if 10 <= x <= 14 and 2 <= y <= 5:
            return (232, 186, 66, 255)
        return (0, 0, 0, 0)

    def item_extendo_grip(x, y):
        if 2 <= x <= 11 and abs((14 - x) - y) <= 1:
            return (156, 108, 54, 255) if (x + y) % 2 == 0 else (228, 184, 64, 255)
        if 10 <= x <= 14 and 2 <= y <= 6:
            return (238, 194, 72, 255)
        return (0, 0, 0, 0)

    def item_diving_gear(part):
        def fn(x, y):
            if part == "helmet" and 3 <= x <= 12 and 3 <= y <= 12:
                if 5 <= x <= 10 and 6 <= y <= 9:
                    return (94, 212, 236, 255)
                return (204, 116, 72, 255)
            if part == "backtank" and 4 <= x <= 11 and 2 <= y <= 13:
                if y in (2, 3, 12, 13):
                    return (226, 180, 66, 255)
                return (204, 116, 72, 255)
            if part == "boots" and ((3 <= x <= 6 and 6 <= y <= 13) or (9 <= x <= 12 and 6 <= y <= 13)):
                return (204, 116, 72, 255) if y < 11 else (112, 116, 122, 255)
            return (0, 0, 0, 0)
        return fn

    def item_blueprint(accent_rgb):
        def fn(x, y):
            if 2 <= x <= 13 and 2 <= y <= 13:
                if x in (2, 13) or y in (2, 13):
                    return (32, 72, 138, 255)
                if (x in (5, 10) and 4 <= y <= 11) or (y in (5, 10) and 4 <= x <= 11):
                    return (*accent_rgb, 255)
                return (52, 112, 198, 255)
            return (0, 0, 0, 0)
        return fn

    item_textures = {
        "andesite_alloy": make_ingot((132, 138, 142), (68, 72, 76), 11),
        "raw_zinc": make_clump((148, 206, 196), 21),
        "zinc_ingot": make_ingot((166, 216, 204), (82, 126, 118), 22),
        "zinc_nugget": make_nugget((166, 216, 204), (82, 126, 118), 23),
        "brass_ingot": make_ingot((232, 186, 68), (146, 108, 28), 24),
        "brass_nugget": make_nugget((232, 186, 68), (146, 108, 28), 25),
        "copper_nugget": make_nugget((212, 122, 76), (132, 68, 40), 26),
        "crushed_raw_iron": make_clump((198, 174, 152), 31),
        "crushed_raw_copper": make_clump((204, 118, 72), 32),
        "crushed_raw_gold": make_clump((242, 204, 68), 36),
        "crushed_raw_zinc": make_clump((144, 208, 194), 37),
        "iron_sheet": make_sheet((206, 210, 214), (118, 122, 128), 33),
        "copper_sheet": make_sheet((204, 118, 76), (124, 66, 40), 34),
        "golden_sheet": make_sheet((238, 198, 66), (156, 116, 24), 35),
        "brass_sheet": make_sheet((226, 178, 66), (146, 104, 28), 38),
        "sturdy_sheet": make_sheet((74, 64, 96), (34, 28, 48), 39),
        "wheat_flour": make_powder((236, 224, 192), 41),
        "dough": make_clump((234, 214, 166), 42),
        "cinder_flour": make_powder((198, 76, 64), 43),
        "powdered_obsidian": make_powder((56, 42, 78), 44),
        "rose_quartz": make_crystal((224, 58, 112), (255, 164, 196), 45),
        "polished_rose_quartz": make_crystal((242, 86, 142), (255, 214, 232), 46),
        "electron_tube": item_electron_tube,
        "precision_mechanism": item_precision_mechanism,
        "propeller": item_propeller,
        "whisk": item_whisk,
        "brass_hand": item_brass_hand,
        "blaze_cake": item_blaze_cake,
        "experience_nugget": make_nugget((126, 238, 92), (56, 148, 42), 47),
        "pulp": make_clump((216, 204, 180), 48),
        "cardboard": make_sheet((186, 146, 98), (124, 92, 54), 49),
        "builders_tea": item_builders_tea,
        "wrench": item_wrench,
        "engineers_goggles": item_goggles,
        "sand_paper": make_sheet((226, 208, 148), (168, 146, 96), 51),
        "red_sand_paper": make_sheet((206, 108, 62), (144, 68, 36), 52),
        "super_glue": item_super_glue,
        "copper_diving_helmet": item_diving_gear("helmet"),
        "copper_backtank": item_diving_gear("backtank"),
        "copper_diving_boots": item_diving_gear("boots"),
        "extendo_grip": item_extendo_grip,
        "potato_cannon": item_potato_cannon,
        "schematic_and_quill": item_blueprint((242, 246, 255)),
        "empty_schematic": item_blueprint((160, 196, 242)),
        "schedule": make_sheet((238, 224, 184), (162, 134, 86), 53),
    }
    for name, fn in item_textures.items():
        write_png(os.path.join(tex_item, f"{name}.png"), 16, 16, make_texture(fn))


def cube(frm, to, tex_key, rot=None):
    elem = {
        "from": frm,
        "to": to,
        "faces": {face: {"texture": f"#{tex_key}"} for face in ("north", "south", "east", "west", "up", "down")},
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


def make_full_block(tex):
    return {
        "textures": {"main": tex},
        "display": std_block_display(),
        "elements": [cube([0, 0, 0], [16, 16, 16], "main")],
    }


def make_machine_box(casing_tex, accent_tex, trim_tex="cogworks:block/andesite_metal"):
    return {
        "textures": {"casing": casing_tex, "accent": accent_tex, "trim": trim_tex},
        "display": std_block_display(),
        "elements": [
            cube([1, 1, 1], [15, 15, 15], "casing"),
            cube([0.5, 5, 0.5], [15.5, 11, 15.5], "accent"),
            cube([4, 0, 4], [12, 16, 12], "trim"),
        ],
    }


def generate_models():
    m_block = os.path.join(ASSETS_DIR, "models", "block")
    m_item = os.path.join(ASSETS_DIR, "models", "item")

    # 1. Core Kinetics (Shaft, Cogwheel, Large Cogwheel, Water Wheels, Hand Crank)
    write_json(os.path.join(m_block, "shaft.json"), {
        "textures": {"metal": "cogworks:block/andesite_metal", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([6, 0, 6], [10, 16, 10], "metal"),
            cube([5.5, 1.5, 5.5], [10.5, 3, 10.5], "brass"),
            cube([5.5, 13, 5.5], [10.5, 14.5, 10.5], "brass"),
        ],
    })

    write_json(os.path.join(m_block, "cogwheel.json"), {
        "textures": {"metal": "cogworks:block/andesite_metal", "wood": "cogworks:block/oak_timber", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([6, 0, 6], [10, 16, 10], "metal"),
            cube([3, 6, 3], [13, 10, 13], "wood"),
            cube([3, 6, 3], [13, 10, 13], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
            cube([6.5, 6.2, 0.5], [9.5, 9.8, 15.5], "wood"),
            cube([0.5, 6.2, 6.5], [15.5, 9.8, 9.5], "wood"),
            cube([6.5, 6.2, 0.5], [9.5, 9.8, 15.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
            cube([0.5, 6.2, 6.5], [15.5, 9.8, 9.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
            cube([5, 5.5, 5], [11, 10.5, 11], "brass"),
        ],
    })

    def make_large_wheel(wood_tex, center_tex):
        return {
            "textures": {"metal": "cogworks:block/andesite_metal", "wood": wood_tex, "brass": center_tex},
            "display": std_block_display(),
            "elements": [
                cube([6, 0, 6], [10, 16, 10], "metal"),
                cube([4.5, 5.2, 4.5], [11.5, 10.8, 11.5], "brass"),
                cube([1.5, 6, 1.5], [14.5, 10, 14.5], "wood"),
                cube([1.5, 6, 1.5], [14.5, 10, 14.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
                cube([6.5, 6.3, -1.5], [9.5, 9.7, 17.5], "wood"),
                cube([-1.5, 6.3, 6.5], [17.5, 9.7, 9.5], "wood"),
                cube([6.5, 6.3, -1.5], [9.5, 9.7, 17.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
                cube([-1.5, 6.3, 6.5], [17.5, 9.7, 9.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
                cube([6.5, 6.3, -1.5], [9.5, 9.7, 17.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 22.5}),
                cube([-1.5, 6.3, 6.5], [17.5, 9.7, 9.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 22.5}),
                cube([6.5, 6.3, -1.5], [9.5, 9.7, 17.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": -22.5}),
                cube([-1.5, 6.3, 6.5], [17.5, 9.7, 9.5], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": -22.5}),
            ],
        }

    write_json(os.path.join(m_block, "large_cogwheel.json"), make_large_wheel("cogworks:block/dark_timber", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "crushing_wheel.json"), make_large_wheel("cogworks:block/millstone_stone", "cogworks:block/andesite_metal"))

    def make_water_wheel(wood_tex: str):
        return {
            "textures": {"metal": "cogworks:block/andesite_metal", "wood": wood_tex, "brass": "cogworks:block/brass_plate"},
            "display": std_block_display(),
            "elements": [
                cube([6, 0, 6], [10, 16, 10], "metal"),
                cube([4.5, 3, 4.5], [11.5, 13, 11.5], "brass"),
                cube([7, 4, 0], [9, 12, 16], "wood"),
                cube([0, 4, 7], [16, 12, 9], "wood"),
                cube([7, 4, 0], [9, 12, 16], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
                cube([0, 4, 7], [16, 12, 9], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
                cube([1, 2, 1], [15, 3.8, 15], "wood"),
                cube([1, 12.2, 1], [15, 14, 15], "wood"),
                cube([1, 2, 1], [15, 3.8, 15], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
                cube([1, 12.2, 1], [15, 14, 15], "wood", {"origin": [8, 8, 8], "axis": "y", "angle": 45}),
                cube([6, 3, -1], [10, 13, 1], "wood"),
                cube([6, 3, 15], [10, 13, 17], "wood"),
                cube([-1, 3, 6], [1, 13, 10], "wood"),
                cube([15, 3, 6], [17, 13, 10], "wood"),
            ],
        }

    write_json(os.path.join(m_block, "water_wheel.json"), make_water_wheel("cogworks:block/oak_timber"))
    write_json(os.path.join(m_block, "large_water_wheel.json"), make_water_wheel("cogworks:block/dark_timber"))

    write_json(os.path.join(m_block, "hand_crank.json"), {
        "textures": {"metal": "cogworks:block/andesite_metal", "wood": "cogworks:block/oak_timber", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([6, 0, 6], [10, 8, 10], "metal"),
            cube([6, 6, 6], [15, 9, 10], "wood"),
            cube([12.5, 9, 6.5], [15.5, 15, 9.5], "brass"),
        ],
    })

    # 2. Gearboxes & Housings
    def make_cage_housing(frame_tex: str, accent_tex: str):
        t, e = 2.5, 13.5
        return {
            "textures": {"frame": frame_tex, "accent": accent_tex},
            "display": std_block_display(),
            "elements": [
                cube([0, 0, 0], [t, 16, t], "frame"),
                cube([e, 0, 0], [16, 16, t], "frame"),
                cube([0, 0, e], [t, 16, 16], "frame"),
                cube([e, 0, e], [16, 16, 16], "frame"),
                cube([t, 0, 0], [e, t, t], "frame"),
                cube([t, 0, e], [e, t, 16], "frame"),
                cube([0, 0, t], [t, t, e], "frame"),
                cube([e, 0, t], [16, t, e], "frame"),
                cube([t, e, 0], [e, 16, t], "frame"),
                cube([t, e, e], [e, 16, 16], "frame"),
                cube([0, e, t], [t, 16, e], "frame"),
                cube([e, e, t], [16, 16, e], "frame"),
                cube([t, 0.5, t], [e, 2.5, e], "accent"),
                cube([t, 13.5, t], [e, 15.5, e], "accent"),
            ],
        }

    write_json(os.path.join(m_block, "gearbox.json"), make_cage_housing("cogworks:block/andesite_casing", "cogworks:block/oak_timber"))
    write_json(os.path.join(m_block, "vertical_gearbox.json"), make_cage_housing("cogworks:block/andesite_casing", "cogworks:block/dark_timber"))

    write_json(os.path.join(m_block, "clutch.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/redstone_off"))
    write_json(os.path.join(m_block, "clutch_powered.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/redstone_on", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "gearshift.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/redstone_off", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "gearshift_powered.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/redstone_on", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "encased_chain_drive.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/forged_iron"))
    write_json(os.path.join(m_block, "adjustable_chain_gearshift.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "rotation_speed_controller.json"), make_machine_box("cogworks:block/brass_casing", "cogworks:block/brass_plate", "cogworks:block/forged_iron"))
    write_json(os.path.join(m_block, "speedometer.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/gauge_face", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "stressometer.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/gauge_face", "cogworks:block/redstone_on"))
    write_json(os.path.join(m_block, "creative_motor.json"), {
        "textures": {"casing": "cogworks:block/creative_casing", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([1, 1, 1], [15, 15, 15], "casing"),
            cube([4, 0, 4], [12, 16, 12], "brass"),
        ],
    })
    write_json(os.path.join(m_block, "turntable.json"), {
        "textures": {"wood": "cogworks:block/oak_timber", "metal": "cogworks:block/andesite_metal"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 4, 15], "wood"),
            cube([5, 4, 5], [11, 6, 11], "metal"),
        ],
    })

    # 3. Windmill, Steam Engine & Blaze Burner
    write_json(os.path.join(m_block, "windmill_bearing.json"), {
        "textures": {"casing": "cogworks:block/andesite_casing", "stone": "cogworks:block/millstone_stone", "wood": "cogworks:block/oak_timber"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 12, 15], "casing"),
            cube([0, 12, 0], [16, 16, 16], "wood"),
            cube([4, 2, 4], [12, 14, 12], "stone"),
        ],
    })
    write_json(os.path.join(m_block, "white_sail.json"), {
        "textures": {"sail": "cogworks:block/sail_canvas", "wood": "cogworks:block/oak_timber"},
        "display": std_block_display(),
        "elements": [
            cube([0, 6, 0], [16, 10, 16], "sail"),
            cube([0, 5.5, 0], [16, 10.5, 2], "wood"),
            cube([0, 5.5, 14], [16, 10.5, 16], "wood"),
        ],
    })
    write_json(os.path.join(m_block, "steam_engine.json"), {
        "textures": {"copper": "cogworks:block/copper_plate", "brass": "cogworks:block/brass_plate", "iron": "cogworks:block/forged_iron"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 10, 15], "copper"),
            cube([3, 10, 3], [13, 15, 13], "brass"),
            cube([6, 14, 6], [10, 16, 10], "iron"),
        ],
    })
    write_json(os.path.join(m_block, "blaze_burner.json"), {
        "textures": {"iron": "cogworks:block/forged_iron", "fire": "cogworks:block/blaze_fire", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 3, 15], "iron"),
            cube([3, 3, 3], [13, 13, 13], "fire"),
            cube([1.5, 3, 1.5], [3, 14, 3], "iron"),
            cube([13, 3, 1.5], [14.5, 14, 3], "iron"),
            cube([1.5, 3, 13], [3, 14, 14.5], "iron"),
            cube([13, 3, 13], [14.5, 14, 14.5], "iron"),
            cube([2, 13, 2], [14, 15, 14], "brass"),
        ],
    })

    # 4. Processing Machines (Millstone, Press, Mixer, Basin, Fan, Drill, Saw, Deployer, Crafter, Arm)
    write_json(os.path.join(m_block, "millstone.json"), {
        "textures": {"stone": "cogworks:block/millstone_stone", "wood": "cogworks:block/oak_timber", "metal": "cogworks:block/andesite_metal"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 7, 15], "stone"),
            cube([0.5, 0, 0.5], [15.5, 2, 15.5], "metal"),
            cube([2, 12, 2], [14, 15, 14], "wood"),
        ],
    })
    write_json(os.path.join(m_block, "millstone_rotor.json"), {
        "textures": {"stone": "cogworks:block/millstone_stone", "brass": "cogworks:block/brass_plate", "metal": "cogworks:block/andesite_metal"},
        "display": std_block_display(),
        "elements": [
            cube([2, 7, 2], [14, 12.2, 14], "stone"),
            cube([6, 0, 6], [10, 14, 10], "metal"),
            cube([1, 8.5, 7], [15, 10.5, 9], "brass"),
            cube([7, 8.5, 1], [9, 10.5, 15], "brass"),
        ],
    })
    write_json(os.path.join(m_block, "mechanical_press.json"), {
        "textures": {"casing": "cogworks:block/andesite_casing", "iron": "cogworks:block/forged_iron", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([0.5, 2, 0.5], [15.5, 14, 15.5], "casing"),
            cube([2, 14, 2], [14, 16, 14], "iron"),
            cube([3, 0.5, 3], [13, 2, 13], "brass"),
        ],
    })
    write_json(os.path.join(m_block, "mechanical_press_head.json"), {
        "textures": {"iron": "cogworks:block/forged_iron", "metal": "cogworks:block/andesite_metal", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([6, 4, 6], [10, 16, 10], "metal"),
            cube([2, 0, 2], [14, 4.5, 14], "iron"),
            cube([2.5, 4.5, 2.5], [13.5, 5.5, 13.5], "brass"),
        ],
    })
    write_json(os.path.join(m_block, "mechanical_mixer.json"), {
        "textures": {"casing": "cogworks:block/andesite_casing", "metal": "cogworks:block/andesite_metal", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([1, 6, 1], [15, 15, 15], "casing"),
            cube([6, 0, 6], [10, 8, 10], "metal"),
            cube([4, 0, 7], [12, 4, 9], "brass"),
            cube([7, 0, 4], [9, 4, 12], "brass"),
        ],
    })
    write_json(os.path.join(m_block, "basin.json"), {
        "textures": {"metal": "cogworks:block/andesite_metal", "iron": "cogworks:block/forged_iron"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 3, 15], "iron"),
            cube([1, 3, 1], [3, 14, 15], "metal"),
            cube([13, 3, 1], [15, 14, 15], "metal"),
            cube([3, 3, 1], [13, 14, 3], "metal"),
            cube([3, 3, 13], [13, 14, 15], "metal"),
        ],
    })
    write_json(os.path.join(m_block, "encased_fan.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/forged_iron", "cogworks:block/andesite_metal"))
    write_json(os.path.join(m_block, "mechanical_drill.json"), {
        "textures": {"casing": "cogworks:block/andesite_casing", "metal": "cogworks:block/andesite_metal", "iron": "cogworks:block/forged_iron"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 7, 15], "casing"),
            cube([3, 7, 3], [13, 11, 13], "metal"),
            cube([5, 11, 5], [11, 14, 11], "iron"),
            cube([7, 14, 7], [9, 16, 9], "metal"),
        ],
    })
    write_json(os.path.join(m_block, "mechanical_saw.json"), {
        "textures": {"casing": "cogworks:block/andesite_casing", "metal": "cogworks:block/andesite_metal", "iron": "cogworks:block/forged_iron"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 10, 15], "casing"),
            cube([7.2, 8, 1], [8.8, 16, 15], "metal"),
            cube([6.5, 10, 5], [9.5, 13, 11], "iron"),
        ],
    })
    write_json(os.path.join(m_block, "deployer.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/brass_plate", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "mechanical_crafter.json"), make_machine_box("cogworks:block/brass_casing", "cogworks:block/oak_timber", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "mechanical_arm.json"), {
        "textures": {"casing": "cogworks:block/brass_casing", "brass": "cogworks:block/brass_plate", "iron": "cogworks:block/forged_iron"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 5, 15], "casing"),
            cube([6, 5, 6], [10, 13, 10], "brass"),
            cube([5, 12, 3], [11, 15, 11], "iron"),
        ],
    })

    # 5. Logistics & Storage
    write_json(os.path.join(m_block, "depot.json"), {
        "textures": {"casing": "cogworks:block/andesite_casing", "metal": "cogworks:block/andesite_metal", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 11, 15], "casing"),
            cube([0.5, 11, 0.5], [15.5, 13.5, 15.5], "metal"),
            cube([1.5, 13.5, 1.5], [14.5, 14.2, 14.5], "brass"),
        ],
    })
    write_json(os.path.join(m_block, "belt.json"), {
        "textures": {"belt": "cogworks:block/belt_rubber", "metal": "cogworks:block/andesite_metal"},
        "display": std_block_display(),
        "elements": [
            cube([0, 4, 0], [16, 12, 16], "belt"),
            cube([6, 5, 0], [10, 11, 16], "metal"),
        ],
    })
    write_json(os.path.join(m_block, "chute.json"), {
        "textures": {"iron": "cogworks:block/forged_iron", "metal": "cogworks:block/andesite_metal"},
        "display": std_block_display(),
        "elements": [
            cube([2, 0, 2], [14, 16, 14], "iron"),
            cube([1, 12, 1], [15, 16, 15], "metal"),
        ],
    })
    write_json(os.path.join(m_block, "smart_chute.json"), {
        "textures": {"iron": "cogworks:block/forged_iron", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([2, 0, 2], [14, 16, 14], "iron"),
            cube([1, 10, 1], [15, 16, 15], "brass"),
        ],
    })
    write_json(os.path.join(m_block, "andesite_funnel.json"), make_machine_box("cogworks:block/andesite_metal", "cogworks:block/belt_rubber"))
    write_json(os.path.join(m_block, "brass_funnel.json"), make_machine_box("cogworks:block/brass_plate", "cogworks:block/belt_rubber", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "andesite_tunnel.json"), make_machine_box("cogworks:block/andesite_metal", "cogworks:block/andesite_casing"))
    write_json(os.path.join(m_block, "brass_tunnel.json"), make_machine_box("cogworks:block/brass_plate", "cogworks:block/brass_casing", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "item_vault.json"), make_machine_box("cogworks:block/forged_iron", "cogworks:block/brass_plate", "cogworks:block/forged_iron"))
    write_json(os.path.join(m_block, "weighted_ejector.json"), {
        "textures": {"casing": "cogworks:block/andesite_casing", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 6, 15], "casing"),
            cube([2, 6, 2], [14, 9, 14], "brass"),
        ],
    })
    write_json(os.path.join(m_block, "stock_link.json"), make_machine_box("cogworks:block/brass_casing", "cogworks:block/goggles_lens", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "package_frogport.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/brass_plate", "cogworks:block/copper_plate"))

    # 6. Fluids & Piping
    write_json(os.path.join(m_block, "fluid_pipe.json"), {
        "textures": {"copper": "cogworks:block/copper_plate", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([4, 0, 4], [12, 16, 12], "copper"),
            cube([3, 1, 3], [13, 3, 13], "brass"),
            cube([3, 13, 3], [13, 15, 13], "brass"),
        ],
    })
    write_json(os.path.join(m_block, "mechanical_pump.json"), make_machine_box("cogworks:block/copper_plate", "cogworks:block/andesite_metal", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "fluid_valve.json"), make_machine_box("cogworks:block/copper_plate", "cogworks:block/redstone_off", "cogworks:block/copper_plate"))
    write_json(os.path.join(m_block, "fluid_tank.json"), make_full_block("cogworks:block/glass_tank"))
    write_json(os.path.join(m_block, "spout.json"), {
        "textures": {"copper": "cogworks:block/copper_casing", "pipe": "cogworks:block/copper_plate"},
        "display": std_block_display(),
        "elements": [
            cube([1, 5, 1], [15, 16, 15], "copper"),
            cube([5, 0, 5], [11, 5, 11], "pipe"),
        ],
    })
    write_json(os.path.join(m_block, "item_drain.json"), {
        "textures": {"copper": "cogworks:block/copper_casing", "iron": "cogworks:block/forged_iron"},
        "display": std_block_display(),
        "elements": [
            cube([1, 0, 1], [15, 12, 15], "copper"),
            cube([2, 12, 2], [14, 14, 14], "iron"),
        ],
    })
    write_json(os.path.join(m_block, "hose_pulley.json"), make_machine_box("cogworks:block/copper_casing", "cogworks:block/copper_plate", "cogworks:block/brass_plate"))

    # 7. Contraptions & Trains
    write_json(os.path.join(m_block, "mechanical_bearing.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/oak_timber", "cogworks:block/andesite_metal"))
    write_json(os.path.join(m_block, "mechanical_piston.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/oak_timber", "cogworks:block/forged_iron"))
    write_json(os.path.join(m_block, "rope_pulley.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/oak_timber", "cogworks:block/dark_timber"))
    write_json(os.path.join(m_block, "elevator_pulley.json"), make_machine_box("cogworks:block/brass_casing", "cogworks:block/brass_plate", "cogworks:block/dark_timber"))
    write_json(os.path.join(m_block, "gantry_carriage.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/oak_timber", "cogworks:block/brass_plate"))
    write_json(os.path.join(m_block, "linear_chassis.json"), make_full_block("cogworks:block/oak_timber"))
    write_json(os.path.join(m_block, "radial_chassis.json"), make_full_block("cogworks:block/dark_timber"))
    write_json(os.path.join(m_block, "cart_assembler.json"), make_machine_box("cogworks:block/andesite_casing", "cogworks:block/brass_plate", "cogworks:block/forged_iron"))
    write_json(os.path.join(m_block, "track.json"), {
        "textures": {"iron": "cogworks:block/forged_iron", "wood": "cogworks:block/dark_timber"},
        "display": std_block_display(),
        "elements": [
            cube([0, 0, 2], [16, 2, 5], "wood"),
            cube([0, 0, 11], [16, 2, 14], "wood"),
            cube([2, 2, 0], [4, 4, 16], "iron"),
            cube([12, 2, 0], [14, 4, 16], "iron"),
        ],
    })
    write_json(os.path.join(m_block, "track_station.json"), make_machine_box("cogworks:block/railway_casing", "cogworks:block/brass_plate", "cogworks:block/forged_iron"))
    write_json(os.path.join(m_block, "controls.json"), {
        "textures": {"casing": "cogworks:block/railway_casing", "brass": "cogworks:block/brass_plate"},
        "display": std_block_display(),
        "elements": [
            cube([2, 0, 2], [14, 10, 14], "casing"),
            cube([4, 10, 6], [6, 15, 10], "brass"),
            cube([10, 10, 6], [12, 15, 10], "brass"),
        ],
    })

    # 8. Structural Casings
    write_json(os.path.join(m_block, "andesite_casing.json"), make_full_block("cogworks:block/andesite_casing"))
    write_json(os.path.join(m_block, "copper_casing.json"), make_full_block("cogworks:block/copper_casing"))
    write_json(os.path.join(m_block, "brass_casing.json"), make_full_block("cogworks:block/brass_casing"))
    write_json(os.path.join(m_block, "railway_casing.json"), make_full_block("cogworks:block/railway_casing"))
    write_json(os.path.join(m_block, "industrial_iron_block.json"), make_full_block("cogworks:block/forged_iron"))

    # 9. 3D Wearable Engineer's Goggles (snugly aligned to player eye level)
    write_json(os.path.join(m_block, "engineers_goggles_worn.json"), {
        "textures": {
            "brass": "cogworks:block/brass_plate",
            "strap": "cogworks:block/dark_timber",
            "lens": "cogworks:block/goggles_lens",
        },
        "display": {
            "head": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1.0, 1.0, 1.0]},
        },
        "elements": [
            cube([1.5, 6.2, -1.2], [6.8, 10.6, 0.8], "brass"),
            cube([2.2, 6.9, -1.5], [6.1, 9.9, -0.8], "lens"),
            cube([9.2, 6.2, -1.2], [14.5, 10.6, 0.8], "brass"),
            cube([9.9, 6.9, -1.5], [13.8, 9.9, -0.8], "lens"),
            cube([6.8, 7.8, -0.8], [9.2, 9.2, 0.4], "brass"),
            cube([-0.6, 7.3, 0.4], [0.6, 9.5, 16.4], "strap"),
            cube([15.4, 7.3, 0.4], [16.6, 9.5, 16.4], "strap"),
            cube([-0.6, 7.3, 15.4], [16.6, 9.5, 16.6], "strap"),
        ],
    })

    # --- 2D Item Models ---
    item_ids = [
        "andesite_alloy", "raw_zinc", "zinc_ingot", "zinc_nugget",
        "brass_ingot", "brass_nugget", "copper_nugget",
        "crushed_raw_iron", "crushed_raw_copper", "crushed_raw_gold", "crushed_raw_zinc",
        "iron_sheet", "copper_sheet", "golden_sheet", "brass_sheet", "sturdy_sheet",
        "wheat_flour", "dough", "cinder_flour", "powdered_obsidian",
        "rose_quartz", "polished_rose_quartz", "electron_tube", "precision_mechanism",
        "propeller", "whisk", "brass_hand", "blaze_cake", "experience_nugget",
        "pulp", "cardboard", "builders_tea",
        "wrench", "sand_paper", "red_sand_paper", "super_glue",
        "copper_diving_helmet", "copper_backtank", "copper_diving_boots",
        "extendo_grip", "potato_cannon", "schematic_and_quill", "empty_schematic", "schedule",
    ]
    for item_id in item_ids:
        write_json(os.path.join(m_item, f"{item_id}.json"), {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"cogworks:item/{item_id}"},
        })

    write_json(os.path.join(m_item, "engineers_goggles.json"), {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "cogworks:item/engineers_goggles"},
        "display": {
            "head": {"rotation": [0, 0, 0], "translation": [0, 0, -6.5], "scale": [0.95, 0.95, 0.95]},
        },
    })


def generate_item_definitions():
    items_dir = os.path.join(ASSETS_DIR, "items")

    block_models = [
        "hand_crank", "water_wheel", "large_water_wheel", "windmill_bearing", "steam_engine", "creative_motor",
        "shaft", "cogwheel", "large_cogwheel", "gearbox", "vertical_gearbox",
        "clutch", "clutch_powered", "gearshift", "gearshift_powered",
        "encased_chain_drive", "adjustable_chain_gearshift", "rotation_speed_controller",
        "speedometer", "stressometer", "turntable",
        "millstone", "millstone_rotor", "crushing_wheel",
        "mechanical_press", "mechanical_press_head", "mechanical_mixer", "basin", "blaze_burner",
        "encased_fan", "mechanical_drill", "mechanical_saw", "deployer", "mechanical_crafter", "mechanical_arm",
        "belt", "depot", "chute", "smart_chute", "andesite_funnel", "brass_funnel",
        "andesite_tunnel", "brass_tunnel", "item_vault", "weighted_ejector", "stock_link", "package_frogport",
        "fluid_pipe", "mechanical_pump", "fluid_valve", "fluid_tank", "spout", "item_drain", "hose_pulley",
        "white_sail", "mechanical_bearing", "mechanical_piston", "rope_pulley", "elevator_pulley",
        "gantry_carriage", "linear_chassis", "radial_chassis", "cart_assembler",
        "track", "track_station", "controls",
        "andesite_casing", "copper_casing", "brass_casing", "railway_casing", "industrial_iron_block",
    ]
    item_models = [
        "andesite_alloy", "raw_zinc", "zinc_ingot", "zinc_nugget",
        "brass_ingot", "brass_nugget", "copper_nugget",
        "crushed_raw_iron", "crushed_raw_copper", "crushed_raw_gold", "crushed_raw_zinc",
        "iron_sheet", "copper_sheet", "golden_sheet", "brass_sheet", "sturdy_sheet",
        "wheat_flour", "dough", "cinder_flour", "powdered_obsidian",
        "rose_quartz", "polished_rose_quartz", "electron_tube", "precision_mechanism",
        "propeller", "whisk", "brass_hand", "blaze_cake", "experience_nugget",
        "pulp", "cardboard", "builders_tea",
        "wrench", "sand_paper", "red_sand_paper", "super_glue",
        "copper_diving_helmet", "copper_backtank", "copper_diving_boots",
        "extendo_grip", "potato_cannon", "schematic_and_quill", "empty_schematic", "schedule",
    ]

    for name in block_models:
        write_json(os.path.join(items_dir, f"{name}.json"), {
            "model": {"type": "minecraft:model", "model": f"cogworks:block/{name}"}
        })

    for name in item_models:
        write_json(os.path.join(items_dir, f"{name}.json"), {
            "model": {"type": "minecraft:model", "model": f"cogworks:item/{name}"}
        })

    write_json(os.path.join(items_dir, "engineers_goggles.json"), {
        "model": {
            "type": "minecraft:select",
            "property": "minecraft:display_context",
            "cases": [
                {
                    "when": "head",
                    "model": {
                        "type": "minecraft:model",
                        "model": "cogworks:block/engineers_goggles_worn",
                    },
                }
            ],
            "fallback": {
                "type": "minecraft:model",
                "model": "cogworks:item/engineers_goggles",
            },
        }
    })


if __name__ == "__main__":
    generate_textures()
    generate_models()
    generate_item_definitions()
    print(f"Generated Gearhaven / Cogworks 26.3 resource pack assets in {ASSETS_DIR}")
