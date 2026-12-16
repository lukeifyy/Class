# Testing report - Phase 1

Honest status. "Verified" means I executed it. Nothing here was run on a live Paper server or any Minecraft client.

## Environment used for verification
* JDK 25.0.5 (javac + java) in a sandbox without access to Maven Central / PaperMC repos.
* Compiled against a **reference API jar for 26.3 (`26.3.build.27-alpha`) taken from a third-party Paper fork**, plus Guava 32 and a
  stub of the JetBrains annotations. This is the best available proxy for the official `paper-api`, but it is an *alpha* build:
  signatures in the final 26.3 API could differ. **`mvn clean package` itself has not been run.**

## Verified (executed)
| Check | Result |
|---|---|
| Whole project compiles with `javac --release 25 -Xlint:all` against the reference API | PASS, 0 warnings from project code |
| API calls used exist (`ItemMeta#setItemModel`, `setHideTooltip`, `setEnchantmentGlintOverride`, `Registry.PARTICLE_TYPE`, `Attribute.MAX_HEALTH`, `PlayerMoveEvent#hasChangedBlock`, `Inventory#getHolder(boolean)`, Adventure `ResourcePackRequest`) | PASS (compiled) |
| SQLite storage: create, save, load round-trip of all fields, reset removes rows, ordered writes | PASS (real sqlite-jdbc 3.49.1 as bundled with Paper) |
| Class tree: exactly 10 / 20 / 40, each class 2 passives + 4 skills + 2 evolutions x 2 finals, all spec names present | PASS |
| `gui.yml` <-> pack consistency: 49 background glyphs map to the right textures in `font/gui.json`; 103 icons each have texture + item definition + model; all fallback materials exist | PASS |
| Title glyph spacing: shift characters decompose to exactly the requested pixel offsets (-8, -169, -511, +300 ...) using the pack's real advances | PASS |
| EXP curve: level 50 = 97,238 total EXP, level 100 = 519,501 (defaults) | PASS (arithmetic only) |

## NOT verified (needs your server / client)
| Area | Why / what to check |
|---|---|
| `mvn clean package` with the real `paper-api` | Not runnable here. Send me any compiler errors. |
| Plugin enable/disable on Paper 26.3, `api-version: '26.3'` accepted | Not run |
| Menu rendering: background alignment, `ascent`, title text colour/position, vanilla "Inventory" label legibility | Needs a modern client. Placeholder art was designed to the vanilla 176x222 geometry but never seen in-game |
| `pack.mcmeta` format numbers for 26.3 (`min_format [90,0]`, `max_format [97,99]`) | From third-party sources; verify against your client |
| `item_model` icons, item-definition JSON format on 26.3 | Not loaded in a client |
| Pack delivery (`sendResourcePacks`) and status events | Not run |
| Eaglercraft: plain-menu fallback, ViaVersion detection (`getPlayerVersion`), window-title length limits | Needs an Eagler client; untested |
| Anti-farm rules, EXP numbers, actionbar feedback in real combat | Logic written, not exercised in-game |
| Class switching restrictions, evolution confirm flow, double-click safety | Not exercised in-game |
| Disconnect / rejoin / restart persistence under real login flow (prelogin load, quit save) | Storage layer verified; event wiring not run |
| Commands and tab completion, offline `/classadmin` edits | Not run |

## Known limitations of Phase 1
* Skills, ultimates, hotbar, mechanic meters, quests, title selection, LuckPerms/PlaceholderAPI/TAB/Vault, awakening
  cinematics, Vanish and the Mage affinity bridge are **not implemented yet** (see README roadmap). Menu buttons for them say so.
* GUI text (button names/lore) is in code; artwork, icons, layouts and sounds are configurable.
* Vehicles: AFK detection uses the player location, so passengers of fast vehicles may be treated as moving.

## Fix log
* **Pack icons showed black/pink (reported after first in-game test):** icon textures were in `textures/gui/...`, but Minecraft only
  stitches item textures from `textures/item/`. Moved to `textures/item/gui/<group>/` and updated every model. All 103 model -> texture
  links verified to resolve on disk. Re-test in a client is still needed.
