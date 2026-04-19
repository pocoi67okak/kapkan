package com.kapkan;

import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

public class TrapListener implements Listener {

    private final KapkanPlugin plugin;
    private final TrapManager trapManager;

    public TrapListener(KapkanPlugin plugin, TrapManager trapManager) {
        this.plugin = plugin;
        this.trapManager = trapManager;
    }

    /**
     * Handles placing a trap when right-clicking a block with the trap item.
     */
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getClickedBlock() == null) return;

        Player player = event.getPlayer();
        if (!trapManager.isTrapItem(player.getInventory().getItemInMainHand())) return;

        // Permission check
        if (!player.hasPermission("kapkan.use")) {
            player.sendMessage("§c[Капкан] §7У вас нет прав для установки капканов!");
            return;
        }

        event.setCancelled(true);

        // Place trap one block above the clicked block
        Location placeLoc = event.getClickedBlock().getRelative(BlockFace.UP).getLocation();
        trapManager.placeTrap(player, placeLoc);

        // Consume one item from the stack
        var mainHand = player.getInventory().getItemInMainHand();
        mainHand.setAmount(mainHand.getAmount() - 1);

        player.sendMessage("§6[Капкан] §7Капкан установлен! §8(невидим для других игроков)");
    }

    /**
     * Checks for trap triggers when a player moves, and prevents
     * movement for trapped players.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();

        // If player is trapped — lock their position but allow looking around
        if (trapManager.isTrapped(player)) {
            Location from = event.getFrom();
            Location to = event.getTo();

            if (to == null) return;

            boolean moved = from.getX() != to.getX()
                    || from.getY() != to.getY()
                    || from.getZ() != to.getZ();

            if (moved) {
                Location locked = trapManager.getTrappedLocation(player);
                if (locked != null) {
                    Location corrected = locked.clone();
                    corrected.setYaw(to.getYaw());
                    corrected.setPitch(to.getPitch());
                    event.setTo(corrected);
                }
            }
            return;
        }

        // Check if the player stepped on a trap
        double radius = trapManager.getDetectionRadius();
        for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
            if (entity instanceof ArmorStand stand) {
                if (trapManager.isTrap(stand) && !trapManager.isOwner(stand, player)) {
                    trapManager.triggerTrap(stand, player);
                    break;
                }
            }
        }
    }

    /**
     * Release trapped player on disconnect.
     */
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (trapManager.isTrapped(player)) {
            trapManager.releaseTrap(player);
        }
    }

    /**
     * Release trapped player on death.
     */
    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (trapManager.isTrapped(player)) {
            trapManager.releaseTrap(player);
        }
    }
}
