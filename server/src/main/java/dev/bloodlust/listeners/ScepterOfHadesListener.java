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
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerRiptideEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class ScepterOfHadesListener implements Listener {

    private final BloodLust plugin;
    private final ScepterOfHades scepter;
    private final Random random;

    private final Map<UUID, Long> ringCooldown = new HashMap<>();
    private final Set<UUID> chargingInLava = new HashSet<>();

    private BukkitTask fireResTask;

    private static final long RING_COOLDOWN_MS = 30000L;
    private static final int RING_RADIUS = 7;
    private static final double RING_DAMAGE = 20.0;
    private static final int FIRE_TICKS = 400;
    private static final double LAUNCH_POWER = 5.5;
    private static final long CHARGE_TICKS = 15L;

    public ScepterOfHadesListener(BloodLust plugin, ScepterOfHades scepter) {
        this.plugin = plugin;
        this.scepter = scepter;
        this.random = new Random();
        startFireResTask();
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

    // Lava riptide — right-click in lava starts a short charge then launches
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        if (!scepter.isScepterOfHades(player.getInventory().getItemInMainHand())) return;
        if (!isInLava(player)) return;
        if (chargingInLava.contains(player.getUniqueId())) return;

        event.setCancelled(true);
        chargingInLava.add(player.getUniqueId());

        // Particle charge-up so other players can see it
        new BukkitRunnable() {
            int tick = 0;
            @Override
            public void run() {
                if (!player.isOnline() || !scepter.isScepterOfHades(player.getInventory().getItemInMainHand())) {
                    chargingInLava.remove(player.getUniqueId());
                    cancel();
                    return;
                }
                player.getWorld().spawnParticle(Particle.FLAME, player.getLocation().add(0, 1, 0),
                        6, 0.3, 0.3, 0.3, 0.05);
                player.getWorld().spawnParticle(Particle.LAVA, player.getLocation().add(0, 1, 0),
                        2, 0.2, 0.2, 0.2, 0);
                if (++tick >= CHARGE_TICKS) {
                    cancel();
                    chargingInLava.remove(player.getUniqueId());
                    if (isInLava(player)) {
                        launchInLava(player);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    // Sneak + Drop to activate ring of fire, like the Reaper's Scythe
    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (!player.isSneaking()) return;
        if (!scepter.isScepterOfHades(event.getItemDrop().getItemStack())) return;

        event.setCancelled(true);
        activateRingOfFire(player);
    }

    // Boost the natural water/rain riptide
    @EventHandler
    public void onRiptide(PlayerRiptideEvent event) {
        if (!scepter.isScepterOfHades(event.getItem())) return;
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            Vector vel = player.getVelocity().multiply(2.2);
            vel.setY(Math.max(vel.getY(), 1.2));
            player.setVelocity(vel);
        }, 1L);
    }

    // Prevent throwing
    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof Trident trident)) return;
        if (!(trident.getShooter() instanceof Player player)) return;
        if (!scepter.isScepterOfHades(player.getInventory().getItemInMainHand())) return;
        event.setCancelled(true);
    }

    private void launchInLava(Player player) {
        Vector direction = player.getLocation().getDirection();
        direction.setY(Math.max(direction.getY(), 0.5));
        direction.multiply(LAUNCH_POWER);
        player.setVelocity(direction);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_1, 1.5f, 0.7f);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_3, 1.5f, 0.7f);
        player.getWorld().spawnParticle(Particle.FLAME, player.getLocation(), 30, 0.5, 0.5, 0.5, 0.1);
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
    }
}