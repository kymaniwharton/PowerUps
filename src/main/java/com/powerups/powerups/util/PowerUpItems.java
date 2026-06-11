package com.powerups.powerups.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.List;

public class PowerUpItems {

    public static final String STRENGTH_ROD_KEY = "strength_rod";
    public static final String ROCKET_LAUNCHER_KEY = "rocket_launcher";
    public static final String SPHERE_CREATOR_KEY = "sphere_creator";
    public static final String SPEED_FEATHER_KEY = "speed_feather";
    public static final String FREEZE_ROD_KEY    = "freeze_rod";
    public static final String FIRE_BALM_KEY     = "fire_balm";
    public static final String DISABLE_SHARD_KEY = "disable_shard";

    /**
     * Creates the Strength Rod — a Blaze Rod with a red-to-orange gradient name.
     * Right-click: Strength III for 30 seconds.
     * Hold: Sharpness V passive + Strength IV while held.
     */
    public static ItemStack createStrengthRod(Plugin plugin) {
        ItemStack item = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = item.getItemMeta();

        // Red → Orange gradient name using Adventure
        Component name = Component.text()
                .append(Component.text("S", TextColor.color(255, 30, 0)))
                .append(Component.text("t", TextColor.color(255, 55, 0)))
                .append(Component.text("r", TextColor.color(255, 80, 0)))
                .append(Component.text("e", TextColor.color(255, 105, 0)))
                .append(Component.text("n", TextColor.color(255, 130, 0)))
                .append(Component.text("g", TextColor.color(255, 155, 0)))
                .append(Component.text("t", TextColor.color(255, 175, 0)))
                .append(Component.text("h", TextColor.color(255, 195, 0)))
                .append(Component.text(" ", TextColor.color(255, 210, 0)))
                .append(Component.text("R", TextColor.color(255, 220, 0)))
                .append(Component.text("o", TextColor.color(255, 230, 0)))
                .append(Component.text("d", TextColor.color(255, 240, 0)))
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true)
                .build();

        meta.displayName(name);

        meta.lore(List.of(
                Component.empty(),
                Component.text("▶ RIGHT CLICK", TextColor.color(255, 80, 0))
                        .decoration(TextDecoration.ITALIC, false)
                        .decoration(TextDecoration.BOLD, true),
                Component.text("  Grants ", NamedTextColor.GRAY)
                        .append(Component.text("Strength III", TextColor.color(255, 100, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" for 30 seconds.", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("▶ HOLD", TextColor.color(255, 200, 0))
                        .decoration(TextDecoration.ITALIC, false)
                        .decoration(TextDecoration.BOLD, true),
                Component.text("  Grants ", NamedTextColor.GRAY)
                        .append(Component.text("Strength IV", TextColor.color(255, 200, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" while wielded.", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("  Rod is imbued with ", NamedTextColor.GRAY)
                        .append(Component.text("Sharpness V", TextColor.color(255, 100, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" while held.", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("✦ PowerUps", TextColor.color(180, 60, 0))
                        .decoration(TextDecoration.ITALIC, true)
                        .decoration(TextDecoration.BOLD, false)
        ));

        // Sharpness V — visible only while holding (we add/remove in listener, but bake it in)
        meta.addEnchant(Enchantment.SHARPNESS, 5, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

        // PDC tag so we can identify this item
        NamespacedKey key = new NamespacedKey(plugin, STRENGTH_ROD_KEY);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Creates the Rocket Launcher — a Firework Rocket.
     * Right-click: launch yourself toward your look direction.
     * 1 = 15 blocks, 2 = 20 blocks, 3 = 30 blocks (max).
     */
    public static ItemStack createRocketLauncher(Plugin plugin) {
        ItemStack item = new ItemStack(Material.FIREWORK_ROCKET);
        ItemMeta meta = item.getItemMeta();

        Component name = Component.text()
                .append(Component.text("R", TextColor.color(220, 40, 40)))
                .append(Component.text("o", TextColor.color(220, 80, 40)))
                .append(Component.text("c", TextColor.color(230, 120, 40)))
                .append(Component.text("k", TextColor.color(240, 160, 40)))
                .append(Component.text("e", TextColor.color(245, 200, 40)))
                .append(Component.text("t", TextColor.color(250, 230, 40)))
                .append(Component.text(" ", TextColor.color(255, 255, 60)))
                .append(Component.text("L", TextColor.color(200, 255, 60)))
                .append(Component.text("a", TextColor.color(140, 220, 40)))
                .append(Component.text("u", TextColor.color(80, 200, 40)))
                .append(Component.text("n", TextColor.color(40, 180, 40)))
                .append(Component.text("c", TextColor.color(40, 160, 60)))
                .append(Component.text("h", TextColor.color(40, 140, 80)))
                .append(Component.text("e", TextColor.color(40, 120, 100)))
                .append(Component.text("r", TextColor.color(40, 100, 140)))
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true)
                .build();

        meta.displayName(name);

        meta.lore(List.of(
                Component.empty(),
                Component.text("▶ RIGHT CLICK", TextColor.color(220, 60, 60))
                        .decoration(TextDecoration.ITALIC, false)
                        .decoration(TextDecoration.BOLD, true),
                Component.text("  Launches you ", NamedTextColor.GRAY)
                        .append(Component.text("15 blocks", TextColor.color(255, 200, 40)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" in your crosshair direction.", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("⚡ MULTI-LAUNCHER BOOST", TextColor.color(255, 220, 40))
                        .decoration(TextDecoration.ITALIC, false)
                        .decoration(TextDecoration.BOLD, true),
                Component.text("  2 Launchers → ", NamedTextColor.GRAY)
                        .append(Component.text("20 blocks", TextColor.color(255, 200, 40)).decoration(TextDecoration.BOLD, true))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("  3 Launchers → ", NamedTextColor.GRAY)
                        .append(Component.text("30 blocks", TextColor.color(255, 100, 40)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text("  (MAX)", TextColor.color(255, 60, 60)).decoration(TextDecoration.BOLD, true))
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("✦ PowerUps", TextColor.color(100, 180, 80))
                        .decoration(TextDecoration.ITALIC, true)
                        .decoration(TextDecoration.BOLD, false)
        ));

        NamespacedKey key = new NamespacedKey(plugin, ROCKET_LAUNCHER_KEY);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Creates the Sphere Creator — a Heart of the Sea.
     * Right-click: spawns a 30-block-wide stone dome for 15 seconds.
     */
    public static ItemStack createSphereCreator(Plugin plugin) {
        ItemStack item = new ItemStack(Material.HEART_OF_THE_SEA);
        ItemMeta meta = item.getItemMeta();

        Component name = Component.text()
                .append(Component.text("S", TextColor.color(0, 200, 255)))
                .append(Component.text("p", TextColor.color(0, 180, 240)))
                .append(Component.text("h", TextColor.color(0, 160, 220)))
                .append(Component.text("e", TextColor.color(0, 140, 200)))
                .append(Component.text("r", TextColor.color(20, 120, 200)))
                .append(Component.text("e", TextColor.color(40, 100, 210)))
                .append(Component.text(" ", TextColor.color(60, 80, 220)))
                .append(Component.text("C", TextColor.color(80, 60, 230)))
                .append(Component.text("r", TextColor.color(100, 40, 220)))
                .append(Component.text("e", TextColor.color(130, 30, 210)))
                .append(Component.text("a", TextColor.color(160, 20, 200)))
                .append(Component.text("t", TextColor.color(190, 20, 190)))
                .append(Component.text("o", TextColor.color(210, 20, 170)))
                .append(Component.text("r", TextColor.color(230, 20, 150)))
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true)
                .build();

        meta.displayName(name);

        meta.lore(List.of(
                Component.empty(),
                Component.text("▶ RIGHT CLICK", TextColor.color(0, 200, 255))
                        .decoration(TextDecoration.ITALIC, false)
                        .decoration(TextDecoration.BOLD, true),
                Component.text("  Creates a ", NamedTextColor.GRAY)
                        .append(Component.text("30-block dome", TextColor.color(0, 200, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" at your location.", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("  Arena lasts for ", NamedTextColor.GRAY)
                        .append(Component.text("15 seconds", TextColor.color(255, 200, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" before crumbling.", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("  No escape. Only glory.", TextColor.color(160, 120, 220))
                        .decoration(TextDecoration.ITALIC, true),
                Component.empty(),
                Component.text("✦ PowerUps", TextColor.color(0, 160, 200))
                        .decoration(TextDecoration.ITALIC, true)
                        .decoration(TextDecoration.BOLD, false)
        ));

        NamespacedKey key = new NamespacedKey(plugin, SPHERE_CREATOR_KEY);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);

        item.setItemMeta(meta);
        return item;
    }

    // ── Identification helpers ─────────────────────────────────────────────

    public static boolean isStrengthRod(ItemStack item, Plugin plugin) {
        if (item == null || item.getType() != Material.BLAZE_ROD) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        NamespacedKey key = new NamespacedKey(plugin, STRENGTH_ROD_KEY);
        return meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    public static boolean isRocketLauncher(ItemStack item, Plugin plugin) {
        if (item == null || item.getType() != Material.FIREWORK_ROCKET) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        NamespacedKey key = new NamespacedKey(plugin, ROCKET_LAUNCHER_KEY);
        return meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    public static boolean isSphereCreator(ItemStack item, Plugin plugin) {
        if (item == null || item.getType() != Material.HEART_OF_THE_SEA) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        NamespacedKey key = new NamespacedKey(plugin, SPHERE_CREATOR_KEY);
        return meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }
    // ── Speed Feather ──────────────────────────────────────────────────────

    /**
     * Creates the Speed Feather — a Feather with a sky-blue gradient name.
     * Right-click: Speed II/III/IV for 30 seconds depending on how many you carry.
     */
    public static ItemStack createSpeedFeather(Plugin plugin) {
        ItemStack item = new ItemStack(Material.FEATHER);
        ItemMeta meta = item.getItemMeta();

        Component name = Component.text()
                .append(Component.text("S", TextColor.color(180, 240, 255)))
                .append(Component.text("p", TextColor.color(160, 230, 255)))
                .append(Component.text("e", TextColor.color(130, 215, 255)))
                .append(Component.text("e", TextColor.color(100, 200, 255)))
                .append(Component.text("d", TextColor.color(70, 185, 255)))
                .append(Component.text(" ", TextColor.color(50, 170, 255)))
                .append(Component.text("F", TextColor.color(40, 160, 255)))
                .append(Component.text("e", TextColor.color(60, 170, 255)))
                .append(Component.text("a", TextColor.color(80, 185, 255)))
                .append(Component.text("t", TextColor.color(110, 200, 255)))
                .append(Component.text("h", TextColor.color(145, 215, 255)))
                .append(Component.text("e", TextColor.color(170, 230, 255)))
                .append(Component.text("r", TextColor.color(200, 245, 255)))
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true)
                .build();

        meta.displayName(name);

        meta.lore(List.of(
                Component.empty(),
                Component.text("\u25B6 RIGHT CLICK", TextColor.color(100, 200, 255))
                        .decoration(TextDecoration.ITALIC, false)
                        .decoration(TextDecoration.BOLD, true),
                Component.text("  Grants ", NamedTextColor.GRAY)
                        .append(Component.text("Speed II", TextColor.color(120, 220, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" for 30 seconds.", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("\u26A1 MULTI-FEATHER BOOST", TextColor.color(60, 180, 255))
                        .decoration(TextDecoration.ITALIC, false)
                        .decoration(TextDecoration.BOLD, true),
                Component.text("  2 Feathers \u2192 ", NamedTextColor.GRAY)
                        .append(Component.text("Speed III", TextColor.color(60, 180, 255)).decoration(TextDecoration.BOLD, true))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("  3 Feathers \u2192 ", NamedTextColor.GRAY)
                        .append(Component.text("Speed IV", TextColor.color(200, 255, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text("  (MAX)", TextColor.color(255, 255, 80)).decoration(TextDecoration.BOLD, true))
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("\u2726 PowerUps", TextColor.color(80, 180, 220))
                        .decoration(TextDecoration.ITALIC, true)
                        .decoration(TextDecoration.BOLD, false)
        ));

        NamespacedKey key = new NamespacedKey(plugin, SPEED_FEATHER_KEY);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);

        item.setItemMeta(meta);
        return item;
    }

    public static boolean isSpeedFeather(ItemStack item, Plugin plugin) {
        if (item == null || item.getType() != Material.FEATHER) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        NamespacedKey key = new NamespacedKey(plugin, SPEED_FEATHER_KEY);
        return meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    // ── Freeze Rod ─────────────────────────────────────────────────────────

    public static ItemStack createFreezeRod(Plugin plugin) {
        ItemStack item = new ItemStack(Material.BREEZE_ROD);
        ItemMeta meta = item.getItemMeta();

        Component name = Component.text()
                .append(Component.text("F", TextColor.color(180, 240, 255)))
                .append(Component.text("r", TextColor.color(155, 225, 255)))
                .append(Component.text("e", TextColor.color(130, 210, 255)))
                .append(Component.text("e", TextColor.color(105, 195, 255)))
                .append(Component.text("z", TextColor.color(80, 180, 255)))
                .append(Component.text("e", TextColor.color(55, 165, 255)))
                .append(Component.text(" ", TextColor.color(40, 150, 255)))
                .append(Component.text("R", TextColor.color(55, 165, 255)))
                .append(Component.text("o", TextColor.color(80, 180, 255)))
                .append(Component.text("d", TextColor.color(110, 200, 255)))
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true)
                .build();

        meta.displayName(name);
        meta.lore(List.of(
                Component.empty(),
                Component.text("\u25B6 RIGHT CLICK", TextColor.color(100, 200, 255))
                        .decoration(TextDecoration.ITALIC, false).decoration(TextDecoration.BOLD, true),
                Component.text("  Freezes the nearest player within 8 blocks.", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("  Places an ", NamedTextColor.GRAY)
                        .append(Component.text("Ice helmet", TextColor.color(180, 240, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" on their head for 5 seconds.", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("\u25B6 MELEE HIT", TextColor.color(150, 220, 255))
                        .decoration(TextDecoration.ITALIC, false).decoration(TextDecoration.BOLD, true),
                Component.text("  Freezes + ", NamedTextColor.GRAY)
                        .append(Component.text("Slows", TextColor.color(150, 220, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" the struck player for 5 seconds.", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("  10 second cooldown.", TextColor.color(160, 160, 160)).decoration(TextDecoration.ITALIC, true),
                Component.empty(),
                Component.text("\u2726 PowerUps", TextColor.color(100, 200, 240))
                        .decoration(TextDecoration.ITALIC, true).decoration(TextDecoration.BOLD, false)
        ));

        NamespacedKey key = new NamespacedKey(plugin, FREEZE_ROD_KEY);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isFreezeRod(ItemStack item, Plugin plugin) {
        if (item == null || item.getType() != Material.BREEZE_ROD) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        NamespacedKey key = new NamespacedKey(plugin, FREEZE_ROD_KEY);
        return meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    // ── Fire Balm ──────────────────────────────────────────────────────────

    public static ItemStack createFireBalm(Plugin plugin) {
        ItemStack item = new ItemStack(Material.FIRE_CHARGE);
        ItemMeta meta = item.getItemMeta();

        Component name = Component.text()
                .append(Component.text("F", TextColor.color(255, 60, 0)))
                .append(Component.text("i", TextColor.color(255, 80, 0)))
                .append(Component.text("r", TextColor.color(255, 100, 0)))
                .append(Component.text("e", TextColor.color(255, 120, 0)))
                .append(Component.text(" ", TextColor.color(255, 140, 0)))
                .append(Component.text("B", TextColor.color(255, 160, 0)))
                .append(Component.text("a", TextColor.color(255, 180, 0)))
                .append(Component.text("l", TextColor.color(255, 200, 0)))
                .append(Component.text("l", TextColor.color(255, 220, 0)))
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true)
                .build();

        meta.displayName(name);
        meta.lore(List.of(
                Component.empty(),
                Component.text("\u25B6 RIGHT CLICK", TextColor.color(255, 100, 0))
                        .decoration(TextDecoration.ITALIC, false).decoration(TextDecoration.BOLD, true),
                Component.text("  Launches a ", NamedTextColor.GRAY)
                        .append(Component.text("blazing fireball", TextColor.color(255, 150, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" in your look direction.", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("  Detonates in a ", NamedTextColor.GRAY)
                        .append(Component.text("10-block wide sphere", TextColor.color(255, 80, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" on impact.", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("  Sets all caught players ", NamedTextColor.GRAY)
                        .append(Component.text("ablaze", TextColor.color(255, 120, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" and launches them!", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("  5 second cooldown.", TextColor.color(160, 160, 160)).decoration(TextDecoration.ITALIC, true),
                Component.empty(),
                Component.text("\u2726 PowerUps", TextColor.color(255, 120, 0))
                        .decoration(TextDecoration.ITALIC, true).decoration(TextDecoration.BOLD, false)
        ));

        NamespacedKey key = new NamespacedKey(plugin, FIRE_BALM_KEY);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isFireBalm(ItemStack item, Plugin plugin) {
        if (item == null || item.getType() != Material.FIRE_CHARGE) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        NamespacedKey key = new NamespacedKey(plugin, FIRE_BALM_KEY);
        return meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    // ── Disable Shard ──────────────────────────────────────────────────────

    public static ItemStack createDisableShard(Plugin plugin) {
        ItemStack item = new ItemStack(Material.PRISMARINE_SHARD);
        ItemMeta meta = item.getItemMeta();

        Component name = Component.text()
                .append(Component.text("D", TextColor.color(60, 210, 180)))
                .append(Component.text("i", TextColor.color(70, 205, 175)))
                .append(Component.text("s", TextColor.color(80, 200, 170)))
                .append(Component.text("a", TextColor.color(90, 195, 165)))
                .append(Component.text("b", TextColor.color(100, 190, 160)))
                .append(Component.text("l", TextColor.color(80, 195, 170)))
                .append(Component.text("e", TextColor.color(60, 200, 180)))
                .append(Component.text(" ", TextColor.color(40, 205, 190)))
                .append(Component.text("S", TextColor.color(60, 210, 180)))
                .append(Component.text("h", TextColor.color(80, 215, 185)))
                .append(Component.text("a", TextColor.color(100, 220, 190)))
                .append(Component.text("r", TextColor.color(120, 215, 185)))
                .append(Component.text("d", TextColor.color(140, 210, 180)))
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true)
                .build();

        meta.displayName(name);
        meta.lore(List.of(
                Component.empty(),
                Component.text("\u25B6 MELEE HIT", TextColor.color(80, 200, 170))
                        .decoration(TextDecoration.ITALIC, false).decoration(TextDecoration.BOLD, true),
                Component.text("  Strikes the target with the ", NamedTextColor.GRAY)
                        .append(Component.text("Disable effect", TextColor.color(100, 220, 190)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(".", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("  Target ", NamedTextColor.GRAY)
                        .append(Component.text("cannot deal damage", TextColor.color(255, 100, 100)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" to anyone for ", NamedTextColor.GRAY))
                        .append(Component.text("10 seconds", TextColor.color(100, 220, 190)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(".", NamedTextColor.GRAY))
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("  8 second cooldown.", TextColor.color(160, 160, 160)).decoration(TextDecoration.ITALIC, true),
                Component.empty(),
                Component.text("\u2726 PowerUps", TextColor.color(80, 200, 170))
                        .decoration(TextDecoration.ITALIC, true).decoration(TextDecoration.BOLD, false)
        ));

        NamespacedKey key = new NamespacedKey(plugin, DISABLE_SHARD_KEY);
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isDisableShard(ItemStack item, Plugin plugin) {
        if (item == null || item.getType() != Material.PRISMARINE_SHARD) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        NamespacedKey key = new NamespacedKey(plugin, DISABLE_SHARD_KEY);
        return meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

}
