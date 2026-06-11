package com.powerups.powerups.listeners;

import com.powerups.powerups.PowerUps;
import com.powerups.powerups.util.PowerUpItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class DisableShardListener implements Listener {

    private final PowerUps plugin;
    private final Map<UUID, Long> attackerCooldowns = new HashMap<>();
    // Any UUID in this set — player OR mob — cannot deal damage
    private final Set<UUID> disabledEntities = new HashSet<>();

    private static final long ATTACKER_COOLDOWN_MS = 8_000L;
    private static final int  DISABLE_TICKS        = 200; // 10 seconds

    public DisableShardListener(PowerUps plugin) {
        this.plugin = plugin;
    }

    private boolean isHoldingShard(Player player) {
        return PowerUpItems.isDisableShard(player.getInventory().getItemInMainHand(), plugin)
                || PowerUpItems.isDisableShard(player.getInventory().getItemInOffHand(), plugin);
    }

    // ── Melee hit: disable the target's ability to deal damage ────────────

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        if (!isHoldingShard(attacker)) return;

        UUID uid = attacker.getUniqueId();
        long now = System.currentTimeMillis();
        if (attackerCooldowns.containsKey(uid)) {
            long diff = now - attackerCooldowns.get(uid);
            if (diff < ATTACKER_COOLDOWN_MS) {
                long remaining = (ATTACKER_COOLDOWN_MS - diff + 999) / 1000;
                attacker.sendMessage(
                        Component.text("\uD83D\uDD37 ", TextColor.color(100, 210, 180))
                                .append(Component.text("Disable Shard", TextColor.color(80, 190, 160)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(" recharging! " + remaining + "s left.", TextColor.color(200, 200, 200)))
                );
                return;
            }
        }
        attackerCooldowns.put(uid, now);

        UUID targetId = target.getUniqueId();
        if (disabledEntities.contains(targetId)) {
            attacker.sendMessage(
                    Component.text("\uD83D\uDD37 ", TextColor.color(100, 210, 180))
                            .append(Component.text(getEntityName(target), TextColor.color(255, 255, 255)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" is already disabled!", TextColor.color(200, 200, 200)))
            );
            return;
        }

        disabledEntities.add(targetId);

        // Particles + sound
        target.getWorld().spawnParticle(Particle.ENCHANTED_HIT,
                target.getLocation().add(0, 1, 0), 40, 0.4, 0.6, 0.4, 0.15);
        target.getWorld().spawnParticle(Particle.WITCH,
                target.getLocation().add(0, 1, 0), 25, 0.3, 0.5, 0.3, 0.1);
        target.getWorld().playSound(target.getLocation(), Sound.BLOCK_CONDUIT_DEACTIVATE, 1.0f, 1.4f);
        target.getWorld().playSound(target.getLocation(), Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.7f, 1.5f);

        String targetName = getEntityName(target);
        attacker.sendMessage(Component.empty());
        attacker.sendMessage(
                Component.text("\uD83D\uDD37 ", TextColor.color(100, 210, 180))
                        .append(Component.text("DISABLE SHARD", TextColor.color(80, 190, 160)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" \u2014 Target Nullified!", TextColor.color(180, 240, 220)))
        );
        attacker.sendMessage(
                Component.text("   \u27A4 ", TextColor.color(80, 200, 170))
                        .append(Component.text(targetName, TextColor.color(255, 255, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" cannot deal damage for ", TextColor.color(200, 200, 200)))
                        .append(Component.text("10 seconds!", TextColor.color(100, 220, 190)).decoration(TextDecoration.BOLD, true))
        );
        attacker.sendMessage(Component.empty());

        if (target instanceof Player playerTarget) {
            playerTarget.sendMessage(Component.empty());
            playerTarget.sendMessage(
                    Component.text("\uD83D\uDD37 ", TextColor.color(100, 210, 180))
                            .append(Component.text("DISABLED!", TextColor.color(80, 190, 160)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" The Disable Shard has nullified your attacks!", TextColor.color(180, 240, 220)))
            );
            playerTarget.sendMessage(
                    Component.text("   \u27A4 ", TextColor.color(80, 200, 170))
                            .append(Component.text("You cannot deal damage", TextColor.color(255, 100, 100)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" for 10 seconds. Survive!", TextColor.color(200, 200, 200)))
            );
            playerTarget.sendMessage(Component.empty());
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                disabledEntities.remove(targetId);
                if (!target.isValid()) return;

                target.getWorld().spawnParticle(Particle.HAPPY_VILLAGER,
                        target.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.1);
                target.getWorld().playSound(target.getLocation(), Sound.BLOCK_CONDUIT_ACTIVATE, 1.0f, 1.2f);

                if (target instanceof Player p) {
                    p.sendMessage(
                            Component.text("\u2714 ", TextColor.color(100, 255, 150))
                                    .append(Component.text("Disable Shard", TextColor.color(80, 190, 160)).decoration(TextDecoration.BOLD, true))
                                    .append(Component.text(" worn off. Attacks restored!", TextColor.color(200, 200, 200)))
                    );
                }
            }
        }.runTaskLater(plugin, DISABLE_TICKS);
    }

    // ── Block ALL damage from disabled entities (players AND mobs) ────────
    // This runs at LOWEST priority so it fires first and cancels before anything else processes it.

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDisabledEntityAttack(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();

        // Direct melee attack or projectile shot by a disabled entity
        UUID attackerId = null;
        if (damager instanceof LivingEntity le) {
            attackerId = le.getUniqueId();
        } else if (damager instanceof Projectile proj && proj.getShooter() instanceof LivingEntity le) {
            attackerId = le.getUniqueId();
        }

        if (attackerId == null || !disabledEntities.contains(attackerId)) return;

        event.setCancelled(true);

        // Only send message to player attackers (mobs can't read chat)
        if (damager instanceof Player p) {
            p.sendMessage(
                    Component.text("\u274C ", TextColor.color(255, 80, 80))
                            .append(Component.text("You are disabled!", TextColor.color(255, 100, 100)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" The Shard prevents you from dealing damage.", TextColor.color(200, 200, 200)))
            );
        }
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
