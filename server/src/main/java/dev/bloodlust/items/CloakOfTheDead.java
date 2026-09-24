package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import io.papermc.paper.datacomponent.item.Equippable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.components.EquippableComponent;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class CloakOfTheDead {

    private final BloodLust plugin;
    private final NamespacedKey cloakKey;

    public CloakOfTheDead(BloodLust plugin) {
        this.plugin = plugin;
        this.cloakKey = new NamespacedKey(plugin, "cloak_of_the_dead");
    }

    public ItemStack createCloak() {
        ItemStack cloak = new ItemStack(Material.NETHERITE_CHESTPLATE);
        ArmorMeta meta = (ArmorMeta) cloak.getItemMeta();
        meta.setEquippable((EquippableComponent) Equippable.equippable(EquipmentSlot.CHEST)
                .assetId(new NamespacedKey("bloodlust", "cloak_of_the_dead"))
                .build());

        // Set name
        meta.displayName(Component.text("Cloak of the Dead", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));

        // Set armor trim - Netherite material with Eye pattern
        ArmorTrim trim = new ArmorTrim(TrimMaterial.NETHERITE, TrimPattern.EYE);
        meta.setTrim(trim);

        // Make unbreakable
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        meta.setCustomModelData(1);

        // Set lore
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Protection IV", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Unbreaking III", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Mending", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("A chestplate worn by the dead.", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, true));
        lore.add(Component.text("Its dark power spreads fear and blindness.", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, true));
        lore.add(Component.empty());
        lore.add(Component.text("[Sneak + Drop] ", NamedTextColor.YELLOW)
                .decoration(TextDecoration.ITALIC, false)
                .append(Component.text("Death's Embrace", NamedTextColor.DARK_PURPLE)));
        lore.add(Component.text("  Inflicts Slowness IV & Blindness", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("  on nearby players for 15s", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);

        // Hide enchantments (we show them in lore)
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

        // Mark as cloak of the dead
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(cloakKey, PersistentDataType.BOOLEAN, true);

        cloak.setItemMeta(meta);

        // Add enchantments (maxed out netherite chestplate)
        cloak.addUnsafeEnchantment(Enchantment.PROTECTION, 4);
        cloak.addUnsafeEnchantment(Enchantment.UNBREAKING, 3);
        cloak.addUnsafeEnchantment(Enchantment.MENDING, 1);

        return cloak;
    }

    public boolean isCloakOfTheDead(ItemStack item) {
        if (item == null || item.getType() != Material.NETHERITE_CHESTPLATE) {
            return false;
        }
        if (!item.hasItemMeta()) {
            return false;
        }
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        return pdc.has(cloakKey, PersistentDataType.BOOLEAN);
    }

    public NamespacedKey getCloakKey() {
        return cloakKey;
    }
}
