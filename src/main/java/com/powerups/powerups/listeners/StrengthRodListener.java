package com.powerups.powerups.listeners;

import com.powerups.powerups.PowerUps;
import com.powerups.powerups.util.PowerUpItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class StrengthRodListener implements Listener {

    private final PowerUps plugin;
    private final Map<UUID, BukkitRunnable> holdTasks = new HashMap<>();
    private final Map<UUID, Long> rightClickCooldowns = new HashMap<>();
    private final Map<UUID, Integer> hitCounters = new HashMap<>();

    private static final long COOLDOWN_MS = 30_000L;

    // Right-click: Strength III (amplifier 2), 30 s
    private static final int RC_AMP      = 2;
    private static final int RC_DURATION = 600;

    // Hold: Strength IV (amplifier 3), refreshed every second
    private static final int HOLD_AMP      = 3;
    private static final int HOLD_DURATION = 80; // 4-second buffer, refreshed every 20t

    public StrengthRodListener(PowerUps plugin) {
        this.plugin = plugin;
    }

    private boolean isHoldingRod(Player player) {
        return PowerUpItems.isStrengthRod(player.getInventory().getItemInMainHand(), plugin)
                || PowerUpItems.isStrengthRod(player.getInventory().getItemInOffHand(), plugin);
    }

    /**
     * Force-apply strength by removing the existing effect first.
     * Using addPotionEffect(effect, true) forces an override in Paper 1.21,
     * but we also remove first as a belt-and-suspenders guarantee.
     */
    private void forceStrength(Player player, int amplifier, int durationTicks) {
        player.removePotionEffect(PotionEffectType.STRENGTH);
        PotionEffect effect = new PotionEffect(
                PotionEffectType.STRENGTH, durationTicks, amplifier,
                false, true, true);
        // The boolean 'true' forces the effect even if a same/higher-tier one is active
        player.addPotionEffect(effect);
    }

    // ── Right-click: Strength III for 30 seconds ──────────────────────────

    @EventHandler(priority = EventPriority.HIGH)
    public void onRightClick(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off  = player.getInventory().getItemInOffHand();
        boolean mainIsRod = PowerUpItems.isStrengthRod(main, plugin);
        boolean offIsRod  = PowerUpItems.isStrengthRod(off, plugin);

        if (!mainIsRod && !offIsRod) return;
        if (event.getHand() == EquipmentSlot.HAND    && !mainIsRod) return;
        if (event.getHand() == EquipmentSlot.OFF_HAND &&  mainIsRod) return;

        event.setCancelled(true);

        UUID uid = player.getUniqueId();
        long now = System.currentTimeMillis();

        if (rightClickCooldowns.containsKey(uid)) {
            long elapsed = now - rightClickCooldowns.get(uid);
            if (elapsed < COOLDOWN_MS) {
                long remainingSec = (COOLDOWN_MS - elapsed + 999) / 1000;
                player.sendMessage(
                        Component.text("\u26A0 ", TextColor.color(255, 80, 0))
                                .append(Component.text("Strength Rod", TextColor.color(255, 150, 0)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(" is cooling down! Wait ", TextColor.color(255, 220, 180)))
                                .append(Component.text(remainingSec + "s", TextColor.color(255, 80, 0)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(".", TextColor.color(255, 220, 180)))
                );
                player.playSound(player.getLocation(), Sound.BLOCK_FIRE_AMBIENT, 0.5f, 0.5f);
                return;
            }
        }

        rightClickCooldowns.put(uid, now);

        // If hold mode is already running, don't downgrade to III
        if (holdTasks.containsKey(uid)) {
            forceStrength(player, HOLD_AMP, HOLD_DURATION);
        } else {
            forceStrength(player, RC_AMP, RC_DURATION);
        }

        player.getWorld().spawnParticle(Particle.FLAME,
                player.getLocation().add(0, 1, 0), 30, 0.3, 0.5, 0.3, 0.05);
        player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.0f, 0.7f);
        player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_AMBIENT, 0.8f, 1.2f);

        player.sendMessage(Component.empty());
        player.sendMessage(
                Component.text("\uD83D\uDD25 ", TextColor.color(255, 80, 0))
                        .append(Component.text("STRENGTH ROD", TextColor.color(255, 150, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" activated!", TextColor.color(255, 220, 180)))
        );
        player.sendMessage(
                Component.text("   \u27A4 ", TextColor.color(255, 100, 0))
                        .append(Component.text("Strength III", TextColor.color(255, 200, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" granted for ", TextColor.color(200, 200, 200)))
                        .append(Component.text("30 seconds", TextColor.color(255, 100, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text("!", TextColor.color(200, 200, 200)))
        );
        player.sendMessage(
                Component.text("   \u27A4 ", TextColor.color(180, 80, 0))
                        .append(Component.text("Hold the rod", TextColor.color(255, 140, 0)).decoration(TextDecoration.ITALIC, true))
                        .append(Component.text(" for even greater power...", TextColor.color(160, 160, 160)).decoration(TextDecoration.ITALIC, true))
        );
        player.sendMessage(Component.empty());
    }

    // ── Hotbar slot switch ────────────────────────────────────────────────

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        ItemStack newItem = player.getInventory().getItem(event.getNewSlot());
        ItemStack oldItem = player.getInventory().getItem(event.getPreviousSlot());
        ItemStack offHand = player.getInventory().getItemInOffHand();

        boolean newRod = PowerUpItems.isStrengthRod(newItem, plugin);
        boolean oldRod = PowerUpItems.isStrengthRod(oldItem, plugin);
        boolean offRod = PowerUpItems.isStrengthRod(offHand, plugin);

        if (newRod && !oldRod) {
            startHoldEffect(player);
        } else if (!newRod && oldRod && !offRod) {
            stopHoldEffect(player);
        }
    }

    @EventHandler
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (isHoldingRod(player)) startHoldEffect(player);
            else stopHoldEffect(player);
        }, 1L);
    }

    // ── Hold-mode internals ───────────────────────────────────────────────

    private void startHoldEffect(Player player) {
        if (holdTasks.containsKey(player.getUniqueId())) return;

        forceStrength(player, HOLD_AMP, HOLD_DURATION);

        BukkitRunnable task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline() || !isHoldingRod(player)) {
                    stopHoldEffect(player);
                    cancel();
                    return;
                }
                forceStrength(player, HOLD_AMP, HOLD_DURATION);
            }
        };
        task.runTaskTimer(plugin, 20L, 20L);
        holdTasks.put(player.getUniqueId(), task);

        player.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME,
                player.getLocation().add(0, 1, 0), 20, 0.3, 0.5, 0.3, 0.03);
        player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_AMBIENT, 0.6f, 0.8f);

        player.sendMessage(Component.empty());
        player.sendMessage(
                Component.text("\u26A1 ", TextColor.color(255, 200, 0))
                        .append(Component.text("STRENGTH ROD", TextColor.color(255, 130, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" \u2014 Power Mode!", TextColor.color(255, 220, 0)))
        );
        player.sendMessage(
                Component.text("   \u27A4 ", TextColor.color(255, 130, 0))
                        .append(Component.text("Strength IV", TextColor.color(255, 240, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" active while wielded.", TextColor.color(200, 200, 200)))
        );
        player.sendMessage(
                Component.text("   \u27A4 ", TextColor.color(255, 80, 0))
                        .append(Component.text("Sharpness V", TextColor.color(255, 150, 50)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" imbued into the rod.", TextColor.color(200, 200, 200)))
        );
        player.sendMessage(
                Component.text("   \u27A4 ", TextColor.color(200, 80, 200))
                        .append(Component.text("Every 3rd hit", TextColor.color(255, 100, 255)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" strikes with ", TextColor.color(200, 200, 200)))
                        .append(Component.text("lightning", TextColor.color(255, 255, 0)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" and sets the target ablaze!", TextColor.color(200, 200, 200)))
        );
        player.sendMessage(Component.empty());
    }

    private void stopHoldEffect(Player player) {
        BukkitRunnable task = holdTasks.remove(player.getUniqueId());
        if (task != null) {
            try { task.cancel(); } catch (IllegalStateException ignored) {}
        }
        player.removePotionEffect(PotionEffectType.STRENGTH);

        if (player.isOnline()) {
            player.sendMessage(
                    Component.text("\uD83D\uDD25 ", TextColor.color(180, 80, 0))
                            .append(Component.text("Strength Rod", TextColor.color(255, 130, 0)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" power fades as you lower the rod.", TextColor.color(180, 180, 180)))
            );
        }
    }

    // ── Hit detection: lightning every 3 hits + actual bonus damage ────────

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof LivingEntity victim)) return;
        if (!isHoldingRod(attacker)) return;

        // --- Manually apply Strength bonus damage ---
        // Vanilla strength bonus = 3 damage per amplifier level (Strength I=+3, II=+6, III=+9, IV=+12)
        // We apply it directly here so it always works regardless of how Paper applies effects.
        PotionEffect strengthEffect = attacker.getPotionEffect(PotionEffectType.STRENGTH);
        if (strengthEffect != null) {
            int amp = strengthEffect.getAmplifier(); // 0=Strength I, 1=II, 2=III, 3=IV
            double bonus = (amp + 1) * 3.0;
            event.setDamage(event.getDamage() + bonus);
        }

        UUID uid = attacker.getUniqueId();
        int hits = hitCounters.getOrDefault(uid, 0) + 1;

        if (hits >= 3) {
            hitCounters.put(uid, 0);

            victim.getWorld().strikeLightningEffect(victim.getLocation());
            victim.setFireTicks(100);
            victim.getWorld().spawnParticle(Particle.ELECTRIC_SPARK,
                    victim.getLocation().add(0, 1, 0), 30, 0.3, 0.5, 0.3, 0.1);

            attacker.sendMessage(
                    Component.text("\u26A1 ", TextColor.color(255, 255, 0))
                            .append(Component.text("LIGHTNING STRIKE!", TextColor.color(255, 240, 50)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" The storm answers your rod!", TextColor.color(200, 200, 200)))
            );

            if (victim instanceof Player victimPlayer) {
                victimPlayer.sendMessage(
                        Component.text("\uD83D\uDD25 ", TextColor.color(255, 100, 0))
                                .append(Component.text("Lightning Strike!", TextColor.color(255, 200, 0)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(" The Strength Rod struck you with lightning and set you ablaze!", TextColor.color(200, 200, 200)))
                );
            }
        } else {
            hitCounters.put(uid, hits);
        }
    }
}
