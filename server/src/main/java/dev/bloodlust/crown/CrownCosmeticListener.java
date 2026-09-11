package dev.bloodlust.crown;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class CrownCosmeticListener {

    private final BloodLust plugin;
    private final CrimsonCrownManager crownManager;
    private final NamespacedKey crownItemKey;
    private BukkitTask task;

    // Custom model data on a leather chestplate acting as the crown overlay layer.
    // Resource pack should texture this fully transparent except the crown ring itself
    // so it visually sits "around" existing armor.
    private static final int CROWN_MODEL_DATA = 1;

    public CrownCosmeticListener(BloodLust plugin, CrimsonCrownManager crownManager) {
        this.plugin = plugin;
        this.crownManager = crownManager;
        this.crownItemKey = new NamespacedKey(plugin, "crimson_crown_cosmetic");
        startTask();
    }

    private ItemStack createCrownCosmetic() {
        ItemStack item = new ItemStack(Material.LEATHER_HELMET);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Crimson Crown", NamedTextColor.GOLD));
        meta.setCustomModelData(CROWN_MODEL_DATA);
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(crownItemKey, PersistentDataType.BOOLEAN, true);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isCrownCosmetic(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(crownItemKey, PersistentDataType.BOOLEAN);
    }

    private void startTask() {
        task = new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    boolean shouldHaveCrown = crownManager.isCrowned(player);
                    ItemStack currentHelmet = player.getInventory().getHelmet();
                    boolean wearingCrown = isCrownCosmetic(currentHelmet);

                    if (shouldHaveCrown && !wearingCrown) {
                        // Only auto-equip if the helmet slot is free, so we never
                        // overwrite a player's real helmet
                        if (currentHelmet == null || currentHelmet.getType() == Material.AIR) {
                            player.getInventory().setHelmet(createCrownCosmetic());
                        }
                    } else if (!shouldHaveCrown && wearingCrown) {
                        player.getInventory().setHelmet(null);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 40L);
    }

    public void shutdown() {
        if (task != null) task.cancel();
    }
}