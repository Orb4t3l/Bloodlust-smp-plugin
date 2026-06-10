package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class BloodBottle {

    private final BloodLust plugin;
    private final NamespacedKey bloodBottleKey;
    private final NamespacedKey recipeKey;

    public BloodBottle(BloodLust plugin) {
        this.plugin = plugin;
        this.bloodBottleKey = new NamespacedKey(plugin, "blood_bottle");
        this.recipeKey = new NamespacedKey(plugin, "blood_bottle_recipe");
    }

    public ItemStack createBottle() {
        ItemStack bottle = new ItemStack(Material.OMINOUS_BOTTLE);
        ItemMeta meta = bottle.getItemMeta();

        // Set name
        meta.displayName(Component.text("Blood Bottle", NamedTextColor.DARK_RED)
                .decoration(TextDecoration.ITALIC, false));

        // Set lore
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("A bottle filled with blood.", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Drink to restore your blood count.", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("Right-click to drink", NamedTextColor.YELLOW)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);

        // Set custom model data for resource pack (allows fallback to vanilla texture if mod not installed)
        meta.setCustomModelData(1);

        // Mark as blood bottle
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(bloodBottleKey, PersistentDataType.BOOLEAN, true);

        // Remove enchantment glint (custom glow handled by client mod during bloodmoon)
        meta.setEnchantmentGlintOverride(false);

        bottle.setItemMeta(meta);
        return bottle;
    }

    public boolean isBloodBottle(ItemStack item) {
        if (item == null || item.getType() != Material.OMINOUS_BOTTLE) {
            return false;
        }
        if (!item.hasItemMeta()) {
            return false;
        }
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        return pdc.has(bloodBottleKey, PersistentDataType.BOOLEAN);
    }

    public NamespacedKey getBloodBottleKey() {
        return bloodBottleKey;
    }

    public NamespacedKey getRecipeKey() {
        return recipeKey;
    }
}
