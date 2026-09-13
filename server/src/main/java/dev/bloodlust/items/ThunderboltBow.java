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

public class ThunderboltBow {

    private final BloodLust plugin;
    private final NamespacedKey bowKey;
    private final NamespacedKey thunderArrowKey;

    public ThunderboltBow(BloodLust plugin) {
        this.plugin = plugin;
        this.bowKey = new NamespacedKey(plugin, "thunderbolt_bow");
        this.thunderArrowKey = new NamespacedKey(plugin, "thunder_arrow");
    }

    public ItemStack createBow() {
        ItemStack item = new ItemStack(Material.BOW);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(Component.text("Thunderbolt Bow", NamedTextColor.AQUA, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Power V", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Punch II", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Flame I", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Infinity", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Unbreaking III", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text("Drawn from the heart of a storm.", NamedTextColor.DARK_AQUA).decoration(TextDecoration.ITALIC, true));
        lore.add(Component.empty());
        lore.add(Component.text("Hit 4 entities in a row, then the 5th", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("hit strikes lightning and curses them.", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);

        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
        meta.setCustomModelData(1);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(bowKey, PersistentDataType.BOOLEAN, true);

        item.setItemMeta(meta);

        item.addUnsafeEnchantment(Enchantment.POWER, 5);
        item.addUnsafeEnchantment(Enchantment.PUNCH, 2);
        item.addUnsafeEnchantment(Enchantment.FLAME, 1);
        item.addUnsafeEnchantment(Enchantment.INFINITY, 1);
        item.addUnsafeEnchantment(Enchantment.UNBREAKING, 3);

        return item;
    }

    public boolean isThunderboltBow(ItemStack item) {
        if (item == null || item.getType() != Material.BOW) return false;
        if (!item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(bowKey, PersistentDataType.BOOLEAN);
    }

    public ItemStack createProjectileDisplayItem() {
        ItemStack item = new ItemStack(Material.STICK);
        ItemMeta meta = item.getItemMeta();
        meta.setCustomModelData(2);
        item.setItemMeta(meta);
        return item;
    }

    public NamespacedKey getThunderArrowKey() {
        return thunderArrowKey;
    }
}