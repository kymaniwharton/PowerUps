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
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SpeedFeatherListener implements Listener {

    private final PowerUps plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private static final long COOLDOWN_MS = 30_000L;

    public SpeedFeatherListener(PowerUps plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off  = player.getInventory().getItemInOffHand();
        boolean mainIs = PowerUpItems.isSpeedFeather(main, plugin);
        boolean offIs  = PowerUpItems.isSpeedFeather(off,  plugin);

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
                        Component.text("\uD83D\uDCA8 ", TextColor.color(120, 220, 255))
                                .append(Component.text("Speed Feather", TextColor.color(80, 200, 255)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(" is cooling down! Wait ", TextColor.color(200, 200, 200)))
                                .append(Component.text(remaining + "s", TextColor.color(120, 220, 255)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(".", TextColor.color(200, 200, 200)))
                );
                player.playSound(player.getLocation(), Sound.ENTITY_CHICKEN_HURT, 0.5f, 1.4f);
                return;
            }
        }
        cooldowns.put(uid, now);

        int count      = countSpeedFeathers(player);
        int amplifier  = getAmplifier(count);
        int speedLevel = amplifier + 1;

        // Force-apply: remove first so the new level always takes effect
        player.removePotionEffect(PotionEffectType.SPEED);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 600, amplifier, false, true, true));

        TextColor primary = speedColor(count);
        TextColor accent  = speedAccent(count);

        player.getWorld().spawnParticle(Particle.CLOUD,
                player.getLocation().add(0, 0.5, 0), 20 + (count * 10), 0.3, 0.2, 0.3, 0.12);
        player.getWorld().spawnParticle(Particle.SWEEP_ATTACK,
                player.getLocation().add(0, 1, 0), 5 + count, 0.5, 0.3, 0.5, 0);
        player.playSound(player.getLocation(), Sound.ENTITY_CHICKEN_EGG, 0.6f, 1.5f);
        player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_ELYTRA, 0.8f, 1.0f + (count * 0.15f));

        if (count >= 3) {
            player.getWorld().spawnParticle(Particle.GUST,
                    player.getLocation().add(0, 1, 0), 6, 0.6, 0.4, 0.6, 0.1);
            player.playSound(player.getLocation(), Sound.ENTITY_PHANTOM_FLAP, 0.6f, 1.6f);
        }

        player.sendMessage(Component.empty());
        player.sendMessage(
                Component.text("\uD83D\uDCA8 ", primary)
                        .append(Component.text("SPEED FEATHER", primary).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" \u2014 ", TextColor.color(180, 180, 180)))
                        .append(getFlavorTitle(count))
        );
        player.sendMessage(
                Component.text("   \u27A4 ", accent)
                        .append(Component.text("Speed " + toRoman(speedLevel), primary).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" granted for ", TextColor.color(200, 200, 200)))
                        .append(Component.text("30 seconds", accent).decoration(TextDecoration.BOLD, true))
                        .append(Component.text("!", TextColor.color(200, 200, 200)))
        );
        player.sendMessage(
                Component.text("   \u27A4 ", TextColor.color(160, 160, 160))
                        .append(getFlavorMessage(count))
        );
        player.sendMessage(Component.empty());
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private int countSpeedFeathers(Player player) {
        int count = 0;
        for (ItemStack s : player.getInventory().getContents()) {
            if (PowerUpItems.isSpeedFeather(s, plugin)) count += s.getAmount();
        }
        if (PowerUpItems.isSpeedFeather(player.getInventory().getItemInOffHand(), plugin))
            count += player.getInventory().getItemInOffHand().getAmount();
        return Math.min(count, 3);
    }

    private int getAmplifier(int count) {
        return switch (count) {
            case 1 -> 1;  // Speed II
            case 2 -> 2;  // Speed III
            default -> 3; // Speed IV
        };
    }

    private TextColor speedColor(int count) {
        return switch (count) {
            case 1 -> TextColor.color(120, 220, 255);
            case 2 -> TextColor.color(60, 180, 255);
            default -> TextColor.color(200, 255, 255);
        };
    }

    private TextColor speedAccent(int count) {
        return switch (count) {
            case 1 -> TextColor.color(180, 240, 255);
            case 2 -> TextColor.color(100, 200, 255);
            default -> TextColor.color(255, 255, 160);
        };
    }

    private Component getFlavorTitle(int count) {
        return switch (count) {
            case 1 -> Component.text("On the Move!", TextColor.color(120, 220, 255));
            case 2 -> Component.text("Double Dash!", TextColor.color(60, 180, 255)).decoration(TextDecoration.BOLD, true);
            default -> Component.text("LIGHTNING SPRINT!", TextColor.color(255, 255, 80)).decoration(TextDecoration.BOLD, true);
        };
    }

    private Component getFlavorMessage(int count) {
        return switch (count) {
            case 1 -> Component.text("You feel a gust of wind beneath your feet.", TextColor.color(160, 220, 255))
                    .decoration(TextDecoration.ITALIC, true);
            case 2 -> Component.text("Two feathers carry you far faster than one!", TextColor.color(100, 200, 255))
                    .decoration(TextDecoration.ITALIC, true);
            default -> Component.text("Three feathers \u2014 you're practically flying. Nothing can catch you.", TextColor.color(220, 255, 120))
                    .decoration(TextDecoration.ITALIC, true);
        };
    }

    private String toRoman(int level) {
        return switch (level) {
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> String.valueOf(level);
        };
    }
}
