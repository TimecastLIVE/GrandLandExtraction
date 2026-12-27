package com.grandland.extraction;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * 20-Mount Collectible Stable System (/mounts).
 * Unclaimed Mount Bridles drop in Extraction Loot Caches & Vaults (tradeable on /flea fir with 0% tax!).
 * Right-click a Bridle to permanently bind it to your personal /mounts Stable GUI.
 * Shift + Right-Click your summoned mount to stow it back into your Stable.
 */
final class RaidMountManager implements Listener {

    enum MountRarity {
        UNCOMMON("UNCOMMON", "&aUncommon", "&a"),
        RARE("RARE", "&b&lRARE", "&b&l"),
        EPIC("EPIC", "&5&lEPIC", "&5&l"),
        LEGENDARY("LEGENDARY", "&6&lLEGENDARY", "&6&l"),
        ULTIMATE("ULTIMATE", "&c&l\u2726 ULTIMATE", "&c&l");

        final String key;
        final String badge;
        final String nameColor;

        MountRarity(String key, String badge, String nameColor) {
            this.key = key;
            this.badge = badge;
            this.nameColor = nameColor;
        }
    }

    enum MountDef {
        // UNCOMMON (5) - Cache & Armory
        PATROL_BAY("patrol_bay", "Patrol Bay", MountRarity.UNCOMMON, EntityType.HORSE, Material.IRON_HORSE_ARMOR,
            22.0, 0.23, 0.65, Horse.Color.BROWN, Horse.Style.NONE, Material.IRON_HORSE_ARMOR, false, "Iron Armor"),
        ASHEN_PONY("ashen_pony", "Ashen Steed", MountRarity.UNCOMMON, EntityType.HORSE, Material.IRON_HORSE_ARMOR,
            22.0, 0.24, 0.68, Horse.Color.GRAY, Horse.Style.WHITE_DOTS, Material.IRON_HORSE_ARMOR, false, "Iron Armor"),
        TUNNEL_DONKEY("tunnel_donkey", "Tunnel Donkey", MountRarity.UNCOMMON, EntityType.DONKEY, Material.CHEST,
            20.0, 0.19, 0.55, null, null, null, false, "Sturdy Pack Mount"),
        DUNE_RUNNER("dune_runner", "Dune Runner", MountRarity.UNCOMMON, EntityType.CAMEL, Material.SAND,
            32.0, 0.19, 0.55, null, null, null, false, "Long Dash + 2 Seats"),
        LAVA_TROTTER("lava_trotter", "Lava Trotter", MountRarity.UNCOMMON, EntityType.STRIDER, Material.WARPED_FUNGUS_ON_A_STICK,
            20.0, 0.20, 0.45, null, null, null, false, "Walks on Lava"),

        // RARE (5) - Cache, Armory & Marked
        IRONCLAD_CHARGER("ironclad_charger", "Ironclad Charger", MountRarity.RARE, EntityType.HORSE, Material.GOLDEN_HORSE_ARMOR,
            24.0, 0.27, 0.78, Horse.Color.WHITE, Horse.Style.WHITEFIELD, Material.GOLDEN_HORSE_ARMOR, false, "Gold Armor"),
        REDLINE_COURSER("redline_courser", "Redline Courser", MountRarity.RARE, EntityType.HORSE, Material.GOLDEN_HORSE_ARMOR,
            24.0, 0.28, 0.80, Horse.Color.CHESTNUT, Horse.Style.WHITE, Material.GOLDEN_HORSE_ARMOR, false, "Gold Armor"),
        SMUGGLERS_MULE("smugglers_mule", "Smuggler's Mule", MountRarity.RARE, EntityType.MULE, Material.CHEST,
            24.0, 0.23, 0.68, null, null, null, false, "Fast Hybrid Mount"),
        NOMAD_CAMEL("nomad_camel", "Nomad Camel", MountRarity.RARE, EntityType.CAMEL, Material.GOLD_INGOT,
            36.0, 0.22, 0.62, null, null, null, false, "High-HP 2-Seater"),
        CINDER_STRIDER("cinder_strider", "Cinder Strider", MountRarity.RARE, EntityType.STRIDER, Material.BLAZE_POWDER,
            24.0, 0.23, 0.50, null, null, null, false, "Fast Lava Walker"),

        // EPIC (4) - Armory & Marked
        FROSTHOOF("frosthoof", "Frosthoof", MountRarity.EPIC, EntityType.HORSE, Material.DIAMOND_HORSE_ARMOR,
            26.0, 0.30, 0.88, Horse.Color.WHITE, Horse.Style.BLACK_DOTS, Material.DIAMOND_HORSE_ARMOR, false, "Diamond Armor"),
        CINDERHOOF("cinderhoof", "Cinderhoof", MountRarity.EPIC, EntityType.HORSE, Material.DIAMOND_HORSE_ARMOR,
            26.0, 0.31, 0.86, Horse.Color.DARK_BROWN, Horse.Style.WHITE, Material.DIAMOND_HORSE_ARMOR, false, "Diamond Armor"),
        OBSIDIAN_DESTRIER("obsidian_destrier", "Obsidian Destrier", MountRarity.EPIC, EntityType.HORSE, Material.DIAMOND_HORSE_ARMOR,
            28.0, 0.29, 0.90, Horse.Color.BLACK, Horse.Style.NONE, Material.DIAMOND_HORSE_ARMOR, false, "Diamond Armor"),
        GILDED_CARAVAN("gilded_caravan", "Gilded Caravan", MountRarity.EPIC, EntityType.CAMEL, Material.EMERALD,
            40.0, 0.24, 0.70, null, null, null, false, "Armored 2-Seater"),

        // LEGENDARY (3) - Marked & rare Armory
        TIDEBONE_STEED("tidebone_steed", "Tidebone Steed", MountRarity.LEGENDARY, EntityType.SKELETON_HORSE, Material.BONE,
            26.0, 0.31, 0.92, null, null, null, false, "Rides Underwater!"),
        ROTVEIL_WARHORSE("rotveil_warhorse", "Rotveil Warhorse", MountRarity.LEGENDARY, EntityType.ZOMBIE_HORSE, Material.ROTTEN_FLESH,
            28.0, 0.31, 0.90, null, null, null, false, "Rare Undead Steed"),
        STORMHOOF_PRIME("stormhoof_prime", "Stormhoof Prime", MountRarity.LEGENDARY, EntityType.HORSE, Material.DIAMOND_HORSE_ARMOR,
            28.0, 0.32, 0.94, Horse.Color.CREAMY, Horse.Style.WHITE_DOTS, Material.DIAMOND_HORSE_ARMOR, true, "Enchanted Diamond Armor"),

        // ULTIMATE (4) - Marked Room ONLY (2.5%, Happy Ghast 0.5% ultra-rare!)
        APEX_WARHORSE("apex_warhorse", "Apex Warhorse", MountRarity.ULTIMATE, EntityType.HORSE, Material.NETHER_STAR,
            30.0, 0.34, 1.00, Horse.Color.BLACK, Horse.Style.WHITEFIELD, Material.DIAMOND_HORSE_ARMOR, true, "Maxed Mythic Steed"),
        PALE_RIDER("pale_rider", "Sovereign's Pale Rider", MountRarity.ULTIMATE, EntityType.SKELETON_HORSE, Material.SOUL_LANTERN,
            30.0, 0.34, 1.00, null, null, null, false, "Mythic Underwater Steed"),
        ASHEN_JUGGERNAUT("ashen_juggernaut", "Ashen Juggernaut", MountRarity.ULTIMATE, EntityType.ZOMBIE_HORSE, Material.MAGMA_CREAM,
            30.0, 0.34, 1.00, null, null, null, false, "Mythic Undead Steed"),
        RIFTBOUND_GHAST("riftbound_ghast", "Riftbound Happy Ghast", MountRarity.ULTIMATE, null, Material.GHAST_TEAR,
            40.0, 0.08, 0.0, null, null, null, true, "4-Seat Flying Mount", "HAPPY_GHAST", "PURPLE_HARNESS");

        final String id;
        final String displayName;
        final MountRarity rarity;
        final EntityType entityType;
        final Material icon;
        final double maxHp;
        final double speed;
        final double jump;
        final Horse.Color color;
        final Horse.Style style;
        final Material armor;
        final boolean enchantedArmor;
        final String special;
        final String customEntityTypeName;
        final String customHarnessMaterial;

        MountDef(String id, String displayName, MountRarity rarity, EntityType entityType, Material icon,
                 double maxHp, double speed, double jump, Horse.Color color, Horse.Style style,
                 Material armor, boolean enchantedArmor, String special) {
            this(id, displayName, rarity, entityType, icon, maxHp, speed, jump, color, style, armor, enchantedArmor, special, null, null);
        }

        MountDef(String id, String displayName, MountRarity rarity, EntityType entityType, Material icon,
                 double maxHp, double speed, double jump, Horse.Color color, Horse.Style style,
                 Material armor, boolean enchantedArmor, String special,
                 String customEntityTypeName, String customHarnessMaterial) {
            this.id = id;
            this.displayName = displayName;
            this.rarity = rarity;
            this.entityType = entityType;
            this.icon = icon;
            this.maxHp = maxHp;
            this.speed = speed;
            this.jump = jump;
            this.color = color;
            this.style = style;
            this.armor = armor;
            this.enchantedArmor = enchantedArmor;
            this.special = special;
            this.customEntityTypeName = customEntityTypeName;
            this.customHarnessMaterial = customHarnessMaterial;
        }

        static MountDef byId(String id) {
            if (id == null) return null;
            for (MountDef d : values()) {
                if (d.id.equals(id)) return d;
            }
            return null;
        }
    }

    private static final class MountGuiHolder implements InventoryHolder {
        final Map<Integer, MountDef> slotToMount = new HashMap<>();
        Inventory gui;

        @Override
        public Inventory getInventory() {
            return gui;
        }
    }

    private final GrandLandExtractionPlugin plugin;
    private final File file;
    private final NamespacedKey firPdc;
    private final NamespacedKey firRarityPdc;
    private final NamespacedKey firMountPdc;
    private final NamespacedKey mountOwnerPdc;

    private final Map<UUID, Set<String>> unlocked = new HashMap<>();
    private final Map<UUID, Entity> activeMount = new HashMap<>();
    private final Map<String, Long> deathCooldownUntil = new HashMap<>(); // uuid:mountId -> epochMs
    private static final long DEATH_COOLDOWN_MS = 5 * 60 * 1000L;

    RaidMountManager(GrandLandExtractionPlugin plugin, File dataFolder,
                     NamespacedKey firPdc, NamespacedKey firRarityPdc,
                     NamespacedKey firMountPdc, NamespacedKey mountOwnerPdc) {
        this.plugin = plugin;
        this.file = new File(dataFolder, "mounts.yml");
        this.firPdc = firPdc;
        this.firRarityPdc = firRarityPdc;
        this.firMountPdc = firMountPdc;
        this.mountOwnerPdc = mountOwnerPdc;
    }

    void load() {
        unlocked.clear();
        if (!file.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = yml.getConfigurationSection("players");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(key);
                    unlocked.put(id, new LinkedHashSet<>(sec.getStringList(key)));
                } catch (IllegalArgumentException ignored) {}
            }
        }
    }

    void save() {
        YamlConfiguration yml = new YamlConfiguration();
        for (Map.Entry<UUID, Set<String>> e : unlocked.entrySet()) {
            yml.set("players." + e.getKey(), new ArrayList<>(e.getValue()));
        }
        try {
            if (file.getParentFile() != null) file.getParentFile().mkdirs();
            yml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Failed to save mounts.yml: " + ex.getMessage());
        }
    }

    void dismissAll() {
        for (Entity e : activeMount.values()) {
            if (e != null && e.isValid()) e.remove();
        }
        activeMount.clear();
    }

    void dismissFor(UUID owner) {
        Entity e = activeMount.remove(owner);
        if (e != null && e.isValid()) e.remove();
    }

    ItemStack rollAndBuildBridle(String containerTier, String source, Random rng) {
        double p = rng.nextDouble();
        MountRarity target;
        if ("marked".equals(containerTier)) {
            if (p < 0.005) return buildBridle(MountDef.RIFTBOUND_GHAST, source); // 0.5% ultra-rare!
            if (p < 0.030) target = MountRarity.ULTIMATE;
            else if (p < 0.25) target = MountRarity.LEGENDARY;
            else if (p < 0.65) target = MountRarity.EPIC;
            else target = MountRarity.RARE;
        } else if ("armory".equals(containerTier)) {
            if (p < 0.05) target = MountRarity.LEGENDARY;
            else if (p < 0.25) target = MountRarity.EPIC;
            else if (p < 0.65) target = MountRarity.RARE;
            else target = MountRarity.UNCOMMON;
        } else {
            target = p < 0.30 ? MountRarity.RARE : MountRarity.UNCOMMON;
        }
        List<MountDef> pool = new ArrayList<>();
        for (MountDef d : MountDef.values()) {
            if (d == MountDef.RIFTBOUND_GHAST) continue;
            if (d.rarity == target) pool.add(d);
        }
        MountDef chosen = pool.get(rng.nextInt(pool.size()));
        return buildBridle(chosen, source);
    }

    private ItemStack buildBridle(MountDef def, String source) {
        ItemStack it = new ItemStack(Material.SADDLE);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            String title = def.rarity == MountRarity.ULTIMATE
                ? def.rarity.nameColor + "\u2726 " + def.displayName + " Bridle \u2726"
                : def.rarity.nameColor + def.displayName + " Bridle";
            meta.setDisplayName(color(title));
            List<String> lore = new ArrayList<>();
            lore.add(color("&6\u2714 Found in Raid &8| " + def.rarity.badge + " &8(" + source + ")"));
            lore.add(color("&7Type: &f" + formatType(def) + " &8| &e" + def.special));
            if (def.customHarnessMaterial != null) {
                lore.add(color("&7Harness: &dPurple Harness (Glowing)"));
            } else if (def.armor != null) {
                lore.add(color("&7Armor: &f" + formatArmor(def)));
            }
            if ("HAPPY_GHAST".equals(def.customEntityTypeName)) {
                lore.add(color("&7HP: &c" + (int) def.maxHp + " &8| &7Flight Speed: &bUpgraded &8| &7Seats: &a4"));
            } else {
                lore.add(color("&7HP: &c" + (int) def.maxHp + " &8| &7Speed: &b" + String.format(Locale.US, "%.0f%%", (def.speed / 0.225) * 100.0)
                    + " &8| &7Jump: &a" + String.format(Locale.US, "%.0f%%", (def.jump / 0.70) * 100.0)));
            }
            lore.add(color("&8&m------------------------"));
            lore.add(color("&eRight-Click to bind permanently to &6/mounts"));
            lore.add(color("&8(Tradeable on /flea fir until claimed!)"));
            meta.setLore(lore);
            meta.addEnchant(Enchantment.DURABILITY, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            meta.getPersistentDataContainer().set(firPdc, PersistentDataType.BYTE, (byte) 1);
            meta.getPersistentDataContainer().set(firRarityPdc, PersistentDataType.STRING, def.rarity.key);
            meta.getPersistentDataContainer().set(firMountPdc, PersistentDataType.STRING, def.id);
            it.setItemMeta(meta);
        }
        return it;
    }

    void openStableGui(Player p) {
        Set<String> owned = unlocked.getOrDefault(p.getUniqueId(), Collections.emptySet());
        MountGuiHolder holder = new MountGuiHolder();
        Inventory gui = Bukkit.createInventory(holder, 27, color("&6&lMount Stable &8(" + owned.size() + "/" + MountDef.values().length + ")"));
        holder.gui = gui;

        MountDef[] all = MountDef.values();
        long now = System.currentTimeMillis();
        for (int i = 0; i < all.length && i < 21; i++) {
            MountDef d = all[i];
            boolean has = owned.contains(d.id);
            ItemStack icon = new ItemStack(has ? resolveIcon(d) : Material.GRAY_DYE);
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                if (has) {
                    String title = d.rarity == MountRarity.ULTIMATE
                        ? d.rarity.nameColor + "\u2726 " + d.displayName + " \u2726"
                        : d.rarity.nameColor + d.displayName;
                    meta.setDisplayName(color(title));
                    List<String> lore = new ArrayList<>();
                    lore.add(color(d.rarity.badge + " &8| &f" + formatType(d)));
                    lore.add(color("&7Special: &e" + d.special));
                    if (d.customHarnessMaterial != null) {
                        lore.add(color("&7Harness: &dPurple Harness (Glowing)"));
                    } else if (d.armor != null) {
                        lore.add(color("&7Armor: &f" + formatArmor(d)));
                    }
                    if ("HAPPY_GHAST".equals(d.customEntityTypeName)) {
                        lore.add(color("&7HP: &c" + (int) d.maxHp + " &8| &7Seats: &a4 &8| &bFlying Mount"));
                    } else {
                        lore.add(color("&7HP: &c" + (int) d.maxHp + " &8| &7Speed: &b" + String.format(Locale.US, "%.0f%%", (d.speed / 0.225) * 100.0)
                            + " &8| &7Jump: &a" + String.format(Locale.US, "%.0f%%", (d.jump / 0.70) * 100.0)));
                    }
                    long cd = deathCooldownUntil.getOrDefault(p.getUniqueId() + ":" + d.id, 0L);
                    if (cd > now) {
                        long secs = (cd - now + 999) / 1000;
                        lore.add(color("&cRecovering: " + (secs / 60) + "m " + (secs % 60) + "s"));
                    } else {
                        lore.add(color("&aClick to Summon!"));
                        lore.add(color("&8Shift+Right-Click mount to stow"));
                    }
                    meta.setLore(lore);
                    if (d.enchantedArmor || d.rarity == MountRarity.ULTIMATE) {
                        meta.addEnchant(Enchantment.DURABILITY, 1, true);
                        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                    }
                } else {
                    meta.setDisplayName(color("&8Locked: " + d.rarity.nameColor + d.displayName));
                    List<String> lore = new ArrayList<>();
                    lore.add(color(d.rarity.badge + " &8| &7" + formatType(d)));
                    lore.add(color("&7Find this &6Bridle &7in Extraction raids"));
                    lore.add(color("&7or buy one unclaimed on &e/flea fir&7!"));
                    meta.setLore(lore);
                }
                icon.setItemMeta(meta);
            }
            gui.setItem(i, icon);
            holder.slotToMount.put(i, d);
        }

        // Slot 22: Stow active mount button
        ItemStack stow = new ItemStack(activeMount.containsKey(p.getUniqueId()) ? Material.LEAD : Material.BARRIER);
        ItemMeta sm = stow.getItemMeta();
        if (sm != null) {
            sm.setDisplayName(color(activeMount.containsKey(p.getUniqueId()) ? "&e&lStow Active Mount" : "&7No Mount Summoned"));
            sm.setLore(Collections.singletonList(color("&7Click to dismiss your current mount")));
            stow.setItemMeta(sm);
        }
        gui.setItem(22, stow);

        p.openInventory(gui);
    }

    private void summonMount(Player p, MountDef d) {
        if (plugin.isMiningWorld(p.getWorld())) {
            p.sendMessage(color("&8[&6Mounts&8] &cMounts are disabled inside the Extraction Mining World!"));
            return;
        }
        long cd = deathCooldownUntil.getOrDefault(p.getUniqueId() + ":" + d.id, 0L);
        if (cd > System.currentTimeMillis()) {
            long secs = (cd - System.currentTimeMillis() + 999) / 1000;
            p.sendMessage(color("&8[&6Mounts&8] &c" + d.displayName + " is recovering for " + (secs / 60) + "m " + (secs % 60) + "s."));
            return;
        }
        dismissFor(p.getUniqueId());
        Location loc = p.getLocation();
        Entity entity = p.getWorld().spawnEntity(loc, resolveEntityType(d));
        entity.setCustomName(color(d.rarity == MountRarity.ULTIMATE
            ? d.rarity.nameColor + "\u2726 " + d.displayName + " \u2726"
            : d.rarity.nameColor + d.displayName));
        entity.setCustomNameVisible(true);
        entity.getPersistentDataContainer().set(mountOwnerPdc, PersistentDataType.STRING, p.getUniqueId().toString());
        entity.getPersistentDataContainer().set(firMountPdc, PersistentDataType.STRING, d.id);

        if ("HAPPY_GHAST".equals(d.customEntityTypeName)) {
            if (entity instanceof Ageable age) age.setAdult();
            if (entity instanceof LivingEntity le) {
                AttributeInstance hp = le.getAttribute(Attribute.GENERIC_MAX_HEALTH);
                if (hp != null) {
                    hp.setBaseValue(d.maxHp);
                    le.setHealth(d.maxHp);
                }
                for (String attrName : new String[]{"FLYING_SPEED", "GENERIC_FLYING_SPEED"}) {
                    try {
                        Attribute flyAttr = Attribute.valueOf(attrName);
                        AttributeInstance spd = le.getAttribute(flyAttr);
                        if (spd != null) {
                            spd.setBaseValue(d.speed);
                            break;
                        }
                    } catch (IllegalArgumentException ignored) {}
                }
                if (d.customHarnessMaterial != null && le.getEquipment() != null) {
                    try {
                        Material harnessMat = Material.matchMaterial(d.customHarnessMaterial);
                        if (harnessMat != null) {
                            ItemStack harness = new ItemStack(harnessMat);
                            harness.addUnsafeEnchantment(Enchantment.DURABILITY, 1);
                            ItemMeta hm = harness.getItemMeta();
                            if (hm != null) {
                                hm.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                                harness.setItemMeta(hm);
                            }
                            EquipmentSlot bodySlot = EquipmentSlot.valueOf("BODY");
                            le.getEquipment().setItem(bodySlot, harness);
                            le.getEquipment().setDropChance(bodySlot, 0.0f);
                        }
                    } catch (Exception ignored) {}
                }
            }
        } else if (entity instanceof LivingEntity le) {
            AttributeInstance hp = le.getAttribute(Attribute.GENERIC_MAX_HEALTH);
            if (hp != null) {
                hp.setBaseValue(d.maxHp);
                le.setHealth(d.maxHp);
            }
            AttributeInstance spd = le.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
            if (spd != null) spd.setBaseValue(d.speed);
            AttributeInstance jmp = le.getAttribute(Attribute.HORSE_JUMP_STRENGTH);
            if (jmp != null) jmp.setBaseValue(d.jump);
        }

        if (entity instanceof AbstractHorse ah) {
            ah.setTamed(true);
            ah.setOwner(p);
            ah.setAdult();
            ah.getInventory().setSaddle(new ItemStack(Material.SADDLE));
            if (entity instanceof Horse h) {
                if (d.color != null) h.setColor(d.color);
                if (d.style != null) h.setStyle(d.style);
                if (d.armor != null) {
                    ItemStack arm = new ItemStack(d.armor);
                    if (d.enchantedArmor) {
                        arm.addUnsafeEnchantment(Enchantment.PROTECTION_ENVIRONMENTAL, 4);
                    }
                    h.getInventory().setArmor(arm);
                }
            }
        } else if (entity instanceof Strider st) {
            st.setSaddle(true);
            st.setAdult();
        }

        activeMount.put(p.getUniqueId(), entity);
        p.playSound(loc, Sound.ENTITY_HORSE_SADDLE, 0.9f, 1.1f);
        p.sendMessage(color("&8[&6Mounts&8] &aSummoned " + d.rarity.nameColor + d.displayName
            + "&a! &7(Shift+Right-Click to stow back into &e/mounts&7)"));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBridleUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack it = event.getItem();
        if (it == null || !it.hasItemMeta()) return;
        String mountId = it.getItemMeta().getPersistentDataContainer().get(firMountPdc, PersistentDataType.STRING);
        if (mountId == null) return;
        MountDef def = MountDef.byId(mountId);
        if (def == null) return;

        event.setCancelled(true);
        Player p = event.getPlayer();
        if (plugin.isMiningWorld(p.getWorld())) {
            p.sendMessage(color("&8[&6Mounts&8] &cYou must extract with this Bridle before binding it to your Stable!"));
            return;
        }
        Set<String> owned = unlocked.computeIfAbsent(p.getUniqueId(), k -> new LinkedHashSet<>());
        if (owned.contains(def.id)) {
            p.sendMessage(color("&8[&6Mounts&8] &eYou already own &f" + def.displayName + "&e! Sell this Bridle on &a/flea fir &e(0% tax)!"));
            return;
        }
        owned.add(def.id);
        save();
        if (it.getAmount() > 1) it.setAmount(it.getAmount() - 1);
        else p.getInventory().setItemInMainHand(null);

        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.2f);
        p.sendMessage(color("&8&m-----------------------------------------------------"));
        p.sendMessage(color("&6&lNEW MOUNT UNLOCKED! &r" + def.rarity.nameColor + def.displayName + " &8(" + def.rarity.badge + "&8)"));
        p.sendMessage(color("&7Bound permanently to your Stable — run &e/mounts &7to summon it!"));
        p.sendMessage(color("&8&m-----------------------------------------------------"));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onMountShiftInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player p = event.getPlayer();
        Entity ent = event.getRightClicked();
        String ownerStr = ent.getPersistentDataContainer().get(mountOwnerPdc, PersistentDataType.STRING);
        if (ownerStr == null) return;
        ItemStack main = p.getInventory().getItemInMainHand();
        ItemStack off = p.getInventory().getItemInOffHand();
        if (main.getType() == Material.SHEARS || off.getType() == Material.SHEARS) {
            event.setCancelled(true);
            p.sendMessage(color("&8[&6Mounts&8] &cYou cannot shear a Stable Mount's harness!"));
            return;
        }
        boolean isOwner = ownerStr.equals(p.getUniqueId().toString());
        if (isOwner) {
            if (!p.isSneaking()) {
                // Allow owners to mount/ride their own Stable Mount even inside other players' GriefDefender claims
                event.setCancelled(false);
                return;
            }
            event.setCancelled(true);
            ent.remove();
            activeMount.remove(p.getUniqueId());
            p.playSound(p.getLocation(), Sound.ITEM_ARMOR_EQUIP_LEATHER, 0.8f, 1.1f);
            p.sendMessage(color("&8[&6Mounts&8] &aMount stowed back into your &e/mounts &aStable!"));
            return;
        }
        if (p.isSneaking()) {
            event.setCancelled(true);
            p.sendMessage(color("&8[&6Mounts&8] &cThat mount belongs to another player!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMountInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Entity ent)) return;
        if (!ent.getPersistentDataContainer().has(mountOwnerPdc, PersistentDataType.STRING)) return;
        int topSize = event.getView().getTopInventory().getSize();
        if (event.getRawSlot() < topSize
                || event.isShiftClick()
                || event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMountInventoryDrag(InventoryDragEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Entity ent)) return;
        if (!ent.getPersistentDataContainer().has(mountOwnerPdc, PersistentDataType.STRING)) return;
        int topSize = event.getView().getTopInventory().getSize();
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < topSize) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onStableGuiClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof MountGuiHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player p)) return;
        int slot = event.getRawSlot();
        if (slot == 22) {
            if (activeMount.containsKey(p.getUniqueId())) {
                dismissFor(p.getUniqueId());
                p.sendMessage(color("&8[&6Mounts&8] &aMount stowed!"));
                openStableGui(p);
            }
            return;
        }
        MountDef d = holder.slotToMount.get(slot);
        if (d == null) return;
        Set<String> owned = unlocked.getOrDefault(p.getUniqueId(), Collections.emptySet());
        if (!owned.contains(d.id)) {
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1.0f);
            return;
        }
        p.closeInventory();
        summonMount(p, d);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onStableGuiDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof MountGuiHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onMountDeath(EntityDeathEvent event) {
        Entity ent = event.getEntity();
        String ownerStr = ent.getPersistentDataContainer().get(mountOwnerPdc, PersistentDataType.STRING);
        if (ownerStr == null) return;
        // Never drop saddles/armor from Stable mounts!
        event.getDrops().clear();
        event.setDroppedExp(0);
        try {
            UUID ownerId = UUID.fromString(ownerStr);
            activeMount.remove(ownerId);
            String mountId = ent.getPersistentDataContainer().get(firMountPdc, PersistentDataType.STRING);
            if (mountId != null) {
                deathCooldownUntil.put(ownerId + ":" + mountId, System.currentTimeMillis() + DEATH_COOLDOWN_MS);
                Player p = Bukkit.getPlayer(ownerId);
                if (p != null && p.isOnline()) {
                    MountDef d = MountDef.byId(mountId);
                    p.sendMessage(color("&8[&6Mounts&8] &c" + (d != null ? d.displayName : "Your mount")
                        + " was knocked out! Recovering in &e5m &c(resummon via &e/mounts&c)."));
                }
            }
        } catch (IllegalArgumentException ignored) {}
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        dismissFor(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        if (plugin.isMiningWorld(event.getPlayer().getWorld())) {
            dismissFor(event.getPlayer().getUniqueId());
        }
    }

    private static String formatArmor(MountDef d) {
        String name = switch (d.armor) {
            case IRON_HORSE_ARMOR -> "Iron Horse Armor";
            case GOLDEN_HORSE_ARMOR -> "Gold Horse Armor";
            case DIAMOND_HORSE_ARMOR -> "Diamond Horse Armor";
            case LEATHER_HORSE_ARMOR -> "Leather Horse Armor";
            default -> d.armor.name();
        };
        return d.enchantedArmor ? name + " (Protection IV)" : name;
    }

    private static EntityType resolveEntityType(MountDef d) {
        if (d.customEntityTypeName != null) {
            try {
                return EntityType.valueOf(d.customEntityTypeName);
            } catch (IllegalArgumentException ignored) {
                return EntityType.GHAST;
            }
        }
        return d.entityType;
    }

    private static Material resolveIcon(MountDef d) {
        if (d.customHarnessMaterial != null) {
            Material m = Material.matchMaterial(d.customHarnessMaterial);
            if (m != null) return m;
        }
        return d.icon;
    }

    private static String formatType(MountDef d) {
        if ("HAPPY_GHAST".equals(d.customEntityTypeName)) return "Happy Ghast";
        return formatType(d.entityType);
    }

    private static String formatType(EntityType t) {
        return switch (t) {
            case SKELETON_HORSE -> "Skeleton Horse";
            case ZOMBIE_HORSE -> "Zombie Horse";
            case HORSE -> "Warhorse";
            case MULE -> "Mule";
            case DONKEY -> "Donkey";
            case CAMEL -> "Camel";
            case STRIDER -> "Strider";
            default -> t.name();
        };
    }

    private static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }
}
