package com.powerups.powerups.commands;

import com.powerups.powerups.PowerUps;
import com.powerups.powerups.util.PowerUpItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

public class PowerUpsCommand implements CommandExecutor, TabCompleter {

    private final PowerUps plugin;

    public PowerUpsCommand(PowerUps plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        if (!sender.hasPermission("powerups.give")) {
            sender.sendMessage(
                    Component.text("✖ ", TextColor.color(255, 60, 60))
                            .append(Component.text("You don't have permission to use this command.", TextColor.color(200, 200, 200)))
            );
            return true;
        }

        if (args.length < 1) {
            sendUsage(sender);
            return true;
        }

        // Resolve target player (optional second arg)
        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage(
                        Component.text("✖ ", TextColor.color(255, 60, 60))
                                .append(Component.text("Player ", TextColor.color(200, 200, 200)))
                                .append(Component.text(args[1], TextColor.color(255, 200, 40)).decoration(TextDecoration.BOLD, true))
                                .append(Component.text(" not found.", TextColor.color(200, 200, 200)))
                );
                return true;
            }
        } else {
            if (!(sender instanceof Player)) {
                sender.sendMessage(Component.text("Console must specify a target player.", TextColor.color(255, 100, 100)));
                return true;
            }
            target = (Player) sender;
        }

        ItemStack item = switch (args[0].toLowerCase()) {
            case "strengthrod", "strength_rod", "sr" -> PowerUpItems.createStrengthRod(plugin);
            case "rocketlauncher", "rocket_launcher", "rl" -> PowerUpItems.createRocketLauncher(plugin);
            case "spherecreator", "sphere_creator", "sc" -> PowerUpItems.createSphereCreator(plugin);
            case "speedfeather", "speed_feather", "sf" -> PowerUpItems.createSpeedFeather(plugin);
            case "freezerod", "freeze_rod", "fr" -> PowerUpItems.createFreezeRod(plugin);
            case "firebalm", "fire_balm", "fb" -> PowerUpItems.createFireBalm(plugin);
            case "disableshard", "disable_shard", "ds" -> PowerUpItems.createDisableShard(plugin);
            default -> null;
        };

        if (item == null) {
            sender.sendMessage(
                    Component.text("✖ ", TextColor.color(255, 60, 60))
                            .append(Component.text("Unknown PowerUp: ", TextColor.color(200, 200, 200)))
                            .append(Component.text(args[0], TextColor.color(255, 100, 100)).decoration(TextDecoration.BOLD, true))
            );
            sendUsage(sender);
            return true;
        }

        target.getInventory().addItem(item);

        // Confirm to sender
        if (!sender.equals(target)) {
            sender.sendMessage(
                    Component.text("✔ ", TextColor.color(80, 255, 80))
                            .append(Component.text("Gave ", TextColor.color(200, 200, 200)))
                            .append(Component.text(getItemName(args[0]), TextColor.color(255, 220, 80)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(" to ", TextColor.color(200, 200, 200)))
                            .append(Component.text(target.getName(), TextColor.color(100, 220, 255)).decoration(TextDecoration.BOLD, true))
                            .append(Component.text(".", TextColor.color(200, 200, 200)))
            );
        }

        // Notify the receiving player
        target.sendMessage(Component.empty());
        target.sendMessage(
                Component.text("✦ ", TextColor.color(255, 220, 0))
                        .append(Component.text("You received: ", TextColor.color(200, 200, 200)))
                        .append(Component.text(getItemName(args[0]), TextColor.color(255, 220, 80)).decoration(TextDecoration.BOLD, true))
        );
        target.sendMessage(
                Component.text("  Right-click or hold it to unlock its power!", TextColor.color(160, 160, 160))
                        .decoration(TextDecoration.ITALIC, true)
        );
        target.sendMessage(Component.empty());

        return true;
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(Component.empty());
        sender.sendMessage(
                Component.text("━━ ", TextColor.color(80, 80, 80))
                        .append(Component.text("PowerUps", TextColor.color(255, 200, 40)).decoration(TextDecoration.BOLD, true))
                        .append(Component.text(" Commands ", TextColor.color(180, 180, 180)))
                        .append(Component.text("━━", TextColor.color(80, 80, 80)))
        );
        sender.sendMessage(
                Component.text("  /powerups strengthrod [player]", TextColor.color(255, 130, 40))
                        .append(Component.text(" — Strength Rod", TextColor.color(160, 160, 160)))
        );
        sender.sendMessage(
                Component.text("  /powerups rocketlauncher [player]", TextColor.color(100, 220, 255))
                        .append(Component.text(" — Rocket Launcher", TextColor.color(160, 160, 160)))
        );
        sender.sendMessage(
                Component.text("  /powerups spherecreator [player]", TextColor.color(180, 100, 255))
                        .append(Component.text(" — Sphere Creator", TextColor.color(160, 160, 160)))
        );
        sender.sendMessage(
                Component.text("  /powerups speedfeather [player]", TextColor.color(120, 220, 255))
                        .append(Component.text(" — Sphere Creator", TextColor.color(160, 160, 160)))
        );
        sender.sendMessage(Component.empty());
    }

    private String getItemName(String arg) {
        return switch (arg.toLowerCase()) {
            case "strengthrod", "strength_rod", "sr" -> "Strength Rod";
            case "rocketlauncher", "rocket_launcher", "rl" -> "Rocket Launcher";
            case "spherecreator", "sphere_creator", "sc" -> "Sphere Creator";
            case "speedfeather", "speed_feather", "sf" -> "Speed Feather";
            case "freezerod", "freeze_rod", "fr" -> "Freeze Rod";
            case "firebalm", "fire_balm", "fb" -> "Fire Ball";
            case "disableshard", "disable_shard", "ds" -> "Disable Shard";
            default -> arg;
        };
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return Arrays.asList("strengthrod", "rocketlauncher", "spherecreator", "speedfeather", "freezerod", "firebalm", "disableshard");
        }
        if (args.length == 2) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
