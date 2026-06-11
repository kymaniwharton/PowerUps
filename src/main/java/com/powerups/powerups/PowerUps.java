package com.powerups.powerups;

import com.powerups.powerups.commands.PowerUpsCommand;
import com.powerups.powerups.listeners.DisableShardListener;
import com.powerups.powerups.listeners.FireBalmListener;
import com.powerups.powerups.listeners.FreezeRodListener;
import com.powerups.powerups.listeners.RocketLauncherListener;
import com.powerups.powerups.listeners.SphereCreatorListener;
import com.powerups.powerups.listeners.SpeedFeatherListener;
import com.powerups.powerups.listeners.StrengthRodListener;
import org.bukkit.plugin.java.JavaPlugin;

public class PowerUps extends JavaPlugin {

    private static PowerUps instance;

    @Override
    public void onEnable() {
        instance = this;

        // Register listeners
        getServer().getPluginManager().registerEvents(new SpeedFeatherListener(this), this);
        getServer().getPluginManager().registerEvents(new FreezeRodListener(this), this);
        getServer().getPluginManager().registerEvents(new FireBalmListener(this), this);
        getServer().getPluginManager().registerEvents(new DisableShardListener(this), this);
        getServer().getPluginManager().registerEvents(new StrengthRodListener(this), this);
        getServer().getPluginManager().registerEvents(new RocketLauncherListener(this), this);
        getServer().getPluginManager().registerEvents(new SphereCreatorListener(this), this);

        // Register commands
        PowerUpsCommand cmd = new PowerUpsCommand(this);
        getCommand("powerups").setExecutor(cmd);
        getCommand("powerups").setTabCompleter(cmd);

        getLogger().info("PowerUps plugin has been enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("PowerUps plugin has been disabled!");
    }

    public static PowerUps getInstance() {
        return instance;
    }
}
