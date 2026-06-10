package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class BloodlustBlade {

    public static final int MAX_SHARPNESS = 8;

    private final BloodLust plugin;
    private final NamespacedKey bladeKey;
    private final NamespacedKey killCountKey;

    public BloodlustBlade(BloodLust plugin) {
        this.plugin = plugin;
        this.bladeKey = new NamespacedKey(plugin, "bloodlust_blade");
        this.killCountKey = new NamespacedKey(plugin, "bloodlust_blade_kills");
    }

    public ItemStack createBlade() {
        ItemStack blade = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = blade.getItemMeta();

        // Set name
        meta.displayName(Component.text("Bloodlust Blade", NamedTextColor.DARK_RED, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));

        // Set lore
        updateLore(meta, 0);

        // Make unbreakable and hide enchantments (we'll show them in lore)
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

        // Mark as bloodlust blade
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(bladeKey, PersistentDataType.BOOLEAN, true);
        pdc.set(killCountKey, PersistentDataType.INTEGER, 0);

        // Set custom model data for client-side texture
        meta.setCustomModelData(1);

        // Remove enchantment glint (custom glow handled by client mod during bloodmoon)
        meta.setEnchantmentGlintOverride(false);

        blade.setItemMeta(meta);

        // Add enchantments (maxed out netherite sword except sharpness and no knockback)
        blade.addUnsafeEnchantment(Enchantment.FIRE_ASPECT, 2);
        blade.addUnsafeEnchantment(Enchantment.LOOTING, 3);
        blade.addUnsafeEnchantment(Enchantment.SWEEPING_EDGE, 3);
        blade.addUnsafeEnchantment(Enchantment.UNBREAKING, 3);
        blade.addUnsafeEnchantment(Enchantment.MENDING, 1);

        return blade;
    }

    public boolean isBloodlustBlade(ItemStack item) {
        if (item == null || item.getType() != Material.NETHERITE_SWORD) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        return pdc.has(bladeKey, PersistentDataType.BOOLEAN);
    }

    public int getKillCount(ItemStack item) {
        if (!isBloodlustBlade(item)) {
            return 0;
        }
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        Integer kills = pdc.get(killCountKey, PersistentDataType.INTEGER);
        return kills != null ? kills : 0;
    }

    public void incrementKillCount(ItemStack item) {
        if (!isBloodlustBlade(item)) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        int currentKills = getKillCount(item);
        int newKills = currentKills + 1;

        pdc.set(killCountKey, PersistentDataType.INTEGER, newKills);

        // Update sharpness level (cap at MAX_SHARPNESS)
        int sharpnessLevel = Math.min(newKills, MAX_SHARPNESS);

        // Update lore
        updateLore(meta, newKills);

        item.setItemMeta(meta);

        // Update sharpness enchantment
        if (sharpnessLevel > 0) {
            item.addUnsafeEnchantment(Enchantment.SHARPNESS, sharpnessLevel);
        }
    }

    public void resetKillCount(ItemStack item) {
        if (!isBloodlustBlade(item)) {
            return;
        }

        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(killCountKey, PersistentDataType.INTEGER, 0);

        // Update lore
        updateLore(meta, 0);

        item.setItemMeta(meta);

        // Remove sharpness enchantment
        item.removeEnchantment(Enchantment.SHARPNESS);
    }

    private void updateLore(ItemMeta meta, int killCount) {
        List<Component> lore = new ArrayList<>();

        // Enchantments section (displayed manually for proper formatting)
        int sharpnessLevel = Math.min(killCount, MAX_SHARPNESS);
        if (sharpnessLevel > 0) {
            lore.add(Component.text("Sharpness " + toRoman(sharpnessLevel), NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false));
        }
        lore.add(Component.text("Fire Aspect II", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Looting III", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Sweeping Edge III", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Unbreaking III", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Mending", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));

        lore.add(Component.empty());
        lore.add(Component.text("A blade forged in blood.", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, true));
        lore.add(Component.text("Its power grows with each soul claimed.", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, true));
        lore.add(Component.empty());
        lore.add(Component.text("Player Kills: ", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)
                .append(Component.text(killCount, NamedTextColor.RED, TextDecoration.BOLD)));
        lore.add(Component.text("Sharpness: ", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)
                .append(Component.text(sharpnessLevel + "/" + MAX_SHARPNESS, NamedTextColor.RED, TextDecoration.BOLD)));
        lore.add(Component.empty());
        lore.add(Component.text("[Swap Hands] ", NamedTextColor.YELLOW)
                .decoration(TextDecoration.ITALIC, false)
                .append(Component.text("Blood Effect", NamedTextColor.DARK_RED)));
        meta.lore(lore);
    }

    private String toRoman(int number) {
        if (number <= 0 || number > 15) return String.valueOf(number);
        String[] roman = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII", "XIII", "XIV", "XV"};
        return roman[number - 1];
    }

    public NamespacedKey getBladeKey() {
        return bladeKey;
    }

    public NamespacedKey getKillCountKey() {
        return killCountKey;
    }
}
