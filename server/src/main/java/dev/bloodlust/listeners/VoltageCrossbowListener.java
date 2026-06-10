package dev.bloodlust.listeners;

import dev.bloodlust.BloodLust;
import dev.bloodlust.items.VoltageCrossbow;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class VoltageCrossbowListener implements Listener {

    private final BloodLust plugin;
    private final VoltageCrossbow crossbow;
    private final Random random;

    private final Map<UUID, Integer> entityHitStreak = new HashMap<>();

    public VoltageCrossbowListener(BloodLust plugin, VoltageCrossbow crossbow) {
        this.plugin = plugin;
        this.crossbow = crossbow;
        this.random = new Random();
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (!(arrow.getShooter() instanceof Player player)) return;
        if (!isHoldingCrossbow(player)) return;

        arrow.getPersistentDataContainer().set(
                crossbow.getVoltageArrowKey(),
                PersistentDataType.BOOLEAN,
                true
        );
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (!arrow.getPersistentDataContainer().has(crossbow.getVoltageArrowKey(), PersistentDataType.BOOLEAN)) return;
        if (!(arrow.getShooter() instanceof Player shooter)) return;

        UUID id = shooter.getUniqueId();
        int streak = entityHitStreak.getOrDefault(id, 0);

        if (streak >= 3) {
            Location loc = event.getHitBlock() != null
                    ? event.getHitBlock().getLocation().add(0.5, 0.5, 0.5)
                    : arrow.getLocation();
            strikeVoltageLightning(loc, shooter);
            entityHitStreak.put(id, 0);
        } else if (event.getHitEntity() instanceof LivingEntity) {
            entityHitStreak.put(id, streak + 1);
        } else {
            entityHitStreak.put(id, 0);
        }
    }

    private void strikeVoltageLightning(Location origin, Player shooter) {
        World world = origin.getWorld();
        if (world == null) return;

        world.strikeLightning(origin);

        plugin.getServer().getScheduler().runTaskLater(plugin, () ->
                world.strikeLightning(offset(origin, 1.5)), 2L);

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            world.strikeLightning(offset(origin, 1.5));
            for (Entity entity : world.getNearbyEntities(origin, 10, 10, 10)) {
                if (entity instanceof LivingEntity living && !entity.equals(shooter)) {
                    living.damage(40.0);
                    living.setFireTicks(400);
                }
            }
        }, 4L);
    }

    private Location offset(Location loc, double spread) {
        return loc.clone().add(
                (random.nextDouble() - 0.5) * spread * 2,
                0,
                (random.nextDouble() - 0.5) * spread * 2
        );
    }

    private boolean isHoldingCrossbow(Player player) {
        return crossbow.isVoltageCrossbow(player.getInventory().getItemInMainHand()) ||
                crossbow.isVoltageCrossbow(player.getInventory().getItemInOffHand());
    }
}