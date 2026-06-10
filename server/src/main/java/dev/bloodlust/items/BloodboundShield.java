package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ShieldMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class BloodboundShield {

    private final BloodLust plugin;
    private final NamespacedKey shieldKey;

    public BloodboundShield(BloodLust plugin) {
        this.plugin = plugin;
        this.shieldKey = new NamespacedKey(plugin, "bloodbound_shield");
    }

    public ItemStack createShield() {
        ItemStack shield = new ItemStack(Material.SHIELD);
        ShieldMeta meta = (ShieldMeta) shield.getItemMeta();

        // Set name
        meta.displayName(Component.text("Bloodbound Shield", NamedTextColor.DARK_RED, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));

        // Set base color to black
        meta.setBaseColor(DyeColor.BLACK);

        // Add banner patterns for blood drop design
        List<Pattern> patterns = new ArrayList<>();
        patterns.add(new Pattern(DyeColor.RED, PatternType.RHOMBUS));        // Red Lozenge
        patterns.add(new Pattern(DyeColor.BLACK, PatternType.HALF_HORIZONTAL_BOTTOM)); // Black Per Fess Inverted
        patterns.add(new Pattern(DyeColor.RED, PatternType.CIRCLE));         // Red Roundel
        patterns.add(new Pattern(DyeColor.BLACK, PatternType.GRADIENT));     // Black Gradient
        meta.setPatterns(patterns);

        // Set lore
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("A shield bound by ancient blood magic.", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, true));
        lore.add(Component.text("Protects its wielder from cursed flames.", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, true));
        lore.add(Component.empty());
        lore.add(Component.text("Immunities:", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text(" ◆ Fire Damage", NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text(" ◆ Blood Effect", NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);

        // Make unbreakable
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP); // Hides banner pattern details

        // Mark as bloodbound shield
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(shieldKey, PersistentDataType.BOOLEAN, true);

        // Set custom model data for client-side texture
        meta.setCustomModelData(1);

        // Remove enchantment glint (custom glow handled by client mod during bloodmoon)
        meta.setEnchantmentGlintOverride(false);

        shield.setItemMeta(meta);

        return shield;
    }

    public boolean isBloodboundShield(ItemStack item) {
        if (item == null || item.getType() != Material.SHIELD) {
            return false;
        }
        if (!item.hasItemMeta()) {
            return false;
        }
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        return pdc.has(shieldKey, PersistentDataType.BOOLEAN);
    }

    public NamespacedKey getShieldKey() {
        return shieldKey;
    }
}
