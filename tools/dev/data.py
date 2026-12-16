# -*- coding: utf-8 -*-
"""AsuraMC class tree: single source of truth used to generate YAML + resource pack."""

# base-skill unlock levels follow the spec's schedule unless the spec names them explicitly
BASE_SKILL_LEVELS = [1, 5, 10, 20]

C = []  # list of classes


def cls(id, name, role, color, accent, fallback, desc, mech, passives, skills, ult, firsts):
    C.append(dict(id=id, name=name, role=role, color=color, accent=accent, fallback=fallback,
                  desc=desc, mech=mech, passives=passives, skills=skills, ult=ult, firsts=firsts))


def evo(id, name, desc, s1, s2, ult, finals):
    return dict(id=id, name=name, desc=desc, skills=[(s1, 60), (s2, 75)], ult=ult, finals=finals)


def fin(id, name, ult, desc):
    return dict(id=id, name=name, ult=ult, desc=desc)


cls("swordsman", "Swordsman", "Melee DPS - sword combos and parries", "#A9C4E8", "#3F6FD0", "IRON_SWORD",
    "A disciplined duelist who chains sword strikes into an ever-escalating flow of steel.",
    ("Combo Meter", "Consecutive attacks build sword energy. A full meter empowers your next skill."),
    [("Blade Mastery", 1, "Increased sword damage."),
     ("Combat Rhythm", 20, "Consecutive hits increase your attack speed.")],
    ["Blade Slash", "Dash Strike", "Whirlwind", "Counter Stance"], "Heavenly Blade",
    [evo("swordmaster", "Swordmaster", "The path of pure technique: flawless parries and phantom cuts.",
         "Phantom Slash", "Perfect Parry", "Swordmaster's Judgment",
         [fin("sword_saint", "Sword Saint", "Divine Severance", "Transcends steel itself and severs anything with a single perfect cut."),
          fin("blade_emperor", "Blade Emperor", "Thousand Blade Dominion", "Commands a legion of spectral blades across the whole battlefield.")]),
     evo("spellblade", "Spellblade", "Fuses raw sorcery into every swing of the sword.",
         "Arcane Edge", "Elemental Burst", "Arcane Tempest",
         [fin("arcane_knight", "Arcane Knight", "Arcane Apocalypse", "A knight armoured in arcane power, unleashing ruinous spell-steel."),
          fin("runeblade", "Runeblade", "Rune Cataclysm", "Carves living runes into the air and detonates them around foes.")])])

cls("berserker", "Berserker", "High-risk melee DPS and brute force", "#E0283C", "#6B0A14", "IRON_AXE",
    "A frenzied warrior who grows deadlier the closer death comes.",
    ("Rage Meter", "Taking and dealing damage builds rage, fuelling stronger attacks."),
    [("Bloodlust", 1, "Increased damage while at low health."),
     ("Savage Recovery", 20, "Killing enemies restores a small amount of health.")],
    ["Cleave", "Blood Rush", "Groundbreaker", "Execution"], "Uncontrollable Rage",
    [evo("ravager", "Ravager", "Raw destruction: crushing impacts and unstoppable charges.",
         "Brutal Impact", "Rampaging Charge", "Cataclysmic Rage",
         [fin("warbringer", "Warbringer", "Worldbreaker", "A living siege engine that shatters the very ground it walks on."),
          fin("destroyer", "Destroyer", "Annihilation", "Leaves nothing standing in an all-consuming rampage.")]),
     evo("bloodreaver", "Bloodreaver", "Turns spilled blood into stolen vitality and savage finishers.",
         "Blood Harvest", "Crimson Execution", "Bloodbath",
         [fin("bloodlord", "Bloodlord", "Crimson Immortality", "Refuses to fall while there is blood left to spill."),
          fin("carnage", "Carnage", "Endless Slaughter", "A chain of slaughter that feeds itself with every kill.")])])

cls("paladin", "Paladin", "Tank and support", "#F4E9C8", "#E5B93C", "SHIELD",
    "A holy bulwark who shields allies and smites the wicked.",
    ("Holy Energy", "Defending allies charges your holy energy and powers your abilities."),
    [("Holy Fortitude", 1, "Increased maximum health."),
     ("Divine Resistance", 20, "Reduced damage taken from undead enemies.")],
    ["Holy Strike", "Sacred Shield", "Consecration", "Divine Pull"], "Divine Protection",
    [evo("crusader", "Crusader", "A radiant vanguard who carries the fight to evil.",
         "Radiant Charge", "Judgement", "Heaven's Wrath",
         [fin("divine_champion", "Divine Champion", "Celestial Judgement", "Heaven's chosen champion, calling down verdicts of light."),
          fin("holy_avenger", "Holy Avenger", "Wrath of Heaven", "Avenges the fallen with a storm of holy fury.")]),
     evo("templar", "Templar", "An unyielding guardian sworn to protect.",
         "Aegis Wall", "Guardian's Oath", "Eternal Fortress",
         [fin("sacred_guardian", "Sacred Guardian", "Immovable Bastion", "A living fortress that nothing can push aside."),
          fin("immortal_knight", "Immortal Knight", "Undying Resolve", "Rises again and again through sheer holy will.")])])

cls("assassin", "Assassin", "Stealth, critical hits and burst damage", "#9B59D6", "#3A1659", "NETHERITE_SWORD",
    "A silent killer who strikes from the dark and vanishes before the body falls.",
    ("Shadow Meter", "Stealth and critical hits build shadow energy for lethal burst windows."),
    [("Lethal Precision", 1, "Increased critical hit chance."),
     ("Lightfoot", 20, "Increased movement speed.")],
    ["Quick Cut", "Shadowstep", "Poison Blade", "Vanish"], "Death's Embrace",
    [evo("shadow", "Shadow", "Master of illusion, mobility and misdirection.",
         "Phantom Step", "Shadow Clone", "Thousand Shadows",
         [fin("phantom", "Phantom", "Phantom Massacre", "A spectre that cuts down whole groups before they can react."),
          fin("nightblade", "Nightblade", "Eclipse", "Blots out the light and strikes in the sudden darkness.")]),
     evo("executioner", "Executioner", "A relentless hunter who marks targets and finishes them.",
         "Sever", "Death Mark", "Final Sentence",
         [fin("deathbringer", "Deathbringer", "Death Sentence", "Passes judgement on a single target - and carries it out."),
          fin("soulkiller", "Soulkiller", "Soul Rend", "Tears through body and soul alike.")])])

cls("archer", "Archer", "Ranged DPS, precision and traps", "#3DDC97", "#E5B93C", "BOW",
    "A patient marksman who controls the fight from afar.",
    ("Precision", "Accurate consecutive shots improve your effectiveness."),
    [("Quickdraw", 1, "Draw your bow faster."),
     ("Eagle Eye", 20, "Improved accuracy and long-range effectiveness.")],
    ["Piercing Shot", "Multishot", "Hunter's Trap", "Evasive Roll"], "Rain of Arrows",
    [evo("sniper", "Sniper", "Lethal single-target precision from impossible distances.",
         "Charged Shot", "Marked Target", "Deadly Horizon",
         [fin("deadeye", "Deadeye", "Absolute Precision", "Never misses - every arrow finds its mark."),
          fin("hawkeye", "Hawkeye", "Celestial Barrage", "Calls a barrage of arrows from beyond the sky.")]),
     evo("ranger", "Ranger", "A swift hunter who fights beside the wild.",
         "Windstep", "Companion Call", "Wild Hunt",
         [fin("beastmaster", "Beastmaster", "Primal Onslaught", "Unleashes the full pack in a primal assault."),
          fin("windwalker", "Windwalker", "Tempest Volley", "Rides the storm and fires volleys on the wind.")])])

cls("mage", "Mage", "Magical DPS and elemental attacks", "#4DA3FF", "#9B6BFF", "BLAZE_ROD",
    "A scholar of the arcane who bends magic to devastating effect.",
    ("Elemental Resonance", "Your abilities interact with your own magic affinity."),
    [("Arcane Mastery", 1, "Increased spell damage."),
     ("Spell Efficiency", 20, "Spells recover from cooldown faster.")],
    ["Arcane Bolt", "Blink", "Arcane Explosion", "Elemental Burst"], "Cataclysm",
    [evo("elementalist", "Elementalist", "Channels the raw elements into overwhelming force.",
         "Elemental Convergence", "Elemental Storm", "Primal Cataclysm",
         [fin("archmage", "Archmage", "Grand Cataclysm", "Peak of elemental sorcery - a cataclysm on demand."),
          fin("elemental_sovereign", "Elemental Sovereign", "Elemental Apocalypse", "Rules every element and ends battles with all of them at once.")]),
     evo("arcanist", "Arcanist", "Studies space itself and bends it to their will.",
         "Arcane Lance", "Dimensional Rift", "Void Singularity",
         [fin("grand_magister", "Grand Magister", "Astral Dominion", "Draws on the stars to dominate the battlefield."),
          fin("voidcaster", "Voidcaster", "Black Hole", "Tears open the void and swallows everything near it.")])])

cls("necromancer", "Necromancer", "Summoning and debuffs", "#4CAF6A", "#8E44AD", "WITHER_SKELETON_SKULL",
    "A commander of the dead who drains the living and raises the fallen.",
    ("Soul Collection", "Defeated enemies yield souls that fuel your dark arts."),
    [("Undead Commander", 1, "Your summoned minions are stronger and last longer."),
     ("Dark Pact", 20, "Bargain with the dark for greater power at a price.")],
    ["Raise Skeleton", "Soul Bolt", "Bone Prison", "Soul Drain"], "Army of the Damned",
    [evo("lich", "Lich", "Embraces undeath for unholy, decaying power.",
         "Death Nova", "Lich's Curse", "Eternal Damnation",
         [fin("lich_king", "Lich King", "Undead Dominion", "A sovereign of the undead who commands legions without end."),
          fin("deathlord", "Deathlord", "Death's Reign", "Death itself bows to their rule.")]),
     evo("soulcaller", "Soulcaller", "Binds restless spirits to fight in their name.",
         "Spirit Guardian", "Soul Chain", "Spirit Apocalypse",
         [fin("spirit_monarch", "Spirit Monarch", "Celestial Spirit Army", "Leads an army of luminous spirits."),
          fin("soul_reaper", "Soul Reaper", "Soul Catastrophe", "Unleashes every bound soul at once in ruinous catastrophe.")])])

cls("vampire", "Vampire", "Lifesteal, blood magic and burst damage", "#C1121F", "#2A0A0E", "REDSTONE",
    "A predator of the night who turns every wound into strength.",
    ("Blood Meter", "Attacks and lifesteal build blood energy for crushing abilities."),
    [("Bloodthirst", 1, "Attacks restore a small amount of health."),
     ("Crimson Instinct", 20, "Increased damage against enemies below 30% health.")],
    ["Blood Slash", "Crimson Dash", "Blood Drain", "Bat Swarm"], "Blood Moon",
    [evo("blood_lord", "Blood Lord", "An aristocrat of blood who rules through crimson magic.",
         "Blood Explosion", "Crimson Regeneration", "Crimson Dominion",
         [fin("crimson_sovereign", "Crimson Sovereign", "Scarlet Apocalypse", "Paints the battlefield scarlet with ruinous blood magic."),
          fin("blood_emperor", "Blood Emperor", "Eternal Bloodfall", "A never-ending rain of blood that heals allies and ruins foes.")]),
     evo("nightstalker", "Nightstalker", "A silent hunter who pounces from the dark.",
         "Night Pounce", "Blood Veil", "Midnight Massacre",
         [fin("crimson_assassin", "Crimson Assassin", "Silent Bloodshed", "Kills quietly and leaves only blood behind."),
          fin("nosferatu", "Nosferatu", "Eternal Night", "Draws a never-ending night across the land.")])])

cls("reaper", "Reaper", "Soul damage and execution abilities", "#C0182F", "#121014", "NETHERITE_HOE",
    "A harvester of souls who ends the dying with a single sweep of the scythe.",
    ("Soul Harvest", "Collect soul fragments from kills to empower your attacks."),
    [("Soul Collector", 1, "Kills grant soul fragments."),
     ("Death's Presence", 20, "Nearby enemies are weakened by your aura of death.")],
    ["Scythe Slash", "Soul Mark", "Spectral Dash", "Soul Harvest"], "Reaper's Judgment",
    [evo("soul_harvester", "Soul Harvester", "Reaps souls in great chains.",
         "Soul Rend", "Harvest Chain", "Endless Harvest",
         [fin("soul_monarch", "Soul Monarch", "Soul Dominion", "Rules the harvested souls as a monarch."),
          fin("abyssal_reaper", "Abyssal Reaper", "Abyssal Execution", "Delivers an execution from the abyss itself.")]),
     evo("death_knight", "Death Knight", "A grim armoured warrior of the grave.",
         "Gravebreaker", "Death March", "Dread Ascension",
         [fin("dread_knight", "Dread Knight", "Eternal Dread", "Spreads a dread that never fades."),
          fin("doomblade", "Doomblade", "World Ender", "A single blade that ends the world around it.")])])

cls("chronomancer", "Chronomancer", "Time manipulation and control", "#35D6E8", "#E5B93C", "CLOCK",
    "A master of moments who slows, rewinds and fractures time.",
    ("Temporal Energy", "Your abilities build temporal energy as time bends around you."),
    [("Temporal Awareness", 1, "Sense danger a moment before it strikes."),
     ("Time Distortion", 20, "Your abilities warp time around the target.")],
    ["Temporal Bolt", "Time Warp", "Temporal Slow", "Rewind"], "Time Collapse",
    [evo("timekeeper", "Timekeeper", "Guardian of the flow of time itself.",
         "Accelerate", "Temporal Reset", "Eternal Moment",
         [fin("eternal_sage", "Eternal Sage", "Infinite Moment", "Stretches a single moment into forever."),
          fin("time_sovereign", "Time Sovereign", "Absolute Zero", "Brings time to an absolute standstill.")]),
     evo("paradox", "Paradox", "Embraces contradiction and fractured timelines.",
         "Time Rift", "Paradox Clone", "Reality Fracture",
         [fin("voidwalker", "Voidwalker", "Dimensional Collapse", "Walks between dimensions and folds them in on foes."),
          fin("temporal_emperor", "Temporal Emperor", "End of Eternity", "Rules the end of time itself.")])])


def validate():
    assert len(C) == 10
    nf = sum(len(c["firsts"]) for c in C)
    nfin = sum(len(f["finals"]) for c in C for f in c["firsts"])
    assert nf == 20 and nfin == 40, (nf, nfin)
    ids = [c["id"] for c in C] + [f["id"] for c in C for f in c["firsts"]] + \
          [x["id"] for c in C for f in c["firsts"] for x in f["finals"]]
    assert len(ids) == len(set(ids)), "duplicate ids"


validate()
