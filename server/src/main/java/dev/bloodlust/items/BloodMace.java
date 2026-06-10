package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

public class BloodMace {

    private final BloodLust plugin;

    public BloodMace(BloodLust plugin) {
        this.plugin = plugin;
    }

    public ItemStack createMace() {
        ItemStack mace = new ItemStack(Material.MACE);

        // Add enchantments
        mace.addUnsafeEnchantment(Enchantment.DENSITY, 5);
        mace.addUnsafeEnchantment(Enchantment.WIND_BURST, 3);
        mace.addUnsafeEnchantment(Enchantment.UNBREAKING, 3);
        mace.addUnsafeEnchantment(Enchantment.MENDING, 1);

        return mace;
    }
}
