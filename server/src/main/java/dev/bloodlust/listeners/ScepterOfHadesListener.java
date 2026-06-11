package dev.bloodlust.listeners;

import dev.bloodlust.BloodLust;
import dev.bloodlust.items.ScepterOfHades;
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
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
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
    private BukkitTask fireResTask;

    private static final long RING_COOLDOWN_MS = 30000L;
    private static final int RING_RADIUS = 7;
    private static final double RING_DAMAGE = 20.0;
    private static final int FIRE_TICKS = 400;

    public ScepterOfHadesListener(BloodLust plugin, ScepterOfHades scepter) {
        this.plugin = plugin;
        this.scepter = scepter;
        startFireResTask();
    }

    private void startFireResTask() {
        fireResTask = new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    ItemStack held = player.getInventory().getItemInMainHand();
                    if (scepter.isScepterOfHades(held)) {
                        player.addPotionEffect(new PotionEffect(
                                PotionEffectType.FIRE_RESISTANCE, 60, 0, false, false, false));
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 40L);
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        if (!scepter.isScepterOfHades(player.getInventory().getItemInMainHand())) return;

        Location feet = player.getLocation();
        boolean inLava = feet.getBlock().getType() == Material.LAVA
                || feet.clone().add(0, 1, 0).getBlock().getType() == Material.LAVA;

        if (!inLava) return;

        event.setCancelled(true);

        Vector direction = player.getLocation().getDirection();
        direction.setY(Math.max(direction.getY(), 0.4));
        direction.multiply(2.8);
        player.setVelocity(direction);

        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_1, 1.0f, 1.0f);
    }

    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!scepter.isScepterOfHades(player.getInventory().getItemInMainHand())) return;
        event.setDamage(event.getDamage() + 0.5);
    }

    public void triggerAbilityFromClient(Player player) {
        if (!scepter.isScepterOfHades(player.getInventory().getItemInMainHand())) return;

        long now = System.currentTimeMillis();
        Long last = ringCooldown.get(player.getUniqueId());
        if (last != null && (now - last) < RING_COOLDOWN_MS) {
            long remaining = (RING_COOLDOWN_MS - (now - last)) / 1000;
            player.sendActionBar(net.kyori.adventure.text.Component.text(
                    "Ring of Hellfire: " + remaining + "s", net.kyori.adventure.text.format.NamedTextColor.RED));
            return;
        }

        ringCooldown.put(player.getUniqueId(), now);
        activateRingOfFire(player);
    }

    private void activateRingOfFire(Player player) {
        Location center = player.getLocation();
        World world = center.getWorld();
        if (world == null) return;

        world.playSound(center, Sound.ENTITY_BLAZE_SHOOT, 1.5f, 0.5f);
        world.playSound(center, Sound.BLOCK_FIRE_EXTINGUISH, 1.5f, 0.3f);

        // Damage all entities within radius, uses raw damage to bypass fire resistance
        for (Entity entity : world.getNearbyEntities(center, RING_RADIUS, RING_RADIUS, RING_RADIUS)) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (entity.equals(player)) continue;
            double dist = entity.getLocation().distance(center);
            if (dist <= RING_RADIUS) {
                living.damage(RING_DAMAGE);
                living.setFireTicks(FIRE_TICKS);
            }
        }

        // Spawn ring particles — expands outward over 10 ticks for visual impact
        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                double radius = RING_RADIUS * ((tick + 1) / 10.0);
                for (int angle = 0; angle < 360; angle += 8) {
                    double rad = Math.toRadians(angle);
                    double x = center.getX() + radius * Math.cos(rad);
                    double z = center.getZ() + radius * Math.sin(rad);
                    Location loc = new Location(world, x, center.getY() + 0.1, z);
                    world.spawnParticle(Particle.FLAME, loc, 4, 0, 0.4, 0, 0.02);
                    world.spawnParticle(Particle.LAVA, loc, 1, 0, 0, 0, 0);
                }
                tick++;
                if (tick >= 10) cancel();
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    public void shutdown() {
        if (fireResTask != null) fireResTask.cancel();
    }
}