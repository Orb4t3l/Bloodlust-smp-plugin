package dev.bloodlust.listeners;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Iterator;
import java.util.Set;

public class NetheriteArmorBlocker implements Listener {

    private final BloodLust plugin;

    private static final Set<Material> NETHERITE_ARMOR = Set.of(
            Material.NETHERITE_HELMET,
            Material.NETHERITE_CHESTPLATE,
            Material.NETHERITE_LEGGINGS,
            Material.NETHERITE_BOOTS
    );

    private static final Set<Material> DIAMOND_ARMOR = Set.of(
            Material.DIAMOND_HELMET,
            Material.DIAMOND_CHESTPLATE,
            Material.DIAMOND_LEGGINGS,
            Material.DIAMOND_BOOTS
    );

    public NetheriteArmorBlocker(BloodLust plugin) {
        this.plugin = plugin;
    }

    /**
     * Block netherite armor crafting via smithing table
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareSmithing(PrepareSmithingEvent event) {
        ItemStack result = event.getResult();
        if (result == null) {
            return;
        }

        // Check if the result is netherite armor
        if (NETHERITE_ARMOR.contains(result.getType())) {
            // Check if it's our custom item (Cloak of the Dead) - allow that
            if (plugin.getCloakOfTheDead() != null &&
                plugin.getCloakOfTheDead().isCloakOfTheDead(result)) {
                return;
            }

            // Block the crafting
            event.setResult(null);
        }
    }

    /**
     * Prevent taking netherite armor from smithing table result slot
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getInventory().getType() != InventoryType.SMITHING) {
            return;
        }

        // Check if clicking on result slot (slot 3 in smithing table in newer versions)
        if (event.getSlotType() == InventoryType.SlotType.RESULT) {
            ItemStack result = event.getCurrentItem();
            if (result != null && NETHERITE_ARMOR.contains(result.getType())) {
                // Check if it's our custom item
                if (plugin.getCloakOfTheDead() != null &&
                    plugin.getCloakOfTheDead().isCloakOfTheDead(result)) {
                    return;
                }

                event.setCancelled(true);
                if (event.getWhoClicked() instanceof Player player) {
                    player.sendMessage(Component.text("Netherite armor cannot be crafted!", NamedTextColor.RED));
                    player.sendMessage(Component.text("The Cloak of the Dead is the only netherite armor.", NamedTextColor.GRAY));
                }
            }
        }
    }

    /**
     * Remove netherite armor from chest loot
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLootGenerate(LootGenerateEvent event) {
        Iterator<ItemStack> iterator = event.getLoot().iterator();

        while (iterator.hasNext()) {
            ItemStack item = iterator.next();
            if (item != null && NETHERITE_ARMOR.contains(item.getType())) {
                // Remove netherite armor from loot
                iterator.remove();
            }
        }
    }
}
