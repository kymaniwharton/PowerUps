package com.powerups.powerups.listeners;

import com.powerups.powerups.PowerUps;
import com.powerups.powerups.util.PowerUpItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RocketLauncherListener implements Listener {

    private final PowerUps plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private static final long COOLDOWN_MS = 3000L;

    // Velocity multipliers tuned so 1 launcher feels like ~15 blocks of travel
    // (actual distance varies with gravity, so we tune by feel)
    private static final double VEL_ONE   = 1.9;  // ~15 blocks
    private static final double VEL_TWO   = 2.4; // ~20 blocks
    private static final double VEL_THREE = 3.2;  // ~30 blocks

    public RocketLauncherListener(PowerUps plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onRightClick(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off  = player.getInventory().getItemInOffHand();
        boolean mainIsLauncher = PowerUpItems.isRocketLauncher(main, plugin);
        boolean offIsLauncher  = PowerUpItems.isRocketLauncher(off,  plugin);

        if (!mainIsLauncher && !offIsLauncher) return;

        // Only process the correct hand event so we don't fire twice
        if (event.getHand() == EquipmentSlot.HAND && !mainIsLauncher) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND && mainIsLauncher) return;

        event.setCancelled(true);

        // Cooldown
        long now = System.currentTimeMillis();
        UUID uid = player.getUniqueId();
        if (cooldowns.containsKey(uid)) {
            long diff = now - cooldowns.get(uid);
            if (diff < COOLDOWN_MS) {
                long remaining = (COOLDOWN_MS - diff + 999) / 1000;
                player.sendMessage(
                        Component.text("\uD83D\uDE80 ", TextColor.color(255, 200, 40))
                                .append(Component.text("Rocket Launcher", TextColor.color(220, 60, 60)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(" reloading! " + remaining + "s left.", TextColor.color(200, 200, 200)))
                );
                player.playSound(player.getLocation(), Sound.BLOCK_DISPENSER_FAIL, 0.8f, 1.2f);
                return;
            }
        }
        cooldowns.put(uid, now);

        int count = countRocketLaunchers(player);
        double velocityScale = getVelocityScale(count);
        String distLabel = getLaunchLabel(count);
        TextColor distColor = count >= 3 ? TextColor.color(255, 60, 60)
                : count == 2 ? TextColor.color(255, 180, 40)
                : TextColor.color(140, 220, 80);

        // Get the player's exact look direction (works for up, down, any angle)
        Vector direction = player.getLocation().getDirection().normalize();

        // Scale velocity by the tuned constant
        Vector velocity = direction.multiply(velocityScale);

        // Only add a minimum upward bias when NOT looking downward
        // If pitch > 45 degrees down (direction.getY() < -0.7), let them go down freely
        if (direction.getY() > -0.5) {
            // Looking roughly horizontal or up — small upward assist so they don't faceplant
            velocity.setY(Math.max(velocity.getY(), 0.35));
        }
        // If looking down, no upward correction — let the velocity go downward as aimed

        player.setVelocity(velocity);

        // Effects
        player.getWorld().spawnParticle(Particle.FIREWORK,
                player.getLocation(), 60, 0.3, 0.1, 0.3, 0.2);
        player.getWorld().spawnParticle(Particle.SMOKE,
                player.getLocation(), 30, 0.2, 0.1, 0.2, 0.08);
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.2f, 0.8f);
        player.getWorld().playSound(player.getLocation(),
                Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.8f, 1.0f);

        // Message
        player.sendMessage(Component.empty());
        player.sendMessage(
                Component.text("\uD83D\uDE80 ", TextColor.color(255, 200, 40))
                        .append(Component.text("ROCKET LAUNCHER", TextColor.color(220, 80, 40)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" \u2014 Launched!", TextColor.color(255, 240, 100)))
        );
        player.sendMessage(
                Component.text("   \u27A4 ", TextColor.color(200, 200, 40))
                        .append(Component.text(count + " launcher" + (count > 1 ? "s" : ""),
                                TextColor.color(220, 220, 100)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" \u2014 propelled ", TextColor.color(200, 200, 200)))
                        .append(Component.text(distLabel, distColor).decoration(TextDecoration.BOLD, true))
                        .append(Component.text("!", TextColor.color(200, 200, 200)))
        );
        if (count >= 3) {
            player.sendMessage(
                    Component.text("   \u27A4 ", TextColor.color(255, 60, 60))
                            .append(Component.text("MAXIMUM VELOCITY!", TextColor.color(255, 60, 60)).decoration(TextDecoration.BOLD, true))
            );
        }
        player.sendMessage(Component.empty());
    }

    private int countRocketLaunchers(Player player) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (PowerUpItems.isRocketLauncher(stack, plugin)) {
                count += stack.getAmount();
            }
        }
        // Also count offhand
        if (PowerUpItems.isRocketLauncher(player.getInventory().getItemInOffHand(), plugin)) {
            count += player.getInventory().getItemInOffHand().getAmount();
        }
        return Math.min(count, 3);
    }

    private double getVelocityScale(int count) {
        return switch (count) {
            case 1 -> VEL_ONE;
            case 2 -> VEL_TWO;
            default -> VEL_THREE;
        };
    }

    private String getLaunchLabel(int count) {
        return switch (count) {
            case 1 -> "~15 blocks";
            case 2 -> "~20 blocks";
            default -> "~30 blocks";
        };
    }
}
