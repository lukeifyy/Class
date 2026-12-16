# AsuraClass - AsuraMC anime MMORPG class system

**Status: Phase 1 of 6 (foundation + class tree + progression + evolution choices + premium GUI + resource-pack GUI).**
See [Roadmap](#roadmap) and [TESTING_REPORT.md](TESTING_REPORT.md) for exactly what is and is not done or verified.

## Requirements

| | |
|---|---|
| Server | Paper 26.3 (`api-version: 26.3`) |
| Java | 25 |
| Maven | 3.9+ |
| Optional | ViaVersion (detects legacy/Eagler clients -> plain menus). LuckPerms, PlaceholderAPI, TAB, Vault are detected but integrated in later phases |

## Build

```
mvn clean package
```

The jar is written to `target/AsuraClass-0.1.0.jar`. `pom.xml` resolves `io.papermc.paper:paper-api:[26.3.build,)`
from `https://repo.papermc.io/repository/maven-public/`. To pin a specific build replace the range with e.g.
`26.3.build.277-stable`. SQLite uses the driver already bundled with Paper, so there is nothing to shade.

## Install

1. Put the jar in `plugins/`, start the server once, stop it.
2. Edit the files in `plugins/AsuraClass/` (all reloadable with `/classadmin reload`):
   `config.yml` (EXP, anti-farm, switching), `messages.yml`, `classes.yml` (the 10/20/40 tree), `gui.yml`
   (artwork ids, slot layouts, sounds), `resourcepack.yml` (pack delivery).
3. Optionally set up the resource pack (below).

## What works in this phase

* **10 classes / 20 first evolutions / 40 final evolutions** exactly as specified, data-driven from `classes.yml`.
* **Class levels 1-100**, separate from vanilla XP, per-class, kept when switching class. Curve is configurable.
* **EXP from kills** (hostile, elite, boss, dungeon boss, world boss) with **anti-farm**: per-mob-type diminishing returns,
  AFK detection, kill-cluster (grinder) detection, spawner/egg multipliers. Dungeon plugins mark mobs with scoreboard tags
  (`elite`, `boss`, `dungeon_boss`, `world_boss` - configurable).
* **Permanent evolutions** at level 50 / 100 with a confirmation screen; checks and state change are atomic.
  The matching title is added to the player's unlocked titles.
* **Class switching** with configurable cooldown / combat / world restrictions and a Java hook for dungeon plugins:
  `plugin.classManager().addSwitchBlocker(player -> inDungeon(player))`.
* **Statistics** persisted per class: mobs, elites, bosses, dungeon bosses, playtime, total EXP.
* **SQLite persistence** on a dedicated thread; profiles load before login, save on quit, autosave, and flush on shutdown.
* **Menus** (`/class`): hub, class selection, profile, class information, full evolution tree, confirmation screens.
  Premium look through the resource pack; automatic vanilla fallback without it.
* **Commands**: `/class [profile|select|info <class>|evolutions|gui <auto|pack|plain>|pack]`,
  `/classadmin reload|setlevel|setclass|reset|giveexp|unlocktitle` (online and cached offline players).
* **Events** other plugins can listen to: `ClassLevelUpEvent`, `ClassSelectEvent`, `ClassEvolveEvent`.

## Not in this phase (shown in menus as "available in an upcoming update")

Skills, ultimates, hotbar, class mechanic meters, quests, title selection/LuckPerms/PlaceholderAPI/TAB/Vault,
awakening cinematics, Assassin Vanish, Mage affinity bridge. See the roadmap.

## Resource pack (GUI only)

The pack is in `AsuraMC-Class-ResourcePack/` - read its `README.md` for image sizes, how to replace icons/backgrounds
and how fonts work. Short version:

1. Edit/replace PNGs (no Java, no rebuild). `python3 tools/build_pack.py` zips it and prints the SHA-1.
2. Host the zip on a direct-download URL, then in `resourcepack.yml` set `delivery: plugin`, `url`, `sha1`.
3. `/classadmin reload`. Players receive the pack on join (or `/class pack`).
4. Players who decline / cannot load it (or run `/class gui plain`) get plain menus; nothing breaks.

`gui.mode` in `gui.yml` : `auto` (pack if the client loaded it and is not legacy), `pack`, `plain`.
Per player: `/class gui auto|pack|plain`. Permission `asuraclass.gui.plain` forces plain menus.

### Eaglercraft note
Eaglercraft clients are 1.8.8/1.12-based. They cannot render custom fonts or `item_model`, so they must use the plain menus.
With ViaVersion installed the plugin detects protocol < 735 automatically; otherwise use `/class gui plain`.
Plain titles are kept short (`plain-title-max-length`) because very old clients limit window titles.

## Configuration quick reference

| Goal | Where |
|---|---|
| EXP per mob / boss | `config.yml` -> `exp` |
| Anti-farm strength | `config.yml` -> `exp.anti-farm` |
| EXP curve | `config.yml` -> `leveling` |
| Class names, colours, descriptions | `classes.yml` |
| Icons / backgrounds / slot positions | `gui.yml` |
| Pack URL / delivery | `resourcepack.yml` |
| Switch restrictions | `config.yml` -> `switching` |

## Troubleshooting

* **Plugin disabled on start** - read the console: it names the broken YAML file. Fix it or delete the file to regenerate.
* **Menus show squares/garbled characters** - the player is seeing the pack title without the pack. Run `/class gui plain`,
  or install ViaVersion so legacy clients are detected.
* **Background is shifted** - adjust `ascent` in `font/gui.json`; art width must match `advance` (width + 1) in `gui.yml`.
* **Icons are vanilla items even with the pack** - the pack failed to load (check the format numbers in `pack.mcmeta`),
  or `gui.yml` ids do not match files in `items/gui/...`.
* **No EXP from kills** - AFK, farming or disabled-world rules may apply; the action bar tells you why when EXP is reduced.
* **"Class data could not be loaded"** - the SQLite file is locked or unreadable; see the console stack trace.

## Roadmap

1. **Foundation (this ZIP)**
2. Skill framework, hotbar, cooldowns, base skills/ultimates, class mechanics for all 10 classes
3. Evolution skills, final ultimates, awakening presentations
4. Remaining GUI sections (Skills) and polish pass
5. Quests (story/daily/weekly), titles menu, LuckPerms, PlaceholderAPI, TAB, Vault
6. Assassin Vanish (packet layer) and Mage affinity bridge (needs your magic plugin's API)

## Project layout

`src/main/java/net/asuramc/asuraclass/` - `classmanager`, `evolution`, `storage`, `gui` (+`menus`), `resourcepack`,
`effects`, `integrations`, `commands`, `listeners`, `config`, `events`. `tools/dev/` contains the generator that produced
`classes.yml`, `gui.yml`, `resourcepack.yml` and the placeholder art (needs Python + Pillow + PyYAML; optional).
