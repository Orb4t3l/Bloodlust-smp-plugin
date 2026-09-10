package dev.bloodlust.blood;

import dev.bloodlust.BloodLust;
import dev.bloodlust.items.BloodBottle;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class BloodListener implements Listener {

    private final BloodLust plugin;
    private final BloodManager bloodManager;
    private final BloodBottle bloodBottle;

    public BloodListener(BloodLust plugin, BloodManager bloodManager, BloodBottle bloodBottle) {
        this.plugin = plugin;
        this.bloodManager = bloodManager;
        this.bloodBottle = bloodBottle;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerLogin(PlayerLoginEvent event) {
        // Block death banned players from joining
        if (bloodManager.isDeathBanned(event.getPlayer().getUniqueId())) {
            event.disallow(PlayerLoginEvent.Result.KICK_BANNED,
                    Component.text("You are death banned!\n", NamedTextColor.RED)
                            .append(Component.text("You lost all your blood and died permanently.\n", NamedTextColor.GRAY))
                            .append(Component.text("Another player must use a Death Revive to bring you back.", NamedTextColor.YELLOW)));
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        bloodManager.onPlayerJoin(player);

        // Show blood count on join
        int blood = bloodManager.getBlood(player);
        player.sendMessage(Component.text("Blood: ", NamedTextColor.GRAY)
                .append(Component.text(blood + "/" + BloodManager.MAX_BLOOD, NamedTextColor.DARK_RED)));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        bloodManager.onPlayerQuit(event.getPlayer());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        Player killer = player.getKiller();



        if (killer != null) {
            int killerBlood = bloodManager.getBlood(killer);
            plugin.getAchievementManager().onPlayerDeath(player, killer);
            if (killerBlood >= BloodManager.MAX_BLOOD) {
                player.getWorld().dropItemNaturally(player.getLocation(), bloodBottle.createBottle());

            } else {
                bloodManager.addBlood(killer, 1);
                int newKillerBlood = bloodManager.getBlood(killer);
                killer.sendMessage(Component.text("You absorbed blood from " + player.getName() + ". ", NamedTextColor.DARK_RED)
                        .append(Component.text("Blood: " + newKillerBlood + "/" + BloodManager.MAX_BLOOD, NamedTextColor.GRAY)));
            }
        } else {
            player.getWorld().dropItemNaturally(player.getLocation(), bloodBottle.createBottle());
        }

        // Decrease blood count
        bloodManager.decreaseBloodOnDeath(player);
        int bloodAfter = bloodManager.getBlood(player);

        // Notify player (they'll see it on respawn or in death screen)
        if (bloodAfter > BloodManager.MIN_BLOOD) {
            Component originalMessage = event.deathMessage();
            if (originalMessage != null) {
                event.deathMessage(originalMessage.append(
                        Component.text(" [Blood: " + bloodAfter + "/" + BloodManager.MAX_BLOOD + "]", NamedTextColor.DARK_RED)));
            }
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        // Only handle right-click
        if (!event.getAction().isRightClick()) {
            return;
        }

        // Prevent double-firing for off-hand
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        // Check if it's a blood bottle
        if (item == null || !bloodBottle.isBloodBottle(item)) {
            return;
        }

        // Cancel the default ominous bottle effect
        event.setCancelled(true);

        int currentBlood = bloodManager.getBlood(player);

        // Check if already at max blood
        if (currentBlood >= BloodManager.MAX_BLOOD) {
            player.sendMessage(Component.text("Your blood is already full!", NamedTextColor.RED));
            return;
        }

        // Consume one bottle
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }

        // Add blood
        bloodManager.addBlood(player, 1);
        int newBlood = bloodManager.getBlood(player);

        // Effects
        player.playSound(player.getLocation(), Sound.ENTITY_GENERIC_DRINK, 1.0f, 0.8f);
        player.sendMessage(Component.text("You drank a Blood Bottle. ", NamedTextColor.DARK_RED)
                .append(Component.text("Blood: " + newBlood + "/" + BloodManager.MAX_BLOOD, NamedTextColor.GRAY)));

        // Notify about bonus hearts if applicable
        if (newBlood > BloodManager.BONUS_HEALTH_THRESHOLD) {
            int bonusHearts = newBlood - BloodManager.BONUS_HEALTH_THRESHOLD;
            player.sendMessage(Component.text("+" + bonusHearts + " bonus hearts during Blood Moons!", NamedTextColor.GOLD));
        }
    }
}
