package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class ReapersScythe {

    private final BloodLust plugin;
    private final NamespacedKey scytheKey;

    public ReapersScythe(BloodLust plugin) {
        this.plugin = plugin;
        this.scytheKey = new NamespacedKey(plugin, "reapers_scythe");
    }

    public ItemStack createScythe() {
        ItemStack scythe = new ItemStack(Material.NETHERITE_AXE);
        ItemMeta meta = scythe.getItemMeta();

        // Set name
        meta.displayName(Component.text("Reaper's Scythe", NamedTextColor.DARK_GRAY, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));

        // Set lore
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Sharpness V", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Efficiency V", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Unbreaking III", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Mending", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("The weapon of Death itself.", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, true));
        lore.add(Component.text("Darkness follows wherever it goes.", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, true));
        lore.add(Component.empty());
        lore.add(Component.text("Passive: ", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)
                .append(Component.text("Aura of Darkness", NamedTextColor.DARK_PURPLE)));
        lore.add(Component.text("  Nearby players receive Darkness", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("[Sneak + Drop] ", NamedTextColor.YELLOW)
                .decoration(TextDecoration.ITALIC, false)
                .append(Component.text("Sculk Corruption", NamedTextColor.DARK_AQUA)));
        lore.add(Component.text("  Corrupts nearby ground into Sculk", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);

        // Make unbreakable
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

        // Mark as reaper's scythe
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(scytheKey, PersistentDataType.BOOLEAN, true);

        // Set custom model data for client-side texture
        meta.setCustomModelData(1);

        // Remove enchantment glint (custom glow handled by client mod during bloodmoon)
        meta.setEnchantmentGlintOverride(false);

        scythe.setItemMeta(meta);

        // Add enchantments (maxed out netherite axe)
        scythe.addUnsafeEnchantment(Enchantment.SHARPNESS, 5);
        scythe.addUnsafeEnchantment(Enchantment.EFFICIENCY, 5);
        scythe.addUnsafeEnchantment(Enchantment.UNBREAKING, 3);
        scythe.addUnsafeEnchantment(Enchantment.MENDING, 1);

        return scythe;
    }

    public boolean isReapersScythe(ItemStack item) {
        if (item == null || item.getType() != Material.NETHERITE_AXE) {
            return false;
        }
        if (!item.hasItemMeta()) {
            return false;
        }
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        return pdc.has(scytheKey, PersistentDataType.BOOLEAN);
    }

    public NamespacedKey getScytheKey() {
        return scytheKey;
    }
}
