package com.powerups.powerups.listeners;

import com.powerups.powerups.PowerUps;
import com.powerups.powerups.util.PowerUpItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class SphereCreatorListener implements Listener {

    private final PowerUps plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    // Track per-player dome blocks so we can remove them after 15 seconds
    private final Map<UUID, List<Location>> domeBlocks = new HashMap<>();
    private final Set<UUID> activeDomes = new HashSet<>();

    private static final long COOLDOWN_MS = 20_000L; // 20-second cooldown
    private static final int DOME_RADIUS = 15;       // 15-block radius = 30-block wide dome
    private static final int DOME_DURATION_TICKS = 300; // 15 seconds

    public SphereCreatorListener(PowerUps plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off  = player.getInventory().getItemInOffHand();
        boolean mainIs = PowerUpItems.isSphereCreator(main, plugin);
        boolean offIs  = PowerUpItems.isSphereCreator(off,  plugin);

        if (!mainIs && !offIs) return;
        if (event.getHand() == EquipmentSlot.HAND && !mainIs) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND && mainIs) return;

        event.setCancelled(true);

        // Prevent overlapping domes from same player
        if (activeDomes.contains(player.getUniqueId())) {
            player.sendMessage(
                    Component.text("🌐 ", TextColor.color(0, 200, 255))
                            .append(Component.text("Sphere Creator", TextColor.color(160, 60, 220)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" — A dome is already active!", TextColor.color(200, 200, 200)))
            );
            player.playSound(player.getLocation(), Sound.BLOCK_CONDUIT_DEACTIVATE, 0.8f, 0.8f);
            return;
        }

        // Cooldown check
        long now = System.currentTimeMillis();
        if (cooldowns.containsKey(player.getUniqueId())) {
            long diff = now - cooldowns.get(player.getUniqueId());
            if (diff < COOLDOWN_MS) {
                long remaining = (COOLDOWN_MS - diff) / 1000 + 1;
                player.sendMessage(
                        Component.text("🌐 ", TextColor.color(0, 200, 255))
                                .append(Component.text("Sphere Creator", TextColor.color(160, 60, 220)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(" cooldown: ", TextColor.color(200, 200, 200)))
                                .append(Component.text(remaining + "s remaining.", TextColor.color(255, 100, 100)).decoration(TextDecoration.BOLD, true))
                );
                player.playSound(player.getLocation(), Sound.BLOCK_CONDUIT_DEACTIVATE, 0.5f, 1.2f);
                return;
            }
        }
        cooldowns.put(player.getUniqueId(), now);

        Location center = player.getLocation().getBlock().getLocation().add(0.5, 0, 0.5);
        World world = center.getWorld();

        // ── Announce to nearby players ─────────────────────────────────────
        broadcastNearby(world, center, 60,
                Component.empty());
        broadcastNearby(world, center, 60,
                Component.text("🌐 ", TextColor.color(0, 200, 255))
                        .append(Component.text(player.getName(), TextColor.color(255, 240, 80)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" has summoned the ", TextColor.color(200, 200, 200)))
                        .append(Component.text("Sphere of Battle", TextColor.color(0, 200, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text("!", TextColor.color(200, 200, 200)))
        );
        broadcastNearby(world, center, 60,
                Component.text("   ➤ ", TextColor.color(0, 180, 255))
                        .append(Component.text("A 30-block dome", TextColor.color(100, 220, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" has enclosed the arena! Fight!", TextColor.color(200, 200, 200)))
        );
        broadcastNearby(world, center, 60,
                Component.text("   ➤ ", TextColor.color(255, 80, 80))
                        .append(Component.text("The dome crumbles in ", TextColor.color(200, 200, 200)))
                        .append(Component.text("15 seconds", TextColor.color(255, 100, 100)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(". No escape.", TextColor.color(200, 200, 200)))
        );
        broadcastNearby(world, center, 60,
                Component.empty());

        // ── Build the dome ─────────────────────────────────────────────────
        List<Location> placed = buildDome(world, center, DOME_RADIUS);
        domeBlocks.put(player.getUniqueId(), placed);
        activeDomes.add(player.getUniqueId());

        // Sound + particles at center
        world.playSound(center, Sound.BLOCK_CONDUIT_ACTIVATE, 1.5f, 0.6f);
        world.playSound(center, Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.6f, 0.5f);
        world.spawnParticle(Particle.TOTEM_OF_UNDYING, center.clone().add(0, 1, 0), 80, 1, 1, 1, 0.3);
        world.spawnParticle(Particle.BUBBLE_COLUMN_UP, center, 50, 2, 0, 2, 0.1);

        // ── Schedule countdown messages ────────────────────────────────────
        scheduleCountdown(player, world, center, 10);
        scheduleCountdown(player, world, center, 5);
        scheduleCountdown(player, world, center, 3);
        scheduleCountdown(player, world, center, 1);

        // ── Schedule dome removal ──────────────────────────────────────────
        new BukkitRunnable() {
            @Override
            public void run() {
                removeDome(player, world, center);
            }
        }.runTaskLater(plugin, DOME_DURATION_TICKS);
    }

    private void scheduleCountdown(Player player, World world, Location center, int secondsLeft) {
        long delay = DOME_DURATION_TICKS - (secondsLeft * 20L);
        if (delay < 0) return;
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!activeDomes.contains(player.getUniqueId())) return;
                TextColor color = secondsLeft <= 3 ? TextColor.color(255, 60, 60) : TextColor.color(255, 200, 40);
                broadcastNearby(world, center, 60,
                        Component.text("⏱ ", color)
                                .append(Component.text("Dome collapses in ", TextColor.color(200, 200, 200)))
                                .append(Component.text(secondsLeft + " second" + (secondsLeft > 1 ? "s" : "") + "!", color).decoration(TextDecoration.BOLD, true))
                );
                world.playSound(center, Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, secondsLeft <= 3 ? 0.5f : 1.0f);
            }
        }.runTaskLater(plugin, delay);
    }

    private void removeDome(Player player, World world, Location center) {
        List<Location> placed = domeBlocks.remove(player.getUniqueId());
        activeDomes.remove(player.getUniqueId());

        if (placed == null) return;

        for (Location loc : placed) {
            Block b = loc.getBlock();
            if (b.getType() == Material.STONE_BRICKS || b.getType() == Material.GLASS) {
                b.setType(Material.AIR, false);
            }
        }

        // Crumble sounds + particles
        world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 0.7f);
        world.playSound(center, Sound.BLOCK_STONE_BREAK, 1.0f, 0.5f);
        world.spawnParticle(Particle.BLOCK, center.clone().add(0, DOME_RADIUS, 0),
                200, DOME_RADIUS, DOME_RADIUS, DOME_RADIUS, 0.2,
                Material.STONE_BRICKS.createBlockData());
        world.spawnParticle(Particle.SMOKE, center, 100, 3, 3, 3, 0.05);

        broadcastNearby(world, center, 60,
                Component.text("💥 ", TextColor.color(180, 60, 0))
                        .append(Component.text("The Sphere of Battle", TextColor.color(0, 200, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" has crumbled! The arena is open.", TextColor.color(200, 200, 200)))
        );
    }

    /**
     * Builds a fully-enclosed dome regardless of terrain.
     *
     * Strategy:
     *   1. Upper hemisphere shell (y >= 0) — always placed, even into solid blocks.
     *      This covers the curved walls and roof.
     *   2. Vertical wall fill — for each (x,z) column that intersects the sphere shell,
     *      fill downward from the shell's lowest shell-block all the way to the first
     *      solid ground block. This closes any gaps caused by the ground being lower
     *      than the sphere's equator at that column.
     *   3. Floor disc — a solid stone-brick disc at cy fills the interior bottom.
     *
     * Only places STONE_BRICKS and GLASS; tracks everything for removal.
     * Skips BEDROCK to avoid griefing the void floor.
     */
    private List<Location> buildDome(World world, Location center, int radius) {
        List<Location> placed = new ArrayList<>();
        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();

        double rSq      = radius * radius;
        double innerRSq = (radius - 1.5) * (radius - 1.5);

        // ── Pass 1: upper hemisphere shell (y >= 0) ────────────────────────
        // Place unconditionally (into air AND solid) so terrain can't leave gaps.
        for (int x = -radius; x <= radius; x++) {
            for (int y = 0; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    double dSq = (double)(x*x) + (double)(y*y) + (double)(z*z);
                    if (dSq > rSq || dSq < innerRSq) continue;

                    Block b = world.getBlockAt(cx + x, cy + y, cz + z);
                    if (b.getType() == Material.BEDROCK || b.getType() == Material.BARRIER) continue;

                    Material mat = (y >= radius - 2) ? Material.GLASS : Material.STONE_BRICKS;
                    b.setType(mat, false);
                    placed.add(b.getLocation());
                }
            }
        }

        // ── Pass 2: fill vertical gaps below the equator ──────────────────
        // For every (x,z) column inside the circle, find the lowest shell block
        // placed in pass 1 (which is at y=0 for shell blocks there), then fill
        // downward from cy+0 to the first non-air block (the ground surface).
        // This bridges the gap between the dome's equator and the ground.
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                // Is this column on the shell ring at y=0?
                double dSq2D = (double)(x*x) + (double)(z*z);
                if (dSq2D > rSq || dSq2D < innerRSq) continue;

                // Walk downward from cy until we hit solid ground
                int startY = cy; // equator row (already placed in pass 1 if it was shell)
                for (int dy = 1; dy <= radius + 10; dy++) {
                    Block b = world.getBlockAt(cx + x, startY - dy, cz + z);
                    if (b.getType() == Material.BEDROCK || b.getType() == Material.BARRIER) break;
                    // Stop as soon as we hit a solid block that already exists
                    if (b.getType() != Material.AIR && b.getType() != Material.CAVE_AIR
                            && b.getType() != Material.WATER && b.getType() != Material.LAVA) break;
                    // This is an air gap below the dome — fill it with stone bricks
                    b.setType(Material.STONE_BRICKS, false);
                    placed.add(b.getLocation());
                }
            }
        }

        // ── Pass 3: solid floor disc at cy ─────────────────────────────────
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if ((double)(x*x) + (double)(z*z) > rSq) continue;
                Block b = world.getBlockAt(cx + x, cy, cz + z);
                if (b.getType() == Material.BEDROCK || b.getType() == Material.BARRIER) continue;
                if (b.getType() == Material.AIR || b.getType() == Material.CAVE_AIR) {
                    b.setType(Material.STONE_BRICKS, false);
                    placed.add(b.getLocation());
                }
            }
        }

        return placed;
    }

    private void broadcastNearby(World world, Location center, double radius, Component message) {
        for (Player p : world.getPlayers()) {
            if (p.getLocation().distance(center) <= radius) {
                p.sendMessage(message);
            }
        }
    }
}
