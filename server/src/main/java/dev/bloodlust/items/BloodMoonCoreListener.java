package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import dev.bloodlust.bloodmoon.BloodMoonManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class BloodMoonCoreListener implements Listener {

    private final BloodLust plugin;
    private final BloodMoonCore bloodMoonCore;
    private final BloodMoonManager bloodMoonManager;

    public BloodMoonCoreListener(BloodLust plugin, BloodMoonCore bloodMoonCore, BloodMoonManager bloodMoonManager) {
        this.plugin = plugin;
        this.bloodMoonCore = bloodMoonCore;
        this.bloodMoonManager = bloodMoonManager;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) {
            return;
        }

        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item == null || !bloodMoonCore.isBloodMoonCore(item)) {
            return;
        }

        event.setCancelled(true);

        // Check if blood moon is already active or scheduled
        if (bloodMoonManager.isBloodMoonActive()) {
            player.sendMessage(Component.text("A Blood Moon is already active!", NamedTextColor.RED));
            return;
        }

        if (bloodMoonManager.isBloodMoonScheduled()) {
            player.sendMessage(Component.text("A Blood Moon is already scheduled for tonight!", NamedTextColor.RED));
            return;
        }

        // Consume one core
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }

        // Effects
        player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.0f, 0.5f);

        // Schedule blood moon for next night (doesn't immediately trigger)
        bloodMoonManager.scheduleBloodMoonForNextNight();

        player.sendMessage(Component.text("A Blood Moon has been summoned!", NamedTextColor.DARK_RED));
        player.sendMessage(Component.text("It will rise when night falls...", NamedTextColor.GRAY));
    }
}
