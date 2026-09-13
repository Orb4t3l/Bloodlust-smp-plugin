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

public class VoltageCrossbow {

    private final BloodLust plugin;
    private final NamespacedKey crossbowKey;
    private final NamespacedKey voltageArrowKey;

    public VoltageCrossbow(BloodLust plugin) {
        this.plugin = plugin;
        this.crossbowKey = new NamespacedKey(plugin, "voltage_crossbow");
        this.voltageArrowKey = new NamespacedKey(plugin, "voltage_arrow");
    }

    public ItemStack createCrossbow() {
        ItemStack item = new ItemStack(Material.CROSSBOW);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text("Voltage Crossbow", NamedTextColor.YELLOW, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Quick Charge III", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Multishot", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Piercing IV", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Unbreaking III", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("Crackling with unstable energy.", NamedTextColor.DARK_AQUA).decoration(TextDecoration.ITALIC, true));
        lore.add(Component.empty());
        lore.add(Component.text("Hit 3 entities in a row, then any 4th hit", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("discharges voltage lightning at impact.", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);

        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
        meta.setCustomModelData(1);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(crossbowKey, PersistentDataType.BOOLEAN, true);

        item.setItemMeta(meta);

        item.addUnsafeEnchantment(Enchantment.QUICK_CHARGE, 3);
        item.addUnsafeEnchantment(Enchantment.MULTISHOT, 1);
        item.addUnsafeEnchantment(Enchantment.PIERCING, 4);
        item.addUnsafeEnchantment(Enchantment.UNBREAKING, 3);

        return item;
    }

    public boolean isVoltageCrossbow(ItemStack item) {
        if (item == null || item.getType() != Material.CROSSBOW) return false;
        if (!item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(crossbowKey, PersistentDataType.BOOLEAN);
    }

    public ItemStack createProjectileDisplayItem() {
        ItemStack item = new ItemStack(Material.STICK);
        ItemMeta meta = item.getItemMeta();
        meta.setCustomModelData(1);
        item.setItemMeta(meta);
        return item;
    }

    public NamespacedKey getVoltageArrowKey() {
        return voltageArrowKey;
    }
}