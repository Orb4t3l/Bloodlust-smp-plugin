package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;

public class BloodboundShieldListener implements Listener {

    private final BloodLust plugin;
    private final BloodboundShield shield;

    public BloodboundShieldListener(BloodLust plugin, BloodboundShield shield) {
        this.plugin = plugin;
        this.shield = shield;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        // Check if player has bloodbound shield in either hand
        if (!hasBloodboundShield(player)) {
            return;
        }

        // Check for fire-related damage
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.FIRE ||
            cause == EntityDamageEvent.DamageCause.FIRE_TICK ||
            cause == EntityDamageEvent.DamageCause.LAVA ||
            cause == EntityDamageEvent.DamageCause.HOT_FLOOR) {
            event.setCancelled(true);
            // Also extinguish the player if they're on fire
            player.setFireTicks(0);
        }
    }

    public boolean hasBloodboundShield(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();

        return shield.isBloodboundShield(mainHand) || shield.isBloodboundShield(offHand);
    }
}
