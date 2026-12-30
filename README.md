# GrandLandExtraction (`v1.11.19`)

Tarkov-style **PvPvE Extraction Mining World** plugin for Paper (`1.21+` / `26.2+`, pure Java 17 / Paper API, zero NMS).

## Features
- **True Tarkov PvPvE Stakes:** Full PvP + extreme buffed mobs across rotating raid worlds (`mining_world`, `mining_world_nether`, `mining_world_the_end`; Citizen+ required at Lobby Portal & `/extract enter`), with Item Insurance / `keepInventory` disabled, `[IN RAID]` PlaceholderAPI tag (`%extract_in_raid%`), `/tpa` toward active raiders blocked, on-duty admin entry warning, and escape commands (`/home`, `/spawn`, `/warp`, `/tpa`, `/back`, `/echest`) blocked until extraction.
- **30-Minute Raid Deadline & Safe Extraction:** Follow your live BossBar/Actionbar compass to your assigned opposite-side Extraction Zones (glowing particle beacons) and hold inside for `10s` to extract safely. Fail to extract in time and you go **MIA**. Post-extraction teleport clears momentum/fire/freeze/Poison/Wither, snaps safely onto solid ground, and grants `5s` of invulnerability.
- **Scav Runs & Party Squad Drops:**
  - **`/extract scav`:** Zero-risk solo drop with a beaten-up budget kit (`30m` cooldown; Nether/End include traversal pearls + cobblestone). Extract to keep all loot via `/extract claim`; die and your real gear stays safe.
  - **Party Squad Drops:** Step through the Lobby Portal within `60s` of your `/party` (max `5` players) to drop in together with shared extracts.
- **Raider Death Crates:** Dead raiders drop an explosion-proof `1h` Raider Death Crate (`<Player>'s Body`). Players cannot loot or break their own body, while teammates and other raiders can loot it until emptied.
- **Loot Caches, Locked Vaults & Keys:**
  - **`2000 × 2000` sector (`1,000m` radius)** rotating daily at **`03:00`**. **`4` Extraction Zones** sit along the outer rim (`550–880m`, `≥650m` apart); players drop `≥450m` away with **`2` opposite-side** assigned extracts (`10s` channel).
  - **`30` Loot Caches (Barrels):** Smart-spaced **`≥300m` from extraction zones** and `≥150m` from vaults (incl. Watchtowers & Abandoned Raider Camps), marked by **7-block flare columns** visible up to **`80` blocks** away. Opened barrels clear & despawn after **`5` minutes**, and missing caches **auto-replenish every `30` minutes** at fresh random spots (`≥150m` from raiders) — capped at **`30` active total**.
  - **`6` Locked Raid Vaults:** **`2` Armory**, **`2` Vault**, and **`2` Marked Rooms** per reset, marked by **10-block flare columns** visible up to **`72` blocks** away.
  - Vault-adjacent barrels never spawn free keys (`allowKey = false`). Extraction Keys drop from Caches (`20%`), raid mobs (`6%`), and bosses (`25%`) using real vanilla Trial Keys (Armory `3` uses, Vault `3` uses, Marked Room `2` uses): unused keys sell tax-free (`0%` FiR) on `/flea`, while partially-used keys trade at `5%` tax prorated by remaining uses.
  - Context-specific ambush alerts (*"heard you looting a cache!"*, *"heard you unlock the vault!"*, *"spotted your extraction signal!"*).
- **Hostile Mobs, Ambushes & PvP Scaling:**
  - Every **`50s`**, **`60%`** chance per raider to spawn a buffed theme mob **`22–36` blocks away** (max `9` nearby; natural line-of-sight aggro only — no wall-hacking).
  - **PvP / Proximity Throttle:** Roaming spawns **pause for `30s` during PvP combat** and **drop by `50%`** (smaller squads `1–2`) whenever a non-party raider is within **`80` blocks**. Party teammates never trigger the throttle.
  - **Ambushes stay active:** Opening a **Loot Cache** has a **`45%`** ambush chance, unlocking a **Locked Vault** always spawns a guard (**`2`** for Marked Rooms), and channeling an **Extraction Zone** has a **`45%`** guard ambush chance.
- **Rotating Hostile Themes & 24h Auto-Resets:** Daily reset (default `03:00` server time, or `/extract reset`) evacuates players, regenerates the world with a new seed, spawns new zones/POIs, and rotates themes:

| Theme | Dimension | Time & Weather | Ore / Loot Mult | Mob Buffs | Custom Mob Roster |
| :--- | :--- | :--- | :---: | :---: | :--- |
| **Infernal Rift (Nether)** | `mining_world_nether` | Midnight · Clear | **`2.5×`** Ores & Debris | `1.40×` HP · `1.25×` DMG | Ghast, Blaze, Wither Skeleton, Piglin Brute, Magma Cube |
| **Deep Dark Hunt (Midnight)** | `mining_world` | Midnight · Clear | **`3.0×`** Ores | `1.45×` HP · `1.25×` DMG | Wither Skeleton, Cave Spider, Creeper, Enderman, Phantom |
| **Breeze & Phantom Storm** | `mining_world` | Midnight · Thunder | **`2.2×`** Ores | `1.35×` HP · `1.20×` DMG | Ghast, Breeze, Phantom, Stray, Skeleton |
| **Ravager Siege (Blood Dusk)** | `mining_world` | Dusk · Rain | **`2.2×`** Ores | `1.40×` HP · `1.25×` DMG | Ravager, Vindicator, Pillager |
| **Void Breach (The End)** | `mining_world_the_end` | Night · Clear | **`3.0×`** Bonus Loot | `1.45×` HP · `1.25×` DMG | Shulker, Enderman, Phantom, Ghast, Breeze |
- **High-Reward Mining:** Configurable `2.2x–3x` natural ore drop multipliers + rare bonus drops.

## `✔ Found in Raid` Fixed Blueprint Registry (`421` Artifacts)
Every uniquely named raid drop spans **13 gear types** (Swords, Axes, Pickaxes, **Maces**, **Spears**, Bows, Crossbows, Tridents, Helmets, Chestplates, Leggings, Boots, & **Mythic Elytras**), always rolls the **exact same signature enchantments**, and sells **tax-free (`0%`) on `/flea fir`**. Maces (`minecraft:mace`, `density`, `breach`, `wind_burst`) and Spears (`iron`/`diamond`/`netherite_spear`, `lunge`) use future-proof runtime ID lookups for Paper `26.2` / `26.4+`.

| Rarity | Items | Signature Build | Loot Cache | Armory Vault | Marked Room |
| :--- | :---: | :--- | :---: | :---: | :---: |
| **Common** | `128` | 1–2 standard enchants | `70%` | `25%` | — |
| **Uncommon** | `88` | 3 standard enchants | `24%` | `35%` | `15%` |
| **RARE** | `66` | Working illegal combos *(Density+Breach, Infinity+Mending, Multishot+Piercing, multi-Prot, Sharpness+Smite)* | `6%` | `26%` | `30%` |
| **EPIC** | `56` | +1 over-max enchant *(Sharpness VI, Density VI, Protection V, Efficiency VI, Power VI, Fortune IV, Lunge IV)* | — | `12%` | `33%` |
| **LEGENDARY** | `44` | Illegal combo + over-max or 2× over-max | — | `2%` | `19.5%` |
| **✦ ULTIMATE** | `39` | Exclusive mythic names, incl. **3 Armored Mythic Elytras, 2 Maces & 2 Spears** | — | — | **`2.5%`** |

### Artifact Protection & Safe Repair
- **Mending** & **Anvil material repair** (`Iron`/`Diamond`/`Netherite Ingots`, `String`, `Prismarine Shard`, `Phantom Membrane`, `Breeze Rod`, `3` XP levels) preserve all over-max enchants, illegal combos, names, lore, and PDC tags.
- **Enchanted Books, item combining, renaming, Grindstones, and crafting-grid repair** are blocked on blueprint artifacts to protect fixed builds.

## 10 Public Themed Raid Sets
Wearing all **4 matching armor pieces** grants a passive **4-Piece Armor Bonus**; holding the **matching Weapon/Tool** activates the upgraded bonus (`fir_set` PDC tag). Search pieces on `/flea search <Set Name>`.

| Set Name | Rarity | Material | Weapon / Tool | 4pc Armor Bonus | + Weapon / Tool Bonus |
| :--- | :---: | :---: | :--- | :--- | :--- |
| **Bunker Breacher** | **RARE** | Diamond | Axe (*Vault Ripper*) | Resistance I | + Haste I |
| **Glacier Strider** | **RARE** | Diamond | Sword (*Wraithblade*) | Water Breathing + Dolphin's Grace | + Speed I |
| **Cinderborn** | **EPIC** | Netherite | Sword (*Scorched Claymore*) | Fire Resistance | + Strength I |
| **Shadowstalker** | **EPIC** | Diamond | Bow (*Fogpiercer*) | Night Vision + Speed I | + Jump Boost I + Speed II |
| **Deepstrata Delver** | **EPIC** | Netherite | Pickaxe (*Mantle Bore*) | Haste I + Night Vision | + Haste II |
| **Stormcaller** | **LEGENDARY** | Netherite | Trident (*Skybolt Lance*) | Dolphin's Grace + Water Breathing + Speed I | + Strength I |
| **Dreadnought** | **LEGENDARY** | Netherite | Axe (*Ironhide Greataxe*) | Resistance I + Fire Resistance | + Strength I |
| **Phantom Marksman** | **LEGENDARY** | Netherite | Crossbow (*Phantom Volley*) | Speed II + Night Vision | + Jump Boost II + Resistance I |
| **✦ Sovereign of Ash** | **✦ ULTIMATE** | Netherite | Sword (*✦ Sovereign of Ash ✦*) | Fire Resistance + Resistance I + Speed I | + Strength I + Regeneration I |
| **✦ Eclipse Warden** | **✦ ULTIMATE** | Netherite | Crossbow (*✦ Phantom Eclipse ✦*) | Resistance I + Speed II + Night Vision | + Strength I + Haste II |

## 21-Mount Collectible Stable (`/mounts`)
- Unclaimed **`✔ Found in Raid` Mount Bridles** drop in Caches, Armory Vaults & Marked Rooms (**tradeable tax-free `0%` on `/flea fir`**; redemption is blocked while inside raid worlds so you must extract safely first!).
- Right-Click a Bridle outside raids to permanently bind it into your `/mounts` Stable (`plugins/GrandLandExtraction/mounts.yml`).
- **21 mounts** across `Uncommon`, `RARE`, `EPIC`, `LEGENDARY`, and `✦ ULTIMATE` (Warhorses with Iron → Gold → Diamond → Enchanted Diamond Horse Armor, Mules, Donkeys, Camels, Striders, underwater Skeleton Horses, rare Zombie Horses, mythic `30 HP` steeds, and the ultra-rare **`Riftbound Happy Ghast`** 4-seat flying mount — `0.5%` Marked Room!).
- Built-in rarity-colored floating name tags, **Shift + Right-Click** to stow (owners can ride & stow their mounts even inside other players' GriefDefender claims!), read-only mount inventory & armor tooltips (`E` while riding), zero-drop death protection (`5m` recovery cooldown), and raid-world summon lock.

## Analytics, Raider Rankings, Artifact Codex & PlaceholderAPI
- **`raid-stats.yml`:** Tracks PMC vs. Scav entries/extracts/deaths/MIAs per theme, actual player-opened Loot Caches & Locked Vaults (`recordContainerOpen()`), container rarity drop rolls, latest `50` `LEGENDARY`/`ULTIMATE` extractions, and per-player dossiers.
- **Raider Rating & Titles:** `Scav` → `Stalker` → `Veteran` → `Apex Raider` → `Ghost of the Rift` (PMC extracts weighted 2× Scav).
- **Server-Wide Broadcast:** Extracting alive with an **`✦ ULTIMATE`** artifact triggers a server-wide celebration.
- **PlaceholderAPI (`%extract_*%`):** `%extract_rating%`, `%extract_title%`, `%extract_extractions%`, `%extract_streak%`, `%extract_best_streak%`, `%extract_kills%`, `%extract_survival%`, `%extract_codex%`, `%extract_codex_total%`.

## Commands
- `/extract enter` — Drop in solo (Lobby Portal supports Party Squad Drops up to `5`)
- `/extract scav` / `/extract claim` — Zero-risk Scav Run & overflow loot pickup
- `/mounts` *(aliases `/mount`, `/stable`, `/extract mounts`)* — Open your collectible Mount Stable GUI
- `/extract stats [player]` — View Raider Dossier & Artifact Codex (`X / 421`)
- `/extract top [rating|extractions|streak|kills|codex]` — Top 10 Extraction Leaderboard
- `/extract zones` | `/extract vaults` | `/extract theme` | `/extract status` — Raid info & zone coordinates
- `/extract analytics` *(Admin)* — Per-theme balance telemetry & recent rare extractions
- `/extract test` / `/extract scavtest` *(Admin)* — Safe sandbox raids (restores real inventory, excluded from stats)
- `/extract givekey <player> <armory|vault|marked>` *(Admin)* — Give a raid key
- `/extract reset [theme]` / `/extract reload` *(Admin)* — Regenerate world (auto-picking a land-rich Overworld region) & rotate/select theme / reload `config.yml`

## Build
```bash
node build.mjs
```
Produces `dist/GrandLandExtraction-1.11.19.jar`.
