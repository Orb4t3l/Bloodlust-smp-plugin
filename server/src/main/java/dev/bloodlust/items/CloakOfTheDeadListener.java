package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import dev.bloodlust.client.ModdedClientManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CloakOfTheDeadListener implements Listener {

    private final BloodLust plugin;
    private final CloakOfTheDead cloak;
    private final ModdedClientManager moddedClientManager;
    private final Map<UUID, Long> abilityCooldown;

    private static final long ABILITY_COOLDOWN_MS = 60000; // 60 second cooldown
    private static final int EFFECT_DURATION_TICKS = 300; // 15 seconds (20 ticks per second)
    private static final int EFFECT_RADIUS = 30;

    public CloakOfTheDeadListener(BloodLust plugin, CloakOfTheDead cloak, ModdedClientManager moddedClientManager) {
        this.plugin = plugin;
        this.cloak = cloak;
        this.moddedClientManager = moddedClientManager;
        this.abilityCooldown = new HashMap<>();
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();

        // Must be sneaking to activate
        if (!player.isSneaking()) {
            return;
        }

        // Check if player is wearing the Cloak of the Dead
        ItemStack chestplate = player.getInventory().getChestplate();
        if (!cloak.isCloakOfTheDead(chestplate)) {
            return;
        }

        // Modded players use custom keybind, allow normal drop
        if (moddedClientManager.isModdedPlayer(player)) {
            return; // Let the drop happen normally
        }

        // Cancel the drop and activate ability
        event.setCancelled(true);
        activateDeathsEmbrace(player);
    }

    /**
     * Called when a modded client triggers the ability via custom keybind
     */
    public void triggerAbilityFromClient(Player player) {
        // Check if player is wearing the Cloak of the Dead
        ItemStack chestplate = player.getInventory().getChestplate();
        if (cloak.isCloakOfTheDead(chestplate)) {
            activateDeathsEmbrace(player);
        }
    }

    private void activateDeathsEmbrace(Player wielder) {
        // Check cooldown
        long currentTime = System.currentTimeMillis();
        Long lastUse = abilityCooldown.get(wielder.getUniqueId());
        if (lastUse != null && (currentTime - lastUse) < ABILITY_COOLDOWN_MS) {
            long remainingSeconds = (ABILITY_COOLDOWN_MS - (currentTime - lastUse)) / 1000;
            wielder.sendMessage(Component.text("Death's Embrace on cooldown! ", NamedTextColor.RED)
                    .append(Component.text(remainingSeconds + "s remaining", NamedTextColor.GRAY)));
            return;
        }

        // Set cooldown
        abilityCooldown.put(wielder.getUniqueId(), currentTime);

        wielder.sendMessage(Component.text("You unleash Death's Embrace!", NamedTextColor.DARK_PURPLE));

        int affectedCount = 0;

        // Apply effects to all nearby players
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.equals(wielder)) {
                continue;
            }

            if (target.getWorld().equals(wielder.getWorld()) &&
                target.getLocation().distance(wielder.getLocation()) <= EFFECT_RADIUS) {

                // Apply Slowness IV (amplifier 3 = level 4)
                target.addPotionEffect(new PotionEffect(
                        PotionEffectType.SLOWNESS,
                        EFFECT_DURATION_TICKS,
                        3, // Slowness IV
                        false,
                        true,
                        true
                ));

                // Apply Blindness
                target.addPotionEffect(new PotionEffect(
                        PotionEffectType.BLINDNESS,
                        EFFECT_DURATION_TICKS,
                        0, // Blindness doesn't have levels
                        false,
                        true,
                        true
                ));

                target.sendMessage(Component.text("You feel death's cold embrace...", NamedTextColor.DARK_PURPLE));
                affectedCount++;
            }
        }

        if (affectedCount > 0) {
            wielder.sendMessage(Component.text("Affected " + affectedCount + " player(s) with Death's Embrace!", NamedTextColor.GRAY));
        } else {
            wielder.sendMessage(Component.text("No players in range.", NamedTextColor.GRAY));
        }
    }
}
