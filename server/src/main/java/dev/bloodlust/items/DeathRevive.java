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

public class DeathRevive {

    private final BloodLust plugin;
    private final NamespacedKey deathReviveKey;
    private final NamespacedKey recipeKey;

    public DeathRevive(BloodLust plugin) {
        this.plugin = plugin;
        this.deathReviveKey = new NamespacedKey(plugin, "death_revive");
        this.recipeKey = new NamespacedKey(plugin, "death_revive_recipe");
    }

    public ItemStack createDeathRevive() {
        ItemStack item = new ItemStack(Material.BEACON);
        ItemMeta meta = item.getItemMeta();

        // Set name
        meta.displayName(Component.text("Death Revive", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));

        // Set lore
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("A powerful artifact infused with blood.", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Can bring back the death banned.", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("Right-click to open revive menu", NamedTextColor.YELLOW)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);

        // Mark as death revive
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(deathReviveKey, PersistentDataType.BOOLEAN, true);

        item.setItemMeta(meta);
        return item;
    }

    public boolean isDeathRevive(ItemStack item) {
        if (item == null || item.getType() != Material.BEACON) {
            return false;
        }
        if (!item.hasItemMeta()) {
            return false;
        }
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        return pdc.has(deathReviveKey, PersistentDataType.BOOLEAN);
    }

    public NamespacedKey getDeathReviveKey() {
        return deathReviveKey;
    }

    public NamespacedKey getRecipeKey() {
        return recipeKey;
    }
}
