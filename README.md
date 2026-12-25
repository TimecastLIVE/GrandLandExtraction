# GrandLandExtraction

Tarkov-style **PvPvE Extraction Mining World** plugin for Paper (`1.20.4+` / `26.2`, pure Java 17 / Paper API, zero NMS).

## Features
- **True Tarkov PvPvE Stakes:** Full PvP + extreme buffed mobs inside `mining_world`, with Item Insurance / `keepInventory` disabled and escape commands (`/home`, `/spawn`, `/warp`, `/tpa`, `/back`, `/echest`) blocked until extraction.
- **Lock-In Timer + Random Extraction Zones:** Entering starts a configurable lock-in timer (`15m` default). Once unlocked, follow your live BossBar/Actionbar compass to any randomly spawned Extraction Zone (marked by glowing particle beacons) and hold inside for `10s` to extract safely with all your loot!
- **Rotating Hostile Themes & 24h Auto-Resets:** Every 24 hours (default `03:00` server time, or `/extract reset`), the world evacuates players, regenerates `mining_world` with a brand-new seed, spawns new random Extraction Zones, and rotates to a new hostile theme (*Infernal Rift* with Ghasts/Blazes, *Ravager Siege*, *Deep Dark Hunt* with Wardens, *Breeze & Phantom Storm*).
- **High-Reward Mining:** Configurable `2x–3x` natural ore drop multipliers + rare bonus drops (`Ancient Debris`, `Diamond`, `Emerald`, `XP Bottles`).
- **100% Config-Driven:** Edit `plugins/GrandLandExtraction/config.yml` anytime and run `/extract reload`.

## Commands
- `/extract` — Overview, current theme, and next reset time
- `/extract enter` — Drop into `mining_world` at a random location
- `/extract zones` — List active Extraction Zone coordinates
- `/extract status` — Check your lock-in timer & nearest extraction zone
- `/extract theme` — View the active hostile theme & multipliers
- `/extract reset` *(Admin)* — Evacuate, regenerate `mining_world`, rotate theme & spawn new zones
- `/extract reload` *(Admin)* — Reload `config.yml` live

## Build
```bash
node build.mjs
```
