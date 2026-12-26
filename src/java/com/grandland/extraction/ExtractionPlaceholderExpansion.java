package com.grandland.extraction;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.util.Locale;

/**
 * PlaceholderAPI expansion for GrandLandExtraction (%extract_*%).
 */
final class ExtractionPlaceholderExpansion extends PlaceholderExpansion {

    private final GrandLandExtractionPlugin plugin;
    private final RaidStatsManager stats;

    ExtractionPlaceholderExpansion(GrandLandExtractionPlugin plugin, RaidStatsManager stats) {
        this.plugin = plugin;
        this.stats = stats;
    }

    @Override
    public String getIdentifier() {
        return "extract";
    }

    @Override
    public String getAuthor() {
        return "GrandLand";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if ("codex_total".equalsIgnoreCase(params)) {
            return String.valueOf(RaidBlueprintRegistry.totalCount());
        }
        if (player == null) return "";
        RaidStatsManager.PlayerRaidStats st = stats.getPlayer(player.getUniqueId());
        if (st == null) {
            return switch (params.toLowerCase(Locale.ROOT)) {
                case "title" -> "Scav";
                case "survival" -> "0.0%";
                default -> "0";
            };
        }
        return switch (params.toLowerCase(Locale.ROOT)) {
            case "rating" -> String.valueOf(st.getRating());
            case "title" -> st.getTitle();
            case "extractions" -> String.valueOf(st.totalExtractions());
            case "streak" -> String.valueOf(st.currentStreak);
            case "best_streak" -> String.valueOf(st.bestStreak);
            case "kills" -> String.valueOf(st.pvpKills);
            case "survival" -> String.format(Locale.US, "%.1f%%", st.getSurvivalRate());
            case "codex" -> String.valueOf(st.discoveredBlueprints.size());
            default -> null;
        };
    }
}
