package dev.bloodlust.listeners;

import dev.bloodlust.BloodLust;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class DragonEggListener implements Listener {

    private final BloodLust plugin;
    private final NamespacedKey healthKey;
    private final Set<UUID> playersWithHealthBonus;
    private BukkitTask checkerTask;

    private static final double HEALTH_BONUS = 20.0; // +10 hearts = +20 health
    private static final int EFFECT_DURATION_TICKS = 100; // 5 seconds, refreshed constantly

    public DragonEggListener(BloodLust plugin) {
        this.plugin = plugin;
        this.healthKey = new NamespacedKey(plugin, "dragon_egg_health");
        this.playersWithHealthBonus = new HashSet<>();

        startCheckerTask();
    }

    private void startCheckerTask() {
        checkerTask = new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    boolean hasDragonEgg = player.getInventory().contains(Material.DRAGON_EGG);

                    if (hasDragonEgg) {
                        applyHealthBonus(player);
                        applyDragonEggEffects(player);
                    } else {
                        removeHealthBonus(player);
                    }
                }
            }
        }.runTaskTimer(plugin, 20L, 20L); // Check every second
    }

    private void applyHealthBonus(Player player) {
        if (playersWithHealthBonus.contains(player.getUniqueId())) {
            return;
        }

        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            // Remove any existing dragon egg modifier first
            maxHealth.getModifiers().stream()
                    .filter(mod -> mod.getKey().equals(healthKey))
                    .forEach(maxHealth::removeModifier);

            // Add new modifier
            AttributeModifier modifier = new AttributeModifier(
                    healthKey,
                    HEALTH_BONUS,
                    AttributeModifier.Operation.ADD_NUMBER
            );
            maxHealth.addModifier(modifier);
            playersWithHealthBonus.add(player.getUniqueId());
        }
    }

    private void removeHealthBonus(Player player) {
        if (!playersWithHealthBonus.contains(player.getUniqueId())) {
            return;
        }

        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.getModifiers().stream()
                    .filter(mod -> mod.getKey().equals(healthKey))
                    .forEach(maxHealth::removeModifier);

            // Clamp current health if it exceeds new max
            if (player.getHealth() > maxHealth.getValue()) {
                player.setHealth(maxHealth.getValue());
            }
        }
        playersWithHealthBonus.remove(player.getUniqueId());
    }

    private void applyDragonEggEffects(Player player) {
        // Always apply Speed 1
        player.addPotionEffect(new PotionEffect(
                PotionEffectType.SPEED,
                EFFECT_DURATION_TICKS,
                0, // Speed 1 (0-indexed)
                false,
                true,
                true
        ));

        // Calculate strength level based on blood moon and blood level
        int strengthAmplifier;

        if (plugin.getBloodMoonManager().isBloodMoonActive()) {
            int blood = plugin.getBloodManager().getBlood(player);
            if (blood == 20) {
                strengthAmplifier = 2; // Strength 3 during blood moon with 20 blood
            } else {
                strengthAmplifier = 1; // Strength 2 during blood moon (base)
            }
        } else {
            strengthAmplifier = 0; // Strength 1 outside blood moon
        }

        player.addPotionEffect(new PotionEffect(
                PotionEffectType.STRENGTH,
                EFFECT_DURATION_TICKS,
                strengthAmplifier,
                false,
                true,
                true
        ));
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        // Check on next tick after player has fully joined
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Player player = event.getPlayer();
            if (player.isOnline() && player.getInventory().contains(Material.DRAGON_EGG)) {
                applyHealthBonus(player);
            }
        }, 5L);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        removeHealthBonus(player);
    }

    public void shutdown() {
        if (checkerTask != null) {
            checkerTask.cancel();
        }

        // Remove health bonus from all players
        for (Player player : Bukkit.getOnlinePlayers()) {
            removeHealthBonus(player);
        }
    }
}
