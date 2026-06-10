package dev.bloodlust.listeners;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Random;

public class LocalStormManager {

    private final BloodLust plugin;
    private final Random random;

    private BukkitTask stormTask;
    private boolean active;

    private double minX, maxX, minZ, maxZ;
    private World stormWorld;
    private long endTimeMs;

    private static final long TICK_INTERVAL_TICKS = 40L;
    private static final int STRIKES_PER_TICK = 3;
    private static final double THUNDER_HEAR_RADIUS = 150.0;

    public LocalStormManager(BloodLust plugin) {
        this.plugin = plugin;
        this.random = new Random();
        this.active = false;
    }


    //Starts a lightning storm inside the bounding box defined by two XZ corners.
     //Automatically stops after durationseconds
    public void startStorm(World world, double x1, double z1, double x2, double z2, int durationSeconds) {
        if (active) {
            stopStorm();
        }

        this.stormWorld = world;
        this.minX = Math.min(x1, x2);
        this.maxX = Math.max(x1, x2);
        this.minZ = Math.min(z1, z2);
        this.maxZ = Math.max(z1, z2);
        this.endTimeMs = System.currentTimeMillis() + (durationSeconds * 1000L);
        this.active = true;

        stormTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (System.currentTimeMillis() >= endTimeMs) {
                    stopStorm();
                    Bukkit.broadcast(Component.text("The storm has ended.", NamedTextColor.AQUA));
                    return;
                }
                tickStorm();
            }
        }.runTaskTimer(plugin, 0L, TICK_INTERVAL_TICKS);
    }

    public void stopStorm() {
        if (stormTask != null) {
            stormTask.cancel();
            stormTask = null;
        }
        active = false;
    }

    private void tickStorm() {
        for (int i = 0; i < STRIKES_PER_TICK; i++) {
            double x = minX + random.nextDouble() * (maxX - minX);
            double z = minZ + random.nextDouble() * (maxZ - minZ);
            int y = stormWorld.getHighestBlockYAt((int) x, (int) z);

            stormWorld.strikeLightningEffect(new Location(stormWorld, x, y, z));
        }

        double centerX = (minX + maxX) / 2.0;
        double centerZ = (minZ + maxZ) / 2.0;

        for (Player player : stormWorld.getPlayers()) {
            double dist = Math.sqrt(
                    Math.pow(player.getLocation().getX() - centerX, 2) +
                            Math.pow(player.getLocation().getZ() - centerZ, 2)
            );
            if (dist <= THUNDER_HEAR_RADIUS) {
                float volume = (float) Math.max(0.15, 1.0 - (dist / THUNDER_HEAR_RADIUS));
                float pitch  = 0.7f + random.nextFloat() * 0.4f;
                player.playSound(player.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, volume, pitch);
            }
        }
    }

    public boolean isActive() {
        return active;
    }

    public long getRemainingSeconds() {
        return Math.max(0L, (endTimeMs - System.currentTimeMillis()) / 1000L);
    }

    public String getStatusString() {
        if (!active) return "No active storm.";
        return String.format(
                "Active from (%.0f, %.0f) to (%.0f, %.0f) in world '%s' — %ds remaining",
                minX, minZ, maxX, maxZ, stormWorld.getName(), getRemainingSeconds()
        );
    }

    public void shutdown() {
        stopStorm();
    }
}