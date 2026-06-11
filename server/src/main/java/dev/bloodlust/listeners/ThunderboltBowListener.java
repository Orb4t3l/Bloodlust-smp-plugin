package dev.bloodlust.listeners;

import dev.bloodlust.BloodLust;
import dev.bloodlust.items.ThunderboltBow;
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
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class ThunderboltBowListener implements Listener {

    private final BloodLust plugin;
    private final ThunderboltBow bow;
    private final Random random;

    private final Map<UUID, Integer> entityHitStreak = new HashMap<>();

    private static final int STREAK_REQUIRED = 4;
    private static final int EFFECT_DURATION_TICKS = 200;
    private static final int EFFECT_AMPLIFIER = 4;

    private static final List<PotionEffectType> HARSH_EFFECTS = List.of(
            PotionEffectType.WITHER,
            PotionEffectType.POISON,
            PotionEffectType.BLINDNESS,
            PotionEffectType.SLOWNESS,
            PotionEffectType.WEAKNESS,
            PotionEffectType.NAUSEA,
            PotionEffectType.HUNGER,
            PotionEffectType.LEVITATION,
            PotionEffectType.MINING_FATIGUE
    );

    public ThunderboltBowListener(BloodLust plugin, ThunderboltBow bow) {
        this.plugin = plugin;
        this.bow = bow;
        this.random = new Random();
    }

    @EventHandler
    public void onEntityShootBow(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!bow.isThunderboltBow(event.getBow())) return;
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) return;

        arrow.getPersistentDataContainer().set(
                bow.getThunderArrowKey(),
                PersistentDataType.BOOLEAN,
                true
        );
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (!arrow.getPersistentDataContainer().has(bow.getThunderArrowKey(), PersistentDataType.BOOLEAN)) return;
        if (!(arrow.getShooter() instanceof Player shooter)) return;

        UUID id = shooter.getUniqueId();

        if (!(event.getHitEntity() instanceof LivingEntity target)) {
            entityHitStreak.put(id, 0);
            return;
        }

        int streak = entityHitStreak.getOrDefault(id, 0);

        if (streak >= STREAK_REQUIRED) {
            applyThunderbolt(target, arrow.getLocation(), shooter);
            entityHitStreak.put(id, 0);
        } else {
            entityHitStreak.put(id, streak + 1);
        }
    }

    private void applyThunderbolt(LivingEntity target, Location origin, Player shooter) {
        World world = origin.getWorld();
        if (world == null) return;

        PotionEffectType effectType = HARSH_EFFECTS.get(random.nextInt(HARSH_EFFECTS.size()));
        target.addPotionEffect(new PotionEffect(effectType, EFFECT_DURATION_TICKS, EFFECT_AMPLIFIER, false, true, true));

        world.strikeLightning(target.getLocation());

        plugin.getServer().getScheduler().runTaskLater(plugin, () ->
                world.strikeLightning(target.getLocation()), 3L);
    }
//        World world = origin.getWorld();
//        if (world == null) return;
//
//        world.strikeLightning(origin);
//
//        plugin.getServer().getScheduler().runTaskLater(plugin, () ->
//                world.strikeLightning(offset(origin, 1.5)), 2L);
//
//        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
//            world.strikeLightning(offset(origin, 1.5));
//            for (Entity entity : world.getNearbyEntities(origin, 10, 10, 10)) {
//                if (entity instanceof LivingEntity living && !entity.equals(shooter)) {
//                    living.damage(40.0);
//                    living.setFireTicks(400);
//                }
//            }
//        }, 4L);
//    }
//
//    private Location offset(Location loc, double spread) {
//        return loc.clone().add(
//                (random.nextDouble() - 0.5) * spread * 2,
//                0,
//                (random.nextDouble() - 0.5) * spread * 2
//        );
//    }


}