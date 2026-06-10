package dev.bloodlust.listeners;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;

public class MaceEnchantBlocker implements Listener {

    private final BloodLust plugin;

    public MaceEnchantBlocker(BloodLust plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPrepareEnchant(PrepareItemEnchantEvent event) {
        ItemStack item = event.getItem();

        // Block enchanting any mace
        if (item.getType() == Material.MACE) {
            event.setCancelled(true);
            Player player = event.getEnchanter();
            player.sendMessage(Component.text("Maces cannot be enchanted!", NamedTextColor.RED));
        }
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        ItemStack firstItem = event.getInventory().getFirstItem();
        ItemStack secondItem = event.getInventory().getSecondItem();
        ItemStack result = event.getResult();

        // Block if result is a mace with more enchantments than original
        if (result != null && result.getType() == Material.MACE) {
            // Check if this is an enchanting operation (not just renaming)
            if (firstItem != null && firstItem.getType() == Material.MACE) {
                int originalEnchants = firstItem.getEnchantments().size();
                int resultEnchants = result.getEnchantments().size();

                // If enchantments would be added, block it
                if (resultEnchants > originalEnchants) {
                    event.setResult(null);
                    return;
                }

                // Also check if any enchantment levels would increase
                for (var entry : result.getEnchantments().entrySet()) {
                    int originalLevel = firstItem.getEnchantmentLevel(entry.getKey());
                    if (entry.getValue() > originalLevel) {
                        event.setResult(null);
                        return;
                    }
                }
            }

            // Block combining two maces
            if (secondItem != null && secondItem.getType() == Material.MACE) {
                event.setResult(null);
            }
        }
    }
}
