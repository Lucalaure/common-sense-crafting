"""Render Minecraft-style recipe GUIs from the 1.21.1 client jar's own textures."""
import json, math, sys, zipfile, io, glob, os
from PIL import Image, ImageDraw

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = glob.glob(os.path.expanduser(r"~\.gradle\caches\fabric-loom\minecraftMaven\net\minecraft\minecraft-clientonly\1.21.1-loom.mappings.1_21_1.layered+hash.2198-v2\*.jar"))[0]
OUT = os.path.join(REPO, "curseforge", "screenshots")
os.makedirs(OUT, exist_ok=True)
Z = zipfile.ZipFile(JAR)
RECIPES = os.path.join(REPO, r"src\main\generated\data\commonsensecrafting\recipe")

_cache = {}
def tex(path):
    """path like 'minecraft:block/dirt' or 'gui/container/x' (minecraft)."""
    if ":" not in path: path = "minecraft:" + path
    if path in _cache: return _cache[path]
    ns, p = path.split(":", 1)
    if ns == "minecraft":
        img = Image.open(io.BytesIO(Z.read(f"assets/minecraft/textures/{p}.png"))).convert("RGBA")
    else:
        img = Image.open(os.path.join(REPO, r"src\main\resources\assets", ns, "textures", p + ".png")).convert("RGBA")
    if img.height > img.width and (p.startswith("block/") or p.startswith("item/")):
        img = img.crop((0, 0, img.width, img.width))  # first animation frame
    _cache[path] = img
    return img

def model(path):
    if ":" not in path: path = "minecraft:" + path
    ns, p = path.split(":", 1)
    if ns == "minecraft":
        return json.loads(Z.read(f"assets/minecraft/models/{p}.json"))
    return json.load(open(os.path.join(REPO, r"src\main\generated\assets", ns, "models", p + ".json")))

LANG = json.loads(Z.read("assets/minecraft/lang/en_us.json"))
LANG.update(json.load(open(os.path.join(REPO, r"src\main\generated\assets\commonsensecrafting\lang\en_us.json"))))
def name(item):
    ns, p = (item if ":" in item else "minecraft:" + item).split(":")
    return LANG.get(f"item.{ns}.{p}") or LANG.get(f"block.{ns}.{p}") or p

TINT = {"grass_block": 0x91BD59, "short_grass": 0x91BD59, "spruce_leaves": 0x619961}

def resolve(item):
    ns, p = (item if ":" in item else "minecraft:" + item).split(":")
    m = model(f"{ns}:item/{p}")
    textures, elements, chain = {}, None, []
    while True:
        chain.append(m)
        for k, v in m.get("textures", {}).items():
            textures.setdefault(k, v)
        if elements is None and "elements" in m: elements = m["elements"]
        par = m.get("parent")
        if not par or par.startswith("builtin/"):
            gen = par == "builtin/generated"
            break
        par = par.replace("minecraft:", "")
        if par in ("item/generated", "item/handheld"): gen = True; break
        m = model(par)
    def rt(v):
        while v.startswith("#"): v = textures[v[1:]]
        return v
    return gen, {k: v for k, v in textures.items()}, elements, rt

def tinted(img, color):
    r, g, b = (color >> 16) & 255, (color >> 8) & 255, color & 255
    px = img.copy(); d = px.load()
    for y in range(px.height):
        for x in range(px.width):
            R, G, B, A = d[x, y]; d[x, y] = (R * r // 255, G * g // 255, B * b // 255, A)
    return px

def shade(img, f):
    if f >= 0.999: return img
    px = img.copy(); d = px.load()
    for y in range(px.height):
        for x in range(px.width):
            R, G, B, A = d[x, y]; d[x, y] = (int(R * f), int(G * f), int(B * f), A)
    return px

def rot(v):
    x, y, z = v[0] - 8, v[1] - 8, v[2] - 8
    a = math.radians(225); x, z = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
    b = math.radians(30); y, z = y * math.cos(b) - z * math.sin(b), y * math.sin(b) + z * math.cos(b)
    return x, y, z

FACES = {  # P00, Pu, Pv, normal, default uv
    "up":    (lambda a, b: ((a[0], b[1], a[2]), (b[0], b[1], a[2]), (a[0], b[1], b[2])), (0, 1, 0), lambda a, b: (a[0], a[2], b[0], b[2])),
    "down":  (lambda a, b: ((a[0], a[1], b[2]), (b[0], a[1], b[2]), (a[0], a[1], a[2])), (0, -1, 0), lambda a, b: (a[0], 16 - b[2], b[0], 16 - a[2])),
    "north": (lambda a, b: ((b[0], b[1], a[2]), (a[0], b[1], a[2]), (b[0], a[1], a[2])), (0, 0, -1), lambda a, b: (16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1])),
    "south": (lambda a, b: ((a[0], b[1], b[2]), (b[0], b[1], b[2]), (a[0], a[1], b[2])), (0, 0, 1), lambda a, b: (a[0], 16 - b[1], b[0], 16 - a[1])),
    "west":  (lambda a, b: ((a[0], b[1], a[2]), (a[0], b[1], b[2]), (a[0], a[1], a[2])), (-1, 0, 0), lambda a, b: (a[2], 16 - b[1], b[2], 16 - a[1])),
    "east":  (lambda a, b: ((b[0], b[1], b[2]), (b[0], b[1], a[2]), (b[0], a[1], b[2])), (1, 0, 0), lambda a, b: (16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1])),
}

def icon(item, G):
    """Render an item icon at 16*G px."""
    S = 16 * G
    gen, textures, elements, rt = resolve(item)
    pid = item.split(":")[-1]
    out = Image.new("RGBA", (S, S))
    if gen or elements is None:
        i = 0
        while f"layer{i}" in textures:
            t = tex(rt(textures[f"layer{i}"]))
            if pid in TINT and i == 0: t = tinted(t, TINT[pid])
            out.alpha_composite(t.resize((S, S), Image.NEAREST)); i += 1
        return out
    quads = []
    for el in elements:
        a, b = el["from"], el["to"]
        for fname, face in el["faces"].items():
            corners, n, duv = FACES[fname]
            rn = rot((n[0] + 8, n[1] + 8, n[2] + 8))
            if rn[2] <= 1e-6: continue
            P = [rot(c) for c in corners(a, b)]
            depth = sum(rot(c)[2] for c in corners(a, b)) / 3 + 0.01 * rn[2]
            quads.append((depth, P, rn, face, duv(a, b)))
    quads.sort(key=lambda q: q[0])
    s = 0.625 * G
    for depth, P, rn, face, duv in quads:
        t = tex(rt(face["texture"]))
        if "tintindex" in face and pid in TINT: t = tinted(t, TINT[pid])
        light = 1.0 if rn[1] > 0.5 else (0.8 if rn[0] < 0 else 0.6)
        t = shade(t, light)
        u0, v0, u1, v1 = face.get("uv", duv)
        W = t.width / 16
        S00, Su, Sv = [(S / 2 + p[0] * s, S / 2 - p[1] * s) for p in P]
        ex, ey = Su[0] - S00[0], Su[1] - S00[1]
        fx, fy = Sv[0] - S00[0], Sv[1] - S00[1]
        det = ex * fy - ey * fx
        if abs(det) < 1e-6: continue
        # screen->(alpha,beta): inverse of [[ex fx],[ey fy]]
        ia, ib, ic, id_ = fy / det, -fx / det, -ey / det, ex / det
        du, dv = (u1 - u0) * W, (v1 - v0) * W
        # tx = u0*W + alpha*du ; ty = v0*W + beta*dv ; alpha = ia*(x-S00x)+ib*(y-S00y)
        A = (du * ia, du * ib, u0 * W - du * (ia * S00[0] + ib * S00[1]),
             dv * ic, dv * id_, v0 * W - dv * (ic * S00[0] + id_ * S00[1]))
        layer = t.transform((S, S), Image.AFFINE, A, resample=Image.NEAREST)
        mask = Image.new("L", (S, S))
        S11 = (Su[0] + fx, Su[1] + fy)
        ImageDraw.Draw(mask).polygon([S00, Su, S11, Sv], fill=255)
        la = layer.getchannel("A"); la = Image.composite(la, Image.new("L", (S, S)), mask)
        layer.putalpha(la)
        out.alpha_composite(layer)
    return out

# ---------- font ----------
FONT = tex("font/ascii")
def glyph_w(ch):
    c = ord(ch)
    if ch == " ": return 3
    gx, gy = (c % 16) * 8, (c // 16) * 8
    d = FONT.load(); w = 0
    for x in range(8):
        for y in range(8):
            if d[gx + x, gy + y][3] > 0: w = x + 1
    return w

def text_w(s): return sum(glyph_w(c) + 1 for c in s)

def draw_text(img, s, x, y, color, G, shadow=True, scale=1.0):
    """x,y in GUI px; renders at G*scale."""
    k = G * scale
    def put(ox, oy, col):
        cx = ox
        for ch in s:
            c = ord(ch) if ord(ch) < 256 else ord("?")
            gx, gy = (c % 16) * 8, (c // 16) * 8
            g = FONT.crop((gx, gy, gx + 8, gy + 8))
            r, gg, b = (col >> 16) & 255, (col >> 8) & 255, col & 255
            solid = Image.new("RGBA", (8, 8), (r, gg, b, 255)); solid.putalpha(g.getchannel("A"))
            sz = max(1, round(8 * k))
            img.alpha_composite(solid.resize((sz, sz), Image.NEAREST), (round(cx * G), round(oy * G)))
            cx += (glyph_w(ch) + 1) * scale
    if shadow:
        sc = ((col := color) >> 2) & 0x3F3F3F
        put(x + scale, y + scale, sc)
    put(x, y, color)

def item_at(img, item, x, y, G, count=1):
    img.alpha_composite(icon(item, G), (x * G, y * G))
    if count > 1:
        s = str(count)
        draw_text(img, s, x + 17 - text_w(s), y + 9, 0xFFFFFF, G)

def gui_crop(path, h=75):
    bg = tex(path).crop((0, 0, 176, 166))
    out = Image.new("RGBA", (176, h + 4))
    out.paste(bg.crop((0, 0, 176, h)), (0, 0))
    out.paste(bg.crop((0, 162, 176, 166)), (0, h))
    return out

# ---------- cards ----------
def card_crafting(title, grid, result, count=1, G=3):
    img = gui_crop("gui/container/crafting_table").resize((176 * G, 79 * G), Image.NEAREST)
    draw_text(img, title, 29, 6, 0x404040, G, shadow=False)
    for r, row in enumerate(grid):
        for c, it in enumerate(row):
            if it: item_at(img, it, 30 + c * 18, 17 + r * 18, G)
    item_at(img, result, 124, 35, G, count)
    return img

def card_furnace(kind, title, inp, result, count=1, fuel="coal", G=3):
    img = gui_crop(f"gui/container/{kind}").resize((176 * G, 79 * G), Image.NEAREST)
    lit = tex(f"gui/sprites/container/{kind}/lit_progress").resize((14 * G, 14 * G), Image.NEAREST)
    arrow = tex(f"gui/sprites/container/{kind}/burn_progress")
    arrow = arrow.resize((24 * G, 16 * G), Image.NEAREST)  # mid-cook
    img.alpha_composite(lit, (56 * G, 36 * G)); img.alpha_composite(arrow, (79 * G, 34 * G))
    draw_text(img, title, 88 - text_w(title) // 2, 6, 0x404040, G, shadow=False)
    item_at(img, inp, 56, 17, G)
    if fuel: item_at(img, fuel, 56, 53, G, 12)
    item_at(img, result, 116, 35, G, count)
    return img

def card_enchant(title, item, label, cost, lapis_cost, G=3):
    img = gui_crop("gui/container/enchanting_table").resize((176 * G, 79 * G), Image.NEAREST)
    draw_text(img, title, 12, 5, 0x404040, G, shadow=False)
    item_at(img, item, 15, 47, G)
    item_at(img, "lapis_lazuli", 35, 47, G, 12)
    slot = tex("gui/sprites/container/enchanting_table/enchantment_slot_highlighted").resize((108 * G, 19 * G), Image.NEAREST)
    img.alpha_composite(slot, (60 * G, 14 * G))
    lv = tex(f"gui/sprites/container/enchanting_table/level_{lapis_cost}").resize((16 * G, 16 * G), Image.NEAREST)
    img.alpha_composite(lv, (61 * G, 15 * G))
    draw_text(img, label, 80, 16, 0xFFFF80, G, shadow=False, scale=0.75)
    draw_text(img, cost, 80 + 86 - text_w(cost), 23, 0x80FF20, G)
    return img

def from_json(rel, title=None, pick=None, G=3):
    r = json.load(open(os.path.join(RECIPES, rel)))
    pick = pick or {}
    def ing(v):
        if isinstance(v, list): v = v[0]
        if "tag" in v: return pick[v["tag"]]
        return v["item"]
    res = r["result"]["id"]; cnt = r["result"].get("count", 1)
    title = title or name(res)
    if r["type"].endswith("crafting_shaped"):
        pat = r["pattern"]
        grid = [[ing(r["key"][ch]) if ch != " " else None for ch in row] for row in pat]
        return card_crafting(title, grid, res, cnt, G)
    if r["type"].endswith("crafting_shapeless"):
        items = [ing(i) for i in r["ingredients"]]
        grid = [items[i:i + 3] for i in range(0, len(items), 3)]
        return card_crafting(title, grid, res, cnt, G)
    if r["type"].endswith("smoking"):
        return card_furnace("smoker", title, ing(r["ingredient"]), res, cnt, G=G)
    raise ValueError(r["type"])

# ---------- sheets ----------
W, H = 1920, 1080
def background():
    d = shade(tex("block/dirt"), 0.25).resize((64, 64), Image.NEAREST)
    bg = Image.new("RGBA", (W, H))
    for y in range(0, H, 64):
        for x in range(0, W, 64): bg.paste(d, (x, y))
    return bg

def sheet(fname, title, subtitle, cards, cols=3, G=3):
    bg = background()
    tw = text_w(title) * 5
    draw_text(bg, title, (W - tw) / 2 / 1, 0, 0xFFFFFF, 1, scale=5) if False else None
    # big title: render at scale 5 px per font px
    tx = (W - text_w(title) * 5) // 2
    draw_text(bg, title, tx, 40, 0xFFFFFF, 1, scale=5)
    sx = (W - text_w(subtitle) * 3) // 2
    draw_text(bg, subtitle, sx, 100, 0xA0A0A0, 1, scale=3)
    cw, ch = cards[0].size
    rows = math.ceil(len(cards) / cols)
    gapx, gapy = 40, 26
    top = 150 + (H - 150 - 30 - rows * ch - (rows - 1) * gapy) // 2
    for i, c in enumerate(cards):
        r, k = divmod(i, cols)
        n_in_row = min(cols, len(cards) - r * cols)
        left = (W - n_in_row * cw - (n_in_row - 1) * gapx) // 2
        bg.alpha_composite(c, (left + k * (cw + gapx), top + r * (ch + gapy)))
    bg.convert("RGB").save(os.path.join(OUT, fname))
    print("wrote", fname)

if __name__ == "__main__":
    WALL = {"minecraft:walls": "minecraft:cobblestone_wall"}
    NUG = {"commonsensecrafting:metal_nuggets": "minecraft:iron_nugget"}

    sheet("01-uncraftable-items.png", "Recipes for Uncraftable Items",
          "Only where an obvious recipe exists. Every recipe can be turned off.", [
        from_json("trident.json"), from_json("totem_of_undying.json"), from_json("bell.json", pick=WALL),
        from_json("chainmail_chestplate.json"), from_json("iron_horse_armor.json"), from_json("diamond_horse_armor.json"),
        from_json("cobweb.json"), from_json("gilded_blackstone.json"), from_json("glow_ink_sac.json"),
    ])
    sheet("02-uncraftable-blocks.png", "Uncraftable Blocks & Chainmail",
          "Grass, mycelium, podzol, calcite, tuff, red sand and a full chainmail set", [
        from_json("grass_block.json"), from_json("mycelium.json"), from_json("podzol.json"),
        from_json("calcite.json"), from_json("tuff.json"), from_json("red_sand.json"),
        from_json("chainmail_helmet.json"), from_json("chainmail_leggings.json"), from_json("chainmail_boots.json"),
    ])
    sheet("03-backports.png", "Backported Recipes",
          "Copied exactly from newer Minecraft versions' vanilla data", [
        from_json("backport/saddle.json", title="Saddle (1.21.6)"), from_json("backport/lead.json", title="Lead (1.21.6)"),
        from_json("backport/name_tag.json", title="Name Tag (26.1)", pick=NUG),
        from_json("backport/lodestone.json", title="Lodestone (1.21.5)"),
        from_json("backport/copper_trapdoor.json", title="Copper Trapdoor (1.21.9)"),
        from_json("backport/bundle.json", title="Bundle (1.21.2)"),
    ])
    sheet("04-useless-items.png", "Uses for Useless Items",
          "Smoke rotten flesh into Cured Flesh, then craft it into leather", [
        from_json("cured_flesh_from_smoking.json", title="Cured Flesh"),
        from_json("leather_from_cured_flesh.json"),
        from_json("sticks_from_dead_bush.json"),
        from_json("bone_meal_from_dead_coral_block.json"),
        from_json("bone_meal_from_dead_coral_fan.json"),
        from_json("bone_meal_from_dead_coral.json"),
    ])
    G = 3
    sheet("05-generated-recipes.png", "Generated Recipes",
          "Built from every loaded recipe at load time, so modded blocks work too", [
        card_crafting("Oak Planks", [["oak_slab", "oak_slab"]], "oak_planks"),
        card_crafting("Stone Bricks", [["stone_brick_stairs"]], "stone_bricks"),
        card_crafting("Cobblestone", [["cobblestone_wall"]], "cobblestone"),
        card_crafting("Quartz", [["quartz_block"]], "quartz", 4),
        card_furnace("blast_furnace", "Blast Furnace", "sand", "glass"),
        card_furnace("blast_furnace", "Blast Furnace", "raw_iron_block", "iron_block"),
        card_furnace("blast_furnace", "Metal Salvage", "iron_chestplate", "iron_nugget", 24),
        card_crafting("Piston", [["oak_planks"] * 3, ["cobbled_deepslate", "iron_ingot", "cobbled_deepslate"],
                                 ["cobbled_deepslate", "redstone", "cobbled_deepslate"]], "piston"),
        card_crafting("Ice", [["packed_ice"]], "ice", 9),
    ])
    sheet("06-enchanting-table.png", "New Enchanting Table Options",
          "Bottle your experience, or enchant a golden apple (50 levels, 15 bookshelves)", [
        card_enchant("Enchant", "glass_bottle", "Fill with experience", "11 XP", 1, G=5),
        card_enchant("Enchant", "golden_apple", "Enchant apple", "50", 3, G=5),
    ], cols=2)

    # logo
    S = 400
    logo = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    bg = background().crop((0, 0, S, S))
    m = Image.new("L", (S, S)); ImageDraw.Draw(m).rounded_rectangle((0, 0, S - 1, S - 1), 50, fill=255)
    logo.paste(bg, (0, 0), m)
    logo.alpha_composite(icon("crafting_table", 18), ((S - 288) // 2, (S - 288) // 2))
    logo.save(os.path.join(REPO, "curseforge", "logo.png"))
    print("wrote logo")
