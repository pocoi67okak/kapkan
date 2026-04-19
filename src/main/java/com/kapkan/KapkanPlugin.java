package com.kapkan;

import org.bukkit.plugin.java.JavaPlugin;

public class KapkanPlugin extends JavaPlugin {

    private TrapManager trapManager;

    @Override
    public void onEnable() {
        trapManager = new TrapManager(this);

        getServer().getPluginManager().registerEvents(new TrapListener(this, trapManager), this);

        var cmd = getCommand("kapkan");
        var executor = new KapkanCommand(this, trapManager);
        cmd.setExecutor(executor);
        cmd.setTabCompleter(executor);

        getLogger().info("Kapkan plugin enabled!");
    }

    @Override
    public void onDisable() {
        trapManager.cleanup();
        getLogger().info("Kapkan plugin disabled!");
    }

    public TrapManager getTrapManager() {
        return trapManager;
    }
}
