package dev.bloodlust.listeners;

import dev.bloodlust.BloodLust;
import dev.bloodlust.items.*;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.inventory.ItemStack;

public class ItemDespawnBlocker implements Listener {

    private final BloodLust plugin;
    private final BloodlustBlade bloodlustBlade;
    private final BloodboundShield bloodboundShield;
    private final CloakOfTheDead cloakOfTheDead;
    private final ReapersScythe reapersScythe;
    private final VoltageCrossbow voltageCrossbow;
    private final ThunderboltBow thunderboltBow;
    private final ScepterOfHades scepterOfHades;

    public ItemDespawnBlocker(BloodLust plugin, BloodlustBlade bloodlustBlade,
                              BloodboundShield bloodboundShield, CloakOfTheDead cloakOfTheDead,
                              ReapersScythe reapersScythe, VoltageCrossbow voltageCrossbow, ThunderboltBow thunderboltBow, ScepterOfHades scepterOfHades) {
        this.plugin = plugin;
        this.bloodlustBlade = bloodlustBlade;
        this.bloodboundShield = bloodboundShield;
        this.cloakOfTheDead = cloakOfTheDead;
        this.reapersScythe = reapersScythe;
        this.voltageCrossbow = voltageCrossbow;
        this.thunderboltBow = thunderboltBow;
        this.scepterOfHades = scepterOfHades;
    }

    @EventHandler
    public void onItemSpawn(ItemSpawnEvent event) {
        Item itemEntity = event.getEntity();
        ItemStack item = itemEntity.getItemStack();

        if (shouldNeverDespawn(item)) {
            // Make the item never despawn
            itemEntity.setUnlimitedLifetime(true);
        }
    }

    private boolean shouldNeverDespawn(ItemStack item) {
        if (item == null) {
            return false;
        }

        // Dragon Egg (vanilla item)
        if (item.getType() == Material.DRAGON_EGG) {
            return true;
        }

        // Reaper's Scythe
        if (reapersScythe.isReapersScythe(item)) {
            return true;
        }

        // Cloak of the Dead
        if (cloakOfTheDead.isCloakOfTheDead(item)) {
            return true;
        }

        // Bloodlust Blade
        if (bloodlustBlade.isBloodlustBlade(item)) {
            return true;
        }

        // Bloodbound Shield
        if (bloodboundShield.isBloodboundShield(item)) {
            return true;
        }

        if (voltageCrossbow.isVoltageCrossbow(item)) {
            return true;
        }

        if (thunderboltBow.isThunderboltBow(item)) {
            return true;
        }

        if (scepterOfHades.isScepterOfHades(item)) {
            return true;
        }


        return false;
    }
}
