package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import dev.bloodlust.client.ModdedClientManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class BloodlustBladeListener implements Listener {

    private final BloodLust plugin;
    private final BloodlustBlade blade;
    private final ModdedClientManager moddedClientManager;
    private BloodboundShield shield;
    private final Set<UUID> playersWithBloodEffect;
    private final Map<UUID, Long> bloodEffectCooldown;
    private static final long BLOOD_EFFECT_COOLDOWN_MS = 30000; // 30 second cooldown
    private static final int BLOOD_EFFECT_DURATION_TICKS = 100; // 5 seconds
    private static final double BLOOD_EFFECT_DAMAGE = 1.0; // Half heart per tick interval
    private static final int BLOOD_EFFECT_INTERVAL_TICKS = 10; // Damage every 0.5 seconds

    public BloodlustBladeListener(BloodLust plugin, BloodlustBlade blade, ModdedClientManager moddedClientManager) {
        this.plugin = plugin;
        this.blade = blade;
        this.moddedClientManager = moddedClientManager;
        this.playersWithBloodEffect = new HashSet<>();
        this.bloodEffectCooldown = new HashMap<>();
    }

    public void setBloodboundShield(BloodboundShield shield) {
        this.shield = shield;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        // Check if killer used bloodlust blade
        if (killer != null) {
            ItemStack weapon = killer.getInventory().getItemInMainHand();
            if (blade.isBloodlustBlade(weapon)) {
                int currentKills = blade.getKillCount(weapon);
                if (currentKills >= BloodlustBlade.MAX_SHARPNESS) {
                    killer.sendMessage(Component.text("Your Bloodlust Blade has reached maximum power!", NamedTextColor.DARK_RED));
                } else {
                    blade.incrementKillCount(weapon);
                    int newKills = blade.getKillCount(weapon);
                    killer.sendMessage(Component.text("Your Bloodlust Blade absorbs the soul... ", NamedTextColor.DARK_RED)
                            .append(Component.text("Sharpness increased to " + newKills + "!", NamedTextColor.RED)));
                }
            }
        }

        // Reset sharpness if victim has bloodlust blade in inventory
        for (ItemStack item : victim.getInventory().getContents()) {
            if (blade.isBloodlustBlade(item)) {
                blade.resetKillCount(item);
                victim.sendMessage(Component.text("Your Bloodlust Blade's power fades with your death...", NamedTextColor.DARK_RED));
            }
        }

        // Also check offhand
        if (blade.isBloodlustBlade(victim.getInventory().getItemInOffHand())) {
            blade.resetKillCount(victim.getInventory().getItemInOffHand());
        }
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        ItemStack mainHand = event.getOffHandItem(); // This is what WAS in main hand (being swapped to offhand)
        ItemStack offHand = event.getMainHandItem(); // This is what WAS in offhand (being swapped to main hand)

        // Check if player is holding bloodlust blade in main hand before swap
        if (blade.isBloodlustBlade(mainHand)) {
            // Modded players use custom keybind, allow normal swap
            if (moddedClientManager.isModdedPlayer(player)) {
                return; // Let the swap happen normally
            }
            event.setCancelled(true);
            activateBloodEffect(player);
        }
    }

    /**
     * Called when a modded client triggers the ability via custom keybind
     */
    public void triggerAbilityFromClient(Player player) {
        // Check if player is holding bloodlust blade in main hand
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        if (blade.isBloodlustBlade(mainHand)) {
            activateBloodEffect(player);
        }
    }

    private void activateBloodEffect(Player wielder) {
        // Check cooldown
        long currentTime = System.currentTimeMillis();
        Long lastUse = bloodEffectCooldown.get(wielder.getUniqueId());
        if (lastUse != null && (currentTime - lastUse) < BLOOD_EFFECT_COOLDOWN_MS) {
            long remainingSeconds = (BLOOD_EFFECT_COOLDOWN_MS - (currentTime - lastUse)) / 1000;
            wielder.sendMessage(Component.text("Blood Effect on cooldown! ", NamedTextColor.RED)
                    .append(Component.text(remainingSeconds + "s remaining", NamedTextColor.GRAY)));
            return;
        }

        // Set cooldown
        bloodEffectCooldown.put(wielder.getUniqueId(), currentTime);

        wielder.sendMessage(Component.text("You unleash the Blood Effect!", NamedTextColor.DARK_RED));

        // Apply blood effect to all nearby players
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.equals(wielder)) {
                continue;
            }
            if (target.getWorld().equals(wielder.getWorld()) &&
                target.getLocation().distance(wielder.getLocation()) <= 10) {
                applyBloodEffect(target, wielder);
            }
        }
    }

    private void applyBloodEffect(Player target, Player wielder) {
        if (playersWithBloodEffect.contains(target.getUniqueId())) {
            return; // Already affected
        }

        // Check if target has Bloodbound Shield - immune to blood effect
        if (shield != null && hasBloodboundShield(target)) {
            target.sendMessage(Component.text("Your Bloodbound Shield protects you from the blood effect!", NamedTextColor.GOLD));
            return;
        }

        playersWithBloodEffect.add(target.getUniqueId());
        target.sendMessage(Component.text("You feel your blood boiling!", NamedTextColor.DARK_RED));

        new BukkitRunnable() {
            int ticksElapsed = 0;

            @Override
            public void run() {
                if (ticksElapsed >= BLOOD_EFFECT_DURATION_TICKS || !target.isOnline()) {
                    playersWithBloodEffect.remove(target.getUniqueId());
                    if (target.isOnline()) {
                        target.sendMessage(Component.text("The blood effect fades...", NamedTextColor.GRAY));
                    }
                    this.cancel();
                    return;
                }

                // Apply damage but don't kill (minimum 1 HP)
                double currentHealth = target.getHealth();
                if (currentHealth > 1.0) {
                    double newHealth = Math.max(1.0, currentHealth - BLOOD_EFFECT_DAMAGE);
                    target.setHealth(newHealth);
                    // Visual feedback
                    target.damage(0); // Triggers hurt animation without actual damage
                }

                ticksElapsed += BLOOD_EFFECT_INTERVAL_TICKS;
            }
        }.runTaskTimer(plugin, 0, BLOOD_EFFECT_INTERVAL_TICKS);
    }

    public boolean hasBloodEffect(Player player) {
        return playersWithBloodEffect.contains(player.getUniqueId());
    }

    public Set<UUID> getPlayersWithBloodEffect() {
        return playersWithBloodEffect;
    }

    private boolean hasBloodboundShield(Player player) {
        if (shield == null) {
            return false;
        }
        return shield.isBloodboundShield(player.getInventory().getItemInMainHand()) ||
               shield.isBloodboundShield(player.getInventory().getItemInOffHand());
    }
}
