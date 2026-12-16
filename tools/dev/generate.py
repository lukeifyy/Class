# -*- coding: utf-8 -*-
import json, os, sys, math, random
import yaml
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(__file__))
from data import C, BASE_SKILL_LEVELS

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = f"{ROOT}/src/main/resources"
PACK = f"{ROOT}/AsuraMC-Class-ResourcePack"
NS = "asura"

GOLD = (201, 162, 75)
GOLD_D = (125, 99, 48)


def hex2rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))


def w(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)


def dump(obj):
    return yaml.dump(obj, sort_keys=False, allow_unicode=False, default_flow_style=False, width=1000)


# ------------------------------------------------------------------ classes.yml
def build_classes_yml():
    out = {}
    for c in C:
        evos = {}
        for f in c["firsts"]:
            finals = {x["id"]: {"name": x["name"], "ultimate": x["ult"], "description": x["desc"]} for x in f["finals"]}
            evos[f["id"]] = {
                "name": f["name"], "description": f["desc"],
                "skills": [{"name": n, "level": l} for n, l in f["skills"]],
                "ultimate": f["ult"], "finals": finals}
        out[c["id"]] = {
            "name": c["name"], "role": c["role"], "color": c["color"], "accent-color": c["accent"],
            "description": c["desc"],
            "mechanic": {"name": c["mech"][0], "description": c["mech"][1]},
            "passives": [{"name": n, "unlock-level": l, "description": d} for n, l, d in c["passives"]],
            "base-skills": [{"name": n, "level": BASE_SKILL_LEVELS[i]} for i, n in enumerate(c["skills"])],
            "base-ultimate": {"name": c["ult"], "level": 30},
            "evolutions": evos}
    header = ("# AsuraClass - class tree (10 starting classes / 20 first evolutions / 40 final evolutions)\n"
              "# Names, roles, colours and descriptions are editable. IDs (the keys) must not change once players have data.\n"
              "# Colours are hex. Skill mechanics themselves live in skills.yml (added in a later phase).\n\n")
    return header + dump({"classes": out})


# ------------------------------------------------------------------ layouts / glyph registry
LAYOUTS = {
    "hub": {"rows": 6, "slots": {"banner": 4, "profile": 20, "skills": 22, "evolutions": 24, "quests": 38,
                                  "titles": 40, "info": 42, "select": 45, "close": 49}},
    "class_select": {"rows": 6, "slots": {"header": 4, "back": 49,
                                           "classes": [18, 20, 22, 24, 26, 36, 38, 40, 42, 44]}},
    "profile": {"rows": 6, "slots": {"class": 13, "level": 20, "exp": 22, "evolution": 24, "mechanic": 38,
                                      "stats": 40, "title": 42, "select": 45, "back": 49}},
    "info": {"rows": 6, "slots": {"icon": 4, "description": 20, "passives": 22, "mechanic": 24,
                                   "evolution_a": 38, "skills": 40, "evolution_b": 42, "back": 49}},
    "evolutions": {"rows": 6, "slots": {"root": 4, "first_a": 20, "first_b": 24, "final_a1": 37, "final_a2": 39,
                                         "final_b1": 41, "final_b2": 43, "info": 45, "back": 49}},
    "confirm": {"rows": 3, "slots": {"icon": 13, "confirm": 11, "cancel": 15}},
    # reserved for later phases (grid of 7x4 content cells)
    "skills": {"rows": 6, "slots": {"back": 49}},
    "quests": {"rows": 6, "slots": {"back": 49}},
    "titles": {"rows": 6, "slots": {"back": 49}},
}
GRID_PLACEHOLDER = [10 + r * 9 + c for r in (0, 1, 2, 3) for c in range(7)]
BASE_BG = ["hub", "class_select", "profile", "info", "evolutions", "skills", "quests", "titles", "confirm"]
VARIANT_BG = ["profile", "info", "evolutions", "skills"]


def bg_keys():
    keys = list(BASE_BG)
    for v in VARIANT_BG:
        for c in C:
            keys.append(f"{v}_{c['id']}")
    return keys


def glyph_for(i):
    return chr(0xE000 + i)


def used_slots(menu):
    s = LAYOUTS[menu]["slots"]
    out = []
    for v in s.values():
        out.extend(v if isinstance(v, list) else [v])
    if menu in ("skills", "quests", "titles"):
        out.extend(GRID_PLACEHOLDER)
    return out


# ------------------------------------------------------------------ icon registry
BUTTONS = ["back", "close", "confirm", "cancel", "locked", "profile", "skills", "evolutions", "quests", "titles",
           "info", "select", "prev", "next", "blank", "unlocked", "selected", "ultimate", "warning", "check"]
QUEST_ICONS = ["story", "daily", "weekly", "complete", "locked", "claim"]
TITLE_ICONS = ["unlocked", "locked", "selected", "reset"]
SKILL_ICONS = ["locked", "ultimate", "passive"]

BUTTON_FALLBACK = {
    "back": "ARROW", "close": "BARRIER", "confirm": "LIME_DYE", "cancel": "RED_DYE", "locked": "IRON_BARS",
    "profile": "PLAYER_HEAD", "skills": "NETHERITE_SWORD", "evolutions": "NETHER_STAR", "quests": "WRITABLE_BOOK",
    "titles": "NAME_TAG", "info": "BOOK", "select": "COMPASS", "prev": "ARROW", "next": "ARROW",
    "blank": "BLACK_STAINED_GLASS_PANE", "unlocked": "LIME_DYE", "selected": "NETHER_STAR", "ultimate": "NETHER_STAR",
    "warning": "TNT", "check": "LIME_DYE"}


def build_gui_yml():
    keys = bg_keys()
    backgrounds = {}
    for i, k in enumerate(keys):
        backgrounds[k] = {"glyph": glyph_for(i), "texture": f"{NS}:gui/backgrounds/{k}", "advance": 177}
    icons = {"classes": {}, "evolutions": {}, "buttons": {}, "quests": {}, "titles": {}, "skills": {}}
    for c in C:
        icons["classes"][c["id"]] = {"model": f"{NS}:gui/classes/{c['id']}", "fallback": c["fallback"]}
        for f in c["firsts"]:
            icons["evolutions"][f["id"]] = {"model": f"{NS}:gui/evolutions/{f['id']}", "fallback": c["fallback"]}
            for x in f["finals"]:
                icons["evolutions"][x["id"]] = {"model": f"{NS}:gui/evolutions/{x['id']}", "fallback": c["fallback"]}
    for b in BUTTONS:
        icons["buttons"][b] = {"model": f"{NS}:gui/buttons/{b}", "fallback": BUTTON_FALLBACK[b]}
    for q in QUEST_ICONS:
        icons["quests"][q] = {"model": f"{NS}:gui/quests/{q}", "fallback": "WRITABLE_BOOK"}
    for t in TITLE_ICONS:
        icons["titles"][t] = {"model": f"{NS}:gui/titles/{t}", "fallback": "NAME_TAG"}
    for s in SKILL_ICONS:
        icons["skills"][s] = {"model": f"{NS}:gui/skills/{s}", "fallback": "NETHER_STAR"}

    menus = {}
    for m, v in LAYOUTS.items():
        menus[m] = {"rows": v["rows"], "title": TITLES[m], "slots": v["slots"]}

    top = {
        "gui": {
            "mode": "auto",
            "font": f"{NS}:gui",
            "title-color": "#E8C872",
            "plain-title-max-length": 24,
            "fallback": {"enabled": True, "filler-material": "BLACK_STAINED_GLASS_PANE"},
            "sounds": {"open": "block.ender_chest.open", "click": "ui.button.click", "back": "ui.button.click",
                       "confirm": "entity.player.levelup", "deny": "entity.villager.no"},
            "shift": {"negative-base": "\uF000", "positive-base": "\uF200", "bits": 9},
            "backgrounds": backgrounds,
            "menus": menus,
            "icons": icons,
        }
    }
    header = ("# AsuraClass - GUI configuration\n"
              "#\n"
              "# backgrounds.<name>.glyph   : the private-use character that the pack's font file maps to the background image.\n"
              "#                              It MUST match assets/asura/font/gui.json in the resource pack.\n"
              "# backgrounds.<name>.advance : opaque pixel width of the background art + 1 (176 px art -> 177).\n"
              "# icons.<group>.<name>.model : item_model id the resource pack supplies (assets/asura/items/<path>.json).\n"
              "# icons.<group>.<name>.fallback : vanilla material shown when the player has no resource pack / uses a legacy client.\n"
              "# menus.<name>.slots         : slot numbers for each element. Change these when you redraw a background.\n"
              "#\n"
              "# No Java changes or rebuilds are needed to change any of this - edit and run /classadmin reload.\n\n")
    return header + dump(top)


TITLES = {"hub": "Class Menu", "class_select": "Choose Your Class", "profile": "Class Profile",
          "info": "Class Information", "evolutions": "Evolution Tree", "confirm": "Confirm",
          "skills": "Skills", "quests": "Class Quests", "titles": "Class Titles"}


def build_resourcepack_yml():
    return """# AsuraClass - resource pack delivery (GUI only)
#
# The pack is GUI-only: backgrounds, icons, fonts. It never touches weapons, armour, mobs or players.
# The plugin works fully without the pack (vanilla item icons + coloured text menus are used instead).

resourcepack:
  # plugin   = AsuraClass sends the pack from the url below when a player joins.
  # external = you deliver the pack some other way (server.properties, another plugin).
  #            The plugin then ASSUMES it is loaded (see assume-loaded).
  # none     = never send; players install the pack manually. The plugin only uses the pack GUI for players
  #            whose client reports SUCCESSFULLY_LOADED for any pack (or who force it with /class gui pack).
  delivery: none

  url: ""
  # 40 hex characters. Printed by tools/build_pack.py when it zips the pack.
  sha1: ""
  # Stable UUID identifying this pack so it is replaced (not duplicated) on update. Change it when you ship a new pack.
  pack-id: "6f1c8a52-3f7e-4b0e-9a55-0b8d1c2e7a10"
  required: false
  prompt: "<gold>AsuraMC</gold> <gray>class menu artwork (optional)</gray>"
  send-delay-ticks: 40
  # Skip sending to legacy clients (Eaglercraft / very old versions) that cannot render the pack.
  skip-legacy-clients: true
  # Used with delivery: external. If true, players are treated as having the pack unless they chose /class gui plain.
  assume-loaded: false

  # Client protocol numbers below this are treated as legacy and always get plain menus.
  # 735 = Minecraft 1.16 (first version with custom fonts in JSON text). Requires ViaVersion to be installed to detect;
  # otherwise use /class gui plain (players) or the asuraclass.gui.plain permission.
  legacy-protocol-cutoff: 735

  messages:
    declined: "<gray>You are using the standard menu. Run <white>/class pack</white> to load the AsuraMC artwork.</gray>"
    failed: "<gray>The menu artwork failed to load - using the standard menu instead.</gray>"
"""


# ------------------------------------------------------------------ art
def font(size):
    try:
        return ImageFont.load_default(size=size)
    except Exception:
        return ImageFont.load_default()


def vgrad(img, box, top, bottom):
    d = ImageDraw.Draw(img)
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        t = (y - y0) / max(1, (y1 - y0 - 1))
        d.line([(x0, y), (x1 - 1, y)], fill=mix(top, bottom, t) + (255,))


def draw_background(key, accent_hex, kind, rows):
    W, H = 176, (222 if rows == 6 else 166)
    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    acc = hex2rgb(accent_hex)
    vgrad(img, (0, 0, W, H), (24, 20, 33), (10, 9, 15))
    d = ImageDraw.Draw(img)
    rnd = random.Random(key)
    for _ in range(220):  # faint starfield texture
        x, y = rnd.randrange(3, W - 3), rnd.randrange(3, H - 3)
        d.point((x, y), fill=mix((24, 20, 33), (120, 110, 150), rnd.random() * 0.35) + (255,))
    # border: dark, gold, dark, muted gold
    d.rectangle((0, 0, W - 1, H - 1), outline=(5, 4, 10, 255))
    d.rectangle((1, 1, W - 2, H - 2), outline=GOLD + (255,))
    d.rectangle((2, 2, W - 3, H - 3), outline=(30, 24, 18, 255))
    d.rectangle((3, 3, W - 4, H - 4), outline=GOLD_D + (255,))
    # corner diamonds
    for cx, cy in ((4, 4), (W - 5, 4), (4, H - 5), (W - 5, H - 5)):
        d.polygon([(cx, cy - 3), (cx + 3, cy), (cx, cy + 3), (cx - 3, cy)], fill=GOLD + (255,))
    # title band
    d.rectangle((5, 5, W - 6, 15), fill=(30, 26, 42, 255))
    d.line((5, 16, W - 6, 16), fill=acc + (255,))
    d.line((5, 15, W - 6, 15), fill=mix(acc, (0, 0, 0), 0.55) + (255,))

    menu = key.split("_")[0] if key not in LAYOUTS else key
    for m in LAYOUTS:
        if key == m or key.startswith(m + "_"):
            menu = m
    slots = used_slots(menu)
    # content slots (container area)
    rim = mix(acc, (0, 0, 0), 0.35)
    for s in slots:
        r, c = divmod(s, 9)
        x, y = 7 + 18 * c, 17 + 18 * r
        d.rectangle((x, y, x + 17, y + 17), fill=(22, 19, 31, 255), outline=rim + (255,))
        d.rectangle((x + 1, y + 1, x + 16, y + 16), outline=(40, 35, 55, 255))
    # connector lines for the evolution tree
    if menu == "evolutions":
        def cen(s):
            r, c = divmod(s, 9)
            return (7 + 18 * c + 9, 17 + 18 * r + 9)
        s = LAYOUTS["evolutions"]["slots"]
        for a, b in ((s["root"], s["first_a"]), (s["root"], s["first_b"]),
                     (s["first_a"], s["final_a1"]), (s["first_a"], s["final_a2"]),
                     (s["first_b"], s["final_b1"]), (s["first_b"], s["final_b2"])):
            (x0, y0), (x1, y1) = cen(a), cen(b)
            ym = (y0 + y1) // 2
            d.line([(x0, y0 + 9), (x0, ym), (x1, ym), (x1, y1 - 9)], fill=GOLD_D + (255,))
    # player inventory area (only chest-6 / chest-3 layouts)
    inv_top = 140 if rows == 6 else 84
    lab_y = inv_top - 12
    d.rectangle((5, lab_y, W - 6, lab_y + 10), fill=(184, 174, 150, 255))
    d.line((5, lab_y - 1, W - 6, lab_y - 1), fill=GOLD_D + (255,))
    for r in range(3):
        for c in range(9):
            x, y = 7 + 18 * c, inv_top - 1 + 18 * r
            d.rectangle((x, y, x + 17, y + 17), fill=(18, 16, 26, 255), outline=(52, 46, 70, 255))
    for c in range(9):
        x, y = 7 + 18 * c, inv_top + 58 - 1
        d.rectangle((x, y, x + 17, y + 17), fill=(18, 16, 26, 255), outline=(52, 46, 70, 255))
    return img


def rounded_plate(img, size, top, bottom, ring):
    d = ImageDraw.Draw(img)
    s = size
    vgrad(img, (1, 1, s - 1, s - 1), top, bottom)
    # clip corners
    for (cx, cy) in ((0, 0), (s - 1, 0), (0, s - 1), (s - 1, s - 1)):
        d.point((cx, cy), fill=(0, 0, 0, 0))
    d.rectangle((0, 0, s - 1, s - 1), outline=(0, 0, 0, 0))
    d.rectangle((1, 1, s - 2, s - 2), outline=GOLD + (255,))
    d.rectangle((2, 2, s - 3, s - 3), outline=ring + (255,))
    for (cx, cy) in ((1, 1), (s - 2, 1), (1, s - 2), (s - 2, s - 2)):
        d.point((cx, cy), fill=(0, 0, 0, 0))


def make_class_icon(path, primary_hex, accent_hex, letter, tier):
    S = 32
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    p, a = hex2rgb(primary_hex), hex2rgb(accent_hex)
    rounded_plate(img, S, mix((12, 10, 18), a, 0.45), mix((8, 7, 12), a, 0.15), mix(p, (0, 0, 0), 0.4))
    d = ImageDraw.Draw(img)
    f = font(20)
    bb = d.textbbox((0, 0), letter, font=f)
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    tx, ty = (S - tw) // 2 - bb[0], (S - th) // 2 - bb[1] - (1 if tier else 0)
    for ox, oy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
        d.text((tx + ox, ty + oy), letter, font=f, fill=(0, 0, 0, 255))
    d.text((tx, ty), letter, font=f, fill=p + (255,))
    for i in range(tier):
        cx = S // 2 + (i - (tier - 1) / 2) * 6
        cx = int(cx)
        cy = S - 5
        d.polygon([(cx, cy - 2), (cx + 2, cy), (cx, cy + 2), (cx - 2, cy)], fill=GOLD + (255,))
    img.save(path)


def plate(S=32, tone=(30, 26, 44)):
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    rounded_plate(img, S, mix(tone, (0, 0, 0), 0.0), mix(tone, (0, 0, 0), 0.6), GOLD_D)
    return img, ImageDraw.Draw(img)


def make_button(path, name):
    S = 32
    if name == "blank":
        Image.new("RGBA", (16, 16), (0, 0, 0, 0)).save(path)
        return
    ink = (232, 222, 190, 255)
    red, green = (220, 60, 70, 255), (80, 210, 120, 255)
    tone = {"close": (60, 20, 24), "cancel": (60, 20, 24), "confirm": (18, 52, 32), "check": (18, 52, 32),
            "warning": (70, 20, 20)}.get(name, (30, 26, 44))
    img, d = plate(S, tone)
    c = S // 2
    if name in ("back", "prev"):
        d.polygon([(9, c), (20, 8), (20, 24)], fill=ink)
    elif name == "next":
        d.polygon([(23, c), (12, 8), (12, 24)], fill=ink)
    elif name in ("close", "cancel"):
        d.line((9, 9, 23, 23), fill=red, width=3); d.line((23, 9, 9, 23), fill=red, width=3)
    elif name in ("confirm", "check"):
        d.line((8, 17, 14, 23), fill=green, width=3); d.line((14, 23, 24, 9), fill=green, width=3)
    elif name == "locked":
        d.rectangle((10, 15, 22, 25), fill=ink)
        d.arc((11, 7, 21, 19), 180, 360, fill=ink, width=2)
        d.rectangle((15, 19, 17, 22), fill=(30, 26, 44, 255))
    elif name == "profile":
        d.ellipse((12, 7, 20, 15), fill=ink); d.pieslice((8, 16, 24, 32), 180, 360, fill=ink)
    elif name == "skills":
        d.line((9, 23, 23, 9), fill=ink, width=3); d.line((8, 17, 15, 24), fill=GOLD + (255,), width=2)
        d.line((6, 26, 10, 22), fill=GOLD + (255,), width=2)
    elif name == "evolutions":
        d.line((16, 9, 10, 23), fill=GOLD_D + (255,), width=1); d.line((16, 9, 22, 23), fill=GOLD_D + (255,), width=1)
        for (x, y) in ((16, 9), (10, 23), (22, 23)):
            d.ellipse((x - 3, y - 3, x + 3, y + 3), fill=ink)
    elif name == "quests":
        d.rectangle((9, 8, 23, 24), fill=ink)
        for y in (12, 16, 20):
            d.line((12, y, 20, y), fill=(60, 50, 40, 255))
    elif name == "titles":
        d.polygon([(8, 22), (8, 12), (13, 17), (16, 9), (19, 17), (24, 12), (24, 22)], fill=GOLD + (255,))
        d.rectangle((8, 22, 24, 24), fill=GOLD + (255,))
    elif name == "info":
        d.ellipse((14, 7, 18, 11), fill=ink); d.rectangle((14, 13, 18, 24), fill=ink)
    elif name == "select":
        d.rectangle((8, 10, 19, 22), outline=ink, width=2); d.rectangle((13, 8, 24, 20), outline=GOLD + (255,), width=2)
    elif name in ("unlocked",):
        d.ellipse((9, 9, 23, 23), outline=green, width=3)
    elif name in ("selected", "ultimate"):
        pts = []
        for i in range(10):
            r = 10 if i % 2 == 0 else 4.5
            ang = -math.pi / 2 + i * math.pi / 5
            pts.append((c + r * math.cos(ang), c + r * math.sin(ang)))
        d.polygon(pts, fill=GOLD + (255,))
    elif name == "warning":
        d.polygon([(16, 7), (25, 24), (7, 24)], outline=(255, 200, 70, 255), width=2)
        d.rectangle((15, 12, 17, 18), fill=(255, 200, 70, 255)); d.rectangle((15, 20, 17, 22), fill=(255, 200, 70, 255))
    img.save(path)


def make_misc(path, group, name):
    S = 32
    img, d = plate(S)
    ink = (232, 222, 190, 255)
    c = S // 2
    if group == "quests":
        col = {"story": (120, 160, 255), "daily": (110, 220, 140), "weekly": (255, 170, 80),
               "complete": (110, 220, 140), "locked": (140, 140, 150), "claim": (255, 215, 90)}[name]
        d.rectangle((9, 8, 23, 24), fill=col + (255,))
        for y in (12, 16, 20):
            d.line((12, y, 20, y), fill=(25, 22, 35, 255))
        if name == "complete":
            d.line((11, 17, 15, 21), fill=(20, 60, 30, 255), width=3); d.line((15, 21, 23, 11), fill=(20, 60, 30, 255), width=3)
        if name == "locked":
            d.rectangle((13, 15, 19, 22), fill=(25, 22, 35, 255))
        if name == "claim":
            d.ellipse((11, 11, 21, 21), outline=(25, 22, 35, 255), width=2)
    elif group == "titles":
        col = {"unlocked": (110, 220, 140), "locked": (140, 140, 150), "selected": GOLD, "reset": (220, 90, 90)}[name]
        d.polygon([(8, 22), (8, 12), (13, 17), (16, 9), (19, 17), (24, 12), (24, 22)], fill=col + (255,))
        d.rectangle((8, 22, 24, 24), fill=col + (255,))
    elif group == "skills":
        col = {"locked": (140, 140, 150), "ultimate": GOLD, "passive": (120, 160, 255)}[name]
        d.polygon([(c, 6), (c + 9, c), (c, 26), (c - 9, c)], fill=col + (255,))
    img.save(path)


def build_pack():
    # ----- backgrounds
    keys = bg_keys()
    cls_by_id = {c["id"]: c for c in C}
    for k in keys:
        accent = "#C9A24B"
        base = k
        for v in VARIANT_BG:
            if k.startswith(v + "_"):
                accent = cls_by_id[k[len(v) + 1:]]["color"]
                base = v
        rows = LAYOUTS[base]["rows"] if base in LAYOUTS else 6
        img = draw_background(k, accent, base, rows)
        p = f"{PACK}/assets/{NS}/textures/gui/backgrounds/{k}.png"
        os.makedirs(os.path.dirname(p), exist_ok=True)
        img.save(p)
    # ----- icons
    for c in C:
        d_ = f"{PACK}/assets/{NS}/textures/item/gui/classes"
        os.makedirs(d_, exist_ok=True)
        make_class_icon(f"{d_}/{c['id']}.png", c["color"], c["accent"], c["name"][0], 0)
        e_ = f"{PACK}/assets/{NS}/textures/item/gui/evolutions"
        os.makedirs(e_, exist_ok=True)
        for f in c["firsts"]:
            make_class_icon(f"{e_}/{f['id']}.png", c["color"], c["accent"], f["name"][0], 1)
            for x in f["finals"]:
                make_class_icon(f"{e_}/{x['id']}.png", c["color"], c["accent"], x["name"][0], 2)
    bd = f"{PACK}/assets/{NS}/textures/item/gui/buttons"
    os.makedirs(bd, exist_ok=True)
    for b in BUTTONS:
        make_button(f"{bd}/{b}.png", b)
    for group, names in (("quests", QUEST_ICONS), ("titles", TITLE_ICONS), ("skills", SKILL_ICONS)):
        gd = f"{PACK}/assets/{NS}/textures/item/gui/{group}"
        os.makedirs(gd, exist_ok=True)
        for n in names:
            make_misc(f"{gd}/{n}.png", group, n)

    # ----- font
    advances = {}
    for k in range(9):
        advances[chr(0xF000 + (1 << k))] = -(1 << k)
        advances[chr(0xF200 + (1 << k))] = (1 << k)
    providers = [{"type": "space", "advances": advances}]
    for i, k in enumerate(keys):
        providers.append({"type": "bitmap", "file": f"{NS}:gui/backgrounds/{k}.png", "ascent": 13, "height": 256,
                          "chars": [glyph_for(i)]})
    w(f"{PACK}/assets/{NS}/font/gui.json", json.dumps({"providers": providers}, indent=2))

    # ----- pack.mcmeta
    w(f"{PACK}/pack.mcmeta", json.dumps({"pack": {
        "description": "AsuraMC - Class GUI artwork",
        "min_format": [90, 0], "max_format": [97, 99]}}, indent=2))

    # ----- item definitions / models for every icon texture
    gen_items()


def gen_items():
    tex_root = f"{PACK}/assets/{NS}/textures/item/gui"
    for group in ("classes", "evolutions", "skills", "quests", "titles", "buttons"):
        gdir = f"{tex_root}/{group}"
        if not os.path.isdir(gdir):
            continue
        for fn in sorted(os.listdir(gdir)):
            if not fn.endswith(".png"):
                continue
            n = fn[:-4]
            w(f"{PACK}/assets/{NS}/items/gui/{group}/{n}.json", json.dumps(
                {"model": {"type": "minecraft:model", "model": f"{NS}:item/gui/{group}/{n}"}}, indent=2))
            w(f"{PACK}/assets/{NS}/models/item/gui/{group}/{n}.json", json.dumps(
                {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/gui/{group}/{n}"}}, indent=2))


if __name__ == "__main__":
    w(f"{RES}/classes.yml", build_classes_yml())
    w(f"{RES}/gui.yml", build_gui_yml())
    w(f"{RES}/resourcepack.yml", build_resourcepack_yml())
    build_pack()
    print("generated", len(bg_keys()), "backgrounds")
