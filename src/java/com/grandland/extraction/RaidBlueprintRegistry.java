package com.grandland.extraction;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

/**
 * Deterministic 382-item Fixed Blueprint Registry for Grand Land Extraction.
 * Every uniquely named Found-in-Raid gear piece has an exact, repeatable enchantment build
 * so players can recognize, collect, search, and trade artifacts cleanly on /flea.
 */
final class RaidBlueprintRegistry {

    enum Rarity {
        COMMON("COMMON", "&7Common", "&7"),
        UNCOMMON("UNCOMMON", "&aUncommon", "&a"),
        RARE("RARE", "&b&lRARE", "&b&l"),
        EPIC("EPIC", "&5&lEPIC", "&5&l"),
        LEGENDARY("LEGENDARY", "&6&lLEGENDARY", "&6&l"),
        ULTIMATE("ULTIMATE", "&c&l\u2726 ULTIMATE", "&c&l");

        final String key;
        final String badge;
        final String nameColor;

        Rarity(String key, String badge, String nameColor) {
            this.key = key;
            this.badge = badge;
            this.nameColor = nameColor;
        }
    }

    enum RaidSet {
        BUNKER_BREACHER("bunker_breacher", "Bunker Breacher", Rarity.RARE, "Resistance I", "Haste I"),
        GLACIER_STRIDER("glacier_strider", "Glacier Strider", Rarity.RARE, "Water Breathing + Dolphin's Grace", "Speed I"),
        CINDERBORN("cinderborn", "Cinderborn", Rarity.EPIC, "Fire Resistance", "Strength I"),
        SHADOWSTALKER("shadowstalker", "Shadowstalker", Rarity.EPIC, "Night Vision + Speed I", "Jump Boost I + Speed II"),
        DEEPSTRATA_DELVER("deepstrata_delver", "Deepstrata Delver", Rarity.EPIC, "Haste I + Night Vision", "Haste II"),
        STORMCALLER("stormcaller", "Stormcaller", Rarity.LEGENDARY, "Dolphin's Grace + Water Breathing + Speed I", "Strength I"),
        DREADNOUGHT("dreadnought", "Dreadnought", Rarity.LEGENDARY, "Resistance I + Fire Resistance", "Strength I"),
        PHANTOM_MARKSMAN("phantom_marksman", "Phantom Marksman", Rarity.LEGENDARY, "Speed II + Night Vision", "Jump Boost II + Resistance I"),
        SOVEREIGN_OF_ASH("sovereign_of_ash", "Sovereign of Ash", Rarity.ULTIMATE, "Fire Resistance + Resistance I + Speed I", "Strength I + Regeneration I"),
        ECLIPSE_WARDEN("eclipse_warden", "Eclipse Warden", Rarity.ULTIMATE, "Resistance I + Speed II + Night Vision", "Strength I + Haste II");

        final String id;
        final String displayName;
        final Rarity rarity;
        final String armorBonusLabel;
        final String weaponBonusLabel;

        RaidSet(String id, String displayName, Rarity rarity, String armorBonusLabel, String weaponBonusLabel) {
            this.id = id;
            this.displayName = displayName;
            this.rarity = rarity;
            this.armorBonusLabel = armorBonusLabel;
            this.weaponBonusLabel = weaponBonusLabel;
        }

        static RaidSet byId(String id) {
            if (id == null) return null;
            for (RaidSet s : values()) {
                if (s.id.equals(id)) return s;
            }
            return null;
        }
    }

    record Blueprint(String id, Rarity rarity, Material material, String name, Map<Enchantment, Integer> enchants, RaidSet set) {}

    private static final List<Blueprint> ALL = new ArrayList<>();
    private static final EnumMap<Rarity, List<Blueprint>> BY_RARITY = new EnumMap<>(Rarity.class);
    private static final Set<String> USED_NAMES = new HashSet<>();
    private static final Map<String, RaidSet> NAME_TO_SET = new HashMap<>();

    static {
        // Assign the 50 set pieces (10 public themed sets × 5 pieces each: Helm + Chest + Legs + Boots + Weapon/Tool)
        // 1. Bunker Breacher (RARE) - Diamond Armor + Diamond Axe
        assignSet(RaidSet.BUNKER_BREACHER, "Siege Sallet", "Blackout Plate", "Blackout Cuisse", "Vanguard Treads", "Vault Ripper");
        // 2. Glacier Strider (RARE) - Diamond Armor + Diamond Sword
        assignSet(RaidSet.GLACIER_STRIDER, "Blackout Lid", "Vanguard Hauberk", "Bastion Legplates", "Glacier Striders", "Wraithblade");
        // 3. Cinderborn (EPIC) - Netherite Armor + Netherite Sword
        assignSet(RaidSet.CINDERBORN, "Cindercrest Helm", "Pyreguard Shell", "Thornwall Greaves", "Soulfire Runners", "Scorched Claymore");
        // 4. Shadowstalker (EPIC) - Armor + Bow
        assignSet(RaidSet.SHADOWSTALKER, "Recon Dome", "Spiked Bulwark", "Ghoststep Legs", "Cloudstep Boots", "Fogpiercer");
        // 5. Deepstrata Delver (EPIC) - Armor + Netherite Pickaxe
        assignSet(RaidSet.DEEPSTRATA_DELVER, "Obsidian Greathelm", "Blastwall Rig", "Obsidian Chausses", "Obsidian Treads", "Mantle Bore");
        // 6. Stormcaller (LEGENDARY) - Netherite Armor + Trident
        assignSet(RaidSet.STORMCALLER, "Sentinel Crown", "Stormwall Aegis", "Fortress Chausses", "Permafrost Treads", "Skybolt Lance");
        // 7. Dreadnought (LEGENDARY) - Netherite Armor + Netherite Axe
        assignSet(RaidSet.DREADNOUGHT, "Bulwark Diadem", "Dreadnought Rig", "Ashen Colossus", "Blazestep Boots", "Ironhide Greataxe");
        // 8. Phantom Marksman (LEGENDARY) - Netherite Armor + Crossbow
        assignSet(RaidSet.PHANTOM_MARKSMAN, "Voidmask", "Citadel Breastplate", "Nightstalker Plates", "Windstep Greaves", "Phantom Volley");
        // 9. Sovereign of Ash (ULTIMATE) - Netherite Armor + Netherite Sword
        assignSet(RaidSet.SOVEREIGN_OF_ASH, "Crown of the Marked", "Mantle of the Apex", "Striders of Eternity", "Steps of the Sovereign", "Sovereign of Ash");
        // 10. Eclipse Warden (ULTIMATE) - Netherite Armor + Crossbow
        assignSet(RaidSet.ECLIPSE_WARDEN, "Aegis of Eternity", "Eclipse Aegis", "Sovereign's Tassets", "Eclipse Striders", "Phantom Eclipse");

        for (Rarity r : Rarity.values()) {
            BY_RARITY.put(r, new ArrayList<>());
        }
        initSwords();
        initAxes();
        initPickaxes();
        initBows();
        initCrossbows();
        initTridents();
        initHelmets();
        initChestplates();
        initLeggings();
        initBoots();
        initElytras();
        initMaces();
        initSpears();
    }

    private static void assignSet(RaidSet set, String... names) {
        for (String name : names) {
            NAME_TO_SET.put(name.toLowerCase(Locale.ROOT), set);
        }
    }

    private static void add(Rarity rarity, Material mat, String name, Object... enchPairs) {
        String norm = name.toLowerCase(Locale.ROOT);
        if (!USED_NAMES.add(norm)) {
            throw new IllegalStateException("Duplicate blueprint name: " + name);
        }
        Map<Enchantment, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < enchPairs.length; i += 2) {
            map.put((Enchantment) enchPairs[i], (Integer) enchPairs[i + 1]);
        }
        // Guard broken mutually exclusive combos
        if (map.containsKey(Enchantment.SILK_TOUCH) && map.containsKey(Enchantment.LOOT_BONUS_BLOCKS)) {
            throw new IllegalStateException("Silk Touch + Fortune on " + name);
        }
        if (map.containsKey(Enchantment.RIPTIDE) && (map.containsKey(Enchantment.LOYALTY) || map.containsKey(Enchantment.CHANNELING))) {
            throw new IllegalStateException("Riptide + Loyalty/Channeling on " + name);
        }
        String id = rarity.key.toLowerCase(Locale.ROOT) + "_" + norm.replaceAll("[^a-z0-9]+", "_");
        RaidSet set = NAME_TO_SET.get(norm);
        Blueprint bp = new Blueprint(id, rarity, mat, name, Collections.unmodifiableMap(map), set);
        ALL.add(bp);
        BY_RARITY.get(rarity).add(bp);
    }

    static int totalCount() {
        return ALL.size();
    }

    static Map<Rarity, Integer> countByRarity() {
        Map<Rarity, Integer> m = new EnumMap<>(Rarity.class);
        for (Rarity r : Rarity.values()) {
            m.put(r, BY_RARITY.get(r).size());
        }
        return m;
    }

    static List<Blueprint> allBlueprints() {
        return Collections.unmodifiableList(ALL);
    }

    static Blueprint rollBlueprint(String containerTier, Random rng) {
        double p = rng.nextDouble();
        Rarity target;
        if ("marked".equals(containerTier)) {
            // Marked Room: 2.5% ULTIMATE, 19.5% LEGENDARY, 33% EPIC, 30% RARE, 15% UNCOMMON
            if (p < 0.025) target = Rarity.ULTIMATE;
            else if (p < 0.220) target = Rarity.LEGENDARY;
            else if (p < 0.550) target = Rarity.EPIC;
            else if (p < 0.850) target = Rarity.RARE;
            else target = Rarity.UNCOMMON;
        } else if ("armory".equals(containerTier)) {
            // Armory Vault: 2% LEGENDARY, 12% EPIC, 26% RARE, 35% UNCOMMON, 25% COMMON
            if (p < 0.02) target = Rarity.LEGENDARY;
            else if (p < 0.14) target = Rarity.EPIC;
            else if (p < 0.40) target = Rarity.RARE;
            else if (p < 0.75) target = Rarity.UNCOMMON;
            else target = Rarity.COMMON;
        } else {
            // Loot Cache: 6% RARE, 24% UNCOMMON, 70% COMMON
            if (p < 0.06) target = Rarity.RARE;
            else if (p < 0.30) target = Rarity.UNCOMMON;
            else target = Rarity.COMMON;
        }
        List<Blueprint> pool = BY_RARITY.get(target);
        return pool.get(rng.nextInt(pool.size()));
    }

    static ItemStack rollAndBuild(String containerTier, String source, Random rng,
                                  NamespacedKey firPdc, NamespacedKey firRarityPdc,
                                  NamespacedKey firBlueprintPdc, NamespacedKey firSetPdc) {
        return buildItem(rollBlueprint(containerTier, rng), source, firPdc, firRarityPdc, firBlueprintPdc, firSetPdc);
    }

    static ItemStack buildItem(Blueprint bp, String source,
                               NamespacedKey firPdc, NamespacedKey firRarityPdc,
                               NamespacedKey firBlueprintPdc, NamespacedKey firSetPdc) {
        ItemStack it = new ItemStack(bp.material());
        for (Map.Entry<Enchantment, Integer> e : bp.enchants().entrySet()) {
            it.addUnsafeEnchantment(e.getKey(), e.getValue());
        }
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            String display = bp.rarity() == Rarity.ULTIMATE
                ? bp.rarity().nameColor + "\u2726 " + bp.name() + " \u2726"
                : bp.rarity().nameColor + bp.name();
            meta.setDisplayName(color(display));
            List<String> lore = new ArrayList<>();
            lore.add(color("&6\u2714 Found in Raid &8| " + bp.rarity().badge + " &8(" + source + ")"));
            if (bp.set() != null) {
                lore.add(color("&dSet: &f" + bp.set().displayName + " &8(4pc: &a" + bp.set().armorBonusLabel + "&8)"));
                lore.add(color("&8+Weapon/Tool: &e" + bp.set().weaponBonusLabel));
                meta.getPersistentDataContainer().set(firSetPdc, PersistentDataType.STRING, bp.set().id);
            }
            meta.setLore(lore);
            meta.getPersistentDataContainer().set(firPdc, PersistentDataType.BYTE, (byte) 1);
            meta.getPersistentDataContainer().set(firRarityPdc, PersistentDataType.STRING, bp.rarity().key);
            meta.getPersistentDataContainer().set(firBlueprintPdc, PersistentDataType.STRING, bp.id());
            it.setItemMeta(meta);
        }
        return it;
    }

    static void applySetEffects(Player p, String setId, boolean hasWeapon) {
        RaidSet set = RaidSet.byId(setId);
        if (set == null) return;
        switch (set) {
            case BUNKER_BREACHER -> {
                fx(p, PotionEffectType.DAMAGE_RESISTANCE, 0);
                if (hasWeapon) fx(p, PotionEffectType.FAST_DIGGING, 0);
            }
            case GLACIER_STRIDER -> {
                fx(p, PotionEffectType.WATER_BREATHING, 0);
                fx(p, PotionEffectType.DOLPHINS_GRACE, 0);
                if (hasWeapon) fx(p, PotionEffectType.SPEED, 0);
            }
            case CINDERBORN -> {
                fx(p, PotionEffectType.FIRE_RESISTANCE, 0);
                if (hasWeapon) fx(p, PotionEffectType.INCREASE_DAMAGE, 0);
            }
            case SHADOWSTALKER -> {
                nv(p);
                fx(p, PotionEffectType.SPEED, hasWeapon ? 1 : 0);
                if (hasWeapon) fx(p, PotionEffectType.JUMP, 0);
            }
            case DEEPSTRATA_DELVER -> {
                nv(p);
                fx(p, PotionEffectType.FAST_DIGGING, hasWeapon ? 1 : 0);
            }
            case STORMCALLER -> {
                fx(p, PotionEffectType.DOLPHINS_GRACE, 0);
                fx(p, PotionEffectType.WATER_BREATHING, 0);
                fx(p, PotionEffectType.SPEED, 0);
                if (hasWeapon) fx(p, PotionEffectType.INCREASE_DAMAGE, 0);
            }
            case DREADNOUGHT -> {
                fx(p, PotionEffectType.DAMAGE_RESISTANCE, 0);
                fx(p, PotionEffectType.FIRE_RESISTANCE, 0);
                if (hasWeapon) fx(p, PotionEffectType.INCREASE_DAMAGE, 0);
            }
            case PHANTOM_MARKSMAN -> {
                nv(p);
                fx(p, PotionEffectType.SPEED, 1);
                if (hasWeapon) {
                    fx(p, PotionEffectType.JUMP, 1);
                    fx(p, PotionEffectType.DAMAGE_RESISTANCE, 0);
                }
            }
            case SOVEREIGN_OF_ASH -> {
                fx(p, PotionEffectType.FIRE_RESISTANCE, 0);
                fx(p, PotionEffectType.DAMAGE_RESISTANCE, 0);
                fx(p, PotionEffectType.SPEED, 0);
                if (hasWeapon) {
                    fx(p, PotionEffectType.INCREASE_DAMAGE, 0);
                    fx(p, PotionEffectType.REGENERATION, 0);
                }
            }
            case ECLIPSE_WARDEN -> {
                nv(p);
                fx(p, PotionEffectType.DAMAGE_RESISTANCE, 0);
                fx(p, PotionEffectType.SPEED, 1);
                if (hasWeapon) {
                    fx(p, PotionEffectType.INCREASE_DAMAGE, 0);
                    fx(p, PotionEffectType.FAST_DIGGING, 1);
                }
            }
        }
    }

    private static void fx(Player p, PotionEffectType type, int amp) {
        p.addPotionEffect(new PotionEffect(type, 80, amp, true, false, true));
    }

    private static void nv(Player p) {
        // Longer duration prevents Night Vision client flicker
        p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 260, 0, true, false, true));
    }

    private static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    // ==================== 1. SWORDS (12C / 8U / 6R / 5E / 4L / 4M = 39) ====================
    private static void initSwords() {
        // Common (12)
        add(Rarity.COMMON, Material.IRON_SWORD, "Scav's Blade", Enchantment.DAMAGE_ALL, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_SWORD, "Rusted Heirloom", Enchantment.DAMAGE_ALL, 1, Enchantment.DURABILITY, 2);
        add(Rarity.COMMON, Material.IRON_SWORD, "Trench Shortsword", Enchantment.DAMAGE_ALL, 2, Enchantment.KNOCKBACK, 1);
        add(Rarity.COMMON, Material.IRON_SWORD, "Bunker Shiv", Enchantment.DAMAGE_ALL, 3);
        add(Rarity.COMMON, Material.IRON_SWORD, "Ashfield Sabre", Enchantment.DAMAGE_UNDEAD, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_SWORD, "Tunnel Gladius", Enchantment.DAMAGE_ARTHROPODS, 3, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.DIAMOND_SWORD, "Recruit's Cutter", Enchantment.DAMAGE_ALL, 2);
        add(Rarity.COMMON, Material.DIAMOND_SWORD, "Patrol Edge", Enchantment.DURABILITY, 2, Enchantment.SWEEPING_EDGE, 1);
        add(Rarity.COMMON, Material.DIAMOND_SWORD, "Outpost Falchion", Enchantment.DAMAGE_ALL, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_SWORD, "Scorched Dirge", Enchantment.FIRE_ASPECT, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_SWORD, "Grim Scrapper", Enchantment.LOOT_BONUS_MOBS, 1, Enchantment.DURABILITY, 2);
        add(Rarity.COMMON, Material.IRON_SWORD, "Cinder Skewer", Enchantment.DAMAGE_ALL, 1, Enchantment.FIRE_ASPECT, 1);
        // Uncommon (8)
        add(Rarity.UNCOMMON, Material.DIAMOND_SWORD, "Raider's Edge", Enchantment.DAMAGE_ALL, 3, Enchantment.DURABILITY, 2, Enchantment.SWEEPING_EDGE, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_SWORD, "Ashblade", Enchantment.DAMAGE_ALL, 3, Enchantment.FIRE_ASPECT, 1, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_SWORD, "Blackout Saber", Enchantment.DAMAGE_ALL, 4, Enchantment.DURABILITY, 2, Enchantment.KNOCKBACK, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_SWORD, "Bunker Katana", Enchantment.DAMAGE_ALL, 3, Enchantment.SWEEPING_EDGE, 2, Enchantment.LOOT_BONUS_MOBS, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_SWORD, "Redline Edge", Enchantment.DAMAGE_UNDEAD, 4, Enchantment.FIRE_ASPECT, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_SWORD, "Ironfang Blade", Enchantment.DAMAGE_ALL, 4, Enchantment.DURABILITY, 3, Enchantment.KNOCKBACK, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_SWORD, "Nightfall Cutlass", Enchantment.DAMAGE_ALL, 3, Enchantment.LOOT_BONUS_MOBS, 2, Enchantment.DURABILITY, 3);
        add(Rarity.UNCOMMON, Material.DIAMOND_SWORD, "Trench Longsword", Enchantment.DAMAGE_ALL, 4, Enchantment.SWEEPING_EDGE, 3, Enchantment.DURABILITY, 2);
        // Rare (6) - working illegal combos
        add(Rarity.RARE, Material.DIAMOND_SWORD, "Crimson Fang", Enchantment.DAMAGE_ALL, 4, Enchantment.DAMAGE_UNDEAD, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_SWORD, "Hollowfang", Enchantment.DAMAGE_ALL, 4, Enchantment.DAMAGE_ARTHROPODS, 4, Enchantment.SWEEPING_EDGE, 3);
        add(Rarity.RARE, Material.DIAMOND_SWORD, "Riftbreaker", Enchantment.DAMAGE_UNDEAD, 5, Enchantment.DAMAGE_ARTHROPODS, 5, Enchantment.FIRE_ASPECT, 2);
        add(Rarity.RARE, Material.DIAMOND_SWORD, "Bloodstained Blade", Enchantment.DAMAGE_ALL, 5, Enchantment.DAMAGE_UNDEAD, 3, Enchantment.LOOT_BONUS_MOBS, 3);
        add(Rarity.RARE, Material.DIAMOND_SWORD, "Ember Talon", Enchantment.DAMAGE_ALL, 4, Enchantment.DAMAGE_ARTHROPODS, 5, Enchantment.FIRE_ASPECT, 2, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_SWORD, "Wraithblade", Enchantment.DAMAGE_ALL, 5, Enchantment.DAMAGE_UNDEAD, 5, Enchantment.DURABILITY, 3);
        // Epic (5) - +1 over-max
        add(Rarity.EPIC, Material.DIAMOND_SWORD, "Grimtooth", Enchantment.DAMAGE_ALL, 6, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.DIAMOND_SWORD, "Duskreaver", Enchantment.DAMAGE_ALL, 5, Enchantment.FIRE_ASPECT, 3, Enchantment.SWEEPING_EDGE, 3, Enchantment.DURABILITY, 3);
        add(Rarity.EPIC, Material.NETHERITE_SWORD, "Scorched Claymore", Enchantment.DAMAGE_ALL, 5, Enchantment.FIRE_ASPECT, 2, Enchantment.LOOT_BONUS_MOBS, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_SWORD, "Voidrender", Enchantment.DAMAGE_ALL, 6, Enchantment.KNOCKBACK, 2, Enchantment.DURABILITY, 3);
        add(Rarity.EPIC, Material.NETHERITE_SWORD, "Redline Executioner", Enchantment.DAMAGE_UNDEAD, 6, Enchantment.SWEEPING_EDGE, 3, Enchantment.MENDING, 1);
        // Legendary (4) - illegal combo + over-max OR 2x over-max
        add(Rarity.LEGENDARY, Material.NETHERITE_SWORD, "Obsidian Reaver", Enchantment.DAMAGE_ALL, 6, Enchantment.DAMAGE_UNDEAD, 5, Enchantment.FIRE_ASPECT, 2, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_SWORD, "Ashborn Sovereign", Enchantment.DAMAGE_ALL, 6, Enchantment.SWEEPING_EDGE, 4, Enchantment.LOOT_BONUS_MOBS, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_SWORD, "Brimstone Edge", Enchantment.DAMAGE_ALL, 5, Enchantment.DAMAGE_ARTHROPODS, 5, Enchantment.FIRE_ASPECT, 3, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_SWORD, "Pale Harvester", Enchantment.DAMAGE_ALL, 6, Enchantment.DAMAGE_UNDEAD, 6, Enchantment.LOOT_BONUS_MOBS, 3, Enchantment.MENDING, 1);
        // Ultimate (4) - exclusive mythic
        add(Rarity.ULTIMATE, Material.NETHERITE_SWORD, "Sovereign of Ash", Enchantment.DAMAGE_ALL, 6, Enchantment.DAMAGE_UNDEAD, 6, Enchantment.FIRE_ASPECT, 3, Enchantment.LOOT_BONUS_MOBS, 4, Enchantment.SWEEPING_EDGE, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_SWORD, "The Last Extraction", Enchantment.DAMAGE_ALL, 7, Enchantment.DAMAGE_UNDEAD, 5, Enchantment.SWEEPING_EDGE, 4, Enchantment.KNOCKBACK, 2, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_SWORD, "Eclipse Fang", Enchantment.DAMAGE_ALL, 6, Enchantment.DAMAGE_ARTHROPODS, 6, Enchantment.FIRE_ASPECT, 3, Enchantment.LOOT_BONUS_MOBS, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_SWORD, "Crownbreaker", Enchantment.DAMAGE_ALL, 6, Enchantment.DAMAGE_UNDEAD, 6, Enchantment.DAMAGE_ARTHROPODS, 6, Enchantment.SWEEPING_EDGE, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }

    // ==================== 2. AXES (12C / 8U / 6R / 5E / 4L / 3M = 38) ====================
    private static void initAxes() {
        // Common (12)
        add(Rarity.COMMON, Material.IRON_AXE, "Scav Hatchet", Enchantment.DIG_SPEED, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_AXE, "Timberwolf Axe", Enchantment.DIG_SPEED, 3);
        add(Rarity.COMMON, Material.IRON_AXE, "Bunker Chopper", Enchantment.DAMAGE_ALL, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_AXE, "Rusty Splitter", Enchantment.DAMAGE_UNDEAD, 2, Enchantment.DIG_SPEED, 1);
        add(Rarity.COMMON, Material.IRON_AXE, "Scrapper's Cleaver", Enchantment.DIG_SPEED, 2, Enchantment.DAMAGE_ALL, 1);
        add(Rarity.COMMON, Material.IRON_AXE, "Cinder Hatchet", Enchantment.DAMAGE_ALL, 1, Enchantment.DURABILITY, 2);
        add(Rarity.COMMON, Material.DIAMOND_AXE, "Patrol Tomahawk", Enchantment.DIG_SPEED, 2);
        add(Rarity.COMMON, Material.DIAMOND_AXE, "Watchtower Axe", Enchantment.DURABILITY, 2, Enchantment.DIG_SPEED, 2);
        add(Rarity.COMMON, Material.DIAMOND_AXE, "Feller's Edge", Enchantment.DIG_SPEED, 3, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_AXE, "Hollow Maul", Enchantment.DAMAGE_ARTHROPODS, 3, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_AXE, "Trench Hatchet", Enchantment.DAMAGE_ALL, 2, Enchantment.DIG_SPEED, 2);
        add(Rarity.COMMON, Material.IRON_AXE, "Stonejaw Axe", Enchantment.DIG_SPEED, 1, Enchantment.DURABILITY, 2);
        // Uncommon (8)
        add(Rarity.UNCOMMON, Material.DIAMOND_AXE, "Breacher's Hatchet", Enchantment.DAMAGE_ALL, 3, Enchantment.DIG_SPEED, 3, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_AXE, "Siege Cleaver", Enchantment.DAMAGE_ALL, 4, Enchantment.DIG_SPEED, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_AXE, "Bonebreaker", Enchantment.DAMAGE_ALL, 4, Enchantment.DURABILITY, 3, Enchantment.DIG_SPEED, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_AXE, "Ironjaw Axe", Enchantment.DAMAGE_UNDEAD, 4, Enchantment.DIG_SPEED, 4, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_AXE, "Raider's Maul", Enchantment.DAMAGE_ALL, 3, Enchantment.DIG_SPEED, 4, Enchantment.DURABILITY, 3);
        add(Rarity.UNCOMMON, Material.DIAMOND_AXE, "Ashsplitter", Enchantment.DIG_SPEED, 4, Enchantment.LOOT_BONUS_BLOCKS, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_AXE, "Bloodmoon Hatchet", Enchantment.DAMAGE_ALL, 4, Enchantment.SILK_TOUCH, 1, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_AXE, "Redline Tomahawk", Enchantment.DAMAGE_ALL, 3, Enchantment.DIG_SPEED, 3, Enchantment.MENDING, 1);
        // Rare (6) - working illegal combos
        add(Rarity.RARE, Material.DIAMOND_AXE, "Vault Ripper", Enchantment.DAMAGE_ALL, 4, Enchantment.DAMAGE_UNDEAD, 4, Enchantment.DIG_SPEED, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_AXE, "Cinder Cleaver", Enchantment.DAMAGE_ALL, 5, Enchantment.DAMAGE_ARTHROPODS, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_AXE, "Grim Halberd", Enchantment.DAMAGE_UNDEAD, 5, Enchantment.DAMAGE_ARTHROPODS, 5, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_AXE, "Hollow Splitter", Enchantment.DAMAGE_ALL, 5, Enchantment.DAMAGE_UNDEAD, 4, Enchantment.DIG_SPEED, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_AXE, "Dusk Hewing Axe", Enchantment.DAMAGE_ALL, 4, Enchantment.DAMAGE_UNDEAD, 5, Enchantment.SILK_TOUCH, 1, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_AXE, "Skullsplitter", Enchantment.DAMAGE_ALL, 5, Enchantment.DAMAGE_ARTHROPODS, 5, Enchantment.DURABILITY, 3);
        // Epic (5) - +1 over-max
        add(Rarity.EPIC, Material.DIAMOND_AXE, "Blackout Splitter", Enchantment.DAMAGE_ALL, 6, Enchantment.DIG_SPEED, 5, Enchantment.DURABILITY, 3);
        add(Rarity.EPIC, Material.DIAMOND_AXE, "Warden's Cleaver", Enchantment.DIG_SPEED, 6, Enchantment.SILK_TOUCH, 1, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_AXE, "Executioner's Maul", Enchantment.DAMAGE_ALL, 6, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_AXE, "Obsidian Feller", Enchantment.DIG_SPEED, 6, Enchantment.LOOT_BONUS_BLOCKS, 3, Enchantment.DURABILITY, 3);
        add(Rarity.EPIC, Material.NETHERITE_AXE, "Crypt Breaker", Enchantment.DAMAGE_UNDEAD, 6, Enchantment.DIG_SPEED, 5, Enchantment.MENDING, 1);
        // Legendary (4)
        add(Rarity.LEGENDARY, Material.NETHERITE_AXE, "Ironhide Greataxe", Enchantment.DAMAGE_ALL, 6, Enchantment.DAMAGE_UNDEAD, 5, Enchantment.DIG_SPEED, 5, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_AXE, "Bunker Annihilator", Enchantment.DAMAGE_ALL, 6, Enchantment.DIG_SPEED, 6, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_AXE, "Sunderer of Gates", Enchantment.DAMAGE_ALL, 5, Enchantment.DAMAGE_UNDEAD, 6, Enchantment.DIG_SPEED, 5, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_AXE, "Ashen Guillotine", Enchantment.DAMAGE_ALL, 6, Enchantment.DAMAGE_ARTHROPODS, 5, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        // Ultimate (3)
        add(Rarity.ULTIMATE, Material.NETHERITE_AXE, "Cataclysm Maul", Enchantment.DAMAGE_ALL, 6, Enchantment.DAMAGE_UNDEAD, 6, Enchantment.DIG_SPEED, 6, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_AXE, "Worldbreaker", Enchantment.DAMAGE_ALL, 7, Enchantment.DAMAGE_UNDEAD, 5, Enchantment.DIG_SPEED, 6, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_AXE, "Throne Splitter", Enchantment.DAMAGE_ALL, 6, Enchantment.DAMAGE_UNDEAD, 6, Enchantment.DAMAGE_ARTHROPODS, 6, Enchantment.DIG_SPEED, 6, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }

    // ==================== 3. PICKAXES (12C / 8U / 6R / 5E / 4L / 3M = 38) ====================
    private static void initPickaxes() {
        // Common (12)
        add(Rarity.COMMON, Material.IRON_PICKAXE, "Tunnel Rat's Pick", Enchantment.DIG_SPEED, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_PICKAXE, "Dustbiter", Enchantment.DIG_SPEED, 3);
        add(Rarity.COMMON, Material.IRON_PICKAXE, "Quarry Fang", Enchantment.DIG_SPEED, 2, Enchantment.DURABILITY, 2);
        add(Rarity.COMMON, Material.IRON_PICKAXE, "Scrap Miner", Enchantment.DURABILITY, 2, Enchantment.DIG_SPEED, 1);
        add(Rarity.COMMON, Material.IRON_PICKAXE, "Shaft Digger", Enchantment.DIG_SPEED, 3, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_PICKAXE, "Coalhound Pick", Enchantment.LOOT_BONUS_BLOCKS, 1, Enchantment.DIG_SPEED, 2);
        add(Rarity.COMMON, Material.DIAMOND_PICKAXE, "Surveyor's Pick", Enchantment.DIG_SPEED, 2);
        add(Rarity.COMMON, Material.DIAMOND_PICKAXE, "Draft Pickaxe", Enchantment.DURABILITY, 2, Enchantment.DIG_SPEED, 2);
        add(Rarity.COMMON, Material.DIAMOND_PICKAXE, "Prospector's Iron", Enchantment.DIG_SPEED, 3, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_PICKAXE, "Graveltooth", Enchantment.SILK_TOUCH, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_PICKAXE, "Seamcutter", Enchantment.DIG_SPEED, 2, Enchantment.LOOT_BONUS_BLOCKS, 1);
        add(Rarity.COMMON, Material.IRON_PICKAXE, "Cinder Mattock", Enchantment.DIG_SPEED, 1, Enchantment.DURABILITY, 3);
        // Uncommon (8)
        add(Rarity.UNCOMMON, Material.DIAMOND_PICKAXE, "Deepcore Pick", Enchantment.DIG_SPEED, 4, Enchantment.DURABILITY, 2, Enchantment.LOOT_BONUS_BLOCKS, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_PICKAXE, "Veincutter", Enchantment.DIG_SPEED, 3, Enchantment.LOOT_BONUS_BLOCKS, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_PICKAXE, "Obsidian Breaker", Enchantment.DIG_SPEED, 4, Enchantment.DURABILITY, 3, Enchantment.SILK_TOUCH, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_PICKAXE, "Rift Delver", Enchantment.DIG_SPEED, 4, Enchantment.DURABILITY, 2, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_PICKAXE, "Shaftmaster's Pick", Enchantment.DIG_SPEED, 3, Enchantment.DURABILITY, 3, Enchantment.LOOT_BONUS_BLOCKS, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_PICKAXE, "Magma Boring Pick", Enchantment.DIG_SPEED, 4, Enchantment.SILK_TOUCH, 1, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_PICKAXE, "Orehound Pick", Enchantment.LOOT_BONUS_BLOCKS, 2, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_PICKAXE, "Ironvein Pick", Enchantment.DIG_SPEED, 4, Enchantment.DURABILITY, 3, Enchantment.LOOT_BONUS_BLOCKS, 2);
        // Rare (6) - maxed synergy builds (no Silk+Fortune!)
        add(Rarity.RARE, Material.DIAMOND_PICKAXE, "Bedrock Gnawer", Enchantment.DIG_SPEED, 5, Enchantment.DURABILITY, 3, Enchantment.LOOT_BONUS_BLOCKS, 3);
        add(Rarity.RARE, Material.DIAMOND_PICKAXE, "Bunker Breaker", Enchantment.DIG_SPEED, 5, Enchantment.DURABILITY, 3, Enchantment.SILK_TOUCH, 1, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_PICKAXE, "Abyssal Excavator", Enchantment.DIG_SPEED, 5, Enchantment.LOOT_BONUS_BLOCKS, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_PICKAXE, "Cragsplitter", Enchantment.DIG_SPEED, 5, Enchantment.DURABILITY, 3, Enchantment.SILK_TOUCH, 1, Enchantment.DAMAGE_ALL, 3);
        add(Rarity.RARE, Material.DIAMOND_PICKAXE, "Shatterpoint Pick", Enchantment.DIG_SPEED, 5, Enchantment.LOOT_BONUS_BLOCKS, 3, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_PICKAXE, "Seamripper", Enchantment.DIG_SPEED, 5, Enchantment.DURABILITY, 3, Enchantment.LOOT_BONUS_BLOCKS, 3, Enchantment.DAMAGE_UNDEAD, 4);
        // Epic (5) - +1 over-max
        add(Rarity.EPIC, Material.DIAMOND_PICKAXE, "Ashcore Pick", Enchantment.DIG_SPEED, 6, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.DIAMOND_PICKAXE, "Hollow Delver", Enchantment.DIG_SPEED, 5, Enchantment.LOOT_BONUS_BLOCKS, 4, Enchantment.DURABILITY, 3);
        add(Rarity.EPIC, Material.NETHERITE_PICKAXE, "Mantle Bore", Enchantment.DIG_SPEED, 6, Enchantment.SILK_TOUCH, 1, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_PICKAXE, "Gemseeker Prime", Enchantment.DIG_SPEED, 5, Enchantment.LOOT_BONUS_BLOCKS, 4, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_PICKAXE, "Enduring Auger", Enchantment.DIG_SPEED, 5, Enchantment.DURABILITY, 4, Enchantment.SILK_TOUCH, 1, Enchantment.MENDING, 1);
        // Legendary (4) - 2x over-max
        add(Rarity.LEGENDARY, Material.NETHERITE_PICKAXE, "Core Drill Mk.IV", Enchantment.DIG_SPEED, 6, Enchantment.LOOT_BONUS_BLOCKS, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_PICKAXE, "Silent Quarry", Enchantment.DIG_SPEED, 6, Enchantment.SILK_TOUCH, 1, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_PICKAXE, "Faultline Crusher", Enchantment.DIG_SPEED, 6, Enchantment.DURABILITY, 4, Enchantment.LOOT_BONUS_BLOCKS, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_PICKAXE, "Deepstrata Auger", Enchantment.DIG_SPEED, 5, Enchantment.LOOT_BONUS_BLOCKS, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        // Ultimate (3)
        add(Rarity.ULTIMATE, Material.NETHERITE_PICKAXE, "Heart of the Mantle", Enchantment.DIG_SPEED, 7, Enchantment.LOOT_BONUS_BLOCKS, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_PICKAXE, "Corebreaker Prime", Enchantment.DIG_SPEED, 7, Enchantment.SILK_TOUCH, 1, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_PICKAXE, "Worldeater Pick", Enchantment.DIG_SPEED, 6, Enchantment.LOOT_BONUS_BLOCKS, 5, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }

    // ==================== 4. BOWS (12C / 8U / 6R / 5E / 4L / 3M = 38) ====================
    private static void initBows() {
        // Common (12)
        add(Rarity.COMMON, Material.BOW, "Scav Recurve", Enchantment.ARROW_DAMAGE, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.BOW, "Campfire Bow", Enchantment.ARROW_DAMAGE, 2);
        add(Rarity.COMMON, Material.BOW, "Ridge Runner", Enchantment.ARROW_DAMAGE, 1, Enchantment.ARROW_KNOCKBACK, 1);
        add(Rarity.COMMON, Material.BOW, "Tunnel Bow", Enchantment.DURABILITY, 2, Enchantment.ARROW_DAMAGE, 1);
        add(Rarity.COMMON, Material.BOW, "Watchman's Yew", Enchantment.ARROW_DAMAGE, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.BOW, "Ashwind Shortbow", Enchantment.ARROW_FIRE, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.BOW, "Scout's Draw", Enchantment.ARROW_DAMAGE, 2, Enchantment.ARROW_KNOCKBACK, 1);
        add(Rarity.COMMON, Material.BOW, "Foggy Recurve", Enchantment.ARROW_DAMAGE, 3);
        add(Rarity.COMMON, Material.BOW, "Outpost Bow", Enchantment.DURABILITY, 2, Enchantment.ARROW_FIRE, 1);
        add(Rarity.COMMON, Material.BOW, "Hollow Twig", Enchantment.ARROW_KNOCKBACK, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.BOW, "Ember String", Enchantment.ARROW_FIRE, 1, Enchantment.ARROW_DAMAGE, 1);
        add(Rarity.COMMON, Material.BOW, "Borderline Bow", Enchantment.ARROW_DAMAGE, 1, Enchantment.DURABILITY, 2);
        // Uncommon (8)
        add(Rarity.UNCOMMON, Material.BOW, "Silent Stalker", Enchantment.ARROW_DAMAGE, 3, Enchantment.DURABILITY, 2, Enchantment.ARROW_INFINITE, 1);
        add(Rarity.UNCOMMON, Material.BOW, "Dusk Recurve", Enchantment.ARROW_DAMAGE, 4, Enchantment.ARROW_FIRE, 1, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.BOW, "Sniper's Longbow", Enchantment.ARROW_DAMAGE, 4, Enchantment.ARROW_KNOCKBACK, 1, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.BOW, "Ghastbane", Enchantment.ARROW_DAMAGE, 4, Enchantment.ARROW_INFINITE, 1, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.BOW, "Shadowdraw", Enchantment.ARROW_DAMAGE, 3, Enchantment.ARROW_FIRE, 1, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.BOW, "Overwatch Bow", Enchantment.ARROW_DAMAGE, 4, Enchantment.ARROW_KNOCKBACK, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.BOW, "Whisperstring", Enchantment.ARROW_DAMAGE, 3, Enchantment.ARROW_INFINITE, 1, Enchantment.DURABILITY, 3);
        add(Rarity.UNCOMMON, Material.BOW, "Redline Longbow", Enchantment.ARROW_DAMAGE, 4, Enchantment.ARROW_FIRE, 1, Enchantment.DURABILITY, 3);
        // Rare (6) - Infinity + Mending illegal combo!
        add(Rarity.RARE, Material.BOW, "Deadeye Recurve", Enchantment.ARROW_DAMAGE, 4, Enchantment.ARROW_INFINITE, 1, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.BOW, "Nightwatch Bow", Enchantment.ARROW_DAMAGE, 5, Enchantment.ARROW_INFINITE, 1, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.BOW, "Hollowstring", Enchantment.ARROW_DAMAGE, 4, Enchantment.ARROW_FIRE, 1, Enchantment.ARROW_INFINITE, 1, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.BOW, "Trench Marksman", Enchantment.ARROW_DAMAGE, 5, Enchantment.ARROW_KNOCKBACK, 1, Enchantment.ARROW_INFINITE, 1, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.BOW, "Raven's Draw", Enchantment.ARROW_DAMAGE, 4, Enchantment.ARROW_INFINITE, 1, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.BOW, "Grimshot", Enchantment.ARROW_DAMAGE, 5, Enchantment.ARROW_FIRE, 1, Enchantment.ARROW_INFINITE, 1, Enchantment.MENDING, 1);
        // Epic (5) - +1 over-max
        add(Rarity.EPIC, Material.BOW, "Coldsnap Recurve", Enchantment.ARROW_DAMAGE, 6, Enchantment.DURABILITY, 3, Enchantment.ARROW_INFINITE, 1);
        add(Rarity.EPIC, Material.BOW, "Viper's Bow", Enchantment.ARROW_DAMAGE, 6, Enchantment.ARROW_FIRE, 1, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.BOW, "Blackout Longbow", Enchantment.ARROW_DAMAGE, 5, Enchantment.ARROW_KNOCKBACK, 3, Enchantment.DURABILITY, 3, Enchantment.ARROW_INFINITE, 1);
        add(Rarity.EPIC, Material.BOW, "Fogpiercer", Enchantment.ARROW_DAMAGE, 6, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.BOW, "Ashwind Marksman", Enchantment.ARROW_DAMAGE, 6, Enchantment.ARROW_FIRE, 1, Enchantment.DURABILITY, 3, Enchantment.ARROW_INFINITE, 1);
        // Legendary (4)
        add(Rarity.LEGENDARY, Material.BOW, "Silent Horizon", Enchantment.ARROW_DAMAGE, 6, Enchantment.ARROW_FIRE, 1, Enchantment.ARROW_INFINITE, 1, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.BOW, "Gale Sovereign", Enchantment.ARROW_DAMAGE, 6, Enchantment.ARROW_KNOCKBACK, 3, Enchantment.ARROW_INFINITE, 1, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.BOW, "Dusk Sniper", Enchantment.ARROW_DAMAGE, 6, Enchantment.ARROW_FIRE, 1, Enchantment.DURABILITY, 4, Enchantment.ARROW_INFINITE, 1);
        add(Rarity.LEGENDARY, Material.BOW, "Immortal Yew", Enchantment.ARROW_DAMAGE, 5, Enchantment.ARROW_INFINITE, 1, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        // Ultimate (3)
        add(Rarity.ULTIMATE, Material.BOW, "Apex Horizon", Enchantment.ARROW_DAMAGE, 7, Enchantment.ARROW_FIRE, 1, Enchantment.ARROW_INFINITE, 1, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.BOW, "Starweaver Longbow", Enchantment.ARROW_DAMAGE, 6, Enchantment.ARROW_KNOCKBACK, 3, Enchantment.ARROW_FIRE, 1, Enchantment.ARROW_INFINITE, 1, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.BOW, "The Final Whisper", Enchantment.ARROW_DAMAGE, 7, Enchantment.ARROW_KNOCKBACK, 3, Enchantment.ARROW_INFINITE, 1, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }

    // ==================== 5. CROSSBOWS (12C / 8U / 6R / 5E / 4L / 3M = 38) ====================
    private static void initCrossbows() {
        // Common (12)
        add(Rarity.COMMON, Material.CROSSBOW, "Scav Arbalest", Enchantment.QUICK_CHARGE, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.CROSSBOW, "Trench Repeater", Enchantment.PIERCING, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.CROSSBOW, "Bunker Boltgun", Enchantment.QUICK_CHARGE, 2);
        add(Rarity.COMMON, Material.CROSSBOW, "Rusty Winch", Enchantment.PIERCING, 2);
        add(Rarity.COMMON, Material.CROSSBOW, "Ashfield Crossbow", Enchantment.MULTISHOT, 1);
        add(Rarity.COMMON, Material.CROSSBOW, "Patrol Launcher", Enchantment.QUICK_CHARGE, 1, Enchantment.PIERCING, 1);
        add(Rarity.COMMON, Material.CROSSBOW, "Outpost Arbalest", Enchantment.DURABILITY, 2, Enchantment.PIERCING, 1);
        add(Rarity.COMMON, Material.CROSSBOW, "Redline Repeater", Enchantment.QUICK_CHARGE, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.CROSSBOW, "Tunnel Bolt", Enchantment.PIERCING, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.CROSSBOW, "Scrap Scatter", Enchantment.MULTISHOT, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.CROSSBOW, "Ironlatch", Enchantment.QUICK_CHARGE, 1, Enchantment.DURABILITY, 2);
        add(Rarity.COMMON, Material.CROSSBOW, "Watchman's Bolt", Enchantment.PIERCING, 3);
        // Uncommon (8)
        add(Rarity.UNCOMMON, Material.CROSSBOW, "Breacher's Volley", Enchantment.MULTISHOT, 1, Enchantment.QUICK_CHARGE, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.CROSSBOW, "Railbolt", Enchantment.PIERCING, 3, Enchantment.QUICK_CHARGE, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.CROSSBOW, "Siege Repeater", Enchantment.PIERCING, 4, Enchantment.QUICK_CHARGE, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.CROSSBOW, "Riot Scatter", Enchantment.MULTISHOT, 1, Enchantment.QUICK_CHARGE, 3, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.CROSSBOW, "Blackout Arbalest", Enchantment.PIERCING, 3, Enchantment.QUICK_CHARGE, 3, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.CROSSBOW, "Ember Volley", Enchantment.MULTISHOT, 1, Enchantment.QUICK_CHARGE, 2, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.CROSSBOW, "Vault Piercer", Enchantment.PIERCING, 4, Enchantment.QUICK_CHARGE, 3, Enchantment.DURABILITY, 3);
        add(Rarity.UNCOMMON, Material.CROSSBOW, "Cinder Repeater", Enchantment.MULTISHOT, 1, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        // Rare (6) - Multishot + Piercing illegal combo!
        add(Rarity.RARE, Material.CROSSBOW, "Triple Fang", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 3, Enchantment.QUICK_CHARGE, 2);
        add(Rarity.RARE, Material.CROSSBOW, "Shrapnel Lance", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 4, Enchantment.QUICK_CHARGE, 3);
        add(Rarity.RARE, Material.CROSSBOW, "Hollow Volley", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.CROSSBOW, "Ironstorm", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.CROSSBOW, "Vanguard Burst", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 4, Enchantment.QUICK_CHARGE, 3, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.CROSSBOW, "Dusk Flak", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 2, Enchantment.QUICK_CHARGE, 3, Enchantment.DURABILITY, 3);
        // Epic (5) - +1 over-max
        add(Rarity.EPIC, Material.CROSSBOW, "Hairtrigger", Enchantment.QUICK_CHARGE, 4, Enchantment.PIERCING, 4, Enchantment.DURABILITY, 3);
        add(Rarity.EPIC, Material.CROSSBOW, "Armor Shredder", Enchantment.PIERCING, 5, Enchantment.QUICK_CHARGE, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.CROSSBOW, "Flashdraw", Enchantment.QUICK_CHARGE, 4, Enchantment.MULTISHOT, 1, Enchantment.DURABILITY, 3);
        add(Rarity.EPIC, Material.CROSSBOW, "Steel Tempest", Enchantment.PIERCING, 5, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.CROSSBOW, "Enduring Volley", Enchantment.MULTISHOT, 1, Enchantment.QUICK_CHARGE, 3, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        // Legendary (4)
        add(Rarity.LEGENDARY, Material.CROSSBOW, "Rift Cannon", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 5, Enchantment.QUICK_CHARGE, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.CROSSBOW, "Phantom Volley", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 4, Enchantment.QUICK_CHARGE, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.CROSSBOW, "Brimstone Ballista", Enchantment.PIERCING, 5, Enchantment.QUICK_CHARGE, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.CROSSBOW, "Ashstorm Repeater", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 5, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        // Ultimate (3)
        add(Rarity.ULTIMATE, Material.CROSSBOW, "Voidpiercer", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 5, Enchantment.QUICK_CHARGE, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.CROSSBOW, "Omen of Silence", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 6, Enchantment.QUICK_CHARGE, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.CROSSBOW, "Phantom Eclipse", Enchantment.MULTISHOT, 1, Enchantment.PIERCING, 6, Enchantment.QUICK_CHARGE, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }

    // ==================== 6. TRIDENTS (12C / 8U / 6R / 5E / 4L / 3M = 38) ====================
    private static void initTridents() {
        // Common (12)
        add(Rarity.COMMON, Material.TRIDENT, "Saltwater Fork", Enchantment.IMPALING, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.TRIDENT, "Harbor Spear", Enchantment.LOYALTY, 1);
        add(Rarity.COMMON, Material.TRIDENT, "Dockside Prong", Enchantment.IMPALING, 2);
        add(Rarity.COMMON, Material.TRIDENT, "Rusty Harpoon", Enchantment.DURABILITY, 2);
        add(Rarity.COMMON, Material.TRIDENT, "Tidecaller", Enchantment.RIPTIDE, 1);
        add(Rarity.COMMON, Material.TRIDENT, "Shallow Lance", Enchantment.IMPALING, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.TRIDENT, "Storm Iron", Enchantment.CHANNELING, 1);
        add(Rarity.COMMON, Material.TRIDENT, "Reef Skewer", Enchantment.LOYALTY, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.TRIDENT, "Brine Spike", Enchantment.IMPALING, 3);
        add(Rarity.COMMON, Material.TRIDENT, "Driftwood Fork", Enchantment.RIPTIDE, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.TRIDENT, "Kelp Piercer", Enchantment.LOYALTY, 2);
        add(Rarity.COMMON, Material.TRIDENT, "Fog Harpoon", Enchantment.DURABILITY, 2, Enchantment.IMPALING, 1);
        // Uncommon (8)
        add(Rarity.UNCOMMON, Material.TRIDENT, "Drowned Bane", Enchantment.IMPALING, 3, Enchantment.LOYALTY, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.TRIDENT, "Gale Harpoon", Enchantment.RIPTIDE, 2, Enchantment.IMPALING, 3, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.TRIDENT, "Thunder Prong", Enchantment.CHANNELING, 1, Enchantment.LOYALTY, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.TRIDENT, "Abyssal Fork", Enchantment.IMPALING, 4, Enchantment.LOYALTY, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.TRIDENT, "Tempest Pike", Enchantment.RIPTIDE, 3, Enchantment.DURABILITY, 2, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.TRIDENT, "Stormbreaker Spear", Enchantment.CHANNELING, 1, Enchantment.LOYALTY, 3, Enchantment.IMPALING, 3);
        add(Rarity.UNCOMMON, Material.TRIDENT, "Deepwater Lance", Enchantment.IMPALING, 4, Enchantment.LOYALTY, 3, Enchantment.DURABILITY, 3);
        add(Rarity.UNCOMMON, Material.TRIDENT, "Squall Spike", Enchantment.RIPTIDE, 3, Enchantment.IMPALING, 3, Enchantment.DURABILITY, 3);
        // Rare (6) - maxed synergy (zero Riptide+Loyalty!)
        add(Rarity.RARE, Material.TRIDENT, "Maelstrom Fork", Enchantment.RIPTIDE, 3, Enchantment.IMPALING, 5, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.TRIDENT, "Volt Harpoon", Enchantment.CHANNELING, 1, Enchantment.LOYALTY, 3, Enchantment.IMPALING, 5, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.TRIDENT, "Leviathan Prong", Enchantment.IMPALING, 5, Enchantment.LOYALTY, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.TRIDENT, "Siren's Fang", Enchantment.RIPTIDE, 3, Enchantment.IMPALING, 4, Enchantment.DURABILITY, 3, Enchantment.DAMAGE_ALL, 3);
        add(Rarity.RARE, Material.TRIDENT, "Stormcall Pike", Enchantment.CHANNELING, 1, Enchantment.LOYALTY, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.TRIDENT, "Trench Trident", Enchantment.IMPALING, 5, Enchantment.LOYALTY, 3, Enchantment.CHANNELING, 1, Enchantment.DURABILITY, 3);
        // Epic (5) - +1 over-max
        add(Rarity.EPIC, Material.TRIDENT, "Tidal Surge", Enchantment.RIPTIDE, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.TRIDENT, "Kraken's Bane", Enchantment.IMPALING, 6, Enchantment.LOYALTY, 3, Enchantment.DURABILITY, 3);
        add(Rarity.EPIC, Material.TRIDENT, "Homing Lightning", Enchantment.LOYALTY, 4, Enchantment.CHANNELING, 1, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.TRIDENT, "Oceanic Edge", Enchantment.IMPALING, 6, Enchantment.RIPTIDE, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.TRIDENT, "Immortal Harpoon", Enchantment.LOYALTY, 3, Enchantment.IMPALING, 5, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        // Legendary (4) - 2x over-max
        add(Rarity.LEGENDARY, Material.TRIDENT, "Poseidon's Grasp", Enchantment.IMPALING, 6, Enchantment.LOYALTY, 4, Enchantment.CHANNELING, 1, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.TRIDENT, "Skybolt Lance", Enchantment.RIPTIDE, 4, Enchantment.IMPALING, 6, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.TRIDENT, "Thunderhead", Enchantment.CHANNELING, 1, Enchantment.LOYALTY, 4, Enchantment.IMPALING, 5, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.TRIDENT, "Cyclone Spike", Enchantment.RIPTIDE, 4, Enchantment.IMPALING, 5, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        // Ultimate (3)
        add(Rarity.ULTIMATE, Material.TRIDENT, "Sovereign of Storms", Enchantment.IMPALING, 7, Enchantment.LOYALTY, 4, Enchantment.CHANNELING, 1, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.TRIDENT, "Maelstrom Prime", Enchantment.RIPTIDE, 4, Enchantment.IMPALING, 7, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.TRIDENT, "Wrath of the Abyss", Enchantment.CHANNELING, 1, Enchantment.LOYALTY, 4, Enchantment.IMPALING, 6, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }

    // ==================== 7. HELMETS (12C / 8U / 6R / 5E / 4L / 3M = 38) ====================
    private static void initHelmets() {
        // Common (12)
        add(Rarity.COMMON, Material.IRON_HELMET, "Scav Cap", Enchantment.PROTECTION_ENVIRONMENTAL, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_HELMET, "Trench Kettle", Enchantment.PROTECTION_ENVIRONMENTAL, 2);
        add(Rarity.COMMON, Material.IRON_HELMET, "Bunker Pot", Enchantment.PROTECTION_EXPLOSIONS, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_HELMET, "Ashmask", Enchantment.PROTECTION_FIRE, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_HELMET, "Recon Lid", Enchantment.PROTECTION_PROJECTILE, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_HELMET, "Diver's Dome", Enchantment.OXYGEN, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.DIAMOND_HELMET, "Patrol Casque", Enchantment.PROTECTION_ENVIRONMENTAL, 2);
        add(Rarity.COMMON, Material.DIAMOND_HELMET, "Outpost Helm", Enchantment.DURABILITY, 2, Enchantment.WATER_WORKER, 1);
        add(Rarity.COMMON, Material.DIAMOND_HELMET, "Guard Barbute", Enchantment.PROTECTION_ENVIRONMENTAL, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_HELMET, "Quarry Hardhat", Enchantment.WATER_WORKER, 1, Enchantment.PROTECTION_ENVIRONMENTAL, 1);
        add(Rarity.COMMON, Material.IRON_HELMET, "Rusted Visor", Enchantment.THORNS, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_HELMET, "Hollow Dome", Enchantment.PROTECTION_ENVIRONMENTAL, 1, Enchantment.OXYGEN, 1);
        // Uncommon (8)
        add(Rarity.UNCOMMON, Material.DIAMOND_HELMET, "Bulwark Helm", Enchantment.PROTECTION_ENVIRONMENTAL, 3, Enchantment.DURABILITY, 2, Enchantment.WATER_WORKER, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_HELMET, "Raider Visor", Enchantment.PROTECTION_ENVIRONMENTAL, 3, Enchantment.OXYGEN, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_HELMET, "Vanguard Crown", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.DURABILITY, 2, Enchantment.WATER_WORKER, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_HELMET, "Dreadguard Helmet", Enchantment.PROTECTION_ENVIRONMENTAL, 3, Enchantment.THORNS, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_HELMET, "Marked Guard Helm", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.OXYGEN, 3, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_HELMET, "Redline Faceplate", Enchantment.PROTECTION_FIRE, 4, Enchantment.OXYGEN, 3, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_HELMET, "Trench Greathelm", Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.WATER_WORKER, 1, Enchantment.DURABILITY, 3);
        add(Rarity.UNCOMMON, Material.DIAMOND_HELMET, "Ironclad Visor", Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.OXYGEN, 3, Enchantment.MENDING, 1);
        // Rare (6) - multi-Protection illegal combos
        add(Rarity.RARE, Material.DIAMOND_HELMET, "Shadowcowl Helm", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_PROJECTILE, 3, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_HELMET, "Bastion Barbute", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_HELMET, "Hollowguard Helm", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FIRE, 4, Enchantment.OXYGEN, 3);
        add(Rarity.RARE, Material.DIAMOND_HELMET, "Siege Sallet", Enchantment.PROTECTION_FIRE, 4, Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_HELMET, "Duskward Helm", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FIRE, 3, Enchantment.PROTECTION_PROJECTILE, 3, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_HELMET, "Blackout Lid", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_EXPLOSIONS, 3, Enchantment.OXYGEN, 3, Enchantment.WATER_WORKER, 1, Enchantment.MENDING, 1);
        // Epic (5) - +1 over-max
        add(Rarity.EPIC, Material.DIAMOND_HELMET, "Skullcap of Ash", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.DIAMOND_HELMET, "Recon Dome", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.OXYGEN, 4, Enchantment.WATER_WORKER, 1, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_HELMET, "Cindercrest Helm", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.OXYGEN, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_HELMET, "Warden's Visor", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.THORNS, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_HELMET, "Obsidian Greathelm", Enchantment.PROTECTION_FIRE, 5, Enchantment.WATER_WORKER, 1, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        // Legendary (4)
        add(Rarity.LEGENDARY, Material.NETHERITE_HELMET, "Apex Casque", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FIRE, 4, Enchantment.OXYGEN, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_HELMET, "Bulwark Diadem", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.WATER_WORKER, 1, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_HELMET, "Sentinel Crown", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.OXYGEN, 3, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_HELMET, "Voidmask", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.OXYGEN, 4, Enchantment.THORNS, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        // Ultimate (3)
        add(Rarity.ULTIMATE, Material.NETHERITE_HELMET, "Crown of the Marked", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FIRE, 5, Enchantment.OXYGEN, 4, Enchantment.WATER_WORKER, 1, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_HELMET, "Aegis of Eternity", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_EXPLOSIONS, 5, Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.THORNS, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_HELMET, "Sovereign's Visage", Enchantment.PROTECTION_ENVIRONMENTAL, 6, Enchantment.PROTECTION_FIRE, 4, Enchantment.OXYGEN, 4, Enchantment.WATER_WORKER, 1, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }

    // ==================== 8. CHESTPLATES (12C / 8U / 6R / 5E / 4L / 4M = 39) ====================
    private static void initChestplates() {
        // Common (12)
        add(Rarity.COMMON, Material.IRON_CHESTPLATE, "Scav Rig", Enchantment.PROTECTION_ENVIRONMENTAL, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_CHESTPLATE, "Tactical Vest", Enchantment.PROTECTION_ENVIRONMENTAL, 2);
        add(Rarity.COMMON, Material.IRON_CHESTPLATE, "Bunker Carrier", Enchantment.PROTECTION_EXPLOSIONS, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_CHESTPLATE, "Ashforged Vest", Enchantment.PROTECTION_FIRE, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_CHESTPLATE, "Recon Carrier", Enchantment.PROTECTION_PROJECTILE, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_CHESTPLATE, "Scrap Cuirass", Enchantment.THORNS, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.DIAMOND_CHESTPLATE, "Patrol Harness", Enchantment.PROTECTION_ENVIRONMENTAL, 2);
        add(Rarity.COMMON, Material.DIAMOND_CHESTPLATE, "Outpost Plate", Enchantment.DURABILITY, 2, Enchantment.PROTECTION_ENVIRONMENTAL, 1);
        add(Rarity.COMMON, Material.DIAMOND_CHESTPLATE, "Guard Brigandine", Enchantment.PROTECTION_ENVIRONMENTAL, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_CHESTPLATE, "Trench Hauberk", Enchantment.PROTECTION_ENVIRONMENTAL, 2, Enchantment.THORNS, 1);
        add(Rarity.COMMON, Material.IRON_CHESTPLATE, "Cindersteel Coat", Enchantment.PROTECTION_FIRE, 3);
        add(Rarity.COMMON, Material.IRON_CHESTPLATE, "Hollowbone Mail", Enchantment.DURABILITY, 2, Enchantment.PROTECTION_ENVIRONMENTAL, 2);
        // Uncommon (8)
        add(Rarity.UNCOMMON, Material.DIAMOND_CHESTPLATE, "Raider's Plate", Enchantment.PROTECTION_ENVIRONMENTAL, 3, Enchantment.DURABILITY, 2, Enchantment.THORNS, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_CHESTPLATE, "Fortress Cuirass", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.DURABILITY, 2, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_CHESTPLATE, "Marked Guard Aegis", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.THORNS, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_CHESTPLATE, "Netherborn Rig", Enchantment.PROTECTION_FIRE, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_CHESTPLATE, "Redline Brigandine", Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.DURABILITY, 3, Enchantment.THORNS, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_CHESTPLATE, "Ironwall Breastplate", Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_CHESTPLATE, "Duskplate Rig", Enchantment.PROTECTION_ENVIRONMENTAL, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_CHESTPLATE, "Siegeguard Cuirass", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.DURABILITY, 3, Enchantment.THORNS, 2);
        // Rare (6) - multi-Protection illegal combos
        add(Rarity.RARE, Material.DIAMOND_CHESTPLATE, "Bastion Shell", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FIRE, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_CHESTPLATE, "Blackout Plate", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_CHESTPLATE, "Vanguard Hauberk", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_CHESTPLATE, "Warden's Breastplate", Enchantment.PROTECTION_FIRE, 4, Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_CHESTPLATE, "Obsidian Rig", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FIRE, 3, Enchantment.PROTECTION_EXPLOSIONS, 3, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_CHESTPLATE, "Ironclad Citadel", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.THORNS, 3, Enchantment.MENDING, 1);
        // Epic (5) - +1 over-max
        add(Rarity.EPIC, Material.DIAMOND_CHESTPLATE, "Juggernaut Plate", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.DIAMOND_CHESTPLATE, "Spiked Bulwark", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.THORNS, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_CHESTPLATE, "Titan Cuirass", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.DURABILITY, 3, Enchantment.THORNS, 2);
        add(Rarity.EPIC, Material.NETHERITE_CHESTPLATE, "Pyreguard Shell", Enchantment.PROTECTION_FIRE, 5, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_CHESTPLATE, "Blastwall Rig", Enchantment.PROTECTION_EXPLOSIONS, 5, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        // Legendary (4)
        add(Rarity.LEGENDARY, Material.NETHERITE_CHESTPLATE, "Dreadnought Rig", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FIRE, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_CHESTPLATE, "Citadel Breastplate", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.THORNS, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_CHESTPLATE, "Stormwall Aegis", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_CHESTPLATE, "Ashen Bastion", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FIRE, 4, Enchantment.THORNS, 4, Enchantment.MENDING, 1);
        // Ultimate (4)
        add(Rarity.ULTIMATE, Material.NETHERITE_CHESTPLATE, "Mantle of the Apex", Enchantment.PROTECTION_ENVIRONMENTAL, 6, Enchantment.PROTECTION_FIRE, 5, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_CHESTPLATE, "Sovereign's Bulwark", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_EXPLOSIONS, 5, Enchantment.PROTECTION_PROJECTILE, 5, Enchantment.THORNS, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_CHESTPLATE, "Heart of the Vault", Enchantment.PROTECTION_ENVIRONMENTAL, 6, Enchantment.PROTECTION_EXPLOSIONS, 5, Enchantment.PROTECTION_FIRE, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_CHESTPLATE, "Eclipse Aegis", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FIRE, 5, Enchantment.PROTECTION_EXPLOSIONS, 5, Enchantment.THORNS, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }

    // ==================== 9. LEGGINGS (12C / 8U / 6R / 5E / 4L / 3M = 38) ====================
    private static void initLeggings() {
        // Common (12)
        add(Rarity.COMMON, Material.IRON_LEGGINGS, "Scav Greaves", Enchantment.PROTECTION_ENVIRONMENTAL, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_LEGGINGS, "Trench Kneeguards", Enchantment.PROTECTION_ENVIRONMENTAL, 2);
        add(Rarity.COMMON, Material.IRON_LEGGINGS, "Bunker Chausses", Enchantment.PROTECTION_EXPLOSIONS, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_LEGGINGS, "Ashbound Legs", Enchantment.PROTECTION_FIRE, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_LEGGINGS, "Recon Trousers", Enchantment.SWIFT_SNEAK, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_LEGGINGS, "Hollow Pants", Enchantment.PROTECTION_PROJECTILE, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.DIAMOND_LEGGINGS, "Patrol Legguards", Enchantment.PROTECTION_ENVIRONMENTAL, 2);
        add(Rarity.COMMON, Material.DIAMOND_LEGGINGS, "Outpost Greaves", Enchantment.DURABILITY, 2, Enchantment.PROTECTION_ENVIRONMENTAL, 1);
        add(Rarity.COMMON, Material.DIAMOND_LEGGINGS, "Guard Cuisse", Enchantment.PROTECTION_ENVIRONMENTAL, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_LEGGINGS, "Cinderweave Legs", Enchantment.PROTECTION_FIRE, 3);
        add(Rarity.COMMON, Material.IRON_LEGGINGS, "Rusted Tassets", Enchantment.THORNS, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_LEGGINGS, "Draft Greaves", Enchantment.DURABILITY, 2, Enchantment.PROTECTION_ENVIRONMENTAL, 2);
        // Uncommon (8)
        add(Rarity.UNCOMMON, Material.DIAMOND_LEGGINGS, "Shadowstalker Greaves", Enchantment.PROTECTION_ENVIRONMENTAL, 3, Enchantment.SWIFT_SNEAK, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_LEGGINGS, "Siege Legplates", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.DURABILITY, 2, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_LEGGINGS, "Vanguard Greaves", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.THORNS, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_LEGGINGS, "Riftwalker Legs", Enchantment.PROTECTION_ENVIRONMENTAL, 3, Enchantment.SWIFT_SNEAK, 3, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_LEGGINGS, "Raider Tassets", Enchantment.PROTECTION_FIRE, 4, Enchantment.SWIFT_SNEAK, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_LEGGINGS, "Redline Legguards", Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_LEGGINGS, "Ironstride Legs", Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.SWIFT_SNEAK, 2, Enchantment.DURABILITY, 3);
        add(Rarity.UNCOMMON, Material.DIAMOND_LEGGINGS, "Duskrunner Greaves", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.SWIFT_SNEAK, 3, Enchantment.DURABILITY, 2);
        // Rare (6) - multi-Protection illegal combos
        add(Rarity.RARE, Material.DIAMOND_LEGGINGS, "Hollowguard Legs", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FIRE, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_LEGGINGS, "Blackout Cuisse", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.SWIFT_SNEAK, 3);
        add(Rarity.RARE, Material.DIAMOND_LEGGINGS, "Bastion Legplates", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_LEGGINGS, "Warden's Greaves", Enchantment.PROTECTION_FIRE, 4, Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_LEGGINGS, "Grimstride Legs", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FIRE, 3, Enchantment.SWIFT_SNEAK, 3, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_LEGGINGS, "Vaultguard Legs", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_EXPLOSIONS, 3, Enchantment.THORNS, 3, Enchantment.MENDING, 1);
        // Epic (5) - +1 over-max
        add(Rarity.EPIC, Material.NETHERITE_LEGGINGS, "Obsidian Chausses", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.DIAMOND_LEGGINGS, "Ghoststep Legs", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.SWIFT_SNEAK, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_LEGGINGS, "Ironleg Titan", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.SWIFT_SNEAK, 3, Enchantment.DURABILITY, 3);
        add(Rarity.EPIC, Material.NETHERITE_LEGGINGS, "Thornwall Greaves", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.THORNS, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_LEGGINGS, "Blastleg Rig", Enchantment.PROTECTION_EXPLOSIONS, 5, Enchantment.SWIFT_SNEAK, 3, Enchantment.MENDING, 1);
        // Legendary (4)
        add(Rarity.LEGENDARY, Material.NETHERITE_LEGGINGS, "Phantom Tassets", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FIRE, 4, Enchantment.SWIFT_SNEAK, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_LEGGINGS, "Fortress Chausses", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_LEGGINGS, "Nightstalker Plates", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.SWIFT_SNEAK, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_LEGGINGS, "Ashen Colossus", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.THORNS, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        // Ultimate (3)
        add(Rarity.ULTIMATE, Material.NETHERITE_LEGGINGS, "Striders of Eternity", Enchantment.PROTECTION_ENVIRONMENTAL, 6, Enchantment.PROTECTION_FIRE, 5, Enchantment.SWIFT_SNEAK, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_LEGGINGS, "Sovereign's Tassets", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_EXPLOSIONS, 5, Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.SWIFT_SNEAK, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_LEGGINGS, "Apex Rift Greaves", Enchantment.PROTECTION_ENVIRONMENTAL, 6, Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.THORNS, 4, Enchantment.SWIFT_SNEAK, 3, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }

    // ==================== 10. BOOTS (12C / 8U / 6R / 5E / 4L / 3M = 38) ====================
    private static void initBoots() {
        // Common (12)
        add(Rarity.COMMON, Material.IRON_BOOTS, "Scav Boots", Enchantment.PROTECTION_ENVIRONMENTAL, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_BOOTS, "Trench Sabatons", Enchantment.PROTECTION_FALL, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_BOOTS, "Bunker Stompers", Enchantment.PROTECTION_EXPLOSIONS, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_BOOTS, "Ashstep Boots", Enchantment.PROTECTION_FIRE, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_BOOTS, "Recon Sprint Boots", Enchantment.DEPTH_STRIDER, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_BOOTS, "Soulwalk Treads", Enchantment.SOUL_SPEED, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.DIAMOND_BOOTS, "Patrol Runners", Enchantment.PROTECTION_FALL, 2);
        add(Rarity.COMMON, Material.DIAMOND_BOOTS, "Outpost Boots", Enchantment.DURABILITY, 2, Enchantment.PROTECTION_ENVIRONMENTAL, 1);
        add(Rarity.COMMON, Material.DIAMOND_BOOTS, "Guard Treads", Enchantment.PROTECTION_ENVIRONMENTAL, 2, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_BOOTS, "Frostline Boots", Enchantment.FROST_WALKER, 1, Enchantment.DURABILITY, 1);
        add(Rarity.COMMON, Material.IRON_BOOTS, "Cinderstep", Enchantment.PROTECTION_FIRE, 3);
        add(Rarity.COMMON, Material.IRON_BOOTS, "Ironmarch Boots", Enchantment.DURABILITY, 2, Enchantment.PROTECTION_FALL, 1);
        // Uncommon (8)
        add(Rarity.UNCOMMON, Material.DIAMOND_BOOTS, "Fortress Treads", Enchantment.PROTECTION_ENVIRONMENTAL, 3, Enchantment.PROTECTION_FALL, 3, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_BOOTS, "Silent Striders", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.DEPTH_STRIDER, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_BOOTS, "Raider Boots", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FALL, 4, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_BOOTS, "Extraction Runners", Enchantment.PROTECTION_FALL, 4, Enchantment.SOUL_SPEED, 3, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_BOOTS, "Redline Treads", Enchantment.PROTECTION_FIRE, 4, Enchantment.SOUL_SPEED, 2, Enchantment.DURABILITY, 2);
        add(Rarity.UNCOMMON, Material.DIAMOND_BOOTS, "Duskstep Runners", Enchantment.PROTECTION_ENVIRONMENTAL, 3, Enchantment.DEPTH_STRIDER, 3, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_BOOTS, "Hollowstep Boots", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FALL, 3, Enchantment.MENDING, 1);
        add(Rarity.UNCOMMON, Material.DIAMOND_BOOTS, "Blackout Sabatons", Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.DEPTH_STRIDER, 3, Enchantment.DURABILITY, 3);
        // Rare (6) - Depth Strider + Frost Walker / multi-Prot illegal combos!
        add(Rarity.RARE, Material.DIAMOND_BOOTS, "Glacier Striders", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.DEPTH_STRIDER, 3, Enchantment.FROST_WALKER, 2, Enchantment.PROTECTION_FALL, 4, Enchantment.DURABILITY, 3);
        add(Rarity.RARE, Material.DIAMOND_BOOTS, "Bastion Greaves", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FALL, 4, Enchantment.PROTECTION_FIRE, 4);
        add(Rarity.RARE, Material.DIAMOND_BOOTS, "Vanguard Treads", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_EXPLOSIONS, 4, Enchantment.PROTECTION_FALL, 4, Enchantment.DEPTH_STRIDER, 3);
        add(Rarity.RARE, Material.DIAMOND_BOOTS, "Warden's Sabatons", Enchantment.DEPTH_STRIDER, 3, Enchantment.FROST_WALKER, 2, Enchantment.SOUL_SPEED, 3, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_BOOTS, "Shadowfoot Boots", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_PROJECTILE, 4, Enchantment.PROTECTION_FALL, 4, Enchantment.MENDING, 1);
        add(Rarity.RARE, Material.DIAMOND_BOOTS, "Vault Runner Boots", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FIRE, 3, Enchantment.DEPTH_STRIDER, 3, Enchantment.FROST_WALKER, 2);
        // Epic (5) - +1 over-max
        add(Rarity.EPIC, Material.NETHERITE_BOOTS, "Obsidian Treads", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FALL, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.DIAMOND_BOOTS, "Cloudstep Boots", Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FALL, 5, Enchantment.DEPTH_STRIDER, 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_BOOTS, "Soulfire Runners", Enchantment.SOUL_SPEED, 4, Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.PROTECTION_FALL, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_BOOTS, "Riptide Striders", Enchantment.DEPTH_STRIDER, 3, Enchantment.PROTECTION_FALL, 5, Enchantment.PROTECTION_ENVIRONMENTAL, 4, Enchantment.MENDING, 1);
        add(Rarity.EPIC, Material.NETHERITE_BOOTS, "Ironheel Sabatons", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        // Legendary (4)
        add(Rarity.LEGENDARY, Material.NETHERITE_BOOTS, "Windstep Greaves", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FALL, 5, Enchantment.DEPTH_STRIDER, 3, Enchantment.SOUL_SPEED, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_BOOTS, "Permafrost Treads", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FALL, 4, Enchantment.DEPTH_STRIDER, 3, Enchantment.FROST_WALKER, 2, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_BOOTS, "Blazestep Boots", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FIRE, 4, Enchantment.PROTECTION_FALL, 4, Enchantment.SOUL_SPEED, 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        add(Rarity.LEGENDARY, Material.NETHERITE_BOOTS, "Featherweight Rig", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FALL, 5, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        // Ultimate (3)
        add(Rarity.ULTIMATE, Material.NETHERITE_BOOTS, "Steps of the Sovereign", Enchantment.PROTECTION_ENVIRONMENTAL, 6, Enchantment.PROTECTION_FALL, 5, Enchantment.DEPTH_STRIDER, 3, Enchantment.FROST_WALKER, 2, Enchantment.SOUL_SPEED, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_BOOTS, "Apex Extraction Treads", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FIRE, 5, Enchantment.PROTECTION_FALL, 5, Enchantment.DEPTH_STRIDER, 3, Enchantment.SOUL_SPEED, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.NETHERITE_BOOTS, "Eclipse Striders", Enchantment.PROTECTION_ENVIRONMENTAL, 6, Enchantment.PROTECTION_EXPLOSIONS, 5, Enchantment.PROTECTION_FALL, 5, Enchantment.DEPTH_STRIDER, 3, Enchantment.SOUL_SPEED, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }

    // ==================== 11. MYTHIC ELYTRAS (3M = 3, Marked Room ONLY!) ====================
    private static void initElytras() {
        add(Rarity.ULTIMATE, Material.ELYTRA, "Wings of the Sovereign", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_FIRE, 5, Enchantment.PROTECTION_FALL, 5, Enchantment.DURABILITY, 5, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.ELYTRA, "Riftglider Prime", Enchantment.PROTECTION_ENVIRONMENTAL, 5, Enchantment.PROTECTION_EXPLOSIONS, 5, Enchantment.PROTECTION_FALL, 5, Enchantment.DURABILITY, 5, Enchantment.MENDING, 1);
        add(Rarity.ULTIMATE, Material.ELYTRA, "Eclipse Pinions", Enchantment.PROTECTION_ENVIRONMENTAL, 6, Enchantment.PROTECTION_PROJECTILE, 5, Enchantment.PROTECTION_FALL, 5, Enchantment.DURABILITY, 5, Enchantment.MENDING, 1);
    }

    private static Enchantment ench(String key) {
        String target = "minecraft:" + key.toLowerCase(Locale.ROOT);
        for (Enchantment e : Enchantment.values()) {
            if (e != null && (String.valueOf(e.getKey()).equalsIgnoreCase(target) || key.equalsIgnoreCase(e.getName()))) {
                return e;
            }
        }
        return null;
    }

    private static void addDynamic(Rarity rarity, String matName, String name, Object... enchPairs) {
        Material mat = Material.matchMaterial(matName);
        if (mat == null) return;
        List<Object> resolved = new ArrayList<>();
        for (int i = 0; i < enchPairs.length; i += 2) {
            Object raw = enchPairs[i];
            Enchantment e = raw instanceof Enchantment en ? en : ench(String.valueOf(raw));
            if (e != null) {
                resolved.add(e);
                resolved.add(enchPairs[i + 1]);
            }
        }
        add(rarity, mat, name, resolved.toArray());
    }

    // ==================== 12. MACES (4C / 4U / 3R / 3E / 2L / 2M = 18, future-proof 26.x+) ====================
    private static void initMaces() {
        // Common (4)
        addDynamic(Rarity.COMMON, "MACE", "Iron Crusher", "density", 1, Enchantment.DURABILITY, 1);
        addDynamic(Rarity.COMMON, "MACE", "Trench Hammer", "breach", 1, Enchantment.DURABILITY, 1);
        addDynamic(Rarity.COMMON, "MACE", "Bunker Mallet", "density", 2);
        addDynamic(Rarity.COMMON, "MACE", "Scrap Cudgel", "breach", 2);
        // Uncommon (4)
        addDynamic(Rarity.UNCOMMON, "MACE", "Outpost Sledge", "density", 3, "wind_burst", 1, Enchantment.DURABILITY, 2);
        addDynamic(Rarity.UNCOMMON, "MACE", "Gatebreaker Mace", "breach", 3, Enchantment.FIRE_ASPECT, 1, Enchantment.DURABILITY, 2);
        addDynamic(Rarity.UNCOMMON, "MACE", "Vault Thumper", "density", 3, Enchantment.DAMAGE_UNDEAD, 3, Enchantment.DURABILITY, 2);
        addDynamic(Rarity.UNCOMMON, "MACE", "Ashfall Hammer", "breach", 3, "wind_burst", 1, Enchantment.DURABILITY, 3);
        // Rare (3) - working illegal Density + Breach combos
        addDynamic(Rarity.RARE, "MACE", "Seismic Mauler", "density", 4, "breach", 3, Enchantment.DURABILITY, 3);
        addDynamic(Rarity.RARE, "MACE", "Rift Crusher", "density", 4, "breach", 3, "wind_burst", 1, Enchantment.DURABILITY, 3);
        addDynamic(Rarity.RARE, "MACE", "Ironclad Gavel", "density", 5, "breach", 4, Enchantment.MENDING, 1);
        // Epic (3) - +1 over-max
        addDynamic(Rarity.EPIC, "MACE", "Meteor Hammer", "density", 6, "wind_burst", 2, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        addDynamic(Rarity.EPIC, "MACE", "Armor Splitter", "breach", 5, "wind_burst", 2, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        addDynamic(Rarity.EPIC, "MACE", "Galebound Sledge", "density", 5, "wind_burst", 3, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        // Legendary (2)
        addDynamic(Rarity.LEGENDARY, "MACE", "Thunderfall Prime", "density", 6, "breach", 4, "wind_burst", 2, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        addDynamic(Rarity.LEGENDARY, "MACE", "Ashen Piledriver", "density", 5, "breach", 5, Enchantment.FIRE_ASPECT, 2, "wind_burst", 3, Enchantment.MENDING, 1);
        // Ultimate (2)
        addDynamic(Rarity.ULTIMATE, "MACE", "Skybreaker Prime", "density", 6, "breach", 5, "wind_burst", 3, Enchantment.FIRE_ASPECT, 3, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        addDynamic(Rarity.ULTIMATE, "MACE", "Gravity's Verdict", "density", 6, "breach", 5, Enchantment.DAMAGE_UNDEAD, 6, "wind_burst", 3, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }

    // ==================== 13. SPEARS (4C / 4U / 3R / 3E / 2L / 2M = 18, future-proof 26.x+) ====================
    private static void initSpears() {
        // Common (4)
        addDynamic(Rarity.COMMON, "IRON_SPEAR", "Scav Spear", "lunge", 1, Enchantment.DURABILITY, 1);
        addDynamic(Rarity.COMMON, "IRON_SPEAR", "Watchtower Pike", Enchantment.DAMAGE_ALL, 2, Enchantment.DURABILITY, 1);
        addDynamic(Rarity.COMMON, "IRON_SPEAR", "Trench Javelin", Enchantment.DAMAGE_ALL, 1, "lunge", 1);
        addDynamic(Rarity.COMMON, "DIAMOND_SPEAR", "Patrol Spear", Enchantment.DAMAGE_ALL, 2, Enchantment.DURABILITY, 1);
        // Uncommon (4)
        addDynamic(Rarity.UNCOMMON, "DIAMOND_SPEAR", "Raider's Lance", Enchantment.DAMAGE_ALL, 3, "lunge", 2, Enchantment.DURABILITY, 2);
        addDynamic(Rarity.UNCOMMON, "DIAMOND_SPEAR", "Redline Pike", Enchantment.DAMAGE_ALL, 4, "lunge", 2, Enchantment.DURABILITY, 2);
        addDynamic(Rarity.UNCOMMON, "DIAMOND_SPEAR", "Vault Halberd", Enchantment.DAMAGE_UNDEAD, 4, "lunge", 3, Enchantment.DURABILITY, 2);
        addDynamic(Rarity.UNCOMMON, "DIAMOND_SPEAR", "Dusk Impaler", Enchantment.DAMAGE_ALL, 3, Enchantment.FIRE_ASPECT, 1, Enchantment.DURABILITY, 3);
        // Rare (3) - working illegal Sharpness + Smite combos
        addDynamic(Rarity.RARE, "DIAMOND_SPEAR", "Crimson Lance", Enchantment.DAMAGE_ALL, 4, Enchantment.DAMAGE_UNDEAD, 4, "lunge", 3, Enchantment.MENDING, 1);
        addDynamic(Rarity.RARE, "DIAMOND_SPEAR", "Hollow Pike", Enchantment.DAMAGE_ALL, 5, Enchantment.DAMAGE_UNDEAD, 4, "lunge", 3, Enchantment.DURABILITY, 3);
        addDynamic(Rarity.RARE, "NETHERITE_SPEAR", "Blackout Spear", Enchantment.DAMAGE_ALL, 4, Enchantment.DAMAGE_UNDEAD, 4, "lunge", 3, Enchantment.MENDING, 1);
        // Epic (3) - +1 over-max
        addDynamic(Rarity.EPIC, "NETHERITE_SPEAR", "Vanguard Pike", Enchantment.DAMAGE_ALL, 6, "lunge", 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        addDynamic(Rarity.EPIC, "NETHERITE_SPEAR", "Stormlunge Spear", Enchantment.DAMAGE_ALL, 5, "lunge", 4, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        addDynamic(Rarity.EPIC, "NETHERITE_SPEAR", "Plunderer's Lance", Enchantment.DAMAGE_ALL, 5, Enchantment.LOOT_BONUS_MOBS, 4, "lunge", 3, Enchantment.MENDING, 1);
        // Legendary (2)
        addDynamic(Rarity.LEGENDARY, "NETHERITE_SPEAR", "Ashen Partisan", Enchantment.DAMAGE_ALL, 6, Enchantment.DAMAGE_UNDEAD, 5, "lunge", 3, Enchantment.DURABILITY, 3, Enchantment.MENDING, 1);
        addDynamic(Rarity.LEGENDARY, "NETHERITE_SPEAR", "Eclipse Glaive", Enchantment.DAMAGE_ALL, 5, Enchantment.DAMAGE_UNDEAD, 5, "lunge", 4, Enchantment.FIRE_ASPECT, 2, Enchantment.MENDING, 1);
        // Ultimate (2)
        addDynamic(Rarity.ULTIMATE, "NETHERITE_SPEAR", "Sovereign's Pike", Enchantment.DAMAGE_ALL, 6, Enchantment.DAMAGE_UNDEAD, 6, "lunge", 4, Enchantment.FIRE_ASPECT, 3, Enchantment.LOOT_BONUS_MOBS, 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
        addDynamic(Rarity.ULTIMATE, "NETHERITE_SPEAR", "Riftbreaker Lance", Enchantment.DAMAGE_ALL, 7, Enchantment.DAMAGE_UNDEAD, 5, "lunge", 4, Enchantment.DURABILITY, 4, Enchantment.MENDING, 1);
    }
}
