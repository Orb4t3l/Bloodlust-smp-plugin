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
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class VoltageCrossbowListener implements Listener {

    private final BloodLust plugin;
    private final VoltageCrossbow crossbow;
    private final Random random;

    private final Map<UUID, Integer> volleyCounter = new HashMap<>();
    private final Map<UUID, Long> lastArrowTime = new HashMap<>();
    private final Set<UUID> chargedVolleyPlayers = new HashSet<>();

    private static final long VOLLEY_WINDOW_MS = 150L;
    private static final int SHOTS_PER_CHARGE = 4;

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

        UUID playerId = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long lastTime = lastArrowTime.get(playerId);
        boolean isNewVolley = lastTime == null || (now - lastTime) > VOLLEY_WINDOW_MS;
        lastArrowTime.put(playerId, now);

        if (isNewVolley) {
            int count = volleyCounter.getOrDefault(playerId, 0) + 1;
            if (count >= SHOTS_PER_CHARGE) {
                volleyCounter.put(playerId, 0);
                chargedVolleyPlayers.add(playerId);
            } else {
                volleyCounter.put(playerId, count);
                chargedVolleyPlayers.remove(playerId);
            }
        }

        if (chargedVolleyPlayers.contains(playerId)) {
            arrow.getPersistentDataContainer().set(
                    crossbow.getChargedArrowKey(),
                    PersistentDataType.BOOLEAN,
                    true
            );
        }
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Arrow arrow)) return;

        PersistentDataContainer pdc = arrow.getPersistentDataContainer();
        if (!pdc.has(crossbow.getChargedArrowKey(), PersistentDataType.BOOLEAN)) return;

        Player shooter = (arrow.getShooter() instanceof Player p) ? p : null;

        Location hitLocation;
        if (event.getHitBlock() != null) {
            hitLocation = event.getHitBlock().getLocation().add(0.5, 0.5, 0.5);
        } else {
            hitLocation = arrow.getLocation();
        }

        strikeVoltageLightning(hitLocation, shooter);
    }

    private void strikeVoltageLightning(Location origin, Player shooter) {
        World world = origin.getWorld();
        if (world == null) return;

        world.strikeLightning(origin);

        plugin.getServer().getScheduler().runTaskLater(plugin, () ->
                world.strikeLightning(randomOffset(origin, 1.5)), 2L);

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            world.strikeLightning(randomOffset(origin, 1.5));

            for (Entity entity : world.getNearbyEntities(origin, 10, 10, 10)) {
                if (!(entity instanceof LivingEntity living)) continue;
                if (entity.equals(shooter)) continue;
                living.damage(40.0);
                living.setFireTicks(400);
            }
        }, 4L);
    }

    private Location randomOffset(Location loc, double spread) {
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