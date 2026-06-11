package com.powerups.powerups.listeners;

import com.powerups.powerups.PowerUps;
import com.powerups.powerups.util.PowerUpItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.*;

public class FireBalmListener implements Listener {

    private final PowerUps plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    // Track our fireball entity UUIDs so we can identify them on explode
    private final Map<UUID, UUID> ballToShooter = new HashMap<>(); // fireball UUID → shooter UUID

    private static final long COOLDOWN_MS    = 5_000L;
    private static final double SPHERE_RADIUS = 5.0; // 10-block wide = radius 5
    private static final double SPHERE_DEPTH  = 3.0; // 5-block deep below center

    public FireBalmListener(PowerUps plugin) {
        this.plugin = plugin;
    }

    // ── Right-click: launch a large fireball ──────────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onRightClick(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off  = player.getInventory().getItemInOffHand();
        boolean mainIs = PowerUpItems.isFireBalm(main, plugin);
        boolean offIs  = PowerUpItems.isFireBalm(off,  plugin);

        if (!mainIs && !offIs) return;
        if (event.getHand() == EquipmentSlot.HAND     && !mainIs) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND &&  mainIs) return;

        event.setCancelled(true);

        UUID uid = player.getUniqueId();
        long now = System.currentTimeMillis();
        if (cooldowns.containsKey(uid)) {
            long diff = now - cooldowns.get(uid);
            if (diff < COOLDOWN_MS) {
                long remaining = (COOLDOWN_MS - diff + 999) / 1000;
                player.sendMessage(
                        Component.text("\uD83D\uDD25 ", TextColor.color(255, 120, 0))
                                .append(Component.text("Fire Ball", TextColor.color(255, 80, 0)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(" recharging! " + remaining + "s left.", TextColor.color(200, 200, 200)))
                );
                player.playSound(player.getLocation(), Sound.BLOCK_FIRE_AMBIENT, 0.5f, 0.5f);
                return;
            }
        }
        cooldowns.put(uid, now);

        // Spawn using world.spawn() so we get a real LargeFireball with proper physics
        Location spawnLoc = player.getEyeLocation()
                .add(player.getLocation().getDirection().normalize().multiply(2.0));
        Vector dir = player.getLocation().getDirection().normalize().multiply(2.0);

        LargeFireball ball = player.getWorld().spawn(spawnLoc, LargeFireball.class, fb -> {
            fb.setShooter(player);
            fb.setDirection(dir);
            fb.setVelocity(dir);
            fb.setIsIncendiary(false); // no fire spread
            fb.setYield(0f);           // no block damage — we handle our own explosion
        });

        ballToShooter.put(ball.getUniqueId(), uid);

        // Trail particles while in flight
        new BukkitRunnable() {
            int ticks = 0;
            @Override
            public void run() {
                if (!ball.isValid() || ticks++ > 200) { cancel(); return; }
                ball.getWorld().spawnParticle(Particle.FLAME,
                        ball.getLocation(), 10, 0.2, 0.2, 0.2, 0.02);
                ball.getWorld().spawnParticle(Particle.SMOKE,
                        ball.getLocation(), 5, 0.1, 0.1, 0.1, 0.01);
            }
        }.runTaskTimer(plugin, 0L, 1L);

        // Safety: auto-explode after 10 seconds if it hits nothing
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!ball.isValid()) { cancel(); return; }
                UUID shooterUUID = ballToShooter.remove(ball.getUniqueId());
                if (shooterUUID == null) { cancel(); return; }
                Player shooter = plugin.getServer().getPlayer(shooterUUID);
                doSphereExplosion(ball.getLocation(), shooter);
                ball.remove();
                cancel();
            }
        }.runTaskLater(plugin, 200L);

        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.2f, 0.6f);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_FIRECHARGE_USE, 1.0f, 0.9f);

        player.sendMessage(Component.empty());
        player.sendMessage(
                Component.text("\uD83D\uDD25 ", TextColor.color(255, 120, 0))
                        .append(Component.text("FIRE BALL", TextColor.color(255, 60, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" \u2014 Hellfire inbound!", TextColor.color(255, 200, 80)))
        );
        player.sendMessage(
                Component.text("   \u27A4 ", TextColor.color(255, 100, 0))
                        .append(Component.text("A blazing sphere", TextColor.color(255, 160, 40)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" will detonate on impact!", TextColor.color(200, 200, 200)))
        );
        player.sendMessage(Component.empty());
    }

    // ── Intercept the vanilla explosion and replace with our sphere ────────
    // LargeFireball always fires EntityExplodeEvent when it explodes, even with yield=0
    // We cancel it and do our custom sphere instead.

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onExplode(EntityExplodeEvent event) {
        if (!(event.getEntity() instanceof LargeFireball ball)) return;
        UUID shooterUUID = ballToShooter.remove(ball.getUniqueId());
        if (shooterUUID == null) return; // not our fireball

        event.setCancelled(true); // no block damage
        event.blockList().clear();

        Player shooter = plugin.getServer().getPlayer(shooterUUID);
        doSphereExplosion(event.getLocation(), shooter);
    }

    // ── Sphere explosion logic ────────────────────────────────────────────

    private void doSphereExplosion(Location center, Player shooter) {
        double rSq    = SPHERE_RADIUS * SPHERE_RADIUS;
        double depSq  = SPHERE_DEPTH  * SPHERE_DEPTH;

        // Visual burst
        center.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, center, 3, 0.5, 0.5, 0.5, 0);
        center.getWorld().spawnParticle(Particle.FLAME, center, 250,
                SPHERE_RADIUS * 0.4, SPHERE_RADIUS * 0.3, SPHERE_RADIUS * 0.4, 0.18);
        center.getWorld().spawnParticle(Particle.LAVA, center, 80,
                SPHERE_RADIUS * 0.4, SPHERE_RADIUS * 0.3, SPHERE_RADIUS * 0.4, 0.1);
        center.getWorld().spawnParticle(Particle.SMOKE, center, 120,
                SPHERE_RADIUS * 0.5, SPHERE_RADIUS * 0.4, SPHERE_RADIUS * 0.5, 0.08);
        center.getWorld().playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 0.6f);
        center.getWorld().playSound(center, Sound.ENTITY_BLAZE_DEATH, 1.0f, 0.5f);

        // Hit all LivingEntities in an ellipsoid: radius 5 horizontally, 5 up / 3 down
        for (Entity entity : center.getWorld().getNearbyEntities(
                center, SPHERE_RADIUS, SPHERE_RADIUS, SPHERE_RADIUS)) {

            // Skip dropped items, experience orbs, arrows etc. — only living entities
            if (!(entity instanceof LivingEntity le)) continue;
            // Skip the shooter
            if (shooter != null && entity.equals(shooter)) continue;

            double dx = entity.getLocation().getX() - center.getX();
            double dy = entity.getLocation().getY() - center.getY();
            double dz = entity.getLocation().getZ() - center.getZ();

            // Ellipsoid check — deeper radius varies by whether entity is above or below center
            double vertR   = dy < 0 ? SPHERE_DEPTH : SPHERE_RADIUS;
            double vertRSq = vertR * vertR;
            double ellipsoid = (dx * dx) / rSq + (dy * dy) / vertRSq + (dz * dz) / rSq;
            if (ellipsoid > 1.0) continue;

            // Scale damage by distance: 8 hearts at center, 2 at edge
            double dist   = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double damage = Math.max(4.0, 16.0 - (dist / SPHERE_RADIUS) * 12.0);
            le.damage(damage, shooter);
            le.setFireTicks(100); // 5 seconds on fire

            // Knockback away from epicenter
            Vector kb = new Vector(dx, dy, dz);
            if (kb.lengthSquared() < 0.0001) kb = new Vector(0, 1, 0);
            kb = kb.normalize().multiply(1.8);
            kb.setY(Math.max(kb.getY(), 0.5));
            entity.setVelocity(kb);

            // Player-specific victim message
            if (entity instanceof Player victimPlayer && !victimPlayer.equals(shooter)) {
                victimPlayer.sendMessage(Component.empty());
                victimPlayer.sendMessage(
                        Component.text("\uD83D\uDD25 ", TextColor.color(255, 60, 0))
                                .append(Component.text("FIRE BALL DETONATED", TextColor.color(255, 100, 0)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(" \u2014 You were caught in the blast!", TextColor.color(255, 200, 100)))
                );
                victimPlayer.sendMessage(
                        Component.text("   \u27A4 ", TextColor.color(255, 80, 0))
                                .append(Component.text("Set ablaze", TextColor.color(255, 150, 0)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(" and hurled by the explosion!", TextColor.color(200, 200, 200)))
                );
                victimPlayer.sendMessage(Component.empty());
            }
        }

        // Scatter surface particles in sphere shape for visual fidelity
        Random rng = new Random();
        for (int i = 0; i < 120; i++) {
            double theta = rng.nextDouble() * 2 * Math.PI;
            double phi   = rng.nextDouble() * Math.PI;
            double r     = SPHERE_RADIUS * Math.cbrt(rng.nextDouble());
            center.getWorld().spawnParticle(Particle.FLAME,
                    center.clone().add(
                            r * Math.sin(phi) * Math.cos(theta),
                            r * Math.cos(phi),
                            r * Math.sin(phi) * Math.sin(theta)
                    ), 1, 0, 0, 0, 0);
        }

        // Shooter confirmation
        if (shooter != null && shooter.isOnline()) {
            shooter.sendMessage(Component.empty());
            shooter.sendMessage(
                    Component.text("\uD83D\uDD25 ", TextColor.color(255, 120, 0))
                            .append(Component.text("FIRE BALL", TextColor.color(255, 60, 0)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" \u2014 Sphere detonated!", TextColor.color(255, 200, 80)))
            );
            shooter.sendMessage(
                    Component.text("   \u27A4 ", TextColor.color(255, 100, 0))
                            .append(Component.text("10-block wide", TextColor.color(255, 180, 40)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" sphere of fire engulfed the area!", TextColor.color(200, 200, 200)))
            );
            shooter.sendMessage(Component.empty());
        }
    }
}
