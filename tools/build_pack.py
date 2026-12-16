#!/usr/bin/env python3
"""AsuraMC class resource pack helper (Python 3, standard library only).

Run from anywhere:   python3 tools/build_pack.py

1. For every PNG in assets/asura/textures/item/gui/{classes,evolutions,skills,quests,titles,buttons}/ it creates the
   item definition and model the plugin needs (only if missing, existing files are never overwritten).
2. Zips the pack to  AsuraMC-Class-ResourcePack.zip  (pack.mcmeta at the zip root).
3. Prints the SHA-1 you paste into resourcepack.yml.

Adding a new icon:  drop  my_icon.png  into the right folder, run this script, then reference
"asura:gui/<folder>/my_icon" in gui.yml. No Java rebuild is needed.
"""
import hashlib, json, os, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
PACK = os.path.join(HERE, "..", "AsuraMC-Class-ResourcePack")
NS = "asura"
GROUPS = ["classes", "evolutions", "skills", "quests", "titles", "buttons"]


def write_if_missing(path, obj):
    if os.path.exists(path):
        return False
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2)
    return True


def main():
    created = 0
    for g in GROUPS:
        d = os.path.join(PACK, "assets", NS, "textures", "item", "gui", g)
        if not os.path.isdir(d):
            continue
        for fn in sorted(os.listdir(d)):
            if not fn.lower().endswith(".png"):
                continue
            n = fn[:-4]
            created += write_if_missing(os.path.join(PACK, "assets", NS, "items", "gui", g, n + ".json"),
                                        {"model": {"type": "minecraft:model", "model": f"{NS}:item/gui/{g}/{n}"}})
            created += write_if_missing(os.path.join(PACK, "assets", NS, "models", "item", "gui", g, n + ".json"),
                                        {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/gui/{g}/{n}"}})
    print(f"created {created} missing item/model files")

    out = os.path.abspath(os.path.join(PACK, "..", "AsuraMC-Class-ResourcePack.zip"))
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        for root, _, files in os.walk(PACK):
            for fn in sorted(files):
                full = os.path.join(root, fn)
                rel = os.path.relpath(full, PACK).replace(os.sep, "/")
                if rel == "README.md":
                    continue
                z.write(full, rel)
    sha1 = hashlib.sha1(open(out, "rb").read()).hexdigest()
    print("wrote", out)
    print("sha1 :", sha1)
    print("Upload the zip to a direct-download URL, then set resourcepack.url / resourcepack.sha1 in resourcepack.yml.")


if __name__ == "__main__":
    main()
