package com.kapkan;

import org.bukkit.*;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class TrapManager {

    private final KapkanPlugin plugin;

    // PDC keys
    private final NamespacedKey trapKey;
    private final NamespacedKey trapOwnerKey;
    private final NamespacedKey trapItemKey;

    // Currently trapped players
    private final Set<UUID> trappedPlayers = new HashSet<>();
    private final Map<UUID, Location> trappedLocations = new HashMap<>();

    // Trap settings
    private static final int TRAP_DURATION_SECONDS = 30;
    private static final int TRAP_DURATION_TICKS = TRAP_DURATION_SECONDS * 20;
    private static final double DETECTION_RADIUS = 0.8;

    public TrapManager(KapkanPlugin plugin) {
        this.plugin = plugin;
        this.trapKey = new NamespacedKey(plugin, "kapkan_trap");
        this.trapOwnerKey = new NamespacedKey(plugin, "kapkan_owner");
        this.trapItemKey = new NamespacedKey(plugin, "kapkan_item");
    }

    // ─── Trap Item ──────────────────────────────────────────

    /**
     * Creates the kapkan item that players use to place traps.
     */
    public ItemStack createTrapItem(int amount) {
        ItemStack item = new ItemStack(Material.TRIPWIRE_HOOK, amount);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§6§lКапкан");
        meta.setLore(Arrays.asList(
                "",
                "§7Установите на землю,",
                "§7чтобы поймать врага!",
                "",
                "§4❖ §cСлепота §8— §730 сек",
                "§4❖ §cОбездвиживание §8— §730 сек",
                "§4❖ §cСлабость §8— §730 сек",
                "§4❖ §cМедленное копание §8— §730 сек",
                "",
                "§8ПКМ по блоку — установить"
        ));
        meta.getPersistentDataContainer().set(trapItemKey, PersistentDataType.BOOLEAN, true);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Checks if an ItemStack is a kapkan trap item.
     */
    public boolean isTrapItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(trapItemKey, PersistentDataType.BOOLEAN);
    }

    // ─── Trap Placement ─────────────────────────────────────

    /**
     * Places an invisible trap (ArmorStand marker) at the given location.
     */
    public ArmorStand placeTrap(Player owner, Location location) {
        // Center on block and place at surface level
        Location trapLoc = location.getBlock().getLocation().add(0.5, 0, 0.5);

        ArmorStand stand = location.getWorld().spawn(trapLoc, ArmorStand.class, as -> {
            as.setVisible(false);
            as.setGravity(false);
            as.setMarker(true);
            as.setInvulnerable(true);
            as.setSmall(true);
            as.setCustomNameVisible(false);
            as.setSilent(true);
            as.setCanPickupItems(false);

            PersistentDataContainer pdc = as.getPersistentDataContainer();
            pdc.set(trapKey, PersistentDataType.BOOLEAN, true);
            pdc.set(trapOwnerKey, PersistentDataType.STRING, owner.getUniqueId().toString());
        });

        // Feedback only for the owner
        owner.spawnParticle(Particle.SMOKE, trapLoc.clone().add(0, 0.2, 0), 8, 0.2, 0.05, 0.2, 0.01);
        owner.playSound(trapLoc, Sound.BLOCK_TRIPWIRE_ATTACH, 1.0f, 1.2f);

        return stand;
    }

    // ─── Trap Detection ─────────────────────────────────────

    /**
     * Returns true if the given ArmorStand is a kapkan trap.
     */
    public boolean isTrap(ArmorStand stand) {
        return stand.getPersistentDataContainer().has(trapKey, PersistentDataType.BOOLEAN);
    }

    /**
     * Returns true if the player is the owner of this trap.
     */
    public boolean isOwner(ArmorStand stand, Player player) {
        String ownerUuid = stand.getPersistentDataContainer()
                .get(trapOwnerKey, PersistentDataType.STRING);
        return ownerUuid != null && ownerUuid.equals(player.getUniqueId().toString());
    }

    // ─── Trap Activation ────────────────────────────────────

    /**
     * Triggers a trap on a victim: applies effects, locks movement, notifies players.
     */
    public void triggerTrap(ArmorStand trap, Player victim) {
        Location trapLoc = trap.getLocation();

        // Retrieve owner UUID before removing the entity
        String ownerUuid = trap.getPersistentDataContainer()
                .get(trapOwnerKey, PersistentDataType.STRING);

        // Remove the trap entity
        trap.remove();

        // Apply potion effects
        victim.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, TRAP_DURATION_TICKS, 0, false, false, true));
        victim.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, TRAP_DURATION_TICKS, 1, false, false, true));
        victim.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, TRAP_DURATION_TICKS, 2, false, false, true));

        // Lock position
        trappedPlayers.add(victim.getUniqueId());
        trappedLocations.put(victim.getUniqueId(), victim.getLocation().clone());

        // Visual & sound effects
        World world = victim.getWorld();
        Location effectLoc = trapLoc.clone().add(0, 0.5, 0);
        world.playSound(trapLoc, Sound.ENTITY_IRON_GOLEM_HURT, 1.2f, 0.5f);
        world.playSound(trapLoc, Sound.BLOCK_CHAIN_BREAK, 1.0f, 0.8f);
        world.spawnParticle(Particle.CRIT, effectLoc, 30, 0.4, 0.4, 0.4, 0.1);
        world.spawnParticle(Particle.SMOKE, effectLoc, 15, 0.3, 0.3, 0.3, 0.02);

        // Title for victim
        victim.sendTitle(
                "§c§lКАПКАН!",
                "§7Вы попались в ловушку на §c30 §7секунд",
                5, 60, 20
        );
        victim.sendMessage("§c[Капкан] §7Вы попали в капкан! Невозможно двигаться §c30 §7секунд.");

        // Notify the owner
        if (ownerUuid != null) {
            try {
                Player owner = Bukkit.getPlayer(UUID.fromString(ownerUuid));
                if (owner != null && owner.isOnline()) {
                    owner.sendMessage("§6[Капкан] §aВ ваш капкан попался: §e" + victim.getName() + "§a!");
                    owner.playSound(owner.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 2.0f);
                }
            } catch (IllegalArgumentException ignored) {
                // Malformed UUID, do nothing
            }
        }

        // Chain particle effect while trapped
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (!trappedPlayers.contains(victim.getUniqueId()) || !victim.isOnline()) {
                    cancel();
                    return;
                }

                // Periodic chain particles around the victim
                Location loc = victim.getLocation().add(0, 0.5, 0);
                victim.getWorld().spawnParticle(Particle.CRIT, loc, 3, 0.3, 0.3, 0.3, 0.01);

                ticks += 20;
                if (ticks >= TRAP_DURATION_TICKS) {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);

        // Schedule release
        new BukkitRunnable() {
            @Override
            public void run() {
                if (trappedPlayers.contains(victim.getUniqueId())) {
                    releaseTrap(victim);
                }
            }
        }.runTaskLater(plugin, TRAP_DURATION_TICKS);
    }

    // ─── Trap Release ───────────────────────────────────────

    /**
     * Releases a player from a trap, removing all effects.
     */
    public void releaseTrap(Player player) {
        trappedPlayers.remove(player.getUniqueId());
        trappedLocations.remove(player.getUniqueId());

        if (player.isOnline()) {
            // Remove effects
            player.removePotionEffect(PotionEffectType.BLINDNESS);
            player.removePotionEffect(PotionEffectType.WEAKNESS);
            player.removePotionEffect(PotionEffectType.MINING_FATIGUE);

            player.sendTitle("§a§lСвобода!", "§7Вы вырвались из капкана!", 5, 40, 15);
            player.sendMessage("§a[Капкан] §7Вы освободились из капкана!");
            player.playSound(player.getLocation(), Sound.BLOCK_CHAIN_BREAK, 1.0f, 1.5f);
        }
    }

    // ─── State Queries ──────────────────────────────────────

    public boolean isTrapped(Player player) {
        return trappedPlayers.contains(player.getUniqueId());
    }

    public Location getTrappedLocation(Player player) {
        return trappedLocations.get(player.getUniqueId());
    }

    public double getDetectionRadius() {
        return DETECTION_RADIUS;
    }

    public NamespacedKey getTrapKey() {
        return trapKey;
    }

    // ─── Admin Utilities ────────────────────────────────────

    /**
     * Removes all trap ArmorStands within a radius of the given center.
     */
    public int clearTraps(Location center, double radius) {
        int count = 0;
        for (ArmorStand stand : center.getWorld().getEntitiesByClass(ArmorStand.class)) {
            if (isTrap(stand) && stand.getLocation().distance(center) <= radius) {
                stand.remove();
                count++;
            }
        }
        return count;
    }

    /**
     * Called on plugin disable — frees all trapped players.
     */
    public void cleanup() {
        for (UUID uuid : new HashSet<>(trappedPlayers)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                releaseTrap(player);
            }
        }
        trappedPlayers.clear();
        trappedLocations.clear();
    }
}
