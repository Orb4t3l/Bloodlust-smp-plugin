package dev.bloodlust.listeners;

import dev.bloodlust.BloodLust;
import dev.bloodlust.bloodmoon.BloodMoonManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Random;

public class PhantomListener implements Listener {

    private final BloodLust plugin;
    private final BloodMoonManager bloodMoonManager;
    private final Random random;
    private BukkitTask spawnTask;

    // Extra phantom wave every 15 seconds during a blood moon
    private static final long SPAWN_INTERVAL_TICKS = 300L;
    private static final int EXTRA_PHANTOMS_PER_PLAYER = 3;
    private static final int MAX_ACTIVE_PHANTOMS_PER_PLAYER = 4;
    // Horizontal spread 15–45 blocks from the player
    private static final int SPREAD_MIN = 15;
    private static final int SPREAD_MAX = 45;
    // Height above the player to spawn
    private static final int HEIGHT_MIN = 10;
    private static final int HEIGHT_MAX = 25;

    public PhantomListener(BloodLust plugin, BloodMoonManager bloodMoonManager) {
        this.plugin = plugin;
        this.bloodMoonManager = bloodMoonManager;
        this.random = new Random();
        startSpawnTask();
    }

    @EventHandler
    public void onPhantomSpawn(CreatureSpawnEvent event) {
        if (event.getEntityType() != EntityType.PHANTOM) {
            return;
        }
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.NATURAL) {
            return;
        }
        if (!bloodMoonManager.isBloodMoonActive()) {
            event.setCancelled(true);
        }
    }

    private void startSpawnTask() {
        spawnTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!bloodMoonManager.isBloodMoonActive()) {
                    return;
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (player.getWorld().getEnvironment() != World.Environment.NORMAL) {
                        continue;
                    }
                    long time = player.getWorld().getTime();
                    if (time < 13000 || time > 23000) {
                        continue;
                    }
                    for (int i = 0; i < EXTRA_PHANTOMS_PER_PLAYER; i++) {
                        spawnPhantomNear(player);
                    }
                }
            }
        }.runTaskTimer(plugin, SPAWN_INTERVAL_TICKS, SPAWN_INTERVAL_TICKS);
    }

    private void spawnPhantomNear(Player player) {
        long nearbyCount = player.getWorld().getNearbyEntities(player.getLocation(), SPREAD_MAX, 30, SPREAD_MAX).stream()
                .filter(entity -> entity.getType() == EntityType.PHANTOM)
                .count();
        if (nearbyCount >= MAX_ACTIVE_PHANTOMS_PER_PLAYER) {
            return;
        }

        double angle = random.nextDouble() * 2 * Math.PI;
        double distance = SPREAD_MIN + random.nextDouble() * (SPREAD_MAX - SPREAD_MIN);
        double x = player.getLocation().getX() + distance * Math.cos(angle);
        double z = player.getLocation().getZ() + distance * Math.sin(angle);
        double y = player.getLocation().getY() + HEIGHT_MIN + random.nextInt(HEIGHT_MAX - HEIGHT_MIN);

        World world = player.getWorld();
        y = Math.min(y, world.getMaxHeight() - 5);

        world.spawnEntity(
                new Location(world, x, y, z),
                EntityType.PHANTOM,
                CreatureSpawnEvent.SpawnReason.CUSTOM
        );
    }

    public void shutdown() {
        if (spawnTask != null) {
            spawnTask.cancel();
        }
    }
}