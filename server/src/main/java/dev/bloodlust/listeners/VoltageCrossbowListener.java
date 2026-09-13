package dev.bloodlust.listeners;

import dev.bloodlust.BloodLust;
import dev.bloodlust.items.CustomArrowDisplay;
import dev.bloodlust.items.VoltageCrossbow;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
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
    private final Map<UUID, Long> lastHitTime = new HashMap<>();

    private static final long HIT_WINDOW_MS = 150L;

    public VoltageCrossbowListener(BloodLust plugin, VoltageCrossbow crossbow) {
        this.plugin = plugin;
        this.crossbow = crossbow;
        this.random = new Random();
    }

    @EventHandler
    public void onEntityShootBow(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!crossbow.isVoltageCrossbow(event.getBow())) return;
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) return;

        arrow.getPersistentDataContainer().set(
                crossbow.getVoltageArrowKey(),
                PersistentDataType.BOOLEAN,
                true
        );
        CustomArrowDisplay.attach(plugin, arrow, crossbow.createProjectileDisplayItem());
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (!arrow.getPersistentDataContainer().has(crossbow.getVoltageArrowKey(), PersistentDataType.BOOLEAN)) return;
        if (!(arrow.getShooter() instanceof Player shooter)) return;

        UUID id = shooter.getUniqueId();
        long now = System.currentTimeMillis();
        Long lastHit = lastHitTime.get(id);

        // Only count one arrow per volley toward the streak
        if (lastHit != null && (now - lastHit) < HIT_WINDOW_MS) return;
        lastHitTime.put(id, now);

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
}