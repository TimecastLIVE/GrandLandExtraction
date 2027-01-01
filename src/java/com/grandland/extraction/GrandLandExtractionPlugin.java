package com.grandland.extraction;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.DoubleChest;
import org.bukkit.block.data.type.Chest.Type;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class GrandLandExtractionPlugin extends JavaPlugin implements Listener, TabCompleter {

    private static final Set<Material> NATURAL_ORES = EnumSet.of(
        Material.COAL_ORE, Material.DEEPSLATE_COAL_ORE,
        Material.IRON_ORE, Material.DEEPSLATE_IRON_ORE,
        Material.COPPER_ORE, Material.DEEPSLATE_COPPER_ORE,
        Material.GOLD_ORE, Material.DEEPSLATE_GOLD_ORE,
        Material.REDSTONE_ORE, Material.DEEPSLATE_REDSTONE_ORE,
        Material.LAPIS_ORE, Material.DEEPSLATE_LAPIS_ORE,
        Material.DIAMOND_ORE, Material.DEEPSLATE_DIAMOND_ORE,
        Material.EMERALD_ORE, Material.DEEPSLATE_EMERALD_ORE,
        Material.NETHER_GOLD_ORE, Material.NETHER_QUARTZ_ORE,
        Material.ANCIENT_DEBRIS
    );

    private static final Set<Material> HIGH_TIER_ORES = EnumSet.of(
        Material.DIAMOND_ORE, Material.DEEPSLATE_DIAMOND_ORE,
        Material.EMERALD_ORE, Material.DEEPSLATE_EMERALD_ORE,
        Material.ANCIENT_DEBRIS
    );

    private static final Set<String> MANDATORY_BLOCKED_COMMANDS = Set.of(
        "flea", "fm", "fmarket", "fleamarket",
        "orders", "buyorders", "order", "buyorder",
        "company", "corp", "co", "companies",
        "vendor", "shop", "sell", "sellgui", "sellhand", "sellall",
        "xpbottle", "bottlexp", "xpb",
        "quarry", "shift", "reserve", "quarryshift",
        "party", "p", "tpyes", "tpaccept", "tpno", "tpadeny",
        "trade", "ptrade", "safetrade", "deal",
        "bank", "gbank", "vaultbank", "pshop", "playershop",
        "dback", "back", "home", "homes", "sethome", "spawn", "warp", "warps",
        "echest", "enderchest", "ender", "workbench", "wb", "anvil"
    );
    private static final long PVP_COMBAT_LOG_MS = 15_000L;

    private final Random rng = new Random();
    private File stateFile;
    private File snapshotsFile;
    private File scavLootFile;
    private NamespacedKey keyTierPdc;
    private NamespacedKey keyUsesPdc;
    private NamespacedKey firPdc;
    private NamespacedKey firRarityPdc;
    private NamespacedKey firBlueprintPdc;
    private NamespacedKey firSetPdc;
    private NamespacedKey firMountPdc;
    private NamespacedKey mountOwnerPdc;
    private RaidStatsManager statsManager;
    private RaidMountManager mountManager;
    private final Set<UUID> pendingMia = new HashSet<>();
    private final Map<UUID, TestSnapshot> testSnapshots = new HashMap<>();
    private final Map<UUID, Long> scavCooldownUntil = new HashMap<>();
    private final Map<UUID, List<ItemStack>> scavLootBoxes = new HashMap<>();
    private final Map<UUID, PartyDrop> activePartyDrops = new HashMap<>();
    private final Map<UUID, List<UUID>> pendingPartyDrops = new HashMap<>();

    // Scav, Party & Death Crate Config
    private int scavCooldownSeconds;
    private boolean scavAdminBypassCooldown;
    private int maxPartyRaidPlayers;
    private int partySyncWindowSeconds;
    private boolean deathCrateEnabled;
    private int deathCrateDespawnSeconds;
    private boolean deathCrateBlockSelfLoot;

    // Active Raider Death Crates (locKey -> DeathCrate)
    private final Map<String, DeathCrate> activeDeathCrates = new LinkedHashMap<>();

    // Loot Caches & Locked Vaults Config
    private boolean lootEnabled;
    private int lootCacheCount;
    private int cacheDespawnSeconds;
    private int cacheReplenishMinutes;
    private double cacheReplenishMinPlayerDist;
    private int vaultCountPerTier;
    private final List<LootedCache> lootedCaches = new ArrayList<>();
    private double cacheKeyChance;
    private double mobKeyDropChance;
    private double bossKeyDropChance;

    // Active Vaults & Caches for current reset (locKey -> VaultRecord / CacheCoords)
    private final Map<String, VaultRecord> activeVaults = new LinkedHashMap<>();
    private final List<int[]> activeCaches = new ArrayList<>();

    // Config
    private String worldName;
    private String exitWorldName;
    private boolean exitUseWorldSpawn;
    private double worldBorderRadius;
    private boolean pvpEnabled;
    private boolean announceExtractions;
    private boolean disableKeepInventory;
    private boolean disableAdvancements;
    private boolean disableElytra = true;
    private final Map<UUID, Long> elytraWarnCooldown = new HashMap<>();
    private int raidDurationSeconds;
    private int extractChannelSeconds;
    private int zoneCount;
    private double zoneRadius;
    private int zoneMinDist;
    private int zoneMaxDist;
    private int zoneMinSeparation;
    private int minSpawnDistFromZones;
    private int assignedExtractsPerRaid;
    private final Set<String> blockedCommands = new HashSet<>();

    private boolean autoResetEnabled;
    private LocalTime autoResetTime;
    private final Set<Integer> resetWarningMinutes = new HashSet<>();
    private String regenCommand;

    private boolean hostileSpawnerEnabled;
    private int hostileIntervalSeconds;
    private double hostileSpawnChance;
    private int hostileMinDist;
    private int hostileMaxDist;
    private int hostileMaxNearby;
    private double extractionAmbushChance;
    private int hostilePvpPauseSeconds;
    private double hostileEnemyProximityDist;
    private double hostileEnemyProximityMult;
    private final Map<UUID, Long> lastPvpCombatAt = new HashMap<>();

    private boolean oreBonusEnabled;
    private double baseOreMultiplier;
    private double rareDropChance;
    private final List<ItemStack> rareDrops = new ArrayList<>();

    private final Map<String, Theme> themes = new LinkedHashMap<>();
    private final Set<UUID> inRaidPlayers = java.util.concurrent.ConcurrentHashMap.newKeySet();

    boolean isPlayerInRaid(UUID uuid) {
        return uuid != null && inRaidPlayers.contains(uuid);
    }

    // Persistent Runtime State
    private String activeThemeId;
    private double overworldCenterX = 0.0;
    private double overworldCenterZ = 0.0;
    private final List<Zone> activeZones = new ArrayList<>();
    private String lastResetDate = "";
    private long lastResetAtMs = System.currentTimeMillis();
    private final Set<Integer> warningsSentToday = new HashSet<>();

    // Per-Player Raid State & Anti-Exploit Tracking
    private final Map<UUID, RaidSession> sessions = new HashMap<>();
    private final Map<UUID, DisconnectedRaidState> disconnectedRaids = new HashMap<>();
    private final Set<UUID> combatLoggedPlayers = new HashSet<>();
    private final Set<UUID> allowRaidTeleport = new HashSet<>();
    private final Map<String, Set<Long>> placedRaidBlocks = new HashMap<>();
    private int hostileTickCounter = 0;

    private static long packBlockPos(int x, int y, int z) {
        return (((long) x & 0x3FFFFFFL) << 38) | (((long) z & 0x3FFFFFFL) << 12) | ((long) y & 0xFFFL);
    }

    private void raidTeleport(Player p, Location dest) {
        if (p == null || dest == null) return;
        allowRaidTeleport.add(p.getUniqueId());
        try {
            p.teleport(dest);
        } finally {
            allowRaidTeleport.remove(p.getUniqueId());
        }
    }

    private List<World> getAllMiningWorlds() {
        List<World> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (World bw : Bukkit.getWorlds()) {
            if (isMiningWorld(bw) && seen.add(bw.getName().toLowerCase(Locale.ROOT))) {
                out.add(bw);
            }
        }
        return out;
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.stateFile = new File(getDataFolder(), "state.yml");
        this.snapshotsFile = new File(getDataFolder(), "test-snapshots.yml");
        this.scavLootFile = new File(getDataFolder(), "scav-loot.yml");
        this.keyTierPdc = new NamespacedKey(this, "extract_key_tier");
        this.keyUsesPdc = new NamespacedKey(this, "extract_key_uses");
        this.firPdc = new NamespacedKey(this, "found_in_raid");
        this.firRarityPdc = new NamespacedKey(this, "fir_rarity");
        this.firBlueprintPdc = new NamespacedKey(this, "fir_blueprint");
        this.firSetPdc = new NamespacedKey(this, "fir_set");
        this.firMountPdc = new NamespacedKey(this, "fir_mount");
        this.mountOwnerPdc = new NamespacedKey(this, "mount_owner");
        this.statsManager = new RaidStatsManager(getDataFolder());
        this.statsManager.load();
        this.mountManager = new RaidMountManager(this, getDataFolder(), firPdc, firRarityPdc, firMountPdc, mountOwnerPdc);
        this.mountManager.load();
        getServer().getPluginManager().registerEvents(this.mountManager, this);
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new ExtractionPlaceholderExpansion(this, this.statsManager).register();
            getLogger().info("Registered PlaceholderAPI expansion (%extract_*%).");
        }
        getLogger().info("Loaded " + RaidBlueprintRegistry.totalCount() + " fixed Found-in-Raid blueprints: " + RaidBlueprintRegistry.countByRarity());
        startSetBonusTask();
        loadSettings();
        startCacheLifecycleTasks();
        loadState();
        loadTestSnapshots();
        loadScavLoot();

        getServer().getPluginManager().registerEvents(this, this);
        if (getCommand("extract") != null) {
            getCommand("extract").setExecutor(this);
            getCommand("extract").setTabCompleter(this);
        }
        if (getCommand("mounts") != null) {
            getCommand("mounts").setExecutor(this);
        }

        // Apply world settings & ensure zones exist once worlds are ready
        Bukkit.getScheduler().runTaskLater(this, () -> {
            applyWorldSettings();
            if (activeZones.isEmpty()) {
                generateRandomZones();
                spawnRaidLootStructures();
                saveState();
            } else if (lootEnabled && activeVaults.isEmpty()) {
                spawnRaidLootStructures();
                saveState();
            }
            // Attach sessions to any players already inside mining_world on reload
            World w = getMiningWorld();
            if (w != null) {
                for (Player p : w.getPlayers()) {
                    startRaidSession(p, false);
                }
            }
        }, 40L);

        // 1-second main loop: HUD, extraction zone channeling, particles, reset clock, hostile spawner
        Bukkit.getScheduler().runTaskTimer(this, this::tickOneSecond, 20L, 20L);

        getLogger().info("GrandLandExtraction v" + getDescription().getVersion()
            + " enabled for world '" + worldName + "' (theme: " + getActiveThemeName() + ").");
    }

    @Override
    public void onDisable() {
        for (RaidSession s : sessions.values()) {
            if (s.bossBar != null) s.bossBar.removeAll();
        }
        sessions.clear();
        if (statsManager != null) statsManager.save();
        if (mountManager != null) {
            mountManager.dismissAll();
            mountManager.save();
        }
        saveState();
    }

    private void loadSettings() {
        reloadConfig();
        this.worldName = getConfig().getString("world", "mining_world").trim();
        this.exitWorldName = getConfig().getString("exit-world", "world").trim();
        this.exitUseWorldSpawn = getConfig().getBoolean("exit-use-world-spawn", true);
        this.worldBorderRadius = Math.max(100.0, getConfig().getDouble("world-border-radius", 1000.0));
        this.pvpEnabled = getConfig().getBoolean("pvp-enabled", true);
        this.announceExtractions = getConfig().getBoolean("announce-extractions", true);
        this.disableKeepInventory = getConfig().getBoolean("disable-keep-inventory", true);
        this.disableAdvancements = getConfig().getBoolean("disable-advancements", true);
        this.disableElytra = getConfig().getBoolean("disable-elytra", true);
        this.raidDurationSeconds = Math.max(60, getConfig().getInt("raid-duration-seconds", 900));
        this.extractChannelSeconds = Math.max(3, getConfig().getInt("extract-channel-seconds", 15));

        this.zoneCount = Math.max(2, getConfig().getInt("extraction-zones.count", 4));
        this.zoneRadius = Math.max(2.5, getConfig().getDouble("extraction-zones.radius", 5.5));
        this.zoneMinDist = Math.max(50, getConfig().getInt("extraction-zones.min-distance-from-center", 550));
        this.zoneMaxDist = Math.max(zoneMinDist + 30, getConfig().getInt("extraction-zones.max-distance-from-center", 880));
        this.zoneMinSeparation = Math.max(40, getConfig().getInt("extraction-zones.min-distance-between-zones", 650));
        this.minSpawnDistFromZones = Math.max(40, getConfig().getInt("extraction-zones.min-spawn-distance-from-zones", 450));
        this.assignedExtractsPerRaid = Math.max(1, Math.min(zoneCount, getConfig().getInt("extraction-zones.assigned-extracts-per-raid", 2)));

        blockedCommands.clear();
        for (String cmd : getConfig().getStringList("blocked-commands")) {
            if (cmd != null && !cmd.trim().isEmpty()) {
                blockedCommands.add(cmd.trim().toLowerCase(Locale.ROOT));
            }
        }
        blockedCommands.addAll(MANDATORY_BLOCKED_COMMANDS);

        this.autoResetEnabled = getConfig().getBoolean("auto-reset.enabled", true);
        String timeStr = getConfig().getString("auto-reset.time", "03:00").trim();
        try {
            this.autoResetTime = LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("H:mm"));
        } catch (Exception e) {
            this.autoResetTime = LocalTime.of(3, 0);
        }
        resetWarningMinutes.clear();
        for (int m : getConfig().getIntegerList("auto-reset.warning-minutes")) {
            if (m > 0) resetWarningMinutes.add(m);
        }
        this.regenCommand = getConfig().getString("auto-reset.regen-command", "mv regen mining_world --seed").trim();

        this.hostileSpawnerEnabled = getConfig().getBoolean("hostile-spawner.enabled", true);
        this.hostileIntervalSeconds = Math.max(10, getConfig().getInt("hostile-spawner.interval-seconds", 45));
        this.hostileSpawnChance = getConfig().getDouble("hostile-spawner.spawn-chance-per-player", 0.65);
        this.hostileMinDist = Math.max(8, getConfig().getInt("hostile-spawner.min-distance", 18));
        this.hostileMaxDist = Math.max(hostileMinDist + 4, getConfig().getInt("hostile-spawner.max-distance", 34));
        this.hostileMaxNearby = Math.max(2, getConfig().getInt("hostile-spawner.max-nearby-hostiles", 14));
        this.extractionAmbushChance = getConfig().getDouble("hostile-spawner.extraction-ambush-chance", 0.55);
        this.hostilePvpPauseSeconds = Math.max(0, getConfig().getInt("hostile-spawner.pvp-pause-seconds", 30));
        this.hostileEnemyProximityDist = Math.max(16.0, getConfig().getDouble("hostile-spawner.enemy-proximity-distance", 80.0));
        this.hostileEnemyProximityMult = Math.max(0.0, Math.min(1.0, getConfig().getDouble("hostile-spawner.enemy-proximity-chance-multiplier", 0.5)));

        this.oreBonusEnabled = getConfig().getBoolean("ore-bonus.enabled", true);
        this.baseOreMultiplier = Math.max(1.0, getConfig().getDouble("ore-bonus.base-multiplier", 2.0));
        this.rareDropChance = Math.max(0.0, getConfig().getDouble("ore-bonus.rare-drop-chance", 0.08));

        this.lootEnabled = getConfig().getBoolean("raid-loot.enabled", true);
        this.lootCacheCount = Math.max(0, getConfig().getInt("raid-loot.cache-count", 16));
        this.cacheDespawnSeconds = Math.max(30, getConfig().getInt("raid-loot.cache-despawn-seconds", 300));
        this.cacheReplenishMinutes = Math.max(5, getConfig().getInt("raid-loot.cache-replenish-minutes", 30));
        this.cacheReplenishMinPlayerDist = Math.max(40.0, getConfig().getDouble("raid-loot.cache-replenish-min-player-distance", 150.0));
        this.vaultCountPerTier = Math.max(0, getConfig().getInt("raid-loot.vaults-per-tier", 2));
        this.cacheKeyChance = Math.max(0.0, getConfig().getDouble("raid-loot.cache-key-chance", 0.20));
        this.mobKeyDropChance = Math.max(0.0, getConfig().getDouble("raid-loot.mob-key-chance", 0.06));
        this.bossKeyDropChance = Math.max(0.0, getConfig().getDouble("raid-loot.boss-key-chance", 0.25));

        this.scavCooldownSeconds = Math.max(0, getConfig().getInt("scav.cooldown-seconds", 1800));
        this.scavAdminBypassCooldown = getConfig().getBoolean("scav.admin-bypass-cooldown", true);
        this.maxPartyRaidPlayers = Math.max(1, getConfig().getInt("party-raid.max-players", 5));
        this.partySyncWindowSeconds = Math.max(10, getConfig().getInt("party-raid.sync-window-seconds", 60));
        this.deathCrateEnabled = getConfig().getBoolean("death-crate.enabled", true);
        this.deathCrateDespawnSeconds = Math.max(60, getConfig().getInt("death-crate.despawn-seconds", 1800));
        this.deathCrateBlockSelfLoot = getConfig().getBoolean("death-crate.block-self-loot", true);
        rareDrops.clear();
        for (String spec : getConfig().getStringList("ore-bonus.rare-drops")) {
            String[] parts = spec.split(":");
            try {
                Material mat = Material.valueOf(parts[0].trim().toUpperCase(Locale.ROOT));
                int amt = parts.length > 1 ? Math.max(1, Integer.parseInt(parts[1].trim())) : 1;
                rareDrops.add(new ItemStack(mat, amt));
            } catch (Exception ignored) {
            }
        }

        themes.clear();
        ConfigurationSection tSec = getConfig().getConfigurationSection("themes");
        if (tSec != null) {
            for (String id : tSec.getKeys(false)) {
                ConfigurationSection c = tSec.getConfigurationSection(id);
                if (c == null) continue;
                Theme t = new Theme();
                t.id = id;
                t.displayName = c.getString("name", "&c" + id);
                t.worldName = c.getString("world", worldName).trim();
                t.fixedTime = c.getLong("time", -1L);
                t.weather = c.getString("weather", "normal").trim().toLowerCase(Locale.ROOT);
                t.description = c.getString("description", "Hostile extraction zone.");
                t.healthMultiplier = Math.max(1.0, c.getDouble("health-multiplier", 1.5));
                t.damageMultiplier = Math.max(1.0, c.getDouble("damage-multiplier", 1.4));
                t.oreMultiplier = Math.max(1.0, c.getDouble("ore-multiplier", baseOreMultiplier));
                t.mobs = new ArrayList<>();
                for (String m : c.getStringList("mobs")) {
                    if (m != null && !m.trim().isEmpty()) {
                        t.mobs.add(m.trim().toUpperCase(Locale.ROOT));
                    }
                }
                themes.put(id, t);
            }
        }

        if (activeThemeId == null || !themes.containsKey(activeThemeId)) {
            pickNextTheme();
        }
    }

    private double[] getBorderCenter(World w) {
        // Put The End raids out in the massive Outer End Islands (2000, 2000) instead of the tiny main island!
        if (w != null && w.getEnvironment() == World.Environment.THE_END) {
            return new double[]{ 2000.0, 2000.0 };
        }
        if (w != null && w.getEnvironment() == World.Environment.NORMAL) {
            return new double[]{ overworldCenterX, overworldCenterZ };
        }
        return new double[]{ 0.0, 0.0 };
    }

    private void pickLandRichOverworldCenter(World w) {
        if (w == null || w.getEnvironment() != World.Environment.NORMAL) return;
        int[][] candidates = {
            {0, 0}, {2500, 0}, {-2500, 0}, {0, 2500}, {0, -2500},
            {2500, 2500}, {-2500, 2500}, {2500, -2500}, {-2500, -2500},
            {5000, 0}, {-5000, 0}, {0, 5000}, {0, -5000}
        };
        int[] offsets = { -700, -350, 0, 350, 700 };
        int bestOcean = Integer.MAX_VALUE;
        double bestX = 0.0, bestZ = 0.0;
        for (int[] c : candidates) {
            int ocean = 0;
            for (int dx : offsets) {
                for (int dz : offsets) {
                    org.bukkit.block.Biome b = w.getBiome(c[0] + dx, 64, c[1] + dz);
                    if (b != null && b.name().contains("OCEAN")) {
                        ocean++;
                    }
                }
            }
            if (ocean < bestOcean) {
                bestOcean = ocean;
                bestX = c[0];
                bestZ = c[1];
            }
            if (ocean <= 5) break; // <=20% ocean — great land-rich seed!
        }
        this.overworldCenterX = bestX;
        this.overworldCenterZ = bestZ;
        getLogger().info("Selected land-rich Overworld raid center (" + (int) bestX + ", " + (int) bestZ
            + ") with " + (bestOcean * 4) + "% ocean sample.");
    }

    private void applyWorldSettings() {
        World w = getMiningWorld();
        if (w == null) return;
        w.setPVP(pvpEnabled);
        w.setDifficulty(Difficulty.HARD);
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
            "minecraft:execute in minecraft:" + w.getName() + " run minecraft:gamerule minecraft:ender_pearls_vanish_on_death false");
        double[] center = getBorderCenter(w);
        WorldBorder border = w.getWorldBorder();
        border.setCenter(center[0], center[1]);
        border.setSize(worldBorderRadius * 2.0);

        if (w.getEnvironment() == World.Environment.THE_END) {
            for (Entity e : w.getEntities()) {
                if (e.getType() == EntityType.ENDER_DRAGON) {
                    e.remove();
                }
            }
        }

        Theme t = getActiveTheme();
        if (t != null && w.getEnvironment() == World.Environment.NORMAL) {
            if (t.fixedTime >= 0L) {
                w.setGameRuleValue("doDaylightCycle", "false");
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mv gamerule set advance_time false " + w.getName());
                w.setTime(t.fixedTime);
            }
            if (t.weather.equals("thunder")) {
                w.setStorm(true);
                w.setThundering(true);
                w.setWeatherDuration(120000);
                w.setThunderDuration(120000);
            } else if (t.weather.equals("rain")) {
                w.setStorm(true);
                w.setThundering(false);
                w.setWeatherDuration(120000);
            } else if (t.weather.equals("clear")) {
                w.setStorm(false);
                w.setThundering(false);
                w.setWeatherDuration(120000);
            }
        }
    }

    // -------------------- Main 1-Second Loop --------------------

    private void tickOneSecond() {
        World w = getMiningWorld();
        if (w == null) return;

        // Evacuate any non-creative players stranded in an INACTIVE raid dimension
        for (World mw : getAllMiningWorlds()) {
            if (mw.equals(w)) continue;
            for (Player stranded : new ArrayList<>(mw.getPlayers())) {
                if (stranded.hasPermission("grandlandextraction.admin")
                        && (stranded.getGameMode() == GameMode.CREATIVE || stranded.getGameMode() == GameMode.SPECTATOR)) {
                    continue;
                }
                endRaidSession(stranded);
                disconnectedRaids.remove(stranded.getUniqueId());
                if (testSnapshots.containsKey(stranded.getUniqueId())) {
                    restoreTestSnapshot(stranded, false);
                }
                safeExtractTeleport(stranded, getExitLocation());
                stranded.sendMessage(color("&8[&6Extraction&8] &eThat raid dimension is currently inactive — you were safely evacuated to Spawn."));
            }
        }

        // 1. Auto-reset schedule check, expire old Death Crates & maintain locked theme time/weather
        checkAutoReset();
        tickDeathCrates(w, w.getPlayers());
        Theme activeT = getActiveTheme();
        if (activeT != null && w.getEnvironment() == World.Environment.NORMAL) {
            if (activeT.fixedTime >= 0L && Math.abs(w.getTime() - activeT.fixedTime) > 100L) {
                w.setTime(activeT.fixedTime);
            }
            if (activeT.weather.equals("thunder") && (!w.hasStorm() || !w.isThundering())) {
                w.setStorm(true);
                w.setThundering(true);
                w.setWeatherDuration(120000);
                w.setThunderDuration(120000);
            } else if (activeT.weather.equals("rain") && !w.hasStorm()) {
                w.setStorm(true);
                w.setThundering(false);
                w.setWeatherDuration(120000);
            }
        }

        // 2. Render extraction zone beacon particles for nearby players
        List<Player> players = w.getPlayers();
        if (players.isEmpty()) return;

        for (Zone z : activeZones) {
            for (Player p : players) {
                if (p.getLocation().distanceSquared(new Location(w, z.x, p.getLocation().getY(), z.z)) <= 64.0 * 64.0) {
                    spawnZoneParticles(w, z);
                    break;
                }
            }
        }

        // Visible animated flare columns & swirling rings on nearby Locked Vaults & Loot Caches
        if (lootEnabled) {
            double angle = (System.currentTimeMillis() / 350.0) % (Math.PI * 2.0);
            for (VaultRecord v : activeVaults.values()) {
                if (v.unlocked) continue;
                Location vLoc = new Location(w, v.x + 0.5, v.y + 1.1, v.z + 0.5);
                for (Player p : players) {
                    if (p.getLocation().distanceSquared(vLoc) <= 72.0 * 72.0) {
                        Particle mainP = v.tier.equals("marked") ? Particle.PORTAL : Particle.SOUL_FIRE_FLAME;
                        // Swirling ring around vault top (force=true so visible up to 72+ blocks!)
                        for (int k = 0; k < 4; k++) {
                            double a = angle + (k * Math.PI / 2.0);
                            w.spawnParticle(mainP, vLoc.clone().add(Math.cos(a) * 0.7, 0.1, Math.sin(a) * 0.7), 2, 0.05, 0.05, 0.05, 0.01, null, true);
                        }
                        // Tall vertical beacon column (10 blocks high)
                        for (double dy = 1.0; dy <= 10.0; dy += 1.5) {
                            w.spawnParticle(mainP, vLoc.clone().add(0, dy, 0), 2, 0.12, 0.25, 0.12, 0.01, null, true);
                        }
                        w.spawnParticle(Particle.END_ROD, vLoc.clone().add(0, 5.0, 0), 3, 0.15, 2.5, 0.15, 0.01, null, true);
                        break;
                    }
                }
            }
            java.util.Iterator<int[]> cIt = activeCaches.iterator();
            boolean cachesChanged = false;
            while (cIt.hasNext()) {
                int[] c = cIt.next();
                Location cLoc = new Location(w, c[0] + 0.5, c[1] + 1.05, c[2] + 0.5);
                boolean nearPlayer = false;
                for (Player p : players) {
                    if (p.getLocation().distanceSquared(cLoc) <= 80.0 * 80.0) {
                        nearPlayer = true;
                        break;
                    }
                }
                if (!nearPlayer) continue;
                // Self-clean ghost flares if the barrel was broken, exploded, or missing
                if (w.isChunkLoaded(c[0] >> 4, c[2] >> 4) && w.getBlockAt(c[0], c[1], c[2]).getType() != Material.BARREL) {
                    cIt.remove();
                    cachesChanged = true;
                    continue;
                }
                // Swirling gold/flame halo above barrel (force=true so visible up to 80 blocks!)
                for (int k = 0; k < 3; k++) {
                    double a = angle + (k * Math.PI * 2.0 / 3.0);
                    w.spawnParticle(Particle.FLAME, cLoc.clone().add(Math.cos(a) * 0.55, 0.05, Math.sin(a) * 0.55), 1, 0.02, 0.02, 0.02, 0.005, null, true);
                }
                // Rising sparkle flare column (7 blocks high) so barrels are easy to spot from afar
                for (double dy = 0.6; dy <= 7.0; dy += 1.3) {
                    w.spawnParticle(Particle.END_ROD, cLoc.clone().add(0, dy, 0), 1, 0.08, 0.15, 0.08, 0.005, null, true);
                }
                w.spawnParticle(Particle.WAX_ON, cLoc.clone().add(0, 1.5, 0), 3, 0.25, 0.8, 0.25, 0.01, null, true);
            }
            if (cachesChanged) saveState();
        }

        // 3. Update each player's raid HUD & extraction channel
        long now = System.currentTimeMillis();
        for (Player p : new ArrayList<>(players)) {
            RaidSession s = sessions.get(p.getUniqueId());
            if (s == null) {
                s = startRaidSession(p, false);
            }
            if (p.isDead() || p.getGameMode() == GameMode.SPECTATOR) continue;

            long elapsedSec = (now - s.enteredAtMs) / 1000L;
            long raidRemaining = Math.max(0L, raidDurationSeconds - elapsedSec);
            Zone nearest = findNearestAllowedZone(p.getLocation(), s);

            // 15-minute Raid Deadline — fail to extract in time = MIA (lose everything!)
            if (raidRemaining <= 0L) {
                if (p.hasPermission("grandlandextraction.admin") && p.getGameMode() == GameMode.CREATIVE) {
                    updateBossBar(p, s, "&cRAID EXPIRED (Admin Creative Bypass)", 0.0, BarColor.RED);
                    continue;
                }
                triggerMiaTimeout(p);
                continue;
            }

            // Countdown warnings at 5m, 2m, 1m, 30s, 10s
            if ((raidRemaining == 300 || raidRemaining == 120 || raidRemaining == 60 || raidRemaining == 30 || raidRemaining == 10)
                && s.lastWarnSec != raidRemaining) {
                s.lastWarnSec = raidRemaining;
                p.sendMessage(color("&8[&6Extraction&8] &c&l" + formatDuration(raidRemaining)
                    + " LEFT! &eReach an Extraction Zone before time runs out or you lose everything!"));
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.9f, 0.6f);
            }

            // Extraction Zones are open immediately for the player's assigned (opposite-side) extracts!
            Zone inside = findZoneContaining(p.getLocation());
            if (inside != null && !s.isZoneAllowed(inside)) {
                if (s.lastClosedZoneWarn != inside) {
                    s.lastClosedZoneWarn = inside;
                    p.sendMessage(color("&8[&6Extraction&8] &c" + inside.label
                        + " is CLOSED for your raid! &7Check &e/extract zones &7for your open extracts on the opposite side of the map."));
                }
                inside = null;
            } else if (inside == null) {
                s.lastClosedZoneWarn = null;
            }
            if (inside != null) {
                if (s.channelingZone != inside) {
                    s.channelingZone = inside;
                    s.channelSeconds = 0;
                    p.sendMessage(color("&8[&6Extraction&8] &aEntered &e" + inside.label + "&a! Hold position for &e"
                        + extractChannelSeconds + "s &ato extract!"));
                    p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.2f);
                    // Light extraction ambush tension (1 guard, 30% default chance)
                    if (hostileSpawnerEnabled && rng.nextDouble() < extractionAmbushChance) {
                        spawnThemeThreatNear(p, true);
                    }
                } else {
                    s.channelSeconds++;
                }

                int left = Math.max(0, extractChannelSeconds - s.channelSeconds);
                double progress = Math.min(1.0, (double) s.channelSeconds / extractChannelSeconds);
                String extractHud = "&a&lEXTRACTING (" + inside.label + ") &e— Hold for " + left + "s! &8| &7Raid: " + formatDuration(raidRemaining);
                updateBossBar(p, s, extractHud, progress, BarColor.GREEN);
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(color(extractHud)));
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.5f, 1.0f + (float) (progress * 0.8));

                if (s.channelSeconds >= extractChannelSeconds) {
                    completeExtraction(p, inside);
                    continue;
                }
            } else {
                if (s.channelingZone != null) {
                    p.sendMessage(color("&8[&6Extraction&8] &cLeft Extraction Zone — extraction cancelled!"));
                    s.channelingZone = null;
                    s.channelSeconds = 0;
                }

                String dirHint = "";
                if (nearest != null) {
                    int dist = (int) Math.round(Math.hypot(nearest.x - p.getLocation().getX(), nearest.z - p.getLocation().getZ()));
                    String arrow = relativeArrow(p.getLocation(), nearest.x, nearest.z);
                    dirHint = " &8| &e" + nearest.label + " &f" + arrow + " &b" + dist + "m";
                }

                double frac = Math.max(0.0, Math.min(1.0, (double) raidRemaining / Math.max(1, raidDurationSeconds)));
                BarColor barColor = raidRemaining <= 120 ? BarColor.RED : (raidRemaining <= 300 ? BarColor.YELLOW : BarColor.GREEN);
                String prefix = raidRemaining <= 120 ? "&c&lTIME LEFT: " : "&aRAID TIME: ";
                String hudLine = prefix + "&f" + formatDuration(raidRemaining) + dirHint;
                updateBossBar(p, s, hudLine, frac, barColor);
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(color(hudLine)));
            }
        }

        // 4. Periodic hostile hunting squad spawner (2-3 aggro'd theme mobs per wave!)
        if (hostileSpawnerEnabled) {
            hostileTickCounter++;
            if (hostileTickCounter >= hostileIntervalSeconds) {
                hostileTickCounter = 0;
                long nowMs = System.currentTimeMillis();
                long pvpPauseMs = hostilePvpPauseSeconds * 1000L;
                for (Player p : players) {
                    if (p.getGameMode() != GameMode.SURVIVAL) continue;
                    // Pause roaming spawns during active PvP combat so fights aren't third-partied
                    if (pvpPauseMs > 0 && nowMs - lastPvpCombatAt.getOrDefault(p.getUniqueId(), 0L) < pvpPauseMs) {
                        continue;
                    }
                    boolean enemyNear = hasNearbyEnemyRaider(p, players, hostileEnemyProximityDist);
                    double effectiveChance = enemyNear ? (hostileSpawnChance * hostileEnemyProximityMult) : hostileSpawnChance;
                    if (rng.nextDouble() < effectiveChance) {
                        int squadSize = enemyNear ? (1 + rng.nextInt(2)) : (2 + rng.nextInt(2));
                        for (int k = 0; k < squadSize; k++) {
                            spawnThemeThreatNear(p, false);
                        }
                    }
                }
            }
        }
    }

    private void spawnZoneParticles(World w, Zone z) {
        int cx = ((int) z.x) >> 4;
        int cz = ((int) z.z) >> 4;
        if (!w.isChunkLoaded(cx, cz)) return;
        int baseY = findSafeZoneY(w, (int) z.x, (int) z.z);
        // Glowing vertical beacon beam
        for (int dy = 0; dy <= 24; dy += 2) {
            w.spawnParticle(Particle.END_ROD, z.x, baseY + dy, z.z, 2, 0.25, 0.2, 0.25, 0.01);
        }
        // Ground perimeter ring (only in already-loaded chunks — never force sync chunk load!)
        int points = 16;
        for (int i = 0; i < points; i++) {
            double angle = (2.0 * Math.PI * i) / points;
            double px = z.x + Math.cos(angle) * zoneRadius;
            double pz = z.z + Math.sin(angle) * zoneRadius;
            int bx = (int) Math.floor(px);
            int bz = (int) Math.floor(pz);
            int py = (w.getEnvironment() == World.Environment.NETHER || !w.isChunkLoaded(bx >> 4, bz >> 4))
                ? baseY
                : (w.getHighestBlockYAt(bx, bz) + 1);
            w.spawnParticle(Particle.FLAME, px, py + 0.2, pz, 1, 0, 0, 0, 0);
        }
    }

    private int findSafeZoneY(World w, int x, int z) {
        if (w.getEnvironment() == World.Environment.NETHER) {
            for (int y = 95; y >= 32; y--) {
                if (w.getBlockAt(x, y, z).getType() == Material.AIR
                    && w.getBlockAt(x, y + 1, z).getType() == Material.AIR
                    && w.getBlockAt(x, y - 1, z).getType().isSolid()
                    && w.getBlockAt(x, y - 1, z).getType() != Material.LAVA) {
                    return y;
                }
            }
            return 64;
        }
        return w.getHighestBlockYAt(x, z) + 1;
    }

    private void triggerMiaTimeout(Player p) {
        endRaidSession(p);
        pendingMia.add(p.getUniqueId());
        p.sendMessage(color("&8&m-----------------------------------------------------"));
        p.sendMessage(color("&4&lMISSING IN ACTION (MIA)!"));
        p.sendMessage(color("&cYou failed to extract within &e" + formatDuration(raidDurationSeconds) + " &cand lost everything!"));
        p.sendMessage(color("&8&m-----------------------------------------------------"));
        p.playSound(p.getLocation(), Sound.ENTITY_WITHER_DEATH, 0.8f, 0.7f);
        // Clear inventory & teleport out (or kill so drops stay in the raid zone for other scavengers!)
        p.setHealth(0.0);
    }

    private void completeExtraction(Player p, Zone zone) {
        endRaidSession(p);

        // If extracting as a Scav, collect all extracted Scav loot before restoring real inventory!
        TestSnapshot snap = testSnapshots.get(p.getUniqueId());
        if (snap != null && snap.isScav) {
            List<ItemStack> extractedLoot = collectAllPlayerItems(p);
            scavCooldownUntil.put(p.getUniqueId(), System.currentTimeMillis() + (scavCooldownSeconds * 1000L));
            Location exit = getExitLocation();
            restoreTestSnapshot(p, false);
            safeExtractTeleport(p, exit);
            statsManager.recordExtraction(p, true, activeThemeId, extractedLoot, firRarityPdc, firBlueprintPdc);

            if (!extractedLoot.isEmpty()) {
                List<ItemStack> overflow = new ArrayList<>();
                for (ItemStack it : extractedLoot) {
                    if (p.getInventory().firstEmpty() != -1) {
                        p.getInventory().addItem(it);
                    } else {
                        overflow.add(it);
                    }
                }
                if (!overflow.isEmpty()) {
                    scavLootBoxes.computeIfAbsent(p.getUniqueId(), k -> new ArrayList<>()).addAll(overflow);
                    saveScavLoot();
                }
                p.sendMessage(color("&8&m-----------------------------------------------------"));
                p.sendMessage(color("&a&lSCAV EXTRACTION SUCCESSFUL! &7(" + zone.label + ")"));
                p.sendMessage(color("&fYour real gear was restored AND you kept all &e" + extractedLoot.size() + " &fextracted item stack(s)!"));
                if (!overflow.isEmpty()) {
                    p.sendMessage(color("&e" + overflow.size() + " &7overflow stack(s) saved safely — run &e/extract claim &7to collect them!"));
                }
                p.sendMessage(color("&8&m-----------------------------------------------------"));
            } else {
                p.sendMessage(color("&8[&6Scav Extraction&8] &aExtracted safely! Your real gear has been restored."));
            }
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.0f);
            if (announceExtractions) {
                Bukkit.broadcastMessage(color("&8[&6Scav Extraction&8] &e" + p.getName()
                    + " &asafely extracted from a Scav Run &7(" + getActiveThemeName() + "&7)!"));
            }
            return;
        }

        Location exit = getExitLocation();
        if (snap == null) {
            statsManager.recordExtraction(p, false, activeThemeId, collectAllPlayerItems(p), firRarityPdc, firBlueprintPdc);
        }
        safeExtractTeleport(p, exit);
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.0f);
        p.sendMessage(color("&8&m-----------------------------------------------------"));
        p.sendMessage(color("&a&lEXTRACTION SUCCESSFUL! &7(" + zone.label + ")"));
        p.sendMessage(color("&fYou made it out alive with all your loot!"));
        p.sendMessage(color("&8&m-----------------------------------------------------"));
        if (announceExtractions && snap == null) {
            Bukkit.broadcastMessage(color("&8[&6Extraction&8] &e" + p.getName()
                + " &asafely extracted from a raid &7(" + getActiveThemeName() + "&7)!"));
        }
    }

    // -------------------- World Entry, Exit, Death & Command Lock --------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player p = event.getPlayer();
        World current = p.getWorld();
        World activeWorld = getMiningWorld();

        // Lobby Portal entry: supports Party Squad Drops (max 5 players within sync window)!
        if (activeWorld != null && current.getName().equalsIgnoreCase(worldName)
            && !isMiningWorld(event.getFrom())) {
            if (!sessions.containsKey(p.getUniqueId())) {
                handlePortalRaidEntry(p, activeWorld);
                return;
            }
        }

        boolean nowIn = isMiningWorld(current);
        boolean wasIn = isMiningWorld(event.getFrom());

        if (nowIn && !wasIn) {
            if (disableElytra && p.isGliding() && !(p.hasPermission("grandlandextraction.admin") && p.getGameMode() == GameMode.CREATIVE)) {
                p.setGliding(false);
            }
            startRaidSession(p, true);
        } else if (!nowIn && wasIn) {
            endRaidSession(p);
            if (testSnapshots.containsKey(p.getUniqueId())) {
                restoreTestSnapshot(p, false);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        UUID uid = p.getUniqueId();

        if (combatLoggedPlayers.remove(uid)) {
            saveState();
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (!p.isOnline()) return;
                if (testSnapshots.containsKey(uid)) {
                    restoreTestSnapshot(p, false);
                }
                safeExtractTeleport(p, getExitLocation());
                p.sendMessage(color("&8&m-----------------------------------------------------"));
                p.sendMessage(color("&4&lCOMBAT LOGGED IN EXTRACTION (KIA)!"));
                p.sendMessage(color("&cYou disconnected during PvP combat — your raid inventory was dropped in a Raider Crate."));
                p.sendMessage(color("&8&m-----------------------------------------------------"));
            }, 2L);
            return;
        }

        if (isMiningWorld(p.getWorld())) {
            if (disableElytra && p.isGliding() && !(p.hasPermission("grandlandextraction.admin") && p.getGameMode() == GameMode.CREATIVE)) {
                p.setGliding(false);
            }
            World activeW = getMiningWorld();
            DisconnectedRaidState disc = disconnectedRaids.remove(uid);
            if (disc != null) {
                saveState();
                long now = System.currentTimeMillis();
                long deadlineMs = disc.enteredAtMs + (raidDurationSeconds * 1000L);
                boolean resetHappened = disc.resetAtMs != lastResetAtMs || (activeW != null && !p.getWorld().equals(activeW));
                if (resetHappened) {
                    if (deadlineMs <= lastResetAtMs) {
                        // Timer expired BEFORE the daily world reset -> Offline MIA!
                        RaidSession expired = new RaidSession(disc.enteredAtMs);
                        expired.allowedZones.addAll(disc.allowedZones);
                        sessions.put(uid, expired);
                        inRaidPlayers.add(uid);
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            if (p.isOnline() && isMiningWorld(p.getWorld())) triggerMiaTimeout(p);
                        }, 5L);
                        return;
                    }
                    // World reset occurred while player still had raid time remaining -> safe evacuation (prevents suffocation in new seed)
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        if (!p.isOnline()) return;
                        if (testSnapshots.containsKey(uid)) restoreTestSnapshot(p, false);
                        safeExtractTeleport(p, getExitLocation());
                        p.sendMessage(color("&8[&6Extraction&8] &eThe Extraction World reset while you were offline — you were safely evacuated to Spawn."));
                    }, 2L);
                    return;
                }
                if (now >= deadlineMs) {
                    RaidSession expired = new RaidSession(disc.enteredAtMs);
                    expired.allowedZones.addAll(disc.allowedZones);
                    sessions.put(uid, expired);
                    inRaidPlayers.add(uid);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        if (p.isOnline() && isMiningWorld(p.getWorld())) triggerMiaTimeout(p);
                    }, 5L);
                    return;
                }
                // Resume original session timer & assigned extraction zones!
                RaidSession resumed = new RaidSession(disc.enteredAtMs);
                resumed.allowedZones.addAll(disc.allowedZones);
                resumed.bossBar = Bukkit.createBossBar(color("&cExtraction Raid Active"), BarColor.RED, BarStyle.SOLID);
                resumed.bossBar.addPlayer(p);
                sessions.put(uid, resumed);
                inRaidPlayers.add(uid);
                long leftSec = Math.max(1L, (deadlineMs - now) / 1000L);
                p.sendMessage(color("&8[&6Extraction&8] &eReconnected to active raid — &c" + formatDuration(leftSec)
                    + " &eremaining! Open extracts: &a" + String.join("&7, &a", resumed.allowedZones)));
                return;
            }
            if (activeW != null && !p.getWorld().equals(activeW)
                    && !(p.hasPermission("grandlandextraction.admin") && p.getGameMode() == GameMode.CREATIVE)) {
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (!p.isOnline()) return;
                    if (testSnapshots.containsKey(uid)) restoreTestSnapshot(p, false);
                    safeExtractTeleport(p, getExitLocation());
                    p.sendMessage(color("&8[&6Extraction&8] &eThat raid dimension is currently inactive — you were safely evacuated to Spawn."));
                }, 2L);
                return;
            }
            startRaidSession(p, false);
        } else if (testSnapshots.containsKey(uid)) {
            // Safely restore any test snapshot if player disconnected/restarted outside mining_world
            Bukkit.getScheduler().runTaskLater(this, () -> restoreTestSnapshot(p, false), 5L);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player p = event.getPlayer();
        UUID uid = p.getUniqueId();
        inRaidPlayers.remove(uid);
        elytraWarnCooldown.remove(uid);
        RaidSession s = sessions.remove(uid);
        if (s != null && s.bossBar != null) {
            s.bossBar.removeAll();
            s.bossBar = null;
        }
        Long lastPvp = lastPvpCombatAt.remove(uid);
        if (isMiningWorld(p.getWorld())
                && !(p.hasPermission("grandlandextraction.admin") && p.getGameMode() == GameMode.CREATIVE)) {
            long now = System.currentTimeMillis();
            if (lastPvp != null && (now - lastPvp) <= PVP_COMBAT_LOG_MS) {
                // Combat-Log KIA: drop loot into Raider Death Crate immediately!
                TestSnapshot snap = testSnapshots.get(uid);
                if (snap != null && !snap.isScav) {
                    p.getInventory().clear();
                    p.getInventory().setArmorContents(new ItemStack[4]);
                    p.getInventory().setItemInOffHand(null);
                    p.setLevel(0);
                    p.setExp(0f);
                } else {
                    List<ItemStack> crateItems = collectAllPlayerItems(p);
                    p.getInventory().clear();
                    p.getInventory().setArmorContents(new ItemStack[4]);
                    p.getInventory().setItemInOffHand(null);
                    p.setLevel(0);
                    p.setExp(0f);
                    spawnDeathCrateFromDrops(p, crateItems);
                    boolean isScav = (snap != null && snap.isScav);
                    if (isScav) {
                        scavCooldownUntil.put(uid, now + (scavCooldownSeconds * 1000L));
                    }
                    if (statsManager != null) {
                        statsManager.recordDeath(p, null, isScav, false, activeThemeId);
                    }
                    Bukkit.broadcastMessage(color("&8[&6Extraction&8] &e" + p.getName()
                        + " &ccombat-logged during PvP and went KIA — their loot is in a Raider Crate!"));
                }
                disconnectedRaids.remove(uid);
                combatLoggedPlayers.add(uid);
                saveState();
                return;
            }
            if (s != null) {
                disconnectedRaids.put(uid, new DisconnectedRaidState(s.enteredAtMs, lastResetAtMs, s.allowedZones));
                saveState();
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player p = event.getEntity();
        if (!isMiningWorld(p.getWorld())) return;

        TestSnapshot snap = testSnapshots.get(p.getUniqueId());
        if (snap != null) {
            if (snap.isScav) {
                // Real Tarkov Scav death: loot goes into a Raider Death Crate, real pre-raid gear restores on respawn!
                event.setKeepInventory(false);
                event.setKeepLevel(false);
                List<ItemStack> crateItems = event.getDrops().isEmpty() ? collectAllPlayerItems(p) : new ArrayList<>(event.getDrops());
                event.getDrops().clear();
                p.getInventory().clear();
                p.getInventory().setArmorContents(new ItemStack[4]);
                p.getInventory().setItemInOffHand(null);
                spawnDeathCrateFromDrops(p, crateItems);
                scavCooldownUntil.put(p.getUniqueId(), System.currentTimeMillis() + (scavCooldownSeconds * 1000L));
                boolean isMia = pendingMia.remove(p.getUniqueId());
                statsManager.recordDeath(p, p.getKiller(), true, isMia, activeThemeId);
                endRaidSession(p);
                p.sendMessage(color("&8[&6Scav Raid&8] &c&lSCAV MIA! &7Your Scav loot was left in a Raider Crate, and your real inventory will restore on respawn!"));
                return;
            }
            // Admin test raid: never drop test diamond gear into the economy; real items restore on respawn!
            event.getDrops().clear();
            event.setDroppedExp(0);
            event.setKeepInventory(false);
            event.setKeepLevel(false);
            endRaidSession(p);
            p.sendMessage(color("&8[&6Extraction Test&8] &eTest raid ended on death — your real inventory will restore on respawn!"));
            return;
        }

        if (disableKeepInventory) {
            // Override ItemInsurance / keepInventory inside the Extraction Mining World!
            event.setKeepInventory(false);
            event.setKeepLevel(false);
        }
        List<ItemStack> crateItems = event.getDrops().isEmpty() ? collectAllPlayerItems(p) : new ArrayList<>(event.getDrops());
        event.getDrops().clear();
        p.getInventory().clear();
        p.getInventory().setArmorContents(new ItemStack[4]);
        p.getInventory().setItemInOffHand(null);
        spawnDeathCrateFromDrops(p, crateItems);
        boolean isMia = pendingMia.remove(p.getUniqueId());
        statsManager.recordDeath(p, p.getKiller(), false, isMia, activeThemeId);
        endRaidSession(p);
        p.sendMessage(color("&8[&6Extraction&8] &c&lMIA! &7You died inside the Extraction Mining World — your gear is in a Raider Crate for " + (deathCrateDespawnSeconds / 60) + "m."));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player p = event.getPlayer();
        if (testSnapshots.containsKey(p.getUniqueId())) {
            Bukkit.getScheduler().runTaskLater(this, () -> restoreTestSnapshot(p, false), 2L);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerPortal(PlayerPortalEvent event) {
        Player p = event.getPlayer();
        if (!isMiningWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandextraction.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        event.setCancelled(true);
        p.sendMessage(color("&8[&6Extraction&8] &cPortals are disabled inside the Extraction Mining World! Use an &eExtraction Zone &cto escape."));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onRaidCrossWorldTeleport(PlayerTeleportEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from == null || to == null || from.getWorld() == null || to.getWorld() == null) return;
        if (from.getWorld().equals(to.getWorld())) return;

        Player p = event.getPlayer();
        if (allowRaidTeleport.contains(p.getUniqueId())) return;
        if (p.hasPermission("grandlandextraction.admin")
                && (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR)) {
            return;
        }

        boolean fromRaid = isMiningWorld(from.getWorld());
        boolean toRaid = isMiningWorld(to.getWorld());
        if (fromRaid && !toRaid) {
            event.setCancelled(true);
            p.sendMessage(color("&8[&6Extraction&8] &cExternal teleports out of Extraction Raids are blocked! Reach an &eExtraction Zone &cto extract."));
        } else if (!fromRaid && toRaid) {
            // Allow Lobby Portal entry into worldName; block /tpa, /home, /back, etc. into raid worlds
            String fromName = from.getWorld().getName();
            if (fromName.equalsIgnoreCase("lobby") && to.getWorld().getName().equalsIgnoreCase(worldName)) {
                return;
            }
            event.setCancelled(true);
            p.sendMessage(color("&8[&6Extraction&8] &cYou can only enter Extraction via &e/extract enter&c, &e/extract scav&c, or the &bLobby Portal&c!"));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRaidOrePlace(BlockPlaceEvent event) {
        Block b = event.getBlock();
        if (!isMiningWorld(b.getWorld())) return;
        if (!NATURAL_ORES.contains(b.getType())) return;
        placedRaidBlocks
            .computeIfAbsent(b.getWorld().getName().toLowerCase(Locale.ROOT), k -> new HashSet<>())
            .add(packBlockPos(b.getX(), b.getY(), b.getZ()));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onTeleportToRaiderCommand(PlayerCommandPreprocessEvent event) {
        String raw = event.getMessage().trim();
        if (!raw.startsWith("/")) return;
        String[] parts = raw.substring(1).split("\\s+");
        if (parts.length < 2) return;
        String base = parts[0].toLowerCase(Locale.ROOT);
        int colon = base.indexOf(':');
        if (colon >= 0) base = base.substring(colon + 1);

        String effective = base;
        int targetIdx = 1;
        if (base.equals("cmi") && parts.length >= 3) {
            effective = parts[1].toLowerCase(Locale.ROOT);
            targetIdx = 2;
        }
        if (parts.length <= targetIdx) return;
        String targetArg = parts[targetIdx];
        Player p = event.getPlayer();

        if (effective.equals("tpa") || effective.equals("tpahere") || effective.equals("tpask") || effective.equals("call")) {
            Player target = Bukkit.getPlayer(targetArg);
            if (target != null && !target.equals(p) && isMiningWorld(target.getWorld())) {
                event.setCancelled(true);
                p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
                p.sendMessage(color("&8[&6Extraction&8] &c\u26A0 &e" + target.getName()
                    + " &cis currently &4&l[IN RAID]&c! Teleport requests are disabled until they extract."));
            }
            return;
        }
        if (effective.equals("tp") || effective.equals("tpo") || effective.equals("tphere")) {
            Player target = Bukkit.getPlayer(targetArg);
            if (target != null && !target.equals(p) && isMiningWorld(target.getWorld())) {
                p.sendMessage(color("&8[&6Extraction&8] &e\u26A0 Heads up: &f" + target.getName()
                    + " &eis currently &c[IN RAID]&e!"));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        Player p = event.getPlayer();
        if (!isMiningWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandextraction.admin") && p.getGameMode() == GameMode.CREATIVE) return;

        String raw = event.getMessage().trim();
        if (!raw.startsWith("/")) return;
        String[] parts = raw.substring(1).split("\\s+");
        String base = parts[0].toLowerCase(Locale.ROOT);
        int colon = base.indexOf(':');
        if (colon >= 0) base = base.substring(colon + 1);

        // Also catch "/cmi spawn", "/cmi home", "/cmi warp", etc.
        String effective = base;
        if (base.equals("cmi") && parts.length > 1) {
            effective = parts[1].toLowerCase(Locale.ROOT);
        }

        if (blockedCommands.contains(base) || blockedCommands.contains(effective)) {
            event.setCancelled(true);
            p.sendMessage(color("&8[&6Extraction&8] &c/" + effective + " is disabled here! Survive the lock-in timer and reach an &eExtraction Zone &cto escape!"));
        }
    }

    // -------------------- Hostile Buffs & High-Reward Ore Drops --------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        LivingEntity entity = event.getEntity();
        if (!isMiningWorld(entity.getWorld())) return;
        if (entity.getType() == EntityType.ENDER_DRAGON) {
            event.setCancelled(true);
            return;
        }
        if (!(entity instanceof Monster) && entity.getType() != EntityType.GHAST && entity.getType() != EntityType.PHANTOM && entity.getType() != EntityType.MAGMA_CUBE) {
            return;
        }
        CreatureSpawnEvent.SpawnReason spawnReason = event.getSpawnReason();
        boolean isCloseForcedReason = spawnReason == CreatureSpawnEvent.SpawnReason.CUSTOM
            || spawnReason == CreatureSpawnEvent.SpawnReason.REINFORCEMENTS;
        if (isCloseForcedReason) {
            for (Player other : entity.getWorld().getPlayers()) {
                if (other.getLocation().distanceSquared(entity.getLocation()) < 196.0) {
                    event.setCancelled(true);
                    return;
                }
            }
        }
        if (entity instanceof org.bukkit.entity.Zombie z && !z.isAdult()) {
            boolean nearPlayer = false;
            if (!isCloseForcedReason) {
                for (Player other : entity.getWorld().getPlayers()) {
                    if (other.getLocation().distanceSquared(entity.getLocation()) < 784.0) {
                        nearPlayer = true;
                        break;
                    }
                }
            }
            if (isCloseForcedReason || nearPlayer) {
                z.setAdult();
            }
        }
        Theme theme = getActiveTheme();
        if (theme == null) return;

        double maxHp = entity.getMaxHealth();
        double boosted = Math.min(200.0, Math.round(maxHp * theme.healthMultiplier));
        if (boosted > maxHp) {
            entity.setMaxHealth(boosted);
            entity.setHealth(boosted);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!isMiningWorld(event.getEntity().getWorld())) return;
        Entity damager = event.getDamager();
        if (damager instanceof Player && event.getEntity() instanceof Player) {
            if (!pvpEnabled) {
                event.setCancelled(true);
            }
            return;
        }
        if (event.getEntity() instanceof Player && !(damager instanceof Player)) {
            Theme theme = getActiveTheme();
            if (theme != null && theme.damageMultiplier > 1.0) {
                event.setDamage(event.getDamage() * theme.damageMultiplier);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAdvancementCriterionGrant(com.destroystokyo.paper.event.player.PlayerAdvancementCriterionGrantEvent event) {
        if (!disableAdvancements) return;
        Player p = event.getPlayer();
        if (p == null || !isMiningWorld(p.getWorld())) return;
        Object keyObj = event.getAdvancement().getKey();
        if (keyObj != null && String.valueOf(keyObj).startsWith("minecraft:recipes/")) return;
        event.setCancelled(true);
    }

    private void warnElytraDisabled(Player p) {
        long now = System.currentTimeMillis();
        Long last = elytraWarnCooldown.get(p.getUniqueId());
        if (last == null || now - last >= 3000L) {
            elytraWarnCooldown.put(p.getUniqueId(), now);
            p.sendMessage(color("&8[&6Extraction&8] &cElytra gliding is disabled inside Extraction Raids! &7(Your Elytra stays safely equipped.)"));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityToggleGlide(EntityToggleGlideEvent event) {
        if (!disableElytra || !event.isGliding()) return;
        if (!(event.getEntity() instanceof Player p)) return;
        if (!isMiningWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandextraction.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        event.setCancelled(true);
        warnElytraDisabled(p);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onElytraFireworkBoost(PlayerInteractEvent event) {
        if (!disableElytra) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.FIREWORK_ROCKET) return;
        Player p = event.getPlayer();
        if (!isMiningWorld(p.getWorld())) return;
        if (p.hasPermission("grandlandextraction.admin") && p.getGameMode() == GameMode.CREATIVE) return;
        ItemStack chest = p.getInventory().getChestplate();
        boolean wearingElytra = chest != null && chest.getType() == Material.ELYTRA;
        if (p.isGliding() || (action == Action.RIGHT_CLICK_AIR && wearingElytra)) {
            if (p.isGliding()) p.setGliding(false);
            event.setCancelled(true);
            warnElytraDisabled(p);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOreBreak(BlockBreakEvent event) {
        if (!oreBonusEnabled) return;
        Block b = event.getBlock();
        if (!isMiningWorld(b.getWorld())) return;
        if (!NATURAL_ORES.contains(b.getType())) return;

        Set<Long> placed = placedRaidBlocks.get(b.getWorld().getName().toLowerCase(Locale.ROOT));
        if (placed != null && placed.remove(packBlockPos(b.getX(), b.getY(), b.getZ()))) {
            return; // Player-placed ore/debris block — never award bonus or rare drops!
        }

        Player p = event.getPlayer();
        if (p.getGameMode() != GameMode.SURVIVAL) return;

        ItemStack tool = p.getInventory().getItemInMainHand();
        if (tool != null && tool.containsEnchantment(Enchantment.SILK_TOUCH)) {
            return; // No Silk Touch duping of bonus drops
        }

        Theme theme = getActiveTheme();
        double mult = theme != null ? theme.oreMultiplier : baseOreMultiplier;
        int extraGuaranteed = Math.max(0, (int) Math.floor(mult) - 1);
        double frac = mult - Math.floor(mult);
        if (rng.nextDouble() < frac) extraGuaranteed++;

        if (extraGuaranteed > 0) {
            Collection<ItemStack> drops = b.getDrops(tool, p);
            for (ItemStack d : drops) {
                if (d == null || d.getType() == Material.AIR) continue;
                ItemStack bonus = d.clone();
                bonus.setAmount(Math.min(bonus.getMaxStackSize(), d.getAmount() * extraGuaranteed));
                b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), bonus);
            }
        }

        // Rare bonus loot roll on high-tier ores
        if (HIGH_TIER_ORES.contains(b.getType()) && !rareDrops.isEmpty() && rng.nextDouble() < rareDropChance) {
            ItemStack rare = rareDrops.get(rng.nextInt(rareDrops.size())).clone();
            b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), rare);
            p.sendMessage(color("&8[&6Extraction&8] &6Bonus Vein! &aFound extra &e" + rare.getAmount() + "x "
                + rare.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ') + "&a!"));
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
        }
    }

    // -------------------- Hostile Theme Spawner --------------------

    private void spawnThemeThreatNear(Player p, boolean ambush) {
        spawnThemeThreatNear(p, ambush, "has spotted your extraction signal!");
    }

    private void spawnThemeThreatNear(Player p, boolean ambush, String reason) {
        World w = p.getWorld();
        Theme theme = getActiveTheme();
        if (theme == null || theme.mobs.isEmpty()) return;

        // Cap nearby hostiles to keep TPS smooth
        int nearby = 0;
        for (Entity e : p.getNearbyEntities(40, 24, 40)) {
            if (e instanceof Monster || e.getType() == EntityType.GHAST || e.getType() == EntityType.PHANTOM) {
                nearby++;
            }
        }
        if (nearby >= hostileMaxNearby) return;

        String mobName = theme.mobs.get(rng.nextInt(theme.mobs.size()));
        EntityType type;
        try {
            type = EntityType.valueOf(mobName);
        } catch (IllegalArgumentException e) {
            return;
        }

        int dist = ambush
            ? (16 + rng.nextInt(11))
            : (hostileMinDist + rng.nextInt(Math.max(1, hostileMaxDist - hostileMinDist)));
        double angle = rng.nextDouble() * Math.PI * 2.0;
        final int sx = (int) Math.round(p.getLocation().getX() + Math.cos(angle) * dist);
        final int sz = (int) Math.round(p.getLocation().getZ() + Math.sin(angle) * dist);

        // Never force synchronous chunk generation on the main thread (prevents raid freezes!)
        if (!w.isChunkLoaded(sx >> 4, sz >> 4)) {
            w.getChunkAtAsync(sx >> 4, sz >> 4).thenAccept(c ->
                Bukkit.getScheduler().runTask(this, () -> {
                    if (p.isOnline() && isMiningWorld(p.getWorld()) && p.getWorld().equals(w)) {
                        spawnThemeMobAtLoaded(p, w, type, mobName, sx, sz, ambush, reason);
                    }
                })
            );
            return;
        }
        spawnThemeMobAtLoaded(p, w, type, mobName, sx, sz, ambush, reason);
    }

    private void spawnThemeMobAtLoaded(Player p, World w, EntityType type, String mobName, int sx, int sz, boolean ambush, String reason) {
        int sy;
        if (type == EntityType.GHAST || type == EntityType.PHANTOM) {
            sy = Math.max(w.getHighestBlockYAt(sx, sz) + 8, p.getLocation().getBlockY() + 8);
        } else {
            sy = w.getHighestBlockYAt(sx, sz) + 1;
        }

        Location loc = new Location(w, sx + 0.5, sy, sz + 0.5);
        for (Player other : w.getPlayers()) {
            if (other.getLocation().distanceSquared(loc) < 196.0) {
                return;
            }
        }
        Entity spawned = w.spawnEntity(loc, type);
        if (spawned instanceof org.bukkit.entity.Ageable ageable && !ageable.isAdult()) {
            ageable.setAdult();
        }
        if (spawned instanceof Mob mob && ambush && type != EntityType.ENDERMAN && p.hasLineOfSight(mob)) {
            // Only lock onto the raider during an active ambush with actual line-of-sight (no wall-hacking!)
            mob.setTarget(p);
        }
        if (spawned instanceof LivingEntity && ambush) {
            p.sendMessage(color("&8[&6Extraction&8] &c⚠ A hostile &4" + mobName.toLowerCase(Locale.ROOT).replace('_', ' ')
                + " &c" + reason));
        }
    }

    // -------------------- Auto-Reset & Theme Rotation --------------------

    private void checkAutoReset() {
        if (!autoResetEnabled) return;
        String today = LocalDate.now().toString();
        if (today.equals(lastResetDate)) return;

        LocalTime now = LocalTime.now();
        int nowMin = now.getHour() * 60 + now.getMinute();
        int targetMin = autoResetTime.getHour() * 60 + autoResetTime.getMinute();
        int diff = targetMin - nowMin;

        if (diff > 0 && resetWarningMinutes.contains(diff) && !warningsSentToday.contains(diff)) {
            warningsSentToday.add(diff);
            World w = getMiningWorld();
            if (w != null && !w.getPlayers().isEmpty()) {
                for (Player p : w.getPlayers()) {
                    p.sendMessage(color("&8[&6Extraction&8] &c&lWARNING: &eMining World resets in &c" + diff
                        + " minute" + (diff == 1 ? "" : "s") + "&e! Extract now or be evacuated!"));
                    p.playSound(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.6f, 1.3f);
                }
            }
        }

        if (nowMin >= targetMin && nowMin <= targetMin + 2) {
            lastResetDate = today;
            warningsSentToday.clear();
            triggerWorldReset(null);
        }
    }

    private void triggerWorldReset(CommandSender initiator) {
        triggerWorldReset(initiator, null);
    }

    private void triggerWorldReset(CommandSender initiator, String requestedTheme) {
        String resolvedThemeId = null;
        if (requestedTheme != null && !requestedTheme.trim().isEmpty()) {
            String q = requestedTheme.trim().toLowerCase(Locale.ROOT);
            for (Map.Entry<String, Theme> e : themes.entrySet()) {
                String idLow = e.getKey().toLowerCase(Locale.ROOT);
                String nameLow = ChatColor.stripColor(color(e.getValue().displayName)).toLowerCase(Locale.ROOT);
                if (idLow.equals(q)) {
                    resolvedThemeId = e.getKey();
                    break;
                }
                if (resolvedThemeId == null && (idLow.startsWith(q) || idLow.contains(q) || nameLow.contains(q))) {
                    resolvedThemeId = e.getKey();
                }
            }
            if (resolvedThemeId == null) {
                if (initiator != null) {
                    initiator.sendMessage(color("&8[&6Extraction&8] &cUnknown theme '&e" + requestedTheme
                        + "&c'. Valid themes: &f" + String.join(", ", themes.keySet())));
                }
                return;
            }
        }

        Location exit = getExitLocation();
        for (World mw : getAllMiningWorlds()) {
            for (Player p : new ArrayList<>(mw.getPlayers())) {
                endRaidSession(p);
                disconnectedRaids.remove(p.getUniqueId());
                if (testSnapshots.containsKey(p.getUniqueId())) {
                    restoreTestSnapshot(p, false);
                }
                safeExtractTeleport(p, exit);
                p.sendMessage(color("&8[&6Extraction&8] &eThe Mining World is resetting! You have been safely evacuated."));
            }
        }
        placedRaidBlocks.clear();
        this.lastResetAtMs = System.currentTimeMillis();

        if (resolvedThemeId != null) {
            this.activeThemeId = resolvedThemeId;
        } else {
            pickNextTheme();
        }
        activeZones.clear();
        saveState();

        Bukkit.broadcastMessage(color("&8[&6Extraction&8] &6The Extraction Mining World is resetting with a brand-new seed & theme: "
            + getActiveThemeName() + "&6!"));

        if (regenCommand != null && !regenCommand.isEmpty()) {
            String targetWorld = getActiveWorldName();
            String cmd = regenCommand.replace("%world%", targetWorld);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
            // Multiverse-Core requires confirmation in some versions
            Bukkit.getScheduler().runTaskLater(this, () ->
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mv confirm"), 20L);
        }

        // Re-apply world border & spawn fresh random extraction zones once regen finishes
        Bukkit.getScheduler().runTaskLater(this, () -> {
            pickLandRichOverworldCenter(getMiningWorld());
            applyWorldSettings();
            generateRandomZones();
            spawnRaidLootStructures();
            saveState();
            if (initiator != null) {
                initiator.sendMessage(color("&8[&6Extraction&8] &aReset complete! New theme: " + getActiveThemeName()
                    + " &7(" + activeZones.size() + " extracts, " + activeVaults.size() + " locked vaults, " + activeCaches.size() + " caches)."));
            }
        }, 120L);
    }

    private void pickNextTheme() {
        if (themes.isEmpty()) {
            activeThemeId = null;
            return;
        }
        List<String> ids = new ArrayList<>(themes.keySet());
        if (ids.size() > 1 && activeThemeId != null) {
            ids.remove(activeThemeId);
        }
        activeThemeId = ids.get(rng.nextInt(ids.size()));
    }

    private void generateRandomZones() {
        activeZones.clear();
        String[] labels = { "Alpha", "Bravo", "Charlie", "Delta", "Echo", "Foxtrot", "Golf", "Hotel" };
        World w = getMiningWorld();
        double[] center = getBorderCenter(w);
        int minD = zoneMinDist;
        int maxD = zoneMaxDist;
        double minSepSq = (double) zoneMinSeparation * zoneMinSeparation;

        for (int i = 0; i < zoneCount; i++) {
            double bestX = center[0] + 0.5;
            double bestZ = center[1] + 0.5;
            double bestMinDistSq = -1.0;

            // Rejection sampling: try up to 40 candidates to guarantee zones are well-spaced apart
            for (int attempt = 0; attempt < 40; attempt++) {
                double baseAngle = (2.0 * Math.PI * i) / zoneCount;
                double jitter = (rng.nextDouble() * 0.9 - 0.45);
                double angle = baseAngle + jitter;
                double dist = minD + rng.nextDouble() * Math.max(10, maxD - minD);
                double cx = Math.round(center[0] + Math.cos(angle) * dist) + 0.5;
                double cz = Math.round(center[1] + Math.sin(angle) * dist) + 0.5;

                double nearestOtherSq = Double.MAX_VALUE;
                for (Zone existing : activeZones) {
                    double dSq = (existing.x - cx) * (existing.x - cx) + (existing.z - cz) * (existing.z - cz);
                    if (dSq < nearestOtherSq) nearestOtherSq = dSq;
                }
                if (nearestOtherSq >= minSepSq) {
                    bestX = cx;
                    bestZ = cz;
                    break;
                }
                if (nearestOtherSq > bestMinDistSq) {
                    bestMinDistSq = nearestOtherSq;
                    bestX = cx;
                    bestZ = cz;
                }
            }
            String label = "Extract " + (i < labels.length ? labels[i] : ("#" + (i + 1)));
            activeZones.add(new Zone(label, bestX, bestZ));
        }
    }

    // -------------------- Raid Session Helpers --------------------

    private RaidSession startRaidSession(Player p, boolean announce) {
        return startRaidSession(p, announce, p.getLocation());
    }

    private RaidSession startRaidSession(Player p, boolean announce, Location spawnLoc) {
        RaidSession existing = sessions.get(p.getUniqueId());
        if (existing != null) return existing;
        TestSnapshot entrySnap = testSnapshots.get(p.getUniqueId());
        if (entrySnap == null || entrySnap.isScav) {
            statsManager.recordEntry(activeThemeId, entrySnap != null && entrySnap.isScav);
        }

        RaidSession s = new RaidSession(System.currentTimeMillis());
        // Assign the farthest Extraction Zones (opposite side of the map from spawn, true Tarkov style!)
        List<Zone> sorted = new ArrayList<>(activeZones);
        sorted.sort((a, b) -> {
            double da = (a.x - spawnLoc.getX()) * (a.x - spawnLoc.getX()) + (a.z - spawnLoc.getZ()) * (a.z - spawnLoc.getZ());
            double db = (b.x - spawnLoc.getX()) * (b.x - spawnLoc.getX()) + (b.z - spawnLoc.getZ()) * (b.z - spawnLoc.getZ());
            return Double.compare(db, da); // farthest first
        });
        int count = Math.min(assignedExtractsPerRaid, sorted.size());
        for (int i = 0; i < count; i++) {
            s.allowedZones.add(sorted.get(i).label);
        }

        s.bossBar = Bukkit.createBossBar(color("&cExtraction Raid Active"), BarColor.RED, BarStyle.SOLID);
        s.bossBar.addPlayer(p);
        sessions.put(p.getUniqueId(), s);
        inRaidPlayers.add(p.getUniqueId());

        if (announce) {
            Theme t = getActiveTheme();
            p.sendMessage(color("&8&m-----------------------------------------------------"));
            p.sendMessage(color("&c&lENTERED EXTRACTION MINING WORLD &8(" + (pvpEnabled ? "&4PvPvE" : "&ePvE") + "&8)"));
            if (t != null) {
                p.sendMessage(color("&7• Active Theme: " + t.displayName + " &8— &7" + t.description));
            }
            p.sendMessage(color("&7• &cRaid Deadline: &e" + formatDuration(raidDurationSeconds) + " &7— extract anytime before time runs out or lose everything!"));
            if (disableKeepInventory) {
                p.sendMessage(color("&7• &cStakes: &fItem Insurance is &cDISABLED &fhere — die or run out of time and you drop everything!"));
            }
            p.sendMessage(color("&7• &aYour Open Extracts: &e" + String.join("&7, &e", s.allowedZones)
                + " &8(&f/extract zones &8for coords; hold &e" + extractChannelSeconds + "s&8)"));
            p.sendMessage(color("&8&m-----------------------------------------------------"));
            p.playSound(p.getLocation(), Sound.AMBIENT_CAVE, 0.9f, 0.8f);
            boolean isRealRaid = (entrySnap == null || entrySnap.isScav);
            if (isRealRaid && (p.hasPermission("group.admin") || p.hasPermission("grandlandextraction.admin"))) {
                String modeLabel = (entrySnap != null && entrySnap.isScav) ? "Scav" : "PMC";
                p.sendMessage(color("&c&l\u26A0 WARNING: YOU ARE IN ADMIN MODE! \u26A0"));
                p.sendMessage(color("&eYou entered a &f" + modeLabel + " &eraid while on-duty (&c/admin on&e)."));
                p.sendMessage(color("&7Run &c/admin off &7if you want a fair raid (god/fly/admin perks may be active!)."));
                p.sendTitle(color("&c&l\u26A0 ADMIN MODE \u26A0"), color("&eYou joined a " + modeLabel + " raid while in /admin on!"), 10, 60, 15);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 0.7f);
            }
            // Spawn an initial hunting squad 10 seconds after drop-in so danger is immediate!
            if (hostileSpawnerEnabled) {
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (p.isOnline() && isMiningWorld(p.getWorld()) && p.getGameMode() == GameMode.SURVIVAL) {
                        spawnThemeThreatNear(p, false);
                        spawnThemeThreatNear(p, false);
                    }
                }, 200L);
            }
        }
        return s;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRaidPvpDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!isMiningWorld(victim.getWorld())) return;
        Player attacker = null;
        if (event.getDamager() instanceof Player p) {
            attacker = p;
        } else if (event.getDamager() instanceof org.bukkit.entity.Projectile proj
            && proj.getShooter() instanceof Player shooter) {
            attacker = shooter;
        }
        if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId())) return;
        if (getPartyMembers(victim.getUniqueId()).contains(attacker.getUniqueId())) return;
        long now = System.currentTimeMillis();
        lastPvpCombatAt.put(victim.getUniqueId(), now);
        lastPvpCombatAt.put(attacker.getUniqueId(), now);
    }

    private boolean hasNearbyEnemyRaider(Player p, List<Player> players, double maxDist) {
        double maxDistSq = maxDist * maxDist;
        Set<UUID> party = getPartyMembers(p.getUniqueId());
        for (Player other : players) {
            if (other.getUniqueId().equals(p.getUniqueId())) continue;
            if (other.getGameMode() != GameMode.SURVIVAL) continue;
            if (party.contains(other.getUniqueId())) continue;
            if (p.getLocation().distanceSquared(other.getLocation()) <= maxDistSq) {
                return true;
            }
        }
        return false;
    }

    private void endRaidSession(Player p) {
        lastPvpCombatAt.remove(p.getUniqueId());
        inRaidPlayers.remove(p.getUniqueId());
        disconnectedRaids.remove(p.getUniqueId());
        RaidSession s = sessions.remove(p.getUniqueId());
        if (s != null && s.bossBar != null) {
            s.bossBar.removeAll();
        }
    }

    private void updateBossBar(Player p, RaidSession s, String title, double progress, BarColor color) {
        if (s.bossBar == null) {
            s.bossBar = Bukkit.createBossBar("", color, BarStyle.SOLID);
            s.bossBar.addPlayer(p);
        }
        s.bossBar.setTitle(color(title));
        s.bossBar.setColor(color);
        s.bossBar.setProgress(Math.max(0.0, Math.min(1.0, progress)));
    }

    private Zone findNearestAllowedZone(Location loc, RaidSession s) {
        Zone best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Zone z : activeZones) {
            if (s != null && !s.isZoneAllowed(z)) continue;
            double dx = z.x - loc.getX();
            double dz = z.z - loc.getZ();
            double dSq = dx * dx + dz * dz;
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                best = z;
            }
        }
        return best != null ? best : findNearestZone(loc);
    }

    private Zone findNearestZone(Location loc) {
        Zone best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Zone z : activeZones) {
            double dx = z.x - loc.getX();
            double dz = z.z - loc.getZ();
            double dSq = dx * dx + dz * dz;
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                best = z;
            }
        }
        return best;
    }

    private Zone findZoneContaining(Location loc) {
        double rSq = zoneRadius * zoneRadius;
        for (Zone z : activeZones) {
            double dx = z.x - loc.getX();
            double dz = z.z - loc.getZ();
            if (dx * dx + dz * dz <= rSq) {
                return z;
            }
        }
        return null;
    }

    private int[] pickLootXZ(World w) {
        // Spread Loot Caches & Vaults all over the map (0..85% radius), strictly kept >=300m away from every Extraction Zone!
        double[] center = getBorderCenter(w);
        int maxR = Math.max(80, (int) (worldBorderRadius * 0.85));
        double minZoneDistSq = 300.0 * 300.0;
        double minLootDistSq = 150.0 * 150.0;

        int bestX = (int) center[0], bestZ = (int) center[1];
        double bestScore = -1.0;

        for (int attempt = 0; attempt < 80; attempt++) {
            int x = (int) center[0] + rng.nextInt(maxR * 2) - maxR;
            int z = (int) center[1] + rng.nextInt(maxR * 2) - maxR;
            double nearestZoneSq = Double.MAX_VALUE;
            for (Zone zn : activeZones) {
                double dSq = (zn.x - x) * (zn.x - x) + (zn.z - z) * (zn.z - z);
                if (dSq < nearestZoneSq) nearestZoneSq = dSq;
            }
            double nearestLootSq = Double.MAX_VALUE;
            for (VaultRecord vr : activeVaults.values()) {
                double dSq = (vr.x - x) * (vr.x - x) + (vr.z - z) * (vr.z - z);
                if (dSq < nearestLootSq) nearestLootSq = dSq;
            }
            for (int[] c : activeCaches) {
                double dSq = (c[0] - x) * (c[0] - x) + (c[2] - z) * (c[2] - z);
                if (dSq < nearestLootSq) nearestLootSq = dSq;
            }
            if (nearestZoneSq >= minZoneDistSq && nearestLootSq >= minLootDistSq) {
                return new int[]{ x, z };
            }
            double score = Math.min(nearestZoneSq, nearestLootSq);
            if (score > bestScore) {
                bestScore = score;
                bestX = x;
                bestZ = z;
            }
        }
        return new int[]{ bestX, bestZ };
    }

    private void findSafeLootSpotAsync(World w, int retriesLeft, java.util.function.Consumer<Location> callback) {
        int[] xz = pickLootXZ(w);
        int x = xz[0];
        int z = xz[1];
        w.getChunkAtAsync(x >> 4, z >> 4).thenAccept(chunk ->
            Bukkit.getScheduler().runTask(this, () -> {
                Location candidate = findSafeVerticalSpot(w, x, z);
                if (candidate != null) {
                    callback.accept(candidate);
                } else if (retriesLeft > 0) {
                    findSafeLootSpotAsync(w, retriesLeft - 1, callback);
                }
            })
        );
    }

    private int[] pickSmartXZ(World w, boolean avoidPlayers) {
        double[] center = getBorderCenter(w);
        int maxR = Math.max(60, (int) (worldBorderRadius * 0.85));
        double minZoneDistSq = (double) minSpawnDistFromZones * minSpawnDistFromZones;
        double minPlayerDistSq = 60.0 * 60.0;

        int bestX = (int) center[0], bestZ = (int) center[1];
        double bestScore = -1.0;

        for (int attempt = 0; attempt < 60; attempt++) {
            int x = (int) center[0] + rng.nextInt(maxR * 2) - maxR;
            int z = (int) center[1] + rng.nextInt(maxR * 2) - maxR;

            double nearestZoneSq = Double.MAX_VALUE;
            for (Zone zn : activeZones) {
                double dSq = (zn.x - x) * (zn.x - x) + (zn.z - z) * (zn.z - z);
                if (dSq < nearestZoneSq) nearestZoneSq = dSq;
            }
            boolean tooCloseToPlayer = false;
            if (avoidPlayers) {
                for (Player other : w.getPlayers()) {
                    double dSq = (other.getLocation().getX() - x) * (other.getLocation().getX() - x)
                        + (other.getLocation().getZ() - z) * (other.getLocation().getZ() - z);
                    if (dSq < minPlayerDistSq) {
                        tooCloseToPlayer = true;
                        break;
                    }
                }
            }
            if (nearestZoneSq >= minZoneDistSq && !tooCloseToPlayer) {
                return new int[]{ x, z };
            }
            if (nearestZoneSq > bestScore) {
                bestScore = nearestZoneSq;
                bestX = x;
                bestZ = z;
            }
        }
        return new int[]{ bestX, bestZ };
    }

    private void findSafeRandomEntryAsync(World w, boolean avoidPlayers, int retriesLeft, java.util.function.Consumer<Location> callback) {
        int[] xz = pickSmartXZ(w, avoidPlayers);
        int x = xz[0];
        int z = xz[1];
        w.getChunkAtAsync(x >> 4, z >> 4).thenAccept(chunk ->
            Bukkit.getScheduler().runTask(this, () -> {
                Location candidate = findSafeVerticalSpot(w, x, z);
                if (candidate != null) {
                    callback.accept(candidate);
                } else if (retriesLeft > 0) {
                    findSafeRandomEntryAsync(w, avoidPlayers, retriesLeft - 1, callback);
                } else {
                    callback.accept(w.getSpawnLocation());
                }
            })
        );
    }

    private Location findSafeVerticalSpot(World w, int x, int z) {
        if (w.getEnvironment() == World.Environment.NETHER) {
            for (int y = 95; y >= 34; y--) {
                Block feet = w.getBlockAt(x, y, z);
                Block head = w.getBlockAt(x, y + 1, z);
                Block ground = w.getBlockAt(x, y - 1, z);
                Material gm = ground.getType();
                if (feet.getType() == Material.AIR && head.getType() == Material.AIR
                    && gm.isSolid() && gm != Material.LAVA && gm != Material.MAGMA_BLOCK && gm != Material.FIRE) {
                    return new Location(w, x + 0.5, y, z + 0.5);
                }
            }
            return null;
        }
        int y = w.getHighestBlockYAt(x, z);
        if (y < 10 && w.getEnvironment() == World.Environment.THE_END) return null;
        Block ground = w.getBlockAt(x, y, z);
        Material gm = ground.getType();
        if (gm.isSolid() && gm != Material.LAVA && gm != Material.MAGMA_BLOCK && gm != Material.CACTUS) {
            return new Location(w, x + 0.5, y + 1.0, z + 0.5);
        }
        return null;
    }

    private void safeExtractTeleport(Player p, Location exit) {
        p.setFallDistance(0.0f);
        p.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
        p.setFireTicks(0);
        p.setFreezeTicks(0);
        p.removePotionEffect(org.bukkit.potion.PotionEffectType.POISON);
        p.removePotionEffect(org.bukkit.potion.PotionEffectType.WITHER);
        p.setNoDamageTicks(100); // 5 seconds of post-extraction spawn protection
        raidTeleport(p, exit);
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (p.isOnline()) {
                p.setFallDistance(0.0f);
                p.setFireTicks(0);
            }
        }, 1L);
    }

    private Location getExitLocation() {
        World exitW = Bukkit.getWorld(exitWorldName);
        if (exitW == null) exitW = Bukkit.getWorlds().get(0);
        Location loc = exitW.getSpawnLocation().clone();
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        // If feet or head are inside a solid block, scan upward for 2 passable blocks
        if (!exitW.getBlockAt(x, y, z).isPassable() || !exitW.getBlockAt(x, y + 1, z).isPassable()) {
            for (int dy = 1; dy <= 10; dy++) {
                if (exitW.getBlockAt(x, y + dy, z).isPassable() && exitW.getBlockAt(x, y + dy + 1, z).isPassable()) {
                    y = y + dy;
                    break;
                }
            }
        } else if (exitW.getBlockAt(x, y - 1, z).isPassable()) {
            // If standing in mid-air, snap down to the nearest floor (within 6 blocks)
            for (int dy = 1; dy <= 6; dy++) {
                if (!exitW.getBlockAt(x, y - dy - 1, z).isPassable()) {
                    y = y - dy;
                    break;
                }
            }
        }
        loc.setX(x + 0.5);
        loc.setY(y);
        loc.setZ(z + 0.5);
        return loc;
    }

    private String getActiveWorldName() {
        Theme t = getActiveTheme();
        if (t != null && t.worldName != null && !t.worldName.isEmpty() && Bukkit.getWorld(t.worldName) != null) {
            return t.worldName;
        }
        return worldName;
    }

    private World getMiningWorld() {
        return Bukkit.getWorld(getActiveWorldName());
    }

    boolean isMiningWorld(World w) {
        if (w == null) return false;
        String wn = w.getName();
        if (wn.equalsIgnoreCase(worldName) || wn.equalsIgnoreCase(getActiveWorldName())) return true;
        for (Theme t : themes.values()) {
            if (t.worldName != null && wn.equalsIgnoreCase(t.worldName)) return true;
        }
        return false;
    }

    private Theme getActiveTheme() {
        return activeThemeId != null ? themes.get(activeThemeId) : null;
    }

    private String getActiveThemeName() {
        Theme t = getActiveTheme();
        return t != null ? t.displayName : "&cHostile Zone";
    }

    // -------------------- Commands --------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("mounts")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage(color("&cPlayers only."));
                return true;
            }
            mountManager.openStableGui(p);
            return true;
        }
        String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);

        if (sub.equals("mounts") || sub.equals("mount") || sub.equals("stable")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage(color("&cPlayers only."));
                return true;
            }
            mountManager.openStableGui(p);
            return true;
        }

        if (sub.equals("analytics") || sub.equals("telemetry")) {
            if (!sender.hasPermission("grandlandextraction.admin")) {
                sender.sendMessage(color("&cNo permission."));
                return true;
            }
            statsManager.sendAnalytics(sender);
            return true;
        }

        if (sub.equals("stats") || sub.equals("dossier") || sub.equals("profile")) {
            if (args.length >= 2) {
                org.bukkit.OfflinePlayer op = Bukkit.getOfflinePlayer(args[1]);
                String nm = op.getName() != null ? op.getName() : args[1];
                statsManager.sendPlayerStats(sender, op.getUniqueId(), nm);
            } else if (sender instanceof Player p) {
                statsManager.sendPlayerStats(sender, p.getUniqueId(), p.getName());
            } else {
                sender.sendMessage(color("&eUsage: /extract stats <player>"));
            }
            return true;
        }

        if (sub.equals("top") || sub.equals("leaderboard") || sub.equals("rank") || sub.equals("rankings")) {
            statsManager.sendLeaderboard(sender, args.length >= 2 ? args[1] : "rating");
            return true;
        }

        if (sub.equals("reload")) {
            if (!sender.hasPermission("grandlandextraction.admin")) {
                sender.sendMessage(color("&cNo permission."));
                return true;
            }
            loadSettings();
            applyWorldSettings();
            sender.sendMessage(color("&8[&6Extraction&8] &aReloaded config.yml! Active theme: " + getActiveThemeName()));
            return true;
        }

        if (sub.equals("reset")) {
            if (!sender.hasPermission("grandlandextraction.admin")) {
                sender.sendMessage(color("&cNo permission."));
                return true;
            }
            triggerWorldReset(sender, args.length >= 2 ? args[1] : null);
            return true;
        }

        if (sub.equals("givekey")) {
            if (!sender.hasPermission("grandlandextraction.admin")) {
                sender.sendMessage(color("&cNo permission."));
                return true;
            }
            if (args.length < 3) {
                sender.sendMessage(color("&eUsage: /extract givekey <player> <armory|vault|marked>"));
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(color("&cPlayer not online: " + args[1]));
                return true;
            }
            String tier = args[2].toLowerCase(Locale.ROOT);
            if (!tier.equals("armory") && !tier.equals("vault") && !tier.equals("marked")) {
                sender.sendMessage(color("&cTier must be armory, vault, or marked."));
                return true;
            }
            ItemStack key = createExtractionKey(tier, defaultUsesForTier(tier));
            target.getInventory().addItem(key);
            sender.sendMessage(color("&8[&6Extraction&8] &aGave " + keyDisplayName(tier) + " &ato &e" + target.getName() + "&a."));
            target.sendMessage(color("&8[&6Extraction&8] &aReceived " + keyDisplayName(tier) + "&a!"));
            return true;
        }

        if (sub.equals("vaults")) {
            int locked = 0;
            for (VaultRecord v : activeVaults.values()) {
                if (!v.unlocked) locked++;
            }
            sender.sendMessage(color("&6&lRaid Vaults & Caches &7(" + getActiveWorldName() + "):"));
            sender.sendMessage(color("&7• Locked Vaults Remaining: &e" + locked + " / " + activeVaults.size()
                + " &8(Armory, Vault & Marked Room keys unlock them!)"));
            sender.sendMessage(color("&7• Loot Caches Spawned: &e" + activeCaches.size()
                + " &8(look for glowing flame/portal particles nearby!)"));
            if (sender.hasPermission("grandlandextraction.admin")) {
                for (VaultRecord v : activeVaults.values()) {
                    sender.sendMessage(color("&8  [Admin] " + keyDisplayName(v.tier) + " &7@ &b" + v.x + ", " + v.y + ", " + v.z
                        + (v.unlocked ? " &a(Unlocked)" : " &c(Locked)")));
                }
            }
            return true;
        }

        if (sub.equals("scavtest")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage("Players only.");
                return true;
            }
            if (!p.hasPermission("grandlandextraction.admin")) {
                p.sendMessage(color("&cNo permission."));
                return true;
            }
            if (testSnapshots.containsKey(p.getUniqueId())) {
                endRaidSession(p);
                restoreTestSnapshot(p, true);
                return true;
            }
            World w = getMiningWorld();
            if (w == null) {
                p.sendMessage(color("&cExtraction world '" + getActiveWorldName() + "' is not loaded."));
                return true;
            }
            startScavRaid(p, w, false); // isRealScav=false -> pure sandbox test (zero loot kept/dropped!)
            return true;
        }

        if (sub.equals("scav")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage("Players only.");
                return true;
            }
            if (!p.hasPermission("grandlandextraction.use") && !p.hasPermission("grandlandextraction.admin")) {
                p.sendMessage(color("&8[&6Extraction&8] &cYou must reach &eCitizen &crank to enter the Extraction Mining World! (&7/rankup&c)"));
                return true;
            }
            if (isMiningWorld(p.getWorld()) || testSnapshots.containsKey(p.getUniqueId())) {
                p.sendMessage(color("&8[&6Scav Raid&8] &eYou are already inside a raid!"));
                return true;
            }
            boolean bypassCd = scavAdminBypassCooldown && p.hasPermission("grandlandextraction.admin");
            Long cdUntil = scavCooldownUntil.get(p.getUniqueId());
            if (!bypassCd && cdUntil != null && cdUntil > System.currentTimeMillis()) {
                long leftSec = (cdUntil - System.currentTimeMillis()) / 1000L;
                p.sendMessage(color("&8[&6Scav Raid&8] &cYour Scav is resting! Ready again in &e" + formatDuration(leftSec) + "&c."));
                return true;
            }
            World w = getMiningWorld();
            if (w == null) {
                p.sendMessage(color("&cExtraction world '" + getActiveWorldName() + "' is not loaded."));
                return true;
            }
            startScavRaid(p, w, true);
            return true;
        }

        if (sub.equals("claim") || sub.equals("pickup")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage("Players only.");
                return true;
            }
            handleScavClaim(p);
            return true;
        }

        if (sub.equals("test")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage("Players only.");
                return true;
            }
            if (!p.hasPermission("grandlandextraction.admin")) {
                p.sendMessage(color("&cNo permission."));
                return true;
            }
            if (testSnapshots.containsKey(p.getUniqueId())) {
                // End active test raid early & restore original items + location
                endRaidSession(p);
                restoreTestSnapshot(p, true);
                return true;
            }
            World w = getMiningWorld();
            if (w == null) {
                p.sendMessage(color("&cExtraction world '" + worldName + "' is not loaded."));
                return true;
            }
            startAdminTestRaid(p, w);
            return true;
        }

        if (sub.equals("enter")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage("Players only.");
                return true;
            }
            if (!p.hasPermission("grandlandextraction.use") && !p.hasPermission("grandlandextraction.admin")) {
                p.sendMessage(color("&8[&6Extraction&8] &cYou must reach &eCitizen &crank to enter the Extraction Mining World! (&7/rankup&c)"));
                return true;
            }
            if (isMiningWorld(p.getWorld())) {
                p.sendMessage(color("&8[&6Extraction&8] &eYou are already inside the Extraction Mining World!"));
                return true;
            }
            World w = getMiningWorld();
            if (w == null) {
                p.sendMessage(color("&cExtraction world '" + worldName + "' is not loaded."));
                return true;
            }
            p.sendMessage(color("&8[&6Extraction&8] &7Finding safe drop zone..."));
            findSafeRandomEntryAsync(w, true, 6, drop -> {
                if (p.isOnline()) {
                    startRaidSession(p, true, drop);
                    raidTeleport(p, drop);
                }
            });
            return true;
        }

        if (sub.equals("zones")) {
            RaidSession s = sender instanceof Player p ? sessions.get(p.getUniqueId()) : null;
            sender.sendMessage(color("&6&lExtraction Zones &7(" + getActiveWorldName() + ", " + (int) (worldBorderRadius * 2) + "x" + (int) (worldBorderRadius * 2) + "):"));
            for (Zone z : activeZones) {
                String tag = "";
                if (s != null) {
                    tag = s.isZoneAllowed(z) ? " &a[OPEN]" : " &8[CLOSED]";
                }
                sender.sendMessage(color("&7• &e" + z.label + tag + " &8— &fX: &b" + (int) z.x + "&f, Z: &b" + (int) z.z));
            }
            return true;
        }

        if (sub.equals("theme")) {
            Theme t = getActiveTheme();
            if (t == null) {
                sender.sendMessage(color("&7No active theme configured."));
                return true;
            }
            sender.sendMessage(color("&8&m-----------------------------------------------------"));
            sender.sendMessage(color("&6&lActive Mining World Theme: " + t.displayName));
            sender.sendMessage(color("&7" + t.description));
            sender.sendMessage(color("&7• Ore Bonus: &a" + t.oreMultiplier + "x &8| &7Mob HP: &c" + t.healthMultiplier
                + "x &8| &7Mob Damage: &c" + t.damageMultiplier + "x"));
            sender.sendMessage(color("&7• Mode: " + (pvpEnabled ? "&4PvPvE (Full Loot)" : "&ePvE Only")
                + " &8| &7Daily Reset: &e" + autoResetTime));
            sender.sendMessage(color("&8&m-----------------------------------------------------"));
            return true;
        }

        if (sub.equals("status") && sender instanceof Player p) {
            if (!isMiningWorld(p.getWorld())) {
                p.sendMessage(color("&8[&6Extraction&8] &7You are not currently in a raid. Use &e/extract enter &7or the Lobby portal!"));
                return true;
            }
            RaidSession s = sessions.get(p.getUniqueId());
            long elapsed = s != null ? (System.currentTimeMillis() - s.enteredAtMs) / 1000L : 0L;
            long timeLeft = Math.max(0L, raidDurationSeconds - elapsed);
            Zone nearest = findNearestZone(p.getLocation());
            p.sendMessage(color("&8[&6Extraction&8] &7Theme: " + getActiveThemeName()
                + " &8| &7Time Remaining: &e" + formatDuration(timeLeft)));
            if (nearest != null) {
                int dist = (int) Math.round(Math.hypot(nearest.x - p.getLocation().getX(), nearest.z - p.getLocation().getZ()));
                p.sendMessage(color("&7Nearest Zone: &e" + nearest.label + " &8(&bX:" + (int) nearest.x + ", Z:" + (int) nearest.z
                    + "&8, &f" + dist + "m away)"));
            }
            return true;
        }

        sender.sendMessage(color("&8&m-----------------------------------------------------"));
        sender.sendMessage(color("&6&lGrand Land Extraction &8(&c" + (pvpEnabled ? "PvPvE" : "PvE") + "&8)"));
        sender.sendMessage(color("&7Current Theme: " + getActiveThemeName() + " &8| &7Resets daily at &e" + autoResetTime));
        sender.sendMessage(color("&7• &e/extract enter &7— Drop in &fSOLO &7(use the &bLobby Portal &7to drop with your Party, max " + maxPartyRaidPlayers + "!)"));
        sender.sendMessage(color("&7• &e/extract scav &7— Zero-risk &6Scav Run &7with random budget kit &8(" + (scavCooldownSeconds / 60) + "m cooldown; keep loot if you extract!)"));
        sender.sendMessage(color("&7• &e/extract claim &7— Collect overflow Scav extraction loot"));
        sender.sendMessage(color("&7• &e/extract stats [player] &8| &e/extract top [rating|extractions|streak|kills|codex]"));
        sender.sendMessage(color("&7• &e/extract zones &8| &e/extract vaults &8| &e/extract theme &8| &e/extract status"));
        if (sender.hasPermission("grandlandextraction.admin")) {
            sender.sendMessage(color("&7• &c/extract analytics &7— Admin balance telemetry & recent rare drops"));
            sender.sendMessage(color("&7• &c/extract test &8| &c/extract scavtest &7— Safe admin Diamond / Scav test raids (restores real items)"));
            sender.sendMessage(color("&7• &c/extract reset &7— Evacuate, regen world & rotate theme | &c/extract reload"));
        }
        sender.sendMessage(color("&8&m-----------------------------------------------------"));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> opts = new ArrayList<>(Arrays.asList("enter", "scav", "claim", "mounts", "stats", "top", "zones", "vaults", "theme", "status"));
            if (sender.hasPermission("grandlandextraction.admin")) {
                opts.add("analytics");
                opts.add("test");
                opts.add("scavtest");
                opts.add("givekey");
                opts.add("reset");
                opts.add("reload");
            }
            String pre = args[0].toLowerCase(Locale.ROOT);
            opts.removeIf(s -> !s.startsWith(pre));
            return opts;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("reset") && sender.hasPermission("grandlandextraction.admin")) {
            List<String> ids = new ArrayList<>(themes.keySet());
            String pre = args[1].toLowerCase(Locale.ROOT);
            ids.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(pre));
            return ids;
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("top") || args[0].equalsIgnoreCase("leaderboard"))) {
            List<String> cats = new ArrayList<>(Arrays.asList("rating", "extractions", "streak", "kills", "codex"));
            String pre = args[1].toLowerCase(Locale.ROOT);
            cats.removeIf(s -> !s.startsWith(pre));
            return cats;
        }
        return Collections.emptyList();
    }

    // -------------------- Loot Caches, Locked Vaults & Multi-Use Keys --------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVaultInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block b = event.getClickedBlock();
        if (b == null) return;
        // Prevent accidentally burning an Extraction Raid Key on a vanilla Trial Chamber Vault!
        if ("VAULT".equals(b.getType().name()) && (getKeyTier(event.getPlayer().getInventory().getItemInMainHand()) != null
                || getKeyTier(event.getPlayer().getInventory().getItemInOffHand()) != null)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(color("&8[&6Extraction&8] &cThat's an Extraction Raid Key — use it on a Locked Raid Vault, not a Trial Chamber Vault!"));
            return;
        }
        if (!isMiningWorld(b.getWorld())) return;

        VaultRecord v = activeVaults.get(vaultKey(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()));
        if (v == null) {
            // Check if player opened a Loot Cache barrel
            if (b.getType() == Material.BARREL) {
                for (int i = 0; i < activeCaches.size(); i++) {
                    int[] c = activeCaches.get(i);
                    if (c[0] == b.getX() && c[1] == b.getY() && c[2] == b.getZ()) {
                        activeCaches.remove(i);
                        saveState();
                        lootedCaches.add(new LootedCache(
                            b.getWorld().getName(),
                            b.getX(),
                            b.getY(),
                            b.getZ(),
                            System.currentTimeMillis() + (cacheDespawnSeconds * 1000L)
                        ));
                        if (statsManager != null) {
                            statsManager.recordContainerOpen(activeThemeId, "cache");
                        }
                        if (hostileSpawnerEnabled && rng.nextDouble() < 0.45) {
                            spawnThemeThreatNear(event.getPlayer(), true, "heard you looting a cache!");
                        }
                        break;
                    }
                }
            }
            return;
        }
        if (v.unlocked) return;

        Player p = event.getPlayer();
        ItemStack hand = p.getInventory().getItemInMainHand();
        String heldTier = getKeyTier(hand);

        if (heldTier == null || !heldTier.equals(v.tier)) {
            event.setCancelled(true);
            p.sendMessage(color("&8[&6Locked Vault&8] &cThis is a locked " + vaultDisplayName(v.tier)
                + "&c! Requires a " + keyDisplayName(v.tier) + " &7(found in Loot Caches, raid mobs, or &e/flea&7)."));
            p.playSound(b.getLocation(), Sound.BLOCK_CHEST_LOCKED, 0.9f, 0.8f);
            return;
        }

        // Consume 1 use of the matching Extraction Key & unlock vault!
        consumeKeyUse(p, hand, v.tier);
        v.unlocked = true;
        saveState();
        if (statsManager != null) {
            statsManager.recordContainerOpen(activeThemeId, v.tier);
        }

        if (b.getState() instanceof Chest chest) {
            fillVaultChest(chest.getInventory(), v.tier);
        }

        p.playSound(b.getLocation(), Sound.BLOCK_IRON_DOOR_OPEN, 1.0f, 0.9f);
        p.playSound(b.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.3f);
        b.getWorld().spawnParticle(Particle.END_ROD, b.getLocation().add(0.5, 1.0, 0.5), 25, 0.5, 0.5, 0.5, 0.08);
        p.sendMessage(color("&8[&6Vault Unlocked&8] &aUnlocked " + vaultDisplayName(v.tier)
            + "&a! Grab the loot fast — guards are incoming!"));

        // Spawn vault guard ambush!
        if (hostileSpawnerEnabled) {
            spawnThemeThreatNear(p, true, "heard you unlock the vault!");
            if (v.tier.equals("marked")) {
                spawnThemeThreatNear(p, true, "heard you unlock the Marked Room!");
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onVaultBreak(BlockBreakEvent event) {
        Block b = event.getBlock();
        if (!isMiningWorld(b.getWorld())) return;
        VaultRecord v = activeVaults.get(vaultKey(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()));
        if (v != null && !v.unlocked && !event.getPlayer().hasPermission("grandlandextraction.admin")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(color("&8[&6Locked Vault&8] &cLocked vaults cannot be broken — unlock with a "
                + keyDisplayName(v.tier) + "&c!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(this::isProtectedVaultBlock);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(this::isProtectedVaultBlock);
    }

    private boolean isProtectedVaultBlock(Block b) {
        if (!isMiningWorld(b.getWorld())) return false;
        String key = vaultKey(b.getWorld().getName(), b.getX(), b.getY(), b.getZ());
        if (activeDeathCrates.containsKey(key)) return true;
        VaultRecord v = activeVaults.get(key);
        return v != null && !v.unlocked;
    }

    // -------------------- Raider Death Crates (30m Tarkov Loot Bodies) --------------------

    private void spawnDeathCrateFromDrops(Player p, List<ItemStack> drops) {
        if (!deathCrateEnabled || drops == null || drops.isEmpty()) return;
        List<ItemStack> valid = new ArrayList<>();
        for (ItemStack it : drops) {
            if (it != null && it.getType() != Material.AIR) valid.add(it.clone());
        }
        if (valid.isEmpty()) return;

        Location loc = p.getLocation();
        World w = loc.getWorld();
        if (w == null) return;

        int y = Math.max(w.getMinHeight() + 1, Math.min(w.getMaxHeight() - 2, loc.getBlockY()));
        Block primary = w.getBlockAt(loc.getBlockX(), y, loc.getBlockZ());
        if (primary.getType().isSolid() && primary.getRelative(0, 1, 0).getType() == Material.AIR) {
            primary = primary.getRelative(0, 1, 0);
        }

        // Prevent explosions/items flying everywhere
        drops.clear();

        boolean needDouble = valid.size() > 27;
        Block secondary = null;
        if (needDouble) {
            Block east = primary.getRelative(BlockFace.EAST);
            if (!east.getType().isSolid()) {
                secondary = east;
            }
        }

        primary.setType(Material.CHEST, false);
        if (secondary != null) {
            secondary.setType(Material.CHEST, false);
            if (primary.getBlockData() instanceof org.bukkit.block.data.type.Chest c1
                && secondary.getBlockData() instanceof org.bukkit.block.data.type.Chest c2) {
                c1.setFacing(BlockFace.NORTH);
                c1.setType(Type.RIGHT);
                c2.setFacing(BlockFace.NORTH);
                c2.setType(Type.LEFT);
                primary.setBlockData(c1, false);
                secondary.setBlockData(c2, false);
            }
        }

        if (primary.getState() instanceof Chest chestState) {
            chestState.setCustomName(color("&c" + p.getName() + "'s Body"));
            chestState.update(true, false);
        }
        if (secondary != null && secondary.getState() instanceof Chest chestState2) {
            chestState2.setCustomName(color("&c" + p.getName() + "'s Body"));
            chestState2.update(true, false);
        }

        if (primary.getState() instanceof Chest chestState) {
            Inventory inv = chestState.getInventory();
            for (ItemStack it : valid) {
                inv.addItem(it);
            }
        }

        long expiresAt = System.currentTimeMillis() + (deathCrateDespawnSeconds * 1000L);
        DeathCrate crate = new DeathCrate(
            p.getUniqueId(),
            p.getName(),
            w.getName(),
            primary.getX(), primary.getY(), primary.getZ(),
            secondary != null,
            secondary != null ? secondary.getX() : 0,
            secondary != null ? secondary.getY() : 0,
            secondary != null ? secondary.getZ() : 0,
            expiresAt
        );
        activeDeathCrates.put(vaultKey(w.getName(), primary.getX(), primary.getY(), primary.getZ()), crate);
        if (secondary != null) {
            activeDeathCrates.put(vaultKey(w.getName(), secondary.getX(), secondary.getY(), secondary.getZ()), crate);
        }
        getLogger().info("Spawned Raider Death Crate for " + p.getName() + " at " + w.getName()
            + " (" + primary.getX() + ", " + primary.getY() + ", " + primary.getZ() + ") with " + valid.size() + " stack(s).");
    }

    private DeathCrate findDeathCrate(Block b) {
        if (b == null || activeDeathCrates.isEmpty()) return null;
        return activeDeathCrates.get(vaultKey(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()));
    }

    private DeathCrate findDeathCrate(InventoryHolder holder) {
        if (holder == null || activeDeathCrates.isEmpty()) return null;
        if (holder instanceof Chest c) {
            return activeDeathCrates.get(vaultKey(c.getWorld().getName(), c.getX(), c.getY(), c.getZ()));
        }
        if (holder instanceof DoubleChest dc) {
            DeathCrate crate = null;
            if (dc.getLeftSide() instanceof Chest l) {
                crate = activeDeathCrates.get(vaultKey(l.getWorld().getName(), l.getX(), l.getY(), l.getZ()));
            }
            if (crate == null && dc.getRightSide() instanceof Chest r) {
                crate = activeDeathCrates.get(vaultKey(r.getWorld().getName(), r.getX(), r.getY(), r.getZ()));
            }
            return crate;
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeathCrateInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block b = event.getClickedBlock();
        DeathCrate crate = findDeathCrate(b);
        if (crate == null) return;
        if (deathCrateBlockSelfLoot && crate.ownerId.equals(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) {
                event.getPlayer().sendMessage(color("&8[&cDeath Crate&8] &cYou cannot loot your own body! &7(Other raiders or teammates can still loot it.)"));
                event.getPlayer().playSound(b.getLocation(), Sound.BLOCK_CHEST_LOCKED, 0.9f, 0.8f);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeathCrateOpen(InventoryOpenEvent event) {
        if (!deathCrateBlockSelfLoot || activeDeathCrates.isEmpty()) return;
        DeathCrate crate = findDeathCrate(event.getInventory().getHolder());
        if (crate != null && crate.ownerId.equals(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeathCrateBreak(BlockBreakEvent event) {
        Block b = event.getBlock();
        DeathCrate crate = findDeathCrate(b);
        if (crate == null) return;
        if (deathCrateBlockSelfLoot && crate.ownerId.equals(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(color("&8[&cDeath Crate&8] &cYou cannot break your own body crate!"));
            event.getPlayer().playSound(b.getLocation(), Sound.BLOCK_CHEST_LOCKED, 0.9f, 0.8f);
            return;
        }
        // If another raider breaks the crate, stop tracking this chest half
        activeDeathCrates.remove(vaultKey(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeathCrateHopperMove(InventoryMoveItemEvent event) {
        if (activeDeathCrates.isEmpty()) return;
        if (findDeathCrate(event.getSource().getHolder()) != null) {
            event.setCancelled(true);
        }
    }

    private void tickDeathCrates(World activeWorld, List<Player> players) {
        if (activeDeathCrates.isEmpty()) return;
        long now = System.currentTimeMillis();
        Set<DeathCrate> unique = new HashSet<>(activeDeathCrates.values());
        for (DeathCrate crate : unique) {
            if (now >= crate.expiresAtMs) {
                removeDeathCrate(crate);
                continue;
            }
            if (activeWorld != null && crate.world.equalsIgnoreCase(activeWorld.getName()) && !players.isEmpty()) {
                Location cLoc = new Location(activeWorld, crate.x1 + 0.5, crate.y1 + 1.0, crate.z1 + 0.5);
                for (Player p : players) {
                    if (p.getLocation().distanceSquared(cLoc) <= 24.0 * 24.0) {
                        activeWorld.spawnParticle(Particle.SOUL_FIRE_FLAME, cLoc, 2, 0.25, 0.2, 0.25, 0.01);
                        break;
                    }
                }
            }
        }
    }

    private void removeDeathCrate(DeathCrate crate) {
        activeDeathCrates.remove(vaultKey(crate.world, crate.x1, crate.y1, crate.z1));
        if (crate.isDouble) {
            activeDeathCrates.remove(vaultKey(crate.world, crate.x2, crate.y2, crate.z2));
        }
        World w = Bukkit.getWorld(crate.world);
        if (w == null) return;
        Block b1 = w.getBlockAt(crate.x1, crate.y1, crate.z1);
        if (b1.getState() instanceof Chest ch) ch.getInventory().clear();
        if (b1.getType() == Material.CHEST) b1.setType(Material.AIR, false);
        if (crate.isDouble) {
            Block b2 = w.getBlockAt(crate.x2, crate.y2, crate.z2);
            if (b2.getState() instanceof Chest ch2) ch2.getInventory().clear();
            if (b2.getType() == Material.CHEST) b2.setType(Material.AIR, false);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeathCrateClose(InventoryCloseEvent event) {
        if (activeDeathCrates.isEmpty()) return;
        Inventory inv = event.getInventory();
        DeathCrate crate = findDeathCrate(inv.getHolder());
        if (crate == null) return;

        // Auto-remove Death Crate immediately once completely looted!
        for (ItemStack it : inv.getContents()) {
            if (it != null && it.getType() != Material.AIR) return;
        }
        removeDeathCrate(crate);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onMobDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!lootEnabled || !isMiningWorld(entity.getWorld())) return;
        Player killer = entity.getKiller();
        if (killer == null) return;
        TestSnapshot snap = testSnapshots.get(killer.getUniqueId());
        if (snap != null && !snap.isScav) return; // No key farming in admin test mode (Scav runs CAN find keys!)

        EntityType t = entity.getType();
        boolean isBoss = (t == EntityType.WARDEN || t == EntityType.RAVAGER || t == EntityType.GHAST
            || t == EntityType.EVOKER || t == EntityType.PIGLIN_BRUTE || t == EntityType.SHULKER);
        double chance = isBoss ? bossKeyDropChance : mobKeyDropChance;
        if (rng.nextDouble() < chance) {
            String tier = rollRandomKeyTier(isBoss);
            ItemStack key = createExtractionKey(tier, defaultUsesForTier(tier));
            event.getDrops().add(key);
            killer.sendMessage(color("&8[&6Extraction&8] &6Rare Drop! &aThe defeated mob dropped a " + keyDisplayName(tier)
                + "&a! &7(Extract to keep it or sell on &e/flea&7!)"));
            killer.playSound(killer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.4f);
        }
    }

    private void spawnRaidLootStructures() {
        activeVaults.clear();
        activeCaches.clear();
        lootedCaches.clear();
        if (!lootEnabled) return;
        World w = getMiningWorld();
        if (w == null) return;

        // Stagger async chunk loads (1 structure every 10 ticks = 0ms main-thread lag!)
        long delayTicks = 10L;
        String[] tiers = { "armory", "vault", "marked" };
        for (String tier : tiers) {
            for (int i = 0; i < vaultCountPerTier; i++) {
                final String t = tier;
                Bukkit.getScheduler().runTaskLater(this, () ->
                    findSafeLootSpotAsync(w, 16, loc -> {
                        Block chestBlock = buildVaultPoi(w, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), t);
                        String k = vaultKey(w.getName(), chestBlock.getX(), chestBlock.getY(), chestBlock.getZ());
                        activeVaults.put(k, new VaultRecord(w.getName(), chestBlock.getX(), chestBlock.getY(), chestBlock.getZ(), t, false));
                        saveState();
                    }), delayTicks);
                delayTicks += 10L;
            }
        }

        // First 6 Loot Caches spawn inside Watchtowers (3) and Abandoned Raider Camps (3); the rest scatter across the map
        for (int i = 0; i < lootCacheCount; i++) {
            final int idx = i;
            Bukkit.getScheduler().runTaskLater(this, () ->
                findSafeLootSpotAsync(w, 16, loc -> {
                    if (idx < 3) {
                        buildWatchtowerPoi(w, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                    } else if (idx < 6) {
                        buildRaiderCampPoi(w, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                    } else {
                        placeCacheBarrel(w, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                    }
                }), delayTicks);
            delayTicks += 10L;
        }
    }

    private record LootedCache(String worldName, int x, int y, int z, long despawnAtMs) {}

    private void startCacheLifecycleTasks() {
        // 1. Every 30s: clear & remove opened Loot Cache barrels once their 5m timer expires
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (lootedCaches.isEmpty()) return;
            long now = System.currentTimeMillis();
            List<LootedCache> due = new ArrayList<>();
            java.util.Iterator<LootedCache> it = lootedCaches.iterator();
            while (it.hasNext()) {
                LootedCache lc = it.next();
                if (now >= lc.despawnAtMs()) {
                    due.add(lc);
                    it.remove();
                }
            }
            for (LootedCache lc : due) {
                World w = Bukkit.getWorld(lc.worldName());
                if (w == null) continue;
                w.getChunkAtAsync(lc.x() >> 4, lc.z() >> 4).thenAccept(chunk ->
                    Bukkit.getScheduler().runTask(this, () -> {
                        Block b = w.getBlockAt(lc.x(), lc.y(), lc.z());
                        if (b.getType() != Material.BARREL) return;
                        if (b.getState() instanceof Barrel barrel) {
                            if (!barrel.getInventory().getViewers().isEmpty()) {
                                // Still being looted — retry in 60s
                                lootedCaches.add(new LootedCache(lc.worldName(), lc.x(), lc.y(), lc.z(), System.currentTimeMillis() + 60_000L));
                                return;
                            }
                            barrel.getInventory().clear();
                        }
                        b.setType(Material.AIR, false);
                    })
                );
            }
        }, 600L, 600L);

        // 2. Every cacheReplenishMinutes (default 30m): top up opened/despawned caches to lootCacheCount
        long replenishTicks = Math.max(5, cacheReplenishMinutes) * 1200L;
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!lootEnabled || lootCacheCount <= 0) return;
            World w = getMiningWorld();
            if (w == null) return;
            int missing = lootCacheCount - (activeCaches.size() + lootedCaches.size());
            if (missing <= 0) return;
            final double minPlayerDistSq = cacheReplenishMinPlayerDist * cacheReplenishMinPlayerDist;
            long delayTicks = 10L;
            for (int i = 0; i < missing; i++) {
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (activeCaches.size() + lootedCaches.size() >= lootCacheCount) return;
                    findSafeLootSpotAsync(w, 16, loc -> {
                        if (activeCaches.size() + lootedCaches.size() >= lootCacheCount) return;
                        for (Player p : w.getPlayers()) {
                            if (p.getLocation().distanceSquared(loc) < minPlayerDistSq) return;
                        }
                        placeCacheBarrel(w, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
                    });
                }, delayTicks);
                delayTicks += 10L;
            }
            getLogger().info("[Extraction] Replenishing up to " + missing + " Loot Cache(s) (active="
                + activeCaches.size() + ", despawning=" + lootedCaches.size() + ", cap=" + lootCacheCount + ").");
        }, replenishTicks, replenishTicks);
    }

    private void placeCacheBarrel(World w, int x, int y, int z) {
        placeCacheBarrel(w, x, y, z, true);
    }

    private void placeCacheBarrel(World w, int x, int y, int z, boolean allowKey) {
        Block barrelBlock = w.getBlockAt(x, y, z);
        barrelBlock.setType(Material.BARREL, false);
        if (barrelBlock.getState() instanceof Barrel barrel) {
            fillLootCache(barrel.getInventory(), allowKey);
        }
        activeCaches.add(new int[]{ x, y, z });
        saveState();
    }

    private Material[] poiPalette(World w) {
        // [0]=wall, [1]=crackedWall, [2]=floor, [3]=pillar, [4]=fence, [5]=lantern
        if (w.getEnvironment() == World.Environment.NETHER) {
            return new Material[]{
                Material.POLISHED_BLACKSTONE_BRICKS, Material.CRACKED_POLISHED_BLACKSTONE_BRICKS,
                Material.BLACKSTONE, Material.BASALT, Material.NETHER_BRICK_FENCE, Material.SOUL_LANTERN
            };
        } else if (w.getEnvironment() == World.Environment.THE_END) {
            return new Material[]{
                Material.END_STONE_BRICKS, Material.PURPUR_BLOCK,
                Material.END_STONE, Material.PURPUR_PILLAR, Material.IRON_BARS, Material.END_ROD
            };
        }
        return new Material[]{
            Material.DEEPSLATE_BRICKS, Material.CRACKED_DEEPSLATE_BRICKS,
            Material.COBBLED_DEEPSLATE, Material.DARK_OAK_LOG, Material.DARK_OAK_FENCE, Material.LANTERN
        };
    }

    private void layFoundation(World w, int cx, int cy, int cz, int rx, int rz, Material floorMat, Material fillMat) {
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                // Fill downwards up to 6 blocks so POIs never float on hills
                for (int dy = 1; dy <= 6; dy++) {
                    Block b = w.getBlockAt(cx + dx, cy - dy, cz + dz);
                    if (b.getType().isSolid() && dy > 1) break;
                    b.setType(dy == 1 ? floorMat : fillMat, false);
                }
            }
        }
    }

    private void clearBox(World w, int cx, int cy, int cz, int rx, int rz, int height) {
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                for (int dy = 0; dy <= height; dy++) {
                    w.getBlockAt(cx + dx, cy + dy, cz + dz).setType(Material.AIR, false);
                }
            }
        }
    }

    private Block buildVaultPoi(World w, int cx, int cy, int cz, String tier) {
        Material[] pal = poiPalette(w);
        Material wall = pal[0], cracked = pal[1], floor = pal[2], pillar = pal[3], lantern = pal[5];

        if ("armory".equals(tier)) {
            // Reinforced Military Bunker (9x9, height 4)
            layFoundation(w, cx, cy, cz, 4, 4, floor, wall);
            clearBox(w, cx, cy, cz, 4, 4, 5);
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                    boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                    boolean door = (dz == 4 && Math.abs(dx) <= 1);
                    for (int dy = 0; dy <= 3; dy++) {
                        if (!edge) continue;
                        if (door && dy <= 2) continue;
                        if (dy == 1 && !corner && (dx == 0 || dz == 0)) {
                            w.getBlockAt(cx + dx, cy + dy, cz + dz).setType(Material.IRON_BARS, false);
                        } else {
                            w.getBlockAt(cx + dx, cy + dy, cz + dz).setType(rng.nextInt(3) == 0 ? cracked : wall, false);
                        }
                    }
                    // Reinforced roof with a breached corner for Tarkov ruin vibe
                    if (!(dx >= 2 && dz <= -2 && rng.nextBoolean())) {
                        w.getBlockAt(cx + dx, cy + 4, cz + dz).setType(rng.nextInt(4) == 0 ? cracked : wall, false);
                    }
                }
            }
            // Low bunker barricade outside front door (theme-matched walls instead of dirt!)
            Material barricade = w.getEnvironment() == World.Environment.NETHER
                ? Material.BLACKSTONE_WALL
                : (w.getEnvironment() == World.Environment.THE_END ? Material.END_STONE_BRICK_WALL : Material.DEEPSLATE_BRICK_WALL);
            for (int dx = -2; dx <= 2; dx++) {
                if (dx == 0) continue;
                w.getBlockAt(cx + dx, cy, cz + 6).setType(barricade, false);
            }
            w.getBlockAt(cx, cy + 3, cz).setType(lantern, false);
            placeCacheBarrel(w, cx - 3, cy, cz - 3, false);
            placeCacheBarrel(w, cx + 3, cy, cz - 3, false);
            w.getBlockAt(cx, cy - 1, cz - 3).setType(Material.CHISELED_DEEPSLATE, false);
            Block chest = w.getBlockAt(cx, cy, cz - 3);
            chest.setType(Material.CHEST, false);
            if (chest.getState() instanceof Chest ch) ch.getInventory().clear();
            return chest;
        } else if ("vault".equals(tier)) {
            // Ruined Supply Warehouse (11x9, height 5)
            layFoundation(w, cx, cy, cz, 5, 4, floor, wall);
            clearBox(w, cx, cy, cz, 5, 4, 6);
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    boolean edge = Math.abs(dx) == 5 || Math.abs(dz) == 4;
                    boolean door = (dz == 4 && Math.abs(dx) <= 1);
                    for (int dy = 0; dy <= 4; dy++) {
                        if (!edge) continue;
                        if (door && dy <= 2) continue;
                        // Crumbling upper wall gaps
                        if (dy == 4 && rng.nextInt(3) == 0) continue;
                        w.getBlockAt(cx + dx, cy + dy, cz + dz).setType(rng.nextInt(3) == 0 ? cracked : wall, false);
                    }
                    // Half-collapsed roof
                    if (dz <= 0 && rng.nextInt(4) != 0) {
                        w.getBlockAt(cx + dx, cy + 5, cz + dz).setType(wall, false);
                    }
                }
            }
            // Interior cage partition with iron bars around vault alcove
            for (int dx = -2; dx <= 2; dx++) {
                if (dx == 0) continue;
                w.getBlockAt(cx + dx, cy, cz - 1).setType(Material.IRON_BARS, false);
                w.getBlockAt(cx + dx, cy + 1, cz - 1).setType(Material.IRON_BARS, false);
            }
            w.getBlockAt(cx, cy + 3, cz - 2).setType(lantern, false);
            placeCacheBarrel(w, cx - 4, cy, cz + 1, false);
            placeCacheBarrel(w, cx + 4, cy, cz - 2, false);
            w.getBlockAt(cx, cy - 1, cz - 3).setType(Material.CHISELED_DEEPSLATE, false);
            Block chest = w.getBlockAt(cx, cy, cz - 3);
            chest.setType(Material.CHEST, false);
            if (chest.getState() instanceof Chest ch) ch.getInventory().clear();
            return chest;
        } else {
            // Marked Ritual Ruin (9x9 open-air obsidian/deepslate pillars)
            layFoundation(w, cx, cy, cz, 4, 4, floor, wall);
            clearBox(w, cx, cy, cz, 4, 4, 7);
            int[][] corners = { {-3,-3}, {3,-3}, {-3,3}, {3,3} };
            for (int[] c : corners) {
                int h = 4 + rng.nextInt(3);
                for (int dy = 0; dy < h; dy++) {
                    w.getBlockAt(cx + c[0], cy + dy, cz + c[1]).setType(dy % 2 == 0 ? Material.CRYING_OBSIDIAN : pillar, false);
                }
                w.getBlockAt(cx + c[0], cy + h, cz + c[1]).setType(Material.SOUL_LANTERN, false);
            }
            // Central raised altar
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    w.getBlockAt(cx + dx, cy - 1, cz + dz).setType(Material.GILDED_BLACKSTONE, false);
                }
            }
            w.getBlockAt(cx, cy, cz).setType(Material.GILDED_BLACKSTONE, false);
            Block chest = w.getBlockAt(cx, cy + 1, cz);
            chest.setType(Material.CHEST, false);
            if (chest.getState() instanceof Chest ch) ch.getInventory().clear();
            return chest;
        }
    }

    private void buildWatchtowerPoi(World w, int cx, int cy, int cz) {
        Material[] pal = poiPalette(w);
        Material wall = pal[0], floor = pal[2], pillar = pal[3], fence = pal[4], lantern = pal[5];
        layFoundation(w, cx, cy, cz, 2, 2, floor, wall);
        clearBox(w, cx, cy, cz, 2, 2, 10);
        // 4 corner pillars up to height 7
        int[][] corners = { {-2,-2}, {2,-2}, {-2,2}, {2,2} };
        for (int[] c : corners) {
            for (int dy = 0; dy <= 7; dy++) {
                w.getBlockAt(cx + c[0], cy + dy, cz + c[1]).setType(pillar, false);
            }
        }
        // Lookout platform at y + 5 + railings at y + 6 + roof at y + 8
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (!(dx == 0 && dz == 2)) {
                    w.getBlockAt(cx + dx, cy + 5, cz + dz).setType(floor, false);
                }
                if (edge && !(Math.abs(dx) == 2 && Math.abs(dz) == 2) && !(dx == 0 && dz == 2)) {
                    w.getBlockAt(cx + dx, cy + 6, cz + dz).setType(fence, false);
                }
                w.getBlockAt(cx + dx, cy + 8, cz + dz).setType(wall, false);
            }
        }
        // Central climbable ladder column (attached to pillar at cz + 1, facing SOUTH)
        for (int dy = 0; dy <= 5; dy++) {
            w.getBlockAt(cx, cy + dy, cz + 1).setType(pillar, false);
            Block lb = w.getBlockAt(cx, cy + dy, cz + 2);
            lb.setType(Material.LADDER, false);
            if (lb.getBlockData() instanceof org.bukkit.block.data.Directional dir) {
                dir.setFacing(BlockFace.SOUTH);
                lb.setBlockData(dir, false);
            }
        }
        w.getBlockAt(cx, cy + 7, cz).setType(lantern, false);
        placeCacheBarrel(w, cx, cy + 6, cz - 1);
    }

    private void buildRaiderCampPoi(World w, int cx, int cy, int cz) {
        Material[] pal = poiPalette(w);
        Material wall = pal[0], floor = pal[2], fence = pal[4];
        layFoundation(w, cx, cy, cz, 3, 3, Material.COARSE_DIRT, floor);
        clearBox(w, cx, cy, cz, 3, 3, 4);
        // Center campfire + log seats
        w.getBlockAt(cx, cy, cz).setType(Material.CAMPFIRE, false);
        w.getBlockAt(cx + 2, cy, cz).setType(Material.SPRUCE_LOG, false);
        w.getBlockAt(cx, cy, cz + 2).setType(Material.SPRUCE_LOG, false);
        // Simple weathered tent on the -X side
        for (int dz = -2; dz <= 1; dz++) {
            w.getBlockAt(cx - 3, cy, cz + dz).setType(Material.BROWN_WOOL, false);
            w.getBlockAt(cx - 3, cy + 1, cz + dz).setType(Material.BROWN_WOOL, false);
            w.getBlockAt(cx - 2, cy + 2, cz + dz).setType(Material.GRAY_WOOL, false);
            w.getBlockAt(cx - 1, cy + 1, cz + dz).setType(Material.BROWN_WOOL, false);
        }
        // Wooden barricade on +Z/+X edge
        for (int dx = -1; dx <= 3; dx++) {
            w.getBlockAt(cx + dx, cy, cz - 3).setType(dx % 2 == 0 ? fence : wall, false);
        }
        placeCacheBarrel(w, cx - 2, cy, cz - 1);
        placeCacheBarrel(w, cx + 2, cy, cz - 2);
    }

    private void fillLootCache(Inventory inv) {
        fillLootCache(inv, true);
    }

    private void fillLootCache(Inventory inv, boolean allowKey) {
        inv.clear();
        int rolls = 3 + rng.nextInt(4); // 3 to 6 items
        for (int i = 0; i < rolls; i++) {
            ItemStack item = rollCacheItem();
            inv.setItem(randomEmptySlot(inv), item);
        }
        if (allowKey && rng.nextDouble() < cacheKeyChance) {
            String tier = rollRandomKeyTier(false);
            inv.setItem(randomEmptySlot(inv), createExtractionKey(tier, defaultUsesForTier(tier)));
        }
    }

    private void fillVaultChest(Inventory inv, String tier) {
        inv.clear();
        int rolls = tier.equals("marked") ? (6 + rng.nextInt(3)) : (4 + rng.nextInt(3));
        for (int i = 0; i < rolls; i++) {
            ItemStack item = rollVaultItem(tier);
            inv.setItem(randomEmptySlot(inv), item);
        }
    }

    private int randomEmptySlot(Inventory inv) {
        for (int attempt = 0; attempt < 20; attempt++) {
            int s = rng.nextInt(inv.getSize());
            if (inv.getItem(s) == null) return s;
        }
        return Math.max(0, inv.firstEmpty());
    }

    private ItemStack rollCacheItem() {
        int r = rng.nextInt(12);
        if (r < 4) {
            if (rng.nextDouble() < 0.08) {
                ItemStack bridle = mountManager.rollAndBuildBridle("cache", "Loot Cache", rng);
                recordRollTelemetry("cache", bridle);
                return bridle;
            }
            ItemStack rolled = RaidBlueprintRegistry.rollAndBuild("cache", "Loot Cache", rng, firPdc, firRarityPdc, firBlueprintPdc, firSetPdc);
            recordRollTelemetry("cache", rolled);
            return rolled;
        }
        ItemStack it = switch (r) {
            case 4 -> makeRandomEnchantedBook(false);
            case 5 -> new ItemStack(Material.GOLDEN_APPLE, 1 + rng.nextInt(3));
            case 6 -> new ItemStack(Material.DIAMOND, 2 + rng.nextInt(5));
            case 7 -> new ItemStack(Material.EMERALD, 3 + rng.nextInt(6));
            case 8 -> new ItemStack(Material.EXPERIENCE_BOTTLE, 4 + rng.nextInt(8));
            case 9 -> new ItemStack(Material.ENDER_PEARL, 2 + rng.nextInt(4));
            case 10 -> new ItemStack(Material.GOLD_INGOT, 4 + rng.nextInt(8));
            default -> new ItemStack(Material.IRON_INGOT, 6 + rng.nextInt(10));
        };
        return tagFoundInRaid(it, "Loot Cache");
    }

    private ItemStack rollVaultItem(String tier) {
        ItemStack it;
        if (tier.equals("armory")) {
            int r = rng.nextInt(8);
            if (r < 7) {
                if (rng.nextDouble() < 0.12) {
                    ItemStack bridle = mountManager.rollAndBuildBridle("armory", "Armory Vault", rng);
                    recordRollTelemetry("armory", bridle);
                    return bridle;
                }
                ItemStack rolled = RaidBlueprintRegistry.rollAndBuild("armory", "Armory Vault", rng, firPdc, firRarityPdc, firBlueprintPdc, firSetPdc);
                recordRollTelemetry("armory", rolled);
                return rolled;
            }
            return tagFoundInRaid(new ItemStack(Material.GOLDEN_APPLE, 3 + rng.nextInt(4)), "Armory Vault");
        }
        if (tier.equals("vault")) {
            int r = rng.nextInt(7);
            it = switch (r) {
                case 0, 1 -> makeRandomEnchantedBook(true);
                case 2 -> new ItemStack(Material.DIAMOND, 6 + rng.nextInt(10));
                case 3 -> new ItemStack(Material.EMERALD, 8 + rng.nextInt(12));
                case 4 -> new ItemStack(Material.ANCIENT_DEBRIS, 1 + rng.nextInt(2));
                case 5 -> new ItemStack(Material.TOTEM_OF_UNDYING, 1);
                default -> new ItemStack(Material.EXPERIENCE_BOTTLE, 12 + rng.nextInt(16));
            };
            return tagFoundInRaid(it, "High-Value Vault");
        }
        // Marked Room (top-tier Tarkov loot — only place to roll 2.5% ULTIMATE mythic artifacts!)
        int r = rng.nextInt(9);
        if (r < 4) {
            if (rng.nextDouble() < 0.15) {
                ItemStack bridle = mountManager.rollAndBuildBridle("marked", "Marked Room", rng);
                recordRollTelemetry("marked", bridle);
                return bridle;
            }
            ItemStack rolled = RaidBlueprintRegistry.rollAndBuild("marked", "Marked Room", rng, firPdc, firRarityPdc, firBlueprintPdc, firSetPdc);
            recordRollTelemetry("marked", rolled);
            return rolled;
        }
        it = switch (r) {
            case 4 -> makeRandomEnchantedBook(true);
            case 5 -> new ItemStack(Material.ANCIENT_DEBRIS, 2 + rng.nextInt(3));
            case 6 -> new ItemStack(Material.SHULKER_SHELL, 2 + rng.nextInt(3));
            case 7 -> new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1);
            default -> new ItemStack(Material.TOTEM_OF_UNDYING, 1);
        };
        return tagFoundInRaid(it, "Marked Room");
    }

    private boolean isBlueprintArtifact(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(firBlueprintPdc, PersistentDataType.STRING);
    }

    private boolean isValidRepairMaterial(Material gear, Material mat) {
        if (gear == null || mat == null) return false;
        String n = gear.name();
        if (n.startsWith("IRON_")) return mat == Material.IRON_INGOT;
        if (n.startsWith("DIAMOND_")) return mat == Material.DIAMOND;
        if (n.startsWith("NETHERITE_")) return mat == Material.NETHERITE_INGOT;
        if (gear == Material.BOW || gear == Material.CROSSBOW) return mat == Material.STRING;
        if (gear == Material.TRIDENT) return mat == Material.PRISMARINE_SHARD;
        if (gear == Material.ELYTRA) return mat == Material.PHANTOM_MEMBRANE;
        if ("MACE".equals(n)) return "BREEZE_ROD".equals(mat.name());
        return false;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareGrindstone(org.bukkit.event.inventory.PrepareGrindstoneEvent event) {
        org.bukkit.inventory.GrindstoneInventory inv = event.getInventory();
        if (isBlueprintArtifact(inv.getItem(0)) || isBlueprintArtifact(inv.getItem(1))) {
            event.setResult(null);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareCraft(org.bukkit.event.inventory.PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (isBlueprintArtifact(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareAnvil(org.bukkit.event.inventory.PrepareAnvilEvent event) {
        org.bukkit.inventory.AnvilInventory inv = event.getInventory();
        ItemStack left = inv.getItem(0);
        ItemStack right = inv.getItem(1);
        boolean leftArt = isBlueprintArtifact(left);
        boolean rightArt = isBlueprintArtifact(right);
        if (!leftArt && !rightArt) return;

        // Only allow safe material ingot repair on slot 0 (preserves over-max enchants, illegal combos, name, lore & PDC tags!)
        if (leftArt && right != null && isValidRepairMaterial(left.getType(), right.getType())
                && left.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable dmg
                && dmg.getDamage() > 0) {
            ItemStack repaired = left.clone();
            org.bukkit.inventory.meta.Damageable repDmg = (org.bukkit.inventory.meta.Damageable) repaired.getItemMeta();
            int perUnit = Math.max(1, left.getType().getMaxDurability() / 4);
            int maxRepair = perUnit * right.getAmount();
            repDmg.setDamage(Math.max(0, dmg.getDamage() - maxRepair));
            repaired.setItemMeta((ItemMeta) repDmg);
            event.setResult(repaired);
            inv.setRepairCost(3);
            return;
        }
        // Block adding Enchanted Books, combining two items, renaming, or putting an artifact in slot 1
        event.setResult(null);
    }

    private void recordRollTelemetry(String containerTier, ItemStack item) {
        if (statsManager == null || item == null || !item.hasItemMeta()) return;
        ItemMeta m = item.getItemMeta();
        String rk = m != null ? m.getPersistentDataContainer().get(firRarityPdc, PersistentDataType.STRING) : null;
        statsManager.recordContainerRoll(activeThemeId, containerTier, rk);
    }

    private void startSetBonusTask() {
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                ItemStack[] armor = p.getInventory().getArmorContents();
                if (armor == null || armor.length < 4) continue;
                String setId = null;
                boolean complete = true;
                for (ItemStack piece : armor) {
                    if (piece == null || piece.getType() == Material.AIR || !piece.hasItemMeta()) {
                        complete = false;
                        break;
                    }
                    ItemMeta pm = piece.getItemMeta();
                    String s = pm != null ? pm.getPersistentDataContainer().get(firSetPdc, PersistentDataType.STRING) : null;
                    if (s == null) {
                        complete = false;
                        break;
                    }
                    if (setId == null) setId = s;
                    else if (!setId.equals(s)) {
                        complete = false;
                        break;
                    }
                }
                if (!complete || setId == null) continue;
                boolean hasWeapon = matchesSet(p.getInventory().getItemInMainHand(), setId)
                    || matchesSet(p.getInventory().getItemInOffHand(), setId);
                RaidBlueprintRegistry.applySetEffects(p, setId, hasWeapon);
            }
        }, 40L, 40L);
    }

    private boolean matchesSet(ItemStack item, String setId) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        return setId.equals(meta.getPersistentDataContainer().get(firSetPdc, PersistentDataType.STRING));
    }

    private ItemStack tagFoundInRaid(ItemStack item, String source) {
        if (item == null || item.getType() == Material.AIR) return item;
        // Only badge non-stackable gear, books, totems, and rare items so bulk ores/ingots still stack cleanly!
        Material m = item.getType();
        boolean shouldBadge = item.getMaxStackSize() == 1
            || m == Material.ENCHANTED_GOLDEN_APPLE
            || m == Material.ANCIENT_DEBRIS
            || m == Material.SHULKER_SHELL;
        if (!shouldBadge) return item;

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            Map<Enchantment, Integer> enchMap = new HashMap<>(item.getEnchantments());
            if (meta instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta esm && esm.hasStoredEnchants()) {
                enchMap.putAll(esm.getStoredEnchants());
            }
            int overMaxCount = 0;
            List<Enchantment> enchList = new ArrayList<>();
            for (Map.Entry<Enchantment, Integer> entry : enchMap.entrySet()) {
                Enchantment ench = entry.getKey();
                if (ench == null) continue;
                enchList.add(ench);
                if (entry.getValue() > ench.getMaxLevel()) {
                    overMaxCount++;
                }
            }
            boolean hasIllegalCombo = false;
            for (int i = 0; i < enchList.size() && !hasIllegalCombo; i++) {
                for (int j = i + 1; j < enchList.size(); j++) {
                    if (enchList.get(i).conflictsWith(enchList.get(j))) {
                        hasIllegalCombo = true;
                        break;
                    }
                }
            }
            String rarityKey;
            String rarityTag;
            if (hasIllegalCombo && overMaxCount >= 2) {
                rarityKey = "ULTIMATE";
                rarityTag = "&c&l\u2726 ULTIMATE";
            } else if ((hasIllegalCombo && overMaxCount == 1) || overMaxCount >= 2) {
                rarityKey = "LEGENDARY";
                rarityTag = "&6&lLEGENDARY";
            } else if (overMaxCount >= 1) {
                rarityKey = "EPIC";
                rarityTag = "&5&lEPIC";
            } else if (hasIllegalCombo) {
                rarityKey = "RARE";
                rarityTag = "&b&lRARE";
            } else if (enchList.size() >= 3) {
                rarityKey = "UNCOMMON";
                rarityTag = "&aUncommon";
            } else {
                rarityKey = "COMMON";
                rarityTag = "&7Common";
            }

            if (isNamedRaidGear(item.getType())) {
                if (rarityKey.equals("ULTIMATE")) {
                    meta.setDisplayName(color("&c&l\u2726 " + pickUltimateGearName(item.getType()) + " \u2726"));
                } else {
                    String nameColor = switch (rarityKey) {
                        case "LEGENDARY" -> "&6&l";
                        case "EPIC" -> "&5&l";
                        case "RARE" -> "&b&l";
                        case "UNCOMMON" -> "&a";
                        default -> "&7";
                    };
                    meta.setDisplayName(color(nameColor + pickUniqueGearName(item.getType())));
                }
            }

            List<String> lore = meta.hasLore() && meta.getLore() != null
                ? new ArrayList<>(meta.getLore())
                : new ArrayList<>();
            lore.add(color("&6\u2714 Found in Raid &8| " + rarityTag + " &8(" + source + ")"));
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(firPdc, PersistentDataType.BYTE, (byte) 1);
            meta.getPersistentDataContainer().set(firRarityPdc, PersistentDataType.STRING, rarityKey);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack makeEnchantedGear(Material mat, int minEnch, int maxEnch, String tier) {
        ItemStack it = new ItemStack(mat);
        List<Enchantment> valid = new ArrayList<>();
        for (Enchantment e : Enchantment.values()) {
            if (e != null && !e.isCursed() && e.canEnchantItem(it)) {
                valid.add(e);
            }
        }
        Collections.shuffle(valid, rng);
        int count = Math.min(valid.size(), minEnch + rng.nextInt(Math.max(1, maxEnch - minEnch + 1)));
        int maxOverMax = tier.equals("marked") ? 2 : (tier.equals("armory") ? 1 : 0);
        double overMaxChance = tier.equals("marked") ? 0.30 : (tier.equals("armory") ? 0.20 : 0.0);
        int overMaxCount = 0;
        int added = 0;
        for (Enchantment e : valid) {
            if (added >= count) break;
            // Guard broken mutually exclusive combos (working illegal combos like Infinity+Mending, multi-Prot, Sharpness+Smite are kept!)
            if (e.equals(Enchantment.SILK_TOUCH) && it.containsEnchantment(Enchantment.LOOT_BONUS_BLOCKS)) continue;
            if (e.equals(Enchantment.LOOT_BONUS_BLOCKS) && it.containsEnchantment(Enchantment.SILK_TOUCH)) continue;
            if (e.equals(Enchantment.RIPTIDE) && (it.containsEnchantment(Enchantment.LOYALTY) || it.containsEnchantment(Enchantment.CHANNELING))) continue;
            if ((e.equals(Enchantment.LOYALTY) || e.equals(Enchantment.CHANNELING)) && it.containsEnchantment(Enchantment.RIPTIDE)) continue;

            int lvl = Math.max(1, Math.min(e.getMaxLevel(), 1 + rng.nextInt(e.getMaxLevel())));
            if (e.getMaxLevel() > 1 && overMaxCount < maxOverMax && rng.nextDouble() < overMaxChance) {
                lvl = e.getMaxLevel() + 1;
                overMaxCount++;
            }
            it.addUnsafeEnchantment(e, lvl);
            added++;
        }
        return it;
    }

    private static boolean isNamedRaidGear(Material mat) {
        String n = mat.name();
        return n.endsWith("_SWORD") || n.endsWith("_AXE") || n.endsWith("_PICKAXE")
            || mat == Material.BOW
            || n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE")
            || n.endsWith("_LEGGINGS") || n.endsWith("_BOOTS");
    }

    private String pickUniqueGearName(Material mat) {
        String n = mat.name();
        String[] pool;
        if (n.endsWith("_SWORD")) {
            pool = new String[]{
                "Scav's Cleaver", "Riftbreaker", "Crimson Fang", "Raider's Edge", "Voidrender",
                "Ashblade", "Bloodstained Blade", "Grimtooth", "Duskreaver", "Blackout Saber",
                "Bunker Katana", "Redline Edge", "Ironfang Blade", "Hollowfang", "Scorched Claymore",
                "Nightfall Cutlass", "Ember Talon", "Trench Longsword", "Rusted Heirloom", "Wraithblade"
            };
        } else if (n.endsWith("_AXE")) {
            pool = new String[]{
                "Breacher's Hatchet", "Siege Cleaver", "Bonebreaker", "Ironjaw Axe", "Raider's Maul",
                "Vault Ripper", "Timberwolf Axe", "Ashsplitter", "Bloodmoon Hatchet", "Bunker Chopper",
                "Cinder Cleaver", "Grim Halberd", "Hollow Splitter", "Redline Tomahawk", "Stonejaw Axe",
                "Dusk Hewing Axe", "Skullsplitter", "Trench Hatchet", "Blackout Splitter", "Warden's Cleaver"
            };
        } else if (n.endsWith("_PICKAXE")) {
            pool = new String[]{
                "Deepcore Pick", "Veincutter", "Tunnel Rat's Pick", "Obsidian Breaker", "Rift Delver",
                "Shaftmaster's Pick", "Magma Boring Pick", "Bedrock Gnawer", "Cinder Mattock", "Quarry Fang",
                "Orehound Pick", "Dustbiter", "Bunker Breaker", "Abyssal Excavator", "Cragsplitter",
                "Shatterpoint Pick", "Ironvein Pick", "Seamripper", "Ashcore Pick", "Hollow Delver"
            };
        } else if (mat == Material.BOW) {
            pool = new String[]{
                "Silent Stalker", "Dusk Recurve", "Sniper's Longbow", "Ghastbane", "Shadowdraw",
                "Overwatch Bow", "Deadeye Recurve", "Whisperstring", "Redline Longbow", "Ashwind Bow",
                "Nightwatch Bow", "Hollowstring", "Trench Marksman", "Raven's Draw", "Grimshot",
                "Coldsnap Recurve", "Viper's Bow", "Blackout Longbow", "Fogpiercer", "Ridge Runner"
            };
        } else if (n.endsWith("_HELMET")) {
            pool = new String[]{
                "Bulwark Helm", "Raider Visor", "Vanguard Crown", "Dreadguard Helmet", "Marked Guard Helm",
                "Bunker Casque", "Ashmask Helm", "Redline Faceplate", "Trench Greathelm", "Ironclad Visor",
                "Shadowcowl Helm", "Bastion Barbute", "Hollowguard Helm", "Siege Sallet", "Duskward Helm",
                "Blackout Lid", "Skullcap of Ash", "Recon Dome", "Cindercrest Helm", "Warden's Visor"
            };
        } else if (n.endsWith("_CHESTPLATE")) {
            pool = new String[]{
                "Raider's Plate", "Fortress Cuirass", "Marked Guard Aegis", "Netherborn Rig", "Tactical Vest",
                "Bunker Carrier", "Ashforged Harness", "Redline Brigandine", "Ironwall Breastplate", "Duskplate Rig",
                "Siegeguard Cuirass", "Hollowbone Mail", "Trench Vest", "Blackout Plate", "Bastion Shell",
                "Cindersteel Coat", "Recon Carrier", "Vanguard Hauberk", "Warden's Breastplate", "Obsidian Rig"
            };
        } else if (n.endsWith("_LEGGINGS")) {
            pool = new String[]{
                "Shadowstalker Greaves", "Siege Legplates", "Vanguard Greaves", "Riftwalker Legs", "Raider Tassets",
                "Bunker Chausses", "Ashbound Greaves", "Redline Legguards", "Trench Kneeguards", "Ironstride Legs",
                "Duskrunner Greaves", "Hollowguard Legs", "Blackout Cuisse", "Bastion Legplates", "Cinderweave Legs",
                "Recon Trousers", "Warden's Greaves", "Grimstride Legs", "Vaultguard Legs", "Obsidian Chausses"
            };
        } else {
            pool = new String[]{
                "Fortress Treads", "Silent Striders", "Raider Boots", "Extraction Runners", "Bunker Stompers",
                "Ashstep Boots", "Redline Treads", "Trench Sabatons", "Ironmarch Boots", "Duskstep Runners",
                "Hollowstep Boots", "Blackout Sabatons", "Bastion Greaves", "Cinderstep Boots", "Recon Sprint Boots",
                "Vanguard Treads", "Warden's Sabatons", "Shadowfoot Boots", "Vault Runner Boots", "Obsidian Treads"
            };
        }
        return pool[rng.nextInt(pool.length)];
    }

    private String pickUltimateGearName(Material mat) {
        String n = mat.name();
        String[] pool;
        if (n.endsWith("_SWORD")) {
            pool = new String[]{
                "Sovereign of Ash", "The Last Extraction", "Eclipse Fang", "Crownbreaker",
                "Godslayer's Edge", "Obsidian Requiem", "Starfall Blade", "Rift Sovereign"
            };
        } else if (n.endsWith("_AXE")) {
            pool = new String[]{
                "Cataclysm Maul", "Worldbreaker", "Throne Splitter", "Ashen Leviathan",
                "Extinction Cleaver", "Soulforged Halberd", "Brimstone Sovereign", "Monolith Axe"
            };
        } else if (n.endsWith("_PICKAXE")) {
            pool = new String[]{
                "Heart of the Mantle", "Corebreaker Prime", "Worldeater Pick", "Astral Excavator",
                "Abyssal Sovereign", "Bedrock Annihilator", "Titan's Mattock", "Eternity Delver"
            };
        } else if (mat == Material.BOW) {
            pool = new String[]{
                "Apex Horizon", "Starweaver Longbow", "The Final Whisper", "Voidpiercer",
                "Sunless Recurve", "Omen of Silence", "Sovereign's Gaze", "Phantom Eclipse"
            };
        } else if (n.endsWith("_HELMET")) {
            pool = new String[]{
                "Crown of the Marked", "Aegis of Eternity", "Sovereign's Visage", "Eclipse Halo",
                "Helm of the Undying", "Ashen Diadem", "Apex Warden Crown", "Obsidian Sovereign"
            };
        } else if (n.endsWith("_CHESTPLATE")) {
            pool = new String[]{
                "Mantle of the Apex", "Sovereign's Bulwark", "Heart of the Vault", "Eclipse Aegis",
                "Immortal Carapace", "Ashen Citadel", "Obsidian Throneplate", "Last Bastion Rig"
            };
        } else if (n.endsWith("_LEGGINGS")) {
            pool = new String[]{
                "Striders of Eternity", "Sovereign's Tassets", "Apex Rift Greaves", "Eclipse Legplates",
                "Ashen Colossus Legs", "Vaultborn Chausses", "Obsidian Marchers", "Immortal Greaves"
            };
        } else {
            pool = new String[]{
                "Steps of the Sovereign", "Apex Extraction Treads", "Eclipse Striders", "Horizon Walkers",
                "Ashen Phantom Boots", "Immortal Sabatons", "Obsidian Windsteps", "Last Horizon Runners"
            };
        }
        return pool[rng.nextInt(pool.length)];
    }

    private ItemStack makeRandomEnchantedBook(boolean highTier) {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        EnchantmentStorageMeta meta = (EnchantmentStorageMeta) book.getItemMeta();
        if (meta != null) {
            Enchantment[] pool = highTier
                ? new Enchantment[]{
                    Enchantment.MENDING, Enchantment.LOOT_BONUS_BLOCKS, Enchantment.DAMAGE_ALL,
                    Enchantment.PROTECTION_ENVIRONMENTAL, Enchantment.DIG_SPEED, Enchantment.DURABILITY,
                    Enchantment.LOOT_BONUS_MOBS, Enchantment.SILK_TOUCH, Enchantment.ARROW_INFINITE
                }
                : new Enchantment[]{
                    Enchantment.DURABILITY, Enchantment.DIG_SPEED, Enchantment.DAMAGE_ALL,
                    Enchantment.PROTECTION_ENVIRONMENTAL, Enchantment.ARROW_DAMAGE, Enchantment.LURE,
                    Enchantment.DEPTH_STRIDER, Enchantment.PROTECTION_FALL
                };
            Enchantment chosen = pool[rng.nextInt(pool.length)];
            int lvl = highTier ? chosen.getMaxLevel() : Math.max(1, 1 + rng.nextInt(chosen.getMaxLevel()));
            meta.addStoredEnchant(chosen, lvl, true);
            book.setItemMeta(meta);
        }
        return book;
    }

    private String rollRandomKeyTier(boolean boss) {
        double r = rng.nextDouble();
        if (boss) {
            if (r < 0.35) return "marked";
            if (r < 0.70) return "vault";
            return "armory";
        }
        if (r < 0.15) return "marked";
        if (r < 0.50) return "vault";
        return "armory";
    }

    private static int defaultUsesForTier(String tier) {
        return tier.equals("marked") ? 2 : 3;
    }

    private static String keyDisplayName(String tier) {
        return switch (tier) {
            case "marked" -> "&5&lMarked Room Key";
            case "vault" -> "&b&lVault Key";
            default -> "&e&lArmory Key";
        };
    }

    private static String vaultDisplayName(String tier) {
        return switch (tier) {
            case "marked" -> "&5&lMarked Room Vault";
            case "vault" -> "&b&lHigh-Value Vault";
            default -> "&e&lArmory Vault";
        };
    }

    private Material keyMaterialForTier(String tier) {
        Material m = "marked".equals(tier)
            ? Material.matchMaterial("OMINOUS_TRIAL_KEY")
            : Material.matchMaterial("TRIAL_KEY");
        return m != null ? m : Material.TRIPWIRE_HOOK;
    }

    private ItemStack createExtractionKey(String tier, int uses) {
        ItemStack key = new ItemStack(keyMaterialForTier(tier));
        ItemMeta meta = key.getItemMeta();
        if (meta != null) {
            int maxUses = defaultUsesForTier(tier);
            boolean fullUses = uses >= maxUses;
            meta.setDisplayName(color(keyDisplayName(tier)));
            if (fullUses) {
                meta.setLore(Arrays.asList(
                    color("&6\u2714 Found in Raid &8(Extraction Key)"),
                    color("&7Unlocks a " + vaultDisplayName(tier) + " &7inside Extraction Raids."),
                    color("&eUses Remaining: &f" + uses + " / " + maxUses),
                    color("&8Tradeable on /flea fir (0% tax) — Risky to bring into a raid!")
                ));
            } else {
                meta.setLore(Arrays.asList(
                    color("&7Used Extraction Key &8(Not Found in Raid)"),
                    color("&7Unlocks a " + vaultDisplayName(tier) + " &7inside Extraction Raids."),
                    color("&eUses Remaining: &f" + uses + " / " + maxUses),
                    color("&8Tradeable on /flea (5% tax, not Found in Raid)")
                ));
            }
            // Visually distinguish all 3 tiers: Armory = Trial Key, Vault = Enchanted Trial Key, Marked = Enchanted Ominous Trial Key
            if (!"armory".equals(tier)) {
                meta.addEnchant(Enchantment.DURABILITY, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(keyTierPdc, PersistentDataType.STRING, tier);
            pdc.set(keyUsesPdc, PersistentDataType.INTEGER, uses);
            if (fullUses) {
                pdc.set(firPdc, PersistentDataType.BYTE, (byte) 1);
            }
            key.setItemMeta(meta);
        }
        return key;
    }

    private String getKeyTier(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        return meta.getPersistentDataContainer().get(keyTierPdc, PersistentDataType.STRING);
    }

    private void consumeKeyUse(Player p, ItemStack hand, String tier) {
        ItemMeta meta = hand.getItemMeta();
        if (meta == null) return;
        Integer usesObj = meta.getPersistentDataContainer().get(keyUsesPdc, PersistentDataType.INTEGER);
        int uses = (usesObj != null ? usesObj : 1) - 1;
        if (uses <= 0) {
            if (hand.getAmount() > 1) {
                hand.setAmount(hand.getAmount() - 1);
            } else {
                p.getInventory().setItemInMainHand(null);
            }
            p.sendMessage(color("&8[&6Extraction&8] &eYour " + keyDisplayName(tier) + " &ebroke on its final use!"));
            p.playSound(p.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.8f, 1.0f);
        } else {
            ItemStack updated = createExtractionKey(tier, uses);
            if (hand.getAmount() > 1) {
                hand.setAmount(hand.getAmount() - 1);
                p.getInventory().addItem(updated);
            } else {
                p.getInventory().setItemInMainHand(updated);
            }
        }
    }

    private static String vaultKey(String world, int x, int y, int z) {
        return world + "_" + x + "_" + y + "_" + z;
    }

    // -------------------- Party Portal Sync & Tarkov Scav Runs --------------------

    @SuppressWarnings("unchecked")
    private UUID getPartyLeaderUuid(UUID playerUuid) {
        try {
            org.bukkit.plugin.Plugin partyPlugin = getServer().getPluginManager().getPlugin("GrandLandParty");
            if (partyPlugin == null) return null;
            return (UUID) partyPlugin.getClass().getMethod("getPartyLeader", UUID.class).invoke(partyPlugin, playerUuid);
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private Set<UUID> getPartyMembers(UUID playerUuid) {
        try {
            org.bukkit.plugin.Plugin partyPlugin = getServer().getPluginManager().getPlugin("GrandLandParty");
            if (partyPlugin == null) return Collections.emptySet();
            Set<UUID> res = (Set<UUID>) partyPlugin.getClass().getMethod("getPartyMemberIds", UUID.class).invoke(partyPlugin, playerUuid);
            return res != null ? res : Collections.emptySet();
        } catch (Exception e) {
            return Collections.emptySet();
        }
    }

    private void handlePortalRaidEntry(Player p, World activeWorld) {
        if (!p.hasPermission("grandlandextraction.use") && !p.hasPermission("grandlandextraction.admin")) {
            p.sendMessage(color("&8[&6Extraction&8] &cYou must reach &eCitizen &crank to enter the Extraction Mining World! (&7/rankup&c)"));
            Bukkit.getScheduler().runTask(this, () -> raidTeleport(p, getExitLocation()));
            return;
        }
        UUID leader = getPartyLeaderUuid(p.getUniqueId());
        Set<UUID> members = leader != null ? getPartyMembers(p.getUniqueId()) : Collections.emptySet();

        if (leader != null && members.size() > 1) {
            long now = System.currentTimeMillis();
            PartyDrop existing = activePartyDrops.get(leader);

            if (existing != null
                && existing.worldName.equalsIgnoreCase(activeWorld.getName())
                && (now - existing.createdAtMs) <= (partySyncWindowSeconds * 1000L)) {
                // Count how many party members are already in this raid drop
                if (!existing.membersEntered.contains(p.getUniqueId()) && existing.membersEntered.size() >= maxPartyRaidPlayers) {
                    p.sendMessage(color("&8[&6Extraction&8] &cParty raid is full (&e" + maxPartyRaidPlayers + "/" + maxPartyRaidPlayers + "&c max players per party)!"));
                    raidTeleport(p, getExitLocation());
                    return;
                }
                existing.membersEntered.add(p.getUniqueId());
                Location squadSpawn = existing.spawnLoc.clone().add((rng.nextDouble() - 0.5) * 2.0, 0, (rng.nextDouble() - 0.5) * 2.0);
                Bukkit.getScheduler().runTask(this, () -> {
                    if (!p.isOnline()) return;
                    RaidSession s = startRaidSession(p, true, squadSpawn);
                    s.allowedZones.clear();
                    s.allowedZones.addAll(existing.assignedZones);
                    raidTeleport(p, squadSpawn);
                    p.sendMessage(color("&8[&6Squad Drop&8] &aSpawned with your Party (&e" + existing.membersEntered.size() + "/" + maxPartyRaidPlayers + "&a)!"));
                });
                return;
            }

            // Check if a teammate JUST stepped through the portal and is still loading the async drop chunk!
            List<UUID> pending = pendingPartyDrops.get(leader);
            if (pending != null) {
                if (!pending.contains(p.getUniqueId())) {
                    if (pending.size() >= maxPartyRaidPlayers) {
                        p.sendMessage(color("&8[&6Extraction&8] &cParty raid is full (&e" + maxPartyRaidPlayers + "/" + maxPartyRaidPlayers + "&c max players per party)!"));
                        raidTeleport(p, getExitLocation());
                        return;
                    }
                    pending.add(p.getUniqueId());
                }
                p.sendMessage(color("&8[&6Squad Drop&8] &7Syncing drop zone with your Party..."));
                return;
            }

            // First party member through the portal: lock pending queue synchronously so simultaneous portal entries NEVER split!
            List<UUID> queue = new ArrayList<>();
            queue.add(p.getUniqueId());
            pendingPartyDrops.put(leader, queue);
            p.sendMessage(color("&8[&6Squad Drop&8] &7Finding safe squad drop zone..."));

            findSafeRandomEntryAsync(activeWorld, true, 6, smartDrop -> {
                List<UUID> waiting = pendingPartyDrops.remove(leader);
                if (waiting == null || waiting.isEmpty()) waiting = Collections.singletonList(p.getUniqueId());

                // Pick shared opposite-side extraction zones once for the entire squad
                RaidSession firstSession = null;
                Set<String> sharedZones = new HashSet<>();
                PartyDrop drop = null;

                for (UUID memberId : waiting) {
                    Player mp = Bukkit.getPlayer(memberId);
                    if (mp == null || !mp.isOnline()) continue;
                    Location squadLoc = (drop == null)
                        ? smartDrop.clone()
                        : smartDrop.clone().add((rng.nextDouble() - 0.5) * 2.0, 0, (rng.nextDouble() - 0.5) * 2.0);
                    RaidSession s = startRaidSession(mp, true, squadLoc);
                    if (firstSession == null) {
                        firstSession = s;
                        sharedZones.addAll(s.allowedZones);
                        drop = new PartyDrop(activeWorld.getName(), smartDrop, sharedZones, System.currentTimeMillis());
                        activePartyDrops.put(leader, drop);
                    } else {
                        s.allowedZones.clear();
                        s.allowedZones.addAll(sharedZones);
                    }
                    drop.membersEntered.add(memberId);
                    raidTeleport(mp, squadLoc);
                }

                if (drop != null) {
                    int count = drop.membersEntered.size();
                    for (UUID memberId : drop.membersEntered) {
                        Player mp = Bukkit.getPlayer(memberId);
                        if (mp != null && mp.isOnline()) {
                            mp.sendMessage(color("&8[&6Squad Drop&8] &aDropped with your Party (&e" + count + "/" + maxPartyRaidPlayers
                                + "&a)! Portal sync stays open for &e" + partySyncWindowSeconds + "s&a."));
                        }
                    }
                    for (UUID mId : members) {
                        if (drop.membersEntered.contains(mId)) continue;
                        Player mate = Bukkit.getPlayer(mId);
                        if (mate != null && mate.isOnline() && !isMiningWorld(mate.getWorld())) {
                            mate.sendMessage(color("&8[&6Squad Drop&8] &e" + p.getName() + " &adropped into Extraction! Step through the &bLobby Portal &awithin &e"
                                + partySyncWindowSeconds + "s &ato spawn together (max " + maxPartyRaidPlayers + ")!"));
                        }
                    }
                }
            });
            return;
        }

        // Solo Lobby Portal drop
        findSafeRandomEntryAsync(activeWorld, true, 6, smartDrop -> {
            if (!p.isOnline()) return;
            startRaidSession(p, true, smartDrop);
            raidTeleport(p, smartDrop);
        });
    }

    private void startScavRaid(Player p, World miningWorld, boolean isRealScav) {
        TestSnapshot snap = new TestSnapshot();
        snap.isScav = isRealScav;
        snap.contents = p.getInventory().getContents().clone();
        snap.armor = p.getInventory().getArmorContents().clone();
        snap.offhand = p.getInventory().getItemInOffHand() != null ? p.getInventory().getItemInOffHand().clone() : null;
        snap.level = p.getLevel();
        snap.exp = p.getExp();
        snap.gameMode = p.getGameMode();
        snap.returnLoc = p.getLocation().clone();

        testSnapshots.put(p.getUniqueId(), snap);
        saveTestSnapshots();

        // Equip a random scrappy Tarkov Scav loadout!
        p.getInventory().clear();
        Material[] helms = { null, Material.LEATHER_HELMET, Material.CHAINMAIL_HELMET, Material.IRON_HELMET };
        Material[] chests = { Material.LEATHER_CHESTPLATE, Material.CHAINMAIL_CHESTPLATE, Material.IRON_CHESTPLATE };
        Material[] legs = { null, Material.LEATHER_LEGGINGS, Material.CHAINMAIL_LEGGINGS };
        Material[] boots = { null, Material.LEATHER_BOOTS, Material.CHAINMAIL_BOOTS, Material.IRON_BOOTS };

        Material h = helms[rng.nextInt(helms.length)];
        Material c = chests[rng.nextInt(chests.length)];
        Material l = legs[rng.nextInt(legs.length)];
        Material b = boots[rng.nextInt(boots.length)];
        p.getInventory().setArmorContents(new ItemStack[]{
            b != null ? makeScavGear(b) : null,
            l != null ? makeScavGear(l) : null,
            makeScavGear(c),
            h != null ? makeScavGear(h) : null
        });

        if (rng.nextDouble() < 0.45) {
            p.getInventory().setItemInOffHand(makeScavGear(Material.SHIELD));
        }

        // Random primary weapon (beaten-up 35%-70% durability, true Tarkov Scav style!)
        int wRoll = rng.nextInt(4);
        if (wRoll == 0) {
            p.getInventory().setItem(0, makeScavGear(Material.IRON_SWORD));
        } else if (wRoll == 1) {
            p.getInventory().setItem(0, makeScavGear(Material.STONE_SWORD));
            p.getInventory().setItem(1, makeScavGear(Material.BOW));
            p.getInventory().setItem(8, new ItemStack(Material.ARROW, 16 + rng.nextInt(17)));
        } else if (wRoll == 2) {
            p.getInventory().setItem(0, makeScavGear(Material.IRON_AXE));
        } else {
            p.getInventory().setItem(0, makeScavGear(Material.STONE_SWORD));
        }

        p.getInventory().setItem(2, makeScavGear(rng.nextBoolean() ? Material.IRON_PICKAXE : Material.STONE_PICKAXE));
        Material[] foods = { Material.BREAD, Material.BAKED_POTATO, Material.COOKED_CHICKEN };
        p.getInventory().setItem(3, new ItemStack(foods[rng.nextInt(foods.length)], 8 + rng.nextInt(9)));
        p.getInventory().setItem(4, new ItemStack(Material.TORCH, 16 + rng.nextInt(17)));
        if (miningWorld.getEnvironment() == World.Environment.THE_END) {
            // End Outer Islands Scav traversal kit: 2 stacks Cobblestone + 4 Ender Pearls
            p.getInventory().setItem(5, new ItemStack(Material.COBBLESTONE, 64));
            p.getInventory().setItem(6, new ItemStack(Material.COBBLESTONE, 64));
            p.getInventory().setItem(7, new ItemStack(Material.ENDER_PEARL, 4));
        } else if (miningWorld.getEnvironment() == World.Environment.NETHER) {
            // Nether Scav traversal kit: 1 stack Cobblestone + 2 Ender Pearls
            p.getInventory().setItem(5, new ItemStack(Material.COBBLESTONE, 64));
            p.getInventory().setItem(6, new ItemStack(Material.ENDER_PEARL, 2));
        } else {
            p.getInventory().setItem(5, new ItemStack(Material.COBBLESTONE, 16 + rng.nextInt(33)));
        }

        p.setLevel(0);
        p.setExp(0f);
        p.setGameMode(GameMode.SURVIVAL);
        p.setHealth(p.getMaxHealth());
        p.setFoodLevel(20);
        p.setSaturation(12f);

        if (isRealScav) {
            p.sendMessage(color("&8[&6Scav Raid&8] &aSaved your real inventory & equipped a random &eScav Loadout&a! "
                + "&7Extract alive to keep everything you loot — die and your real gear is still safe!"));
        } else {
            p.sendMessage(color("&8[&6Scav Test&8] &aSaved your real inventory & equipped a random &eScav Test Loadout&a! "
                + "&7Zero loot kept or dropped — real gear auto-restores on extract, death, or &e/extract scavtest&7."));
        }

        // Scav command always drops SOLO
        findSafeRandomEntryAsync(miningWorld, true, 6, drop -> {
            if (p.isOnline()) {
                startRaidSession(p, true, drop);
                raidTeleport(p, drop);
            }
        });
    }

    private ItemStack makeScavGear(Material mat) {
        ItemStack it = new ItemStack(mat);
        int maxDur = mat.getMaxDurability();
        if (maxDur > 10 && it.getItemMeta() instanceof Damageable dmg) {
            // Leave 35% to 70% durability remaining (damage = 30% to 65% of max)
            double damageFrac = 0.30 + (rng.nextDouble() * 0.35);
            int damage = Math.max(1, Math.min(maxDur - 5, (int) Math.round(maxDur * damageFrac)));
            dmg.setDamage(damage);
            it.setItemMeta((ItemMeta) dmg);
        }
        return it;
    }

    private List<ItemStack> collectAllPlayerItems(Player p) {
        List<ItemStack> all = new ArrayList<>();
        for (ItemStack it : p.getInventory().getContents()) {
            if (it != null && it.getType() != Material.AIR) all.add(it.clone());
        }
        for (ItemStack it : p.getInventory().getArmorContents()) {
            if (it != null && it.getType() != Material.AIR) all.add(it.clone());
        }
        ItemStack off = p.getInventory().getItemInOffHand();
        if (off != null && off.getType() != Material.AIR) all.add(off.clone());
        return all;
    }

    private void handleScavClaim(Player p) {
        List<ItemStack> box = scavLootBoxes.get(p.getUniqueId());
        if (box == null || box.isEmpty()) {
            p.sendMessage(color("&8[&6Scav Loot&8] &7You have no unclaimed Scav loot."));
            return;
        }
        int claimed = 0;
        List<ItemStack> remaining = new ArrayList<>();
        for (ItemStack it : box) {
            if (p.getInventory().firstEmpty() != -1) {
                p.getInventory().addItem(it);
                claimed++;
            } else {
                remaining.add(it);
            }
        }
        if (remaining.isEmpty()) {
            scavLootBoxes.remove(p.getUniqueId());
        } else {
            scavLootBoxes.put(p.getUniqueId(), remaining);
        }
        saveScavLoot();
        p.sendMessage(color("&8[&6Scav Loot&8] &aClaimed &e" + claimed + " &astack(s) of Scav loot"
            + (remaining.isEmpty() ? "!" : " &7(" + remaining.size() + " still waiting — free up inventory space).")));
    }

    @SuppressWarnings("unchecked")
    private void loadScavLoot() {
        scavLootBoxes.clear();
        if (!scavLootFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(scavLootFile);
        ConfigurationSection sec = yml.getConfigurationSection("boxes");
        if (sec == null) return;
        for (String u : sec.getKeys(false)) {
            try {
                List<ItemStack> items = (List<ItemStack>) sec.getList(u);
                if (items != null && !items.isEmpty()) {
                    scavLootBoxes.put(UUID.fromString(u), new ArrayList<>(items));
                }
            } catch (Exception ignored) {
            }
        }
    }

    private void saveScavLoot() {
        YamlConfiguration yml = new YamlConfiguration();
        for (Map.Entry<UUID, List<ItemStack>> e : scavLootBoxes.entrySet()) {
            yml.set("boxes." + e.getKey(), e.getValue());
        }
        try {
            if (!getDataFolder().exists()) getDataFolder().mkdirs();
            yml.save(scavLootFile);
        } catch (IOException e) {
            getLogger().severe("Failed to save scav-loot.yml: " + e.getMessage());
        }
    }

    // -------------------- Admin Safe Test Raid Snapshots --------------------

    private void startAdminTestRaid(Player p, World miningWorld) {
        TestSnapshot snap = new TestSnapshot();
        snap.contents = p.getInventory().getContents().clone();
        snap.armor = p.getInventory().getArmorContents().clone();
        snap.offhand = p.getInventory().getItemInOffHand() != null ? p.getInventory().getItemInOffHand().clone() : null;
        snap.level = p.getLevel();
        snap.exp = p.getExp();
        snap.gameMode = p.getGameMode();
        snap.returnLoc = p.getLocation().clone();

        testSnapshots.put(p.getUniqueId(), snap);
        saveTestSnapshots();

        // Clear & equip clean Diamond Test Kit in Survival mode
        p.getInventory().clear();
        p.getInventory().setArmorContents(new ItemStack[]{
            new ItemStack(Material.DIAMOND_BOOTS),
            new ItemStack(Material.DIAMOND_LEGGINGS),
            new ItemStack(Material.DIAMOND_CHESTPLATE),
            new ItemStack(Material.DIAMOND_HELMET)
        });
        p.getInventory().setItemInOffHand(new ItemStack(Material.SHIELD));
        p.getInventory().setItem(0, new ItemStack(Material.DIAMOND_SWORD));
        p.getInventory().setItem(1, new ItemStack(Material.DIAMOND_PICKAXE));
        p.getInventory().setItem(2, new ItemStack(Material.DIAMOND_SHOVEL));
        p.getInventory().setItem(3, new ItemStack(Material.DIAMOND_AXE));
        p.getInventory().setItem(4, new ItemStack(Material.COOKED_BEEF, 32));
        p.getInventory().setItem(5, new ItemStack(Material.TORCH, 64));
        p.getInventory().setItem(6, new ItemStack(Material.COBBLESTONE, 64));
        p.getInventory().setItem(7, new ItemStack(Material.WATER_BUCKET));
        p.setLevel(0);
        p.setExp(0f);
        p.setGameMode(GameMode.SURVIVAL);
        p.setHealth(p.getMaxHealth());
        p.setFoodLevel(20);
        p.setSaturation(20f);

        p.sendMessage(color("&8[&6Extraction Test&8] &aSaved your real inventory & equipped Diamond Test Kit! "
            + "&7Finding safe drop zone..."));

        findSafeRandomEntryAsync(miningWorld, true, 6, drop -> {
            if (p.isOnline()) {
                startRaidSession(p, true, drop);
                raidTeleport(p, drop);
            }
        });
    }

    private void restoreTestSnapshot(Player p, boolean teleportBack) {
        TestSnapshot snap = testSnapshots.remove(p.getUniqueId());
        if (snap == null) return;
        saveTestSnapshots();

        p.getInventory().clear();
        if (snap.contents != null) p.getInventory().setContents(snap.contents);
        if (snap.armor != null) p.getInventory().setArmorContents(snap.armor);
        if (snap.offhand != null) p.getInventory().setItemInOffHand(snap.offhand);
        p.setLevel(snap.level);
        p.setExp(snap.exp);
        if (snap.gameMode != null) p.setGameMode(snap.gameMode);
        if (teleportBack && snap.returnLoc != null && snap.returnLoc.getWorld() != null) {
            raidTeleport(p, snap.returnLoc);
        }
        if (snap.isScav) {
            p.sendMessage(color("&8[&6Scav Raid&8] &aYour original inventory, armor & XP have been restored!"));
        } else {
            p.sendMessage(color("&8[&6Extraction Test&8] &aTest kit cleared — your original inventory, armor & XP have been restored!"));
        }
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
    }

    @SuppressWarnings("unchecked")
    private void loadTestSnapshots() {
        testSnapshots.clear();
        if (!snapshotsFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(snapshotsFile);
        ConfigurationSection sec = yml.getConfigurationSection("snapshots");
        if (sec == null) return;
        for (String key : sec.getKeys(false)) {
            ConfigurationSection c = sec.getConfigurationSection(key);
            if (c == null) continue;
            try {
                UUID uuid = UUID.fromString(key);
                TestSnapshot s = new TestSnapshot();
                List<ItemStack> cont = (List<ItemStack>) c.getList("contents");
                List<ItemStack> arm = (List<ItemStack>) c.getList("armor");
                s.contents = cont != null ? cont.toArray(new ItemStack[0]) : null;
                s.armor = arm != null ? arm.toArray(new ItemStack[0]) : null;
                s.offhand = c.getItemStack("offhand");
                s.level = c.getInt("level", 0);
                s.exp = (float) c.getDouble("exp", 0.0);
                try {
                    s.gameMode = GameMode.valueOf(c.getString("gamemode", "SURVIVAL"));
                } catch (Exception ignored) {
                    s.gameMode = GameMode.SURVIVAL;
                }
                s.isScav = c.getBoolean("is-scav", false);
                s.returnLoc = c.getLocation("return-loc");
                testSnapshots.put(uuid, s);
            } catch (Exception ignored) {
            }
        }
    }

    private void saveTestSnapshots() {
        YamlConfiguration yml = new YamlConfiguration();
        for (Map.Entry<UUID, TestSnapshot> entry : testSnapshots.entrySet()) {
            String base = "snapshots." + entry.getKey() + ".";
            TestSnapshot s = entry.getValue();
            yml.set(base + "contents", s.contents != null ? Arrays.asList(s.contents) : null);
            yml.set(base + "armor", s.armor != null ? Arrays.asList(s.armor) : null);
            yml.set(base + "offhand", s.offhand);
            yml.set(base + "level", s.level);
            yml.set(base + "exp", (double) s.exp);
            yml.set(base + "gamemode", s.gameMode != null ? s.gameMode.name() : "SURVIVAL");
            yml.set(base + "is-scav", s.isScav);
            yml.set(base + "return-loc", s.returnLoc);
        }
        try {
            if (!getDataFolder().exists()) getDataFolder().mkdirs();
            yml.save(snapshotsFile);
        } catch (IOException e) {
            getLogger().severe("Failed to save test-snapshots.yml: " + e.getMessage());
        }
    }

    // -------------------- State Persistence --------------------

    private void loadState() {
        if (!stateFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(stateFile);
        String savedTheme = yml.getString("active-theme");
        if (savedTheme != null && themes.containsKey(savedTheme)) {
            this.activeThemeId = savedTheme;
        }
        this.lastResetDate = yml.getString("last-reset-date", "");
        this.lastResetAtMs = yml.getLong("last-reset-at-ms", System.currentTimeMillis());
        this.overworldCenterX = yml.getDouble("overworld-center-x", 0.0);
        this.overworldCenterZ = yml.getDouble("overworld-center-z", 0.0);
        combatLoggedPlayers.clear();
        for (String u : yml.getStringList("combat-logged")) {
            try { combatLoggedPlayers.add(UUID.fromString(u)); } catch (Exception ignored) {}
        }
        disconnectedRaids.clear();
        ConfigurationSection dSec = yml.getConfigurationSection("disconnected-raids");
        if (dSec != null) {
            for (String key : dSec.getKeys(false)) {
                ConfigurationSection c = dSec.getConfigurationSection(key);
                if (c == null) continue;
                try {
                    UUID uid = UUID.fromString(key);
                    Set<String> az = new HashSet<>(c.getStringList("allowed-zones"));
                    disconnectedRaids.put(uid, new DisconnectedRaidState(
                        c.getLong("entered-at-ms", System.currentTimeMillis()),
                        c.getLong("reset-at-ms", lastResetAtMs),
                        az
                    ));
                } catch (Exception ignored) {}
            }
        }
        activeZones.clear();
        ConfigurationSection zSec = yml.getConfigurationSection("zones");
        if (zSec != null) {
            for (String key : zSec.getKeys(false)) {
                ConfigurationSection c = zSec.getConfigurationSection(key);
                if (c == null) continue;
                activeZones.add(new Zone(
                    c.getString("label", "Extract"),
                    c.getDouble("x"),
                    c.getDouble("z")
                ));
            }
        }
        activeVaults.clear();
        ConfigurationSection vSec = yml.getConfigurationSection("vaults");
        if (vSec != null) {
            for (String key : vSec.getKeys(false)) {
                ConfigurationSection c = vSec.getConfigurationSection(key);
                if (c == null) continue;
                VaultRecord v = new VaultRecord(
                    c.getString("world", worldName),
                    c.getInt("x"), c.getInt("y"), c.getInt("z"),
                    c.getString("tier", "armory"),
                    c.getBoolean("unlocked", false)
                );
                activeVaults.put(vaultKey(v.world, v.x, v.y, v.z), v);
            }
        }
        activeCaches.clear();
        for (String s : yml.getStringList("caches")) {
            String[] parts = s.split(",");
            if (parts.length == 3) {
                try {
                    activeCaches.add(new int[]{
                        Integer.parseInt(parts[0].trim()),
                        Integer.parseInt(parts[1].trim()),
                        Integer.parseInt(parts[2].trim())
                    });
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    private void saveState() {
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("active-theme", activeThemeId);
        yml.set("last-reset-date", lastResetDate);
        yml.set("last-reset-at-ms", lastResetAtMs);
        yml.set("overworld-center-x", overworldCenterX);
        yml.set("overworld-center-z", overworldCenterZ);
        List<String> clList = new ArrayList<>();
        for (UUID uid : combatLoggedPlayers) clList.add(uid.toString());
        yml.set("combat-logged", clList);
        for (Map.Entry<UUID, DisconnectedRaidState> e : disconnectedRaids.entrySet()) {
            String base = "disconnected-raids." + e.getKey() + ".";
            yml.set(base + "entered-at-ms", e.getValue().enteredAtMs);
            yml.set(base + "reset-at-ms", e.getValue().resetAtMs);
            yml.set(base + "allowed-zones", new ArrayList<>(e.getValue().allowedZones));
        }
        for (int i = 0; i < activeZones.size(); i++) {
            Zone z = activeZones.get(i);
            String base = "zones.z" + i + ".";
            yml.set(base + "label", z.label);
            yml.set(base + "x", z.x);
            yml.set(base + "z", z.z);
        }
        int vi = 0;
        for (VaultRecord v : activeVaults.values()) {
            String base = "vaults.v" + (vi++) + ".";
            yml.set(base + "world", v.world);
            yml.set(base + "x", v.x);
            yml.set(base + "y", v.y);
            yml.set(base + "z", v.z);
            yml.set(base + "tier", v.tier);
            yml.set(base + "unlocked", v.unlocked);
        }
        List<String> cacheList = new ArrayList<>();
        for (int[] c : activeCaches) {
            cacheList.add(c[0] + "," + c[1] + "," + c[2]);
        }
        yml.set("caches", cacheList);
        try {
            if (!getDataFolder().exists()) getDataFolder().mkdirs();
            yml.save(stateFile);
        } catch (IOException e) {
            getLogger().severe("Failed to save state.yml: " + e.getMessage());
        }
    }

    // -------------------- Math & Formatting Utilities --------------------

    private static String relativeArrow(Location from, double tx, double tz) {
        double dx = tx - from.getX();
        double dz = tz - from.getZ();
        double targetAngle = Math.toDegrees(Math.atan2(-dx, dz));
        double yaw = from.getYaw();
        double rel = ((targetAngle - yaw) % 360.0 + 540.0) % 360.0 - 180.0;
        if (rel >= -22.5 && rel < 22.5) return "\u2191";
        if (rel >= 22.5 && rel < 67.5) return "\u2197";
        if (rel >= 67.5 && rel < 112.5) return "\u2192";
        if (rel >= 112.5 && rel < 157.5) return "\u2198";
        if (rel >= -67.5 && rel < -22.5) return "\u2196";
        if (rel >= -112.5 && rel < -67.5) return "\u2190";
        if (rel >= -157.5 && rel < -112.5) return "\u2199";
        return "\u2193";
    }

    private static String formatDuration(long totalSeconds) {
        long m = totalSeconds / 60;
        long s = totalSeconds % 60;
        return m > 0 ? String.format("%dm %02ds", m, s) : (s + "s");
    }

    private static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    private static final class Theme {
        String id;
        String displayName;
        String worldName;
        long fixedTime;
        String weather;
        String description;
        double healthMultiplier;
        double damageMultiplier;
        double oreMultiplier;
        List<String> mobs;
    }

    private static final class Zone {
        final String label;
        final double x;
        final double z;

        Zone(String label, double x, double z) {
            this.label = label;
            this.x = x;
            this.z = z;
        }
    }

    private static final class DeathCrate {
        final UUID ownerId;
        final String ownerName;
        final String world;
        final int x1, y1, z1;
        final boolean isDouble;
        final int x2, y2, z2;
        final long expiresAtMs;

        DeathCrate(UUID ownerId, String ownerName, String world, int x1, int y1, int z1,
                   boolean isDouble, int x2, int y2, int z2, long expiresAtMs) {
            this.ownerId = ownerId;
            this.ownerName = ownerName;
            this.world = world;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
            this.isDouble = isDouble;
            this.x2 = x2;
            this.y2 = y2;
            this.z2 = z2;
            this.expiresAtMs = expiresAtMs;
        }
    }

    private static final class VaultRecord {
        final String world;
        final int x, y, z;
        final String tier;
        boolean unlocked;

        VaultRecord(String world, int x, int y, int z, String tier, boolean unlocked) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.tier = tier;
            this.unlocked = unlocked;
        }
    }

    private static final class PartyDrop {
        final String worldName;
        final Location spawnLoc;
        final Set<String> assignedZones;
        final long createdAtMs;
        final Set<UUID> membersEntered = new HashSet<>();

        PartyDrop(String worldName, Location spawnLoc, Set<String> assignedZones, long createdAtMs) {
            this.worldName = worldName;
            this.spawnLoc = spawnLoc;
            this.assignedZones = new HashSet<>(assignedZones);
            this.createdAtMs = createdAtMs;
        }
    }

    private static final class TestSnapshot {
        boolean isScav;
        ItemStack[] contents;
        ItemStack[] armor;
        ItemStack offhand;
        int level;
        float exp;
        GameMode gameMode;
        Location returnLoc;
    }

    private static final class RaidSession {
        final long enteredAtMs;
        final Set<String> allowedZones = new HashSet<>();
        BossBar bossBar;
        Zone channelingZone;
        Zone lastClosedZoneWarn;
        int channelSeconds;
        long lastWarnSec = -1L;

        RaidSession(long enteredAtMs) {
            this.enteredAtMs = enteredAtMs;
        }

        boolean isZoneAllowed(Zone z) {
            return allowedZones.isEmpty() || allowedZones.contains(z.label);
        }
    }

    private static final class DisconnectedRaidState {
        final long enteredAtMs;
        final long resetAtMs;
        final Set<String> allowedZones;

        DisconnectedRaidState(long enteredAtMs, long resetAtMs, Set<String> allowedZones) {
            this.enteredAtMs = enteredAtMs;
            this.resetAtMs = resetAtMs;
            this.allowedZones = new HashSet<>(allowedZones);
        }
    }
}
