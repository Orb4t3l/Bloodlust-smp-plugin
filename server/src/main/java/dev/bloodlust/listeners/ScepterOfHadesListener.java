package dev.bloodlust.listeners;

import dev.bloodlust.BloodLust;
import dev.bloodlust.items.ScepterOfHades;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerRiptideEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ScepterOfHadesListener implements Listener {

    private final BloodLust plugin;
    private final ScepterOfHades scepter;

    private final Map<UUID, Long> ringCooldown = new HashMap<>();
    private final Map<UUID, Long> chargeDamageCooldown = new HashMap<>();
    private final java.util.Set<UUID> currentlyCharging = new java.util.HashSet<>();
    private final Map<UUID, Long> lastLaunchTime = new HashMap<>();
    private BukkitTask fireResTask;
    private BukkitTask chargeAuraTask;

    private static final long RING_COOLDOWN_MS = 30000L;
    private static final int RING_RADIUS = 7;
    private static final double RING_DAMAGE = 20.0;
    private static final int FIRE_TICKS = 400;

    private static final double MAX_TICK_VELOCITY = 4.0;
    private static final double INITIAL_LIFT = 1.5;
    private static final int FLIGHT_DURATION_TICKS = 140;
    private static final int GROUND_CHECK_GRACE_TICKS = 6;
    private static final long LAUNCH_GUARD_MS = 500L;

    private static final int CHARGE_RADIUS = 4;
    private static final double CHARGE_DAMAGE = 1.5;
    private static final int CHARGE_FIRE_TICKS = 60;
    private static final long CHARGE_DAMAGE_INTERVAL_MS = 500L;

    public ScepterOfHadesListener(BloodLust plugin, ScepterOfHades scepter) {
        this.plugin = plugin;
        this.scepter = scepter;
        startFireResTask();
        startChargeAuraTask();
    }

    private void startFireResTask() {
        fireResTask = new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (scepter.isScepterOfHades(player.getInventory().getItemInMainHand())) {
                        player.addPotionEffect(new PotionEffect(
                                PotionEffectType.FIRE_RESISTANCE, 60, 0, false, false, false));
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 40L);
    }

    private void startChargeAuraTask() {
        chargeAuraTask = new BukkitRunnable() {
            double angle = 0;

            @Override
            public void run() {
                angle += 18;
                for (Player player : Bukkit.getOnlinePlayers()) {
                    UUID id = player.getUniqueId();
                    boolean charging = isChargingScepter(player);

                    if (charging) {
                        currentlyCharging.add(id);
                        drawChargeRing(player, angle);
                        damageNearbyEntities(player);
                    } else if (currentlyCharging.remove(id)) {
                        launchPlayer(player);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    private boolean isChargingScepter(Player player) {
        return player.isHandRaised()
                && scepter.isScepterOfHades(player.getInventory().getItemInMainHand())
                && isInLava(player);
    }

    private void drawChargeRing(Player player, double baseAngle) {
        Location center = player.getLocation();
        World world = center.getWorld();
        if (world == null) return;

        for (int i = 0; i < 360; i += 18) {
            double rad = Math.toRadians(i + baseAngle);
            double x = center.getX() + CHARGE_RADIUS * Math.cos(rad);
            double z = center.getZ() + CHARGE_RADIUS * Math.sin(rad);
            Location loc = new Location(world, x, center.getY() + 0.1, z);
            world.spawnParticle(Particle.FLAME, loc, 2, 0, 0.3, 0, 0.01);
            world.spawnParticle(Particle.LAVA, loc, 1, 0, 0, 0, 0);
        }

        world.spawnParticle(Particle.SOUL_FIRE_FLAME, center.clone().add(0, 1, 0), 6, 0.3, 0.5, 0.3, 0.02);
        world.spawnParticle(Particle.SMALL_FLAME, center, 10, 0.6, 0.2, 0.6, 0.01);
        world.spawnParticle(Particle.LARGE_SMOKE, center.clone().add(0, 0.2, 0), 3, 0.4, 0.1, 0.4, 0.01);
    }

    private void damageNearbyEntities(Player player) {
        long now = System.currentTimeMillis();
        Location center = player.getLocation();
        World world = center.getWorld();
        if (world == null) return;

        for (Entity entity : world.getNearbyEntities(center, CHARGE_RADIUS, CHARGE_RADIUS, CHARGE_RADIUS)) {
            if (entity.equals(player)) continue;
            if (!(entity instanceof LivingEntity living)) continue;
            if (entity.getLocation().distance(center) > CHARGE_RADIUS) continue;

            UUID id = entity.getUniqueId();
            Long last = chargeDamageCooldown.get(id);
            if (last != null && (now - last) < CHARGE_DAMAGE_INTERVAL_MS) continue;

            chargeDamageCooldown.put(id, now);
            living.damage(CHARGE_DAMAGE, player);
            living.setFireTicks(Math.max(living.getFireTicks(), CHARGE_FIRE_TICKS));
        }
    }

    @EventHandler
    public void onRiptide(PlayerRiptideEvent event) {
        if (!scepter.isScepterOfHades(event.getItem())) return;
        Player player = event.getPlayer();

        if (!isInLava(player)) {
            event.setCancelled(true);
            return;
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> launchPlayer(player), 1L);
    }

    private void drawFlightAura(Player player, double baseAngle) {
        Location center = player.getLocation().add(0, 1, 0);
        World world = center.getWorld();
        if (world == null) return;

        for (int i = 0; i < 360; i += 45) {
            double rad = Math.toRadians(i + baseAngle);
            double x = center.getX() + 1.1 * Math.cos(rad);
            double z = center.getZ() + 1.1 * Math.sin(rad);
            Location loc = new Location(world, x, center.getY(), z);
            world.spawnParticle(Particle.FLAME, loc, 1, 0, 0, 0, 0);
            world.spawnParticle(Particle.LAVA, loc, 1, 0, 0, 0, 0);
        }

        world.spawnParticle(Particle.SOUL_FIRE_FLAME, center, 3, 0.4, 0.4, 0.4, 0.02);
    }

    private void launchPlayer(Player player) {
        long now = System.currentTimeMillis();
        Long last = lastLaunchTime.get(player.getUniqueId());
        if (last != null && (now - last) < LAUNCH_GUARD_MS) return;
        lastLaunchTime.put(player.getUniqueId(), now);

        Vector initialDirection = player.getLocation().getDirection().normalize();
        Vector initial = initialDirection.multiply(MAX_TICK_VELOCITY);
        initial.setY(Math.max(initial.getY(), INITIAL_LIFT));
        player.setVelocity(initial);

        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_1, 2.0f, 0.5f);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_3, 2.0f, 0.5f);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.7f);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 1.4f);

        Location launchLoc = player.getLocation();
        player.getWorld().spawnParticle(Particle.FLAME, launchLoc, 150, 0.8, 0.8, 0.8, 0.22);
        player.getWorld().spawnParticle(Particle.LAVA, launchLoc, 45, 0.5, 0.3, 0.5, 0);
        player.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, launchLoc, 70, 0.6, 1.0, 0.6, 0.12);
        player.getWorld().spawnParticle(Particle.LARGE_SMOKE, launchLoc, 50, 0.6, 0.4, 0.6, 0.06);
        player.getWorld().spawnParticle(Particle.EXPLOSION, launchLoc, 3, 0.3, 0.3, 0.3, 0);
        player.getWorld().spawnParticle(Particle.LAVA, launchLoc.clone().add(0, 1, 0), 20, 0.4, 0.4, 0.4, 0);
        player.getWorld().spawnParticle(Particle.SMALL_FLAME, launchLoc, 40, 0.7, 0.3, 0.7, 0.05);

        new BukkitRunnable() {
            int ticks = 0;
            double angle = 0;

            @Override
            public void run() {
                boolean groundedAfterGrace = ticks >= GROUND_CHECK_GRACE_TICKS && player.isOnGround();
                if (!player.isOnline() || groundedAfterGrace || ticks >= FLIGHT_DURATION_TICKS) {
                    cancel();
                    return;
                }

                Vector direction = player.getLocation().getDirection().normalize();
                Vector thrust = direction.multiply(MAX_TICK_VELOCITY);
                player.setVelocity(thrust);

                angle += 25;
                drawFlightAura(player, angle);

                player.getWorld().spawnParticle(Particle.FLAME, player.getLocation(), 16, 0.3, 0.3, 0.3, 0.04);
                player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation(), 10, 0.2, 0.2, 0.2, 0.02);
                player.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, player.getLocation(), 8, 0.2, 0.2, 0.2, 0.02);
                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (!player.isSneaking()) return;
        if (!scepter.isScepterOfHades(event.getItemDrop().getItemStack())) return;

        event.setCancelled(true);
        activateRingOfFire(player);
    }

    private boolean isInLava(Player player) {
        Location loc = player.getLocation();
        return loc.getBlock().getType() == Material.LAVA
                || loc.clone().add(0, 1, 0).getBlock().getType() == Material.LAVA
                || loc.clone().add(0, 0.5, 0).getBlock().getType() == Material.LAVA;
    }

    private void activateRingOfFire(Player player) {
        long now = System.currentTimeMillis();
        Long last = ringCooldown.get(player.getUniqueId());
        if (last != null && (now - last) < RING_COOLDOWN_MS) {
            long remaining = (RING_COOLDOWN_MS - (now - last)) / 1000;
            player.sendActionBar(Component.text("Ring of Hellfire: " + remaining + "s", NamedTextColor.RED));
            return;
        }

        ringCooldown.put(player.getUniqueId(), now);
        Location center = player.getLocation();
        World world = center.getWorld();
        if (world == null) return;

        world.playSound(center, Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.5f);
        world.playSound(center, Sound.BLOCK_FIRE_EXTINGUISH, 1.5f, 0.3f);

        for (Entity entity : world.getNearbyEntities(center, RING_RADIUS, RING_RADIUS, RING_RADIUS)) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (entity.equals(player)) continue;
            if (entity.getLocation().distance(center) <= RING_RADIUS) {
                living.damage(RING_DAMAGE);
                living.setFireTicks(FIRE_TICKS);
            }
        }

        new BukkitRunnable() {
            int tick = 0;
            @Override
            public void run() {
                double radius = RING_RADIUS * ((tick + 1) / 10.0);
                for (int angle = 0; angle < 360; angle += 8) {
                    double rad = Math.toRadians(angle);
                    Location loc = new Location(world,
                            center.getX() + radius * Math.cos(rad),
                            center.getY() + 0.1,
                            center.getZ() + radius * Math.sin(rad));
                    world.spawnParticle(Particle.FLAME, loc, 4, 0, 0.4, 0, 0.02);
                    world.spawnParticle(Particle.LAVA, loc, 1, 0, 0, 0, 0);
                }
                if (++tick >= 10) cancel();
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void shutdown() {
        if (fireResTask != null) fireResTask.cancel();
        if (chargeAuraTask != null) chargeAuraTask.cancel();
    }
}