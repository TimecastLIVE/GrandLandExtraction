package com.grandland.extraction;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Persistent Raid Analytics, Player Rankings, Artifact Codex & rare extraction broadcasts.
 * Data stored in plugins/GrandLandExtraction/raid-stats.yml.
 */
final class RaidStatsManager {

    static final class PlayerRaidStats {
        String name = "Unknown";
        int extractions;
        int deaths;
        int mias;
        int scavExtractions;
        int scavDeaths;
        int pvpKills;
        int currentStreak;
        int bestStreak;
        final Map<String, Integer> raritiesExtracted = new HashMap<>();
        final Set<String> discoveredBlueprints = new LinkedHashSet<>();

        int totalExtractions() {
            return extractions + scavExtractions;
        }

        int totalFinishedRaids() {
            return extractions + deaths + mias + scavExtractions + scavDeaths;
        }

        double getSurvivalRate() {
            int total = totalFinishedRaids();
            return total == 0 ? 0.0 : (totalExtractions() * 100.0) / total;
        }

        int rarityCount(String key) {
            return raritiesExtracted.getOrDefault(key, 0);
        }

        int getRating() {
            return (extractions * 10)
                + (scavExtractions * 5)
                + (pvpKills * 25)
                + (bestStreak * 5)
                + (rarityCount("RARE") * 5)
                + (rarityCount("EPIC") * 15)
                + (rarityCount("LEGENDARY") * 40)
                + (rarityCount("ULTIMATE") * 150);
        }

        String getTitle() {
            int r = getRating();
            if (r >= 1500) return "&6&lGhost of the Rift";
            if (r >= 750) return "&5Apex Raider";
            if (r >= 300) return "&bVeteran";
            if (r >= 100) return "&aStalker";
            return "&7Scav";
        }
    }

    static final class ThemeTelemetry {
        int entries;
        int extractions;
        int deaths;
        int mias;
        int scavEntries;
        int scavExtractions;
        int scavDeaths;
        int cachesOpened;
        int armoryOpened;
        int vaultOpened;
        int markedOpened;
        final Map<String, Integer> rarityDrops = new HashMap<>();

        int totalFinished() {
            return extractions + deaths + mias + scavExtractions + scavDeaths;
        }

        double survivalRate() {
            int t = totalFinished();
            return t == 0 ? 0.0 : ((extractions + scavExtractions) * 100.0) / t;
        }
    }

    static final class RareDropRecord {
        final long timestamp;
        final String playerName;
        final String themeId;
        final String rarity;
        final String itemName;

        RareDropRecord(long timestamp, String playerName, String themeId, String rarity, String itemName) {
            this.timestamp = timestamp;
            this.playerName = playerName;
            this.themeId = themeId;
            this.rarity = rarity;
            this.itemName = itemName;
        }
    }

    private final File file;
    private final Map<UUID, PlayerRaidStats> players = new HashMap<>();
    private final Map<String, ThemeTelemetry> themes = new LinkedHashMap<>();
    private final List<RareDropRecord> recentRareDrops = new ArrayList<>();
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("MM/dd HH:mm");

    RaidStatsManager(File dataFolder) {
        this.file = new File(dataFolder, "raid-stats.yml");
    }

    void load() {
        players.clear();
        themes.clear();
        recentRareDrops.clear();
        if (!file.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);

        ConfigurationSection pSec = yml.getConfigurationSection("players");
        if (pSec != null) {
            for (String key : pSec.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(key);
                    ConfigurationSection s = pSec.getConfigurationSection(key);
                    if (s == null) continue;
                    PlayerRaidStats st = new PlayerRaidStats();
                    st.name = s.getString("name", "Unknown");
                    st.extractions = s.getInt("extractions");
                    st.deaths = s.getInt("deaths");
                    st.mias = s.getInt("mias");
                    st.scavExtractions = s.getInt("scavExtractions");
                    st.scavDeaths = s.getInt("scavDeaths");
                    st.pvpKills = s.getInt("pvpKills");
                    st.currentStreak = s.getInt("currentStreak");
                    st.bestStreak = s.getInt("bestStreak");
                    ConfigurationSection rSec = s.getConfigurationSection("rarities");
                    if (rSec != null) {
                        for (String rk : rSec.getKeys(false)) {
                            st.raritiesExtracted.put(rk, rSec.getInt(rk));
                        }
                    }
                    st.discoveredBlueprints.addAll(s.getStringList("codex"));
                    players.put(id, st);
                } catch (IllegalArgumentException ignored) {}
            }
        }

        ConfigurationSection tSec = yml.getConfigurationSection("themes");
        if (tSec != null) {
            for (String tid : tSec.getKeys(false)) {
                ConfigurationSection s = tSec.getConfigurationSection(tid);
                if (s == null) continue;
                ThemeTelemetry tt = new ThemeTelemetry();
                tt.entries = s.getInt("entries");
                tt.extractions = s.getInt("extractions");
                tt.deaths = s.getInt("deaths");
                tt.mias = s.getInt("mias");
                tt.scavEntries = s.getInt("scavEntries");
                tt.scavExtractions = s.getInt("scavExtractions");
                tt.scavDeaths = s.getInt("scavDeaths");
                tt.cachesOpened = s.getInt("cachesOpened");
                tt.armoryOpened = s.getInt("armoryOpened");
                tt.vaultOpened = s.getInt("vaultOpened");
                tt.markedOpened = s.getInt("markedOpened");
                ConfigurationSection rSec = s.getConfigurationSection("rarityDrops");
                if (rSec != null) {
                    for (String rk : rSec.getKeys(false)) {
                        tt.rarityDrops.put(rk, rSec.getInt(rk));
                    }
                }
                themes.put(tid, tt);
            }
        }

        List<Map<?, ?>> list = yml.getMapList("recentRareDrops");
        for (Map<?, ?> m : list) {
            long ts = m.get("ts") instanceof Number n ? n.longValue() : 0L;
            String pn = String.valueOf(m.get("player"));
            String th = String.valueOf(m.get("theme"));
            String rr = String.valueOf(m.get("rarity"));
            String it = String.valueOf(m.get("item"));
            recentRareDrops.add(new RareDropRecord(ts, pn, th, rr, it));
        }
    }

    void save() {
        YamlConfiguration yml = new YamlConfiguration();
        for (Map.Entry<UUID, PlayerRaidStats> e : players.entrySet()) {
            String base = "players." + e.getKey() + ".";
            PlayerRaidStats st = e.getValue();
            yml.set(base + "name", st.name);
            yml.set(base + "extractions", st.extractions);
            yml.set(base + "deaths", st.deaths);
            yml.set(base + "mias", st.mias);
            yml.set(base + "scavExtractions", st.scavExtractions);
            yml.set(base + "scavDeaths", st.scavDeaths);
            yml.set(base + "pvpKills", st.pvpKills);
            yml.set(base + "currentStreak", st.currentStreak);
            yml.set(base + "bestStreak", st.bestStreak);
            for (Map.Entry<String, Integer> re : st.raritiesExtracted.entrySet()) {
                yml.set(base + "rarities." + re.getKey(), re.getValue());
            }
            yml.set(base + "codex", new ArrayList<>(st.discoveredBlueprints));
        }
        for (Map.Entry<String, ThemeTelemetry> e : themes.entrySet()) {
            String base = "themes." + e.getKey() + ".";
            ThemeTelemetry tt = e.getValue();
            yml.set(base + "entries", tt.entries);
            yml.set(base + "extractions", tt.extractions);
            yml.set(base + "deaths", tt.deaths);
            yml.set(base + "mias", tt.mias);
            yml.set(base + "scavEntries", tt.scavEntries);
            yml.set(base + "scavExtractions", tt.scavExtractions);
            yml.set(base + "scavDeaths", tt.scavDeaths);
            yml.set(base + "cachesOpened", tt.cachesOpened);
            yml.set(base + "armoryOpened", tt.armoryOpened);
            yml.set(base + "vaultOpened", tt.vaultOpened);
            yml.set(base + "markedOpened", tt.markedOpened);
            for (Map.Entry<String, Integer> re : tt.rarityDrops.entrySet()) {
                yml.set(base + "rarityDrops." + re.getKey(), re.getValue());
            }
        }
        List<Map<String, Object>> drops = new ArrayList<>();
        for (RareDropRecord r : recentRareDrops) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("ts", r.timestamp);
            m.put("player", r.playerName);
            m.put("theme", r.themeId);
            m.put("rarity", r.rarity);
            m.put("item", r.itemName);
            drops.add(m);
        }
        yml.set("recentRareDrops", drops);
        try {
            if (file.getParentFile() != null) file.getParentFile().mkdirs();
            yml.save(file);
        } catch (IOException ex) {
            Bukkit.getLogger().warning("[GrandLandExtraction] Failed to save raid-stats.yml: " + ex.getMessage());
        }
    }

    PlayerRaidStats getOrCreatePlayer(UUID id, String name) {
        PlayerRaidStats st = players.computeIfAbsent(id, k -> new PlayerRaidStats());
        if (name != null && !name.isEmpty()) st.name = name;
        return st;
    }

    PlayerRaidStats getPlayer(UUID id) {
        return players.get(id);
    }

    private ThemeTelemetry getOrCreateTheme(String themeId) {
        String k = (themeId == null || themeId.isEmpty()) ? "unknown" : themeId;
        return themes.computeIfAbsent(k, x -> new ThemeTelemetry());
    }

    void recordEntry(String themeId, boolean isScav) {
        ThemeTelemetry tt = getOrCreateTheme(themeId);
        if (isScav) tt.scavEntries++;
        else tt.entries++;
    }

    void recordContainerOpen(String themeId, String containerTier) {
        ThemeTelemetry tt = getOrCreateTheme(themeId);
        switch (containerTier == null ? "" : containerTier) {
            case "cache" -> tt.cachesOpened++;
            case "armory" -> tt.armoryOpened++;
            case "vault" -> tt.vaultOpened++;
            case "marked" -> tt.markedOpened++;
            default -> {}
        }
    }

    void recordContainerRoll(String themeId, String containerTier, String rarityKey) {
        ThemeTelemetry tt = getOrCreateTheme(themeId);
        if (rarityKey != null && !rarityKey.isEmpty()) {
            tt.rarityDrops.merge(rarityKey, 1, Integer::sum);
        }
    }

    void recordExtraction(Player p, boolean isScav, String themeId, List<ItemStack> extractedItems,
                          NamespacedKey firRarityPdc, NamespacedKey firBlueprintPdc) {
        PlayerRaidStats st = getOrCreatePlayer(p.getUniqueId(), p.getName());
        ThemeTelemetry tt = getOrCreateTheme(themeId);
        if (isScav) {
            st.scavExtractions++;
            tt.scavExtractions++;
        } else {
            st.extractions++;
            tt.extractions++;
        }
        st.currentStreak++;
        if (st.currentStreak > st.bestStreak) st.bestStreak = st.currentStreak;

        int newCodex = 0;
        List<String> ultimatesFound = new ArrayList<>();
        for (ItemStack it : extractedItems) {
            if (it == null || !it.hasItemMeta()) continue;
            ItemMeta meta = it.getItemMeta();
            if (meta == null) continue;
            String bpId = meta.getPersistentDataContainer().get(firBlueprintPdc, PersistentDataType.STRING);
            String rarity = meta.getPersistentDataContainer().get(firRarityPdc, PersistentDataType.STRING);
            if (bpId != null && st.discoveredBlueprints.add(bpId)) {
                newCodex++;
            }
            if (rarity != null) {
                st.raritiesExtracted.merge(rarity, 1, Integer::sum);
                if ("LEGENDARY".equals(rarity) || "ULTIMATE".equals(rarity)) {
                    String plainName = meta.hasDisplayName()
                        ? ChatColor.stripColor(meta.getDisplayName())
                        : it.getType().name();
                    recentRareDrops.add(0, new RareDropRecord(System.currentTimeMillis(), p.getName(), themeId, rarity, plainName));
                    while (recentRareDrops.size() > 50) recentRareDrops.remove(recentRareDrops.size() - 1);
                    if ("ULTIMATE".equals(rarity)) {
                        ultimatesFound.add(plainName);
                    }
                }
            }
        }
        save();

        if (newCodex > 0) {
            p.sendMessage(color("&8[&6Codex&8] &a+" + newCodex + " new artifact(s) unlocked! &7("
                + st.discoveredBlueprints.size() + " / " + RaidBlueprintRegistry.totalCount() + ")"));
        }
        for (String ultName : ultimatesFound) {
            Bukkit.broadcastMessage(color("&8&m-----------------------------------------------------"));
            Bukkit.broadcastMessage(color("&c&l\u2726 ULTIMATE EXTRACTION! &e" + p.getName()
                + " &fextracted alive with &c&l" + ultName + "&f!"));
            Bukkit.broadcastMessage(color("&8&m-----------------------------------------------------"));
            for (Player online : Bukkit.getOnlinePlayers()) {
                online.playSound(online.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.15f);
            }
        }
    }

    void recordDeath(Player victim, Player killer, boolean isScav, boolean isMia, String themeId) {
        PlayerRaidStats st = getOrCreatePlayer(victim.getUniqueId(), victim.getName());
        ThemeTelemetry tt = getOrCreateTheme(themeId);
        if (isScav) {
            st.scavDeaths++;
            tt.scavDeaths++;
        } else if (isMia) {
            st.mias++;
            tt.mias++;
        } else {
            st.deaths++;
            tt.deaths++;
        }
        st.currentStreak = 0;
        if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
            PlayerRaidStats ks = getOrCreatePlayer(killer.getUniqueId(), killer.getName());
            ks.pvpKills++;
        }
        save();
    }

    void sendPlayerStats(CommandSender viewer, UUID targetId, String targetName) {
        PlayerRaidStats st = players.get(targetId);
        if (st == null) {
            viewer.sendMessage(color("&8[&6Extraction&8] &e" + targetName + " &7has no recorded raids yet."));
            return;
        }
        viewer.sendMessage(color("&8&m-----------------------------------------------------"));
        viewer.sendMessage(color("&6&lRaider Dossier &8— &e" + st.name + " &8[" + st.getTitle() + "&8]"));
        viewer.sendMessage(color("&7• Rating: &e" + st.getRating() + " &8| &7Survival: &a"
            + String.format(Locale.US, "%.1f%%", st.getSurvivalRate())));
        viewer.sendMessage(color("&7• PMC Extracts: &a" + st.extractions + " &8| &7Deaths: &c" + st.deaths
            + " &8| &7MIAs: &4" + st.mias));
        viewer.sendMessage(color("&7• Scav Extracts: &a" + st.scavExtractions + " &8| &7Scav Deaths: &c" + st.scavDeaths));
        viewer.sendMessage(color("&7• Streak: &e" + st.currentStreak + " &8(Best: &6" + st.bestStreak
            + "&8) &8| &7PvP Kills: &c" + st.pvpKills));
        viewer.sendMessage(color("&7• Artifact Codex: &b" + st.discoveredBlueprints.size() + " / "
            + RaidBlueprintRegistry.totalCount()));
        viewer.sendMessage(color("&7• Extracted: &bR:" + st.rarityCount("RARE")
            + " &5E:" + st.rarityCount("EPIC")
            + " &6L:" + st.rarityCount("LEGENDARY")
            + " &c\u2726U:" + st.rarityCount("ULTIMATE")));
        viewer.sendMessage(color("&8&m-----------------------------------------------------"));
    }

    void sendLeaderboard(CommandSender sender, String category) {
        String cat = category == null ? "rating" : category.toLowerCase(Locale.ROOT);
        List<PlayerRaidStats> list = new ArrayList<>(players.values());
        Comparator<PlayerRaidStats> cmp = switch (cat) {
            case "extractions", "extracts" -> Comparator.comparingInt(PlayerRaidStats::totalExtractions).reversed();
            case "streak" -> Comparator.comparingInt((PlayerRaidStats s) -> s.bestStreak).reversed();
            case "kills", "pvp" -> Comparator.comparingInt((PlayerRaidStats s) -> s.pvpKills).reversed();
            case "codex" -> Comparator.comparingInt((PlayerRaidStats s) -> s.discoveredBlueprints.size()).reversed();
            default -> Comparator.comparingInt(PlayerRaidStats::getRating).reversed();
        };
        list.sort(cmp);
        String label = switch (cat) {
            case "extractions", "extracts" -> "Extractions";
            case "streak" -> "Best Streak";
            case "kills", "pvp" -> "PvP Kills";
            case "codex" -> "Artifact Codex";
            default -> "Raider Rating";
        };
        sender.sendMessage(color("&8&m-----------------------------------------------------"));
        sender.sendMessage(color("&6&lExtraction Leaderboard &8— &e" + label));
        if (list.isEmpty()) {
            sender.sendMessage(color("&7No raids recorded yet — be the first with &e/extract enter&7!"));
        } else {
            int max = Math.min(10, list.size());
            for (int i = 0; i < max; i++) {
                PlayerRaidStats s = list.get(i);
                String val = switch (cat) {
                    case "extractions", "extracts" -> s.totalExtractions() + " extracts";
                    case "streak" -> s.bestStreak + " best";
                    case "kills", "pvp" -> s.pvpKills + " kills";
                    case "codex" -> s.discoveredBlueprints.size() + "/" + RaidBlueprintRegistry.totalCount();
                    default -> s.getRating() + " pts";
                };
                sender.sendMessage(color("&e#" + (i + 1) + " &f" + s.name + " &8[" + s.getTitle() + "&8] &7— &a" + val));
            }
        }
        sender.sendMessage(color("&8Categories: /extract top [rating|extractions|streak|kills|codex]"));
        sender.sendMessage(color("&8&m-----------------------------------------------------"));
    }

    void sendAnalytics(CommandSender sender) {
        sender.sendMessage(color("&8&m-----------------------------------------------------"));
        sender.sendMessage(color("&c&lExtraction Admin Telemetry &8(Per Theme)"));
        if (themes.isEmpty()) {
            sender.sendMessage(color("&7No raid telemetry recorded yet."));
        } else {
            for (Map.Entry<String, ThemeTelemetry> e : themes.entrySet()) {
                ThemeTelemetry t = e.getValue();
                sender.sendMessage(color("&e" + e.getKey()
                    + " &7| Surv: &a" + String.format(Locale.US, "%.0f%%", t.survivalRate())
                    + " &7| PMC &f" + t.entries + "&7(&a" + t.extractions + "&7/&c" + (t.deaths + t.mias) + "&7)"
                    + " &7Scav &f" + t.scavEntries + "&7(&a" + t.scavExtractions + "&7/&c" + t.scavDeaths + "&7)"));
                sender.sendMessage(color("  &8Drops: &7C:" + t.rarityDrops.getOrDefault("COMMON", 0)
                    + " &aU:" + t.rarityDrops.getOrDefault("UNCOMMON", 0)
                    + " &bR:" + t.rarityDrops.getOrDefault("RARE", 0)
                    + " &5E:" + t.rarityDrops.getOrDefault("EPIC", 0)
                    + " &6L:" + t.rarityDrops.getOrDefault("LEGENDARY", 0)
                    + " &c\u2726U:" + t.rarityDrops.getOrDefault("ULTIMATE", 0)));
            }
        }
        if (!recentRareDrops.isEmpty()) {
            sender.sendMessage(color("&6Recent Legendary / Ultimate Extractions:"));
            int show = Math.min(8, recentRareDrops.size());
            for (int i = 0; i < show; i++) {
                RareDropRecord r = recentRareDrops.get(i);
                String col = "ULTIMATE".equals(r.rarity) ? "&c&l" : "&6";
                sender.sendMessage(color("  &8" + timeFmt.format(new Date(r.timestamp))
                    + " &f" + r.playerName + " &7(" + r.themeId + ") → " + col + r.itemName));
            }
        }
        sender.sendMessage(color("&8&m-----------------------------------------------------"));
    }

    private static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }
}
