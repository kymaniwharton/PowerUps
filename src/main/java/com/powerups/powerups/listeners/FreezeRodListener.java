package com.powerups.powerups.listeners;

import com.powerups.powerups.PowerUps;
import com.powerups.powerups.util.PowerUpItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FreezeRodListener implements Listener {

    private final PowerUps plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, ItemStack> savedHelmets = new HashMap<>();
    // Repeating tasks that zero out frozen entity velocity
    private final Map<UUID, BukkitRunnable> freezeTasks = new HashMap<>();

    private static final long COOLDOWN_MS       = 10_000L;
    private static final int  FREEZE_DURATION   = 100;  // 5 seconds in ticks
    private static final int  MAX_PLAYER_FREEZE = 140;  // full powder-snow vignette

    public FreezeRodListener(PowerUps plugin) {
        this.plugin = plugin;
    }

    private boolean isHoldingRod(Player player) {
        return PowerUpItems.isFreezeRod(player.getInventory().getItemInMainHand(), plugin)
                || PowerUpItems.isFreezeRod(player.getInventory().getItemInOffHand(), plugin);
    }

    // ── Right-click: freeze nearest living entity within 8 blocks ─────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onRightClick(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off  = player.getInventory().getItemInOffHand();
        boolean mainIs = PowerUpItems.isFreezeRod(main, plugin);
        boolean offIs  = PowerUpItems.isFreezeRod(off, plugin);

        if (!mainIs && !offIs) return;
        if (event.getHand() == EquipmentSlot.HAND    && !mainIs) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND && mainIs)  return;

        event.setCancelled(true);

        UUID uid = player.getUniqueId();
        if (isOnCooldown(uid, player)) return;
        applyCooldown(uid);

        LivingEntity target = getNearestLivingEntity(player, 8.0);
        if (target == null) {
            player.sendMessage(
                    Component.text("\u2744 ", TextColor.color(150, 220, 255))
                            .append(Component.text("Freeze Rod", TextColor.color(100, 200, 255)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" \u2014 No target in range!", TextColor.color(180, 180, 180)))
            );
            cooldowns.remove(uid);
            return;
        }

        applyFreeze(target);

        player.sendMessage(Component.empty());
        player.sendMessage(
                Component.text("\u2744 ", TextColor.color(150, 220, 255))
                        .append(Component.text("FREEZE ROD", TextColor.color(100, 200, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" \u2014 Ice Blast!", TextColor.color(200, 240, 255)))
        );
        player.sendMessage(
                Component.text("   \u27A4 ", TextColor.color(120, 210, 255))
                        .append(Component.text(getEntityName(target), TextColor.color(255, 255, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" has been encased in frost for ", TextColor.color(200, 200, 200)))
                        .append(Component.text("5 seconds!", TextColor.color(150, 220, 255)).decoration(TextDecoration.BOLD, true))
        );
        player.sendMessage(Component.empty());
    }

    // ── Melee hit: freeze whatever was struck ─────────────────────────────

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        if (!isHoldingRod(attacker)) return;

        UUID uid = attacker.getUniqueId();
        if (isOnCooldown(uid, attacker)) return;
        applyCooldown(uid);

        applyFreeze(target);

        attacker.sendMessage(Component.empty());
        attacker.sendMessage(
                Component.text("\u2744 ", TextColor.color(150, 220, 255))
                        .append(Component.text("FREEZE ROD", TextColor.color(100, 200, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" \u2014 Glacial Strike!", TextColor.color(200, 240, 255)))
        );
        attacker.sendMessage(
                Component.text("   \u27A4 ", TextColor.color(120, 210, 255))
                        .append(Component.text(getEntityName(target), TextColor.color(255, 255, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" is frozen solid for ", TextColor.color(200, 200, 200)))
                        .append(Component.text("5 seconds!", TextColor.color(150, 220, 255)).decoration(TextDecoration.BOLD, true))
        );
        attacker.sendMessage(Component.empty());
    }

    // ── Core freeze — works on any LivingEntity ────────────────────────────

    private void applyFreeze(LivingEntity target) {
        UUID id = target.getUniqueId();

        // Cancel any existing freeze on this entity first
        BukkitRunnable existing = freezeTasks.remove(id);
        if (existing != null) try { existing.cancel(); } catch (IllegalStateException ignored) {}

        // Slowness VI = completely immobile on flat ground
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,
                FREEZE_DURATION, 5, false, true, true));

        if (target instanceof Player p) {
            // Full powder-snow vignette for players
            p.setFreezeTicks(MAX_PLAYER_FREEZE);

            // Save & replace helmet
            ItemStack cur = p.getInventory().getHelmet();
            savedHelmets.put(id, (cur != null && cur.getType() != Material.AIR) ? cur.clone() : null);
            p.getInventory().setHelmet(new ItemStack(Material.ICE));

            p.sendMessage(Component.empty());
            p.sendMessage(
                    Component.text("\u2744 ", TextColor.color(150, 220, 255))
                            .append(Component.text("FROZEN!", TextColor.color(100, 200, 255)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" The Freeze Rod encases you in ice for 5 seconds!", TextColor.color(200, 240, 255)))
            );
            p.sendMessage(Component.empty());
        } else {
            // Mobs: place ICE on their head using EntityEquipment
            EntityEquipment eq = target.getEquipment();
            if (eq != null) {
                // Save current helmet (mob's natural drop is handled by drop chance, not by restoring)
                eq.setHelmet(new ItemStack(Material.ICE), false); // false = no drop override
            }
        }

        // Zero velocity immediately and every tick for the duration — entity can't move
        target.setVelocity(new Vector(0, 0, 0));

        BukkitRunnable freezeTask = new BukkitRunnable() {
            int ticks = 0;
            @Override
            public void run() {
                if (!target.isValid()) { cancel(); return; }
                ticks++;
                if (ticks >= FREEZE_DURATION) {
                    // Thaw
                    thaw(target, id);
                    cancel();
                    return;
                }
                // Keep zeroing velocity — gravity still pulls down but we suppress XZ movement
                Vector v = target.getVelocity();
                target.setVelocity(new Vector(0, v.getY(), 0));

                // Refresh freeze vignette for players so it doesn't decay mid-freeze
                if (target instanceof Player p) p.setFreezeTicks(MAX_PLAYER_FREEZE);
            }
        };
        freezeTask.runTaskTimer(plugin, 1L, 1L);
        freezeTasks.put(id, freezeTask);

        // Particles + sound
        target.getWorld().spawnParticle(Particle.SNOWFLAKE,
                target.getLocation().add(0, 1, 0), 50, 0.5, 0.7, 0.5, 0.05);
        target.getWorld().spawnParticle(Particle.ITEM_SNOWBALL,
                target.getLocation().add(0, 1, 0), 25, 0.4, 0.5, 0.4, 0.12);
        target.getWorld().playSound(target.getLocation(), Sound.BLOCK_POWDER_SNOW_PLACE, 1.2f, 0.7f);
        target.getWorld().playSound(target.getLocation(), Sound.BLOCK_GLASS_BREAK, 0.8f, 1.6f);
    }

    private void thaw(LivingEntity target, UUID id) {
        freezeTasks.remove(id);
        if (!target.isValid()) return;

        target.removePotionEffect(PotionEffectType.SLOWNESS);

        if (target instanceof Player p) {
            p.setFreezeTicks(0);
            ItemStack saved = savedHelmets.remove(id);
            ItemStack cur = p.getInventory().getHelmet();
            if (cur != null && cur.getType() == Material.ICE) {
                p.getInventory().setHelmet(saved);
            }
            p.sendMessage(
                    Component.text("\u2614 ", TextColor.color(150, 220, 255))
                            .append(Component.text("The ice has melted. You are free!", TextColor.color(200, 200, 200)))
            );
        } else {
            // Remove ice helmet from mob — just clear it
            EntityEquipment eq = target.getEquipment();
            if (eq != null) {
                ItemStack cur = eq.getHelmet();
                if (cur != null && cur.getType() == Material.ICE) {
                    eq.setHelmet(null);
                }
            }
        }

        target.getWorld().spawnParticle(Particle.CLOUD,
                target.getLocation().add(0, 1, 0), 25, 0.4, 0.5, 0.4, 0.04);
        target.getWorld().playSound(target.getLocation(), Sound.BLOCK_POWDER_SNOW_BREAK, 1.0f, 1.2f);
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private boolean isOnCooldown(UUID uid, Player player) {
        long now = System.currentTimeMillis();
        if (cooldowns.containsKey(uid)) {
            long diff = now - cooldowns.get(uid);
            if (diff < COOLDOWN_MS) {
                long remaining = (COOLDOWN_MS - diff + 999) / 1000;
                player.sendMessage(
                        Component.text("\u2744 ", TextColor.color(150, 220, 255))
                                .append(Component.text("Freeze Rod", TextColor.color(100, 200, 255)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(" cooling down! " + remaining + "s left.", TextColor.color(200, 200, 200)))
                );
                return true;
            }
        }
        return false;
    }

    private void applyCooldown(UUID uid) {
        cooldowns.put(uid, System.currentTimeMillis());
    }

    private LivingEntity getNearestLivingEntity(Player from, double maxRange) {
        LivingEntity nearest = null;
        double nearestSq = maxRange * maxRange;
        for (Entity e : from.getWorld().getNearbyEntities(
                from.getLocation(), maxRange, maxRange, maxRange)) {
            if (e.equals(from)) continue;
            if (!(e instanceof LivingEntity le)) continue;
            double d = e.getLocation().distanceSquared(from.getLocation());
            if (d < nearestSq) { nearestSq = d; nearest = le; }
        }
        return nearest;
    }

    private String getEntityName(LivingEntity e) {
        if (e instanceof Player p) return p.getName();
        String raw = e.getType().name().replace('_', ' ').toLowerCase();
        StringBuilder sb = new StringBuilder();
        for (String w : raw.split(" ")) {
            if (!w.isEmpty()) sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}
