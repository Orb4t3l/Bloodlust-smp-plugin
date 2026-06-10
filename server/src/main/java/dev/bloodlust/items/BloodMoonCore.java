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

public class BloodMoonCore {

    private final BloodLust plugin;
    private final NamespacedKey coreKey;
    private final NamespacedKey recipeKey;

    public BloodMoonCore(BloodLust plugin) {
        this.plugin = plugin;
        this.coreKey = new NamespacedKey(plugin, "blood_moon_core");
        this.recipeKey = new NamespacedKey(plugin, "blood_moon_core_recipe");
    }

    public ItemStack createCore() {
        ItemStack item = new ItemStack(Material.HEART_OF_THE_SEA);
        ItemMeta meta = item.getItemMeta();

        // Set name
        meta.displayName(Component.text("Blood Moon Core", NamedTextColor.DARK_RED, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));

        // Set lore
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("A corrupted heart pulsing with", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("dark energy.", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("Right-click to summon a Blood Moon.", NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("If not night, time will skip to night.", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, true));
        meta.lore(lore);

        // Set custom model data for resource pack (allows fallback to vanilla texture if mod not installed)
        meta.setCustomModelData(2);

        // Mark as blood moon core
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(coreKey, PersistentDataType.BOOLEAN, true);

        // Remove enchantment glint (custom glow handled by client mod during bloodmoon)
        meta.setEnchantmentGlintOverride(false);

        item.setItemMeta(meta);
        return item;
    }

    public boolean isBloodMoonCore(ItemStack item) {
        if (item == null || item.getType() != Material.HEART_OF_THE_SEA) {
            return false;
        }
        if (!item.hasItemMeta()) {
            return false;
        }
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        return pdc.has(coreKey, PersistentDataType.BOOLEAN);
    }

    public NamespacedKey getCoreKey() {
        return coreKey;
    }

    public NamespacedKey getRecipeKey() {
        return recipeKey;
    }
}
