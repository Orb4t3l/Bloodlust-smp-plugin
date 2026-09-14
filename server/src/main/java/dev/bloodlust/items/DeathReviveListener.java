package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import dev.bloodlust.blood.BloodManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class DeathReviveListener implements Listener {

    private final BloodLust plugin;
    private final DeathRevive deathRevive;
    private final BloodManager bloodManager;
    private final NamespacedKey reviveTargetKey;

    private static final String GUI_TITLE = "Death Revive - Select Player";

    public DeathReviveListener(BloodLust plugin, DeathRevive deathRevive, BloodManager bloodManager) {
        this.plugin = plugin;
        this.deathRevive = deathRevive;
        this.bloodManager = bloodManager;
        this.reviveTargetKey = new NamespacedKey(plugin, "revive_target");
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

        if (item == null || !deathRevive.isDeathRevive(item)) {
            return;
        }

        event.setCancelled(true);
        openReviveGUI(player);
    }

    private void openReviveGUI(Player player) {
        Set<UUID> deathBannedPlayers = bloodManager.getDeathBannedPlayers();

        if (deathBannedPlayers.isEmpty()) {
            player.sendMessage(Component.text("There are no death banned players to revive!", NamedTextColor.YELLOW));
            return;
        }

        // Create inventory (max 54 slots)
        int size = Math.min(54, ((deathBannedPlayers.size() - 1) / 9 + 1) * 9);
        size = Math.max(9, size); // At least 9 slots

        Inventory gui = Bukkit.createInventory(null, size, Component.text(GUI_TITLE, NamedTextColor.DARK_PURPLE));

        int slot = 0;
        for (UUID playerId : deathBannedPlayers) {
            if (slot >= size) break;

            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(playerId);
            ItemStack head = createPlayerHead(offlinePlayer);
            gui.setItem(slot, head);
            slot++;
        }

        player.openInventory(gui);
    }

    private ItemStack createPlayerHead(OfflinePlayer offlinePlayer) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();

        // Set the skull owner
        meta.setOwningPlayer(offlinePlayer);

        // Set display name
        String playerName = offlinePlayer.getName() != null ? offlinePlayer.getName() : "Unknown";
        meta.displayName(Component.text(playerName, NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false));

        // Set lore
        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Click to revive this player", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("They will respawn with 3 blood", NamedTextColor.DARK_RED)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);

        // Store the UUID in PDC for retrieval on click
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(reviveTargetKey, PersistentDataType.STRING, offlinePlayer.getUniqueId().toString());

        head.setItemMeta(meta);
        return head;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        // Check if it's our GUI by title
        Component title = event.getView().title();
        if (!title.equals(Component.text(GUI_TITLE, NamedTextColor.DARK_PURPLE))) {
            return;
        }

        event.setCancelled(true);

        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || clickedItem.getType() != Material.PLAYER_HEAD) {
            return;
        }

        if (!clickedItem.hasItemMeta()) {
            return;
        }

        // Get the target UUID from PDC
        PersistentDataContainer pdc = clickedItem.getItemMeta().getPersistentDataContainer();
        String uuidStr = pdc.get(reviveTargetKey, PersistentDataType.STRING);

        if (uuidStr == null) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        UUID targetId;

        try {
            targetId = UUID.fromString(uuidStr);
        } catch (IllegalArgumentException e) {
            player.sendMessage(Component.text("Invalid player data!", NamedTextColor.RED));
            return;
        }

        // Check if player still has the Death Revive item
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();

        boolean hasDeathRevive = deathRevive.isDeathRevive(mainHand) || deathRevive.isDeathRevive(offHand);

        if (!hasDeathRevive) {
            // Check entire inventory
            hasDeathRevive = false;
            for (ItemStack item : player.getInventory().getContents()) {
                if (deathRevive.isDeathRevive(item)) {
                    hasDeathRevive = true;
                    // Remove one Death Revive from inventory
                    if (item.getAmount() > 1) {
                        item.setAmount(item.getAmount() - 1);
                    } else {
                        player.getInventory().remove(item);
                    }
                    break;
                }
            }
        } else {
            // Consume from hand
            if (deathRevive.isDeathRevive(mainHand)) {
                if (mainHand.getAmount() > 1) {
                    mainHand.setAmount(mainHand.getAmount() - 1);
                } else {
                    player.getInventory().setItemInMainHand(null);
                }
            } else if (deathRevive.isDeathRevive(offHand)) {
                if (offHand.getAmount() > 1) {
                    offHand.setAmount(offHand.getAmount() - 1);
                } else {
                    player.getInventory().setItemInOffHand(null);
                }
            }
        }

        if (!hasDeathRevive) {
            player.sendMessage(Component.text("You need a Death Revive to revive players!", NamedTextColor.RED));
            player.closeInventory();
            return;
        }

        // Revive the player
        OfflinePlayer targetPlayer = Bukkit.getOfflinePlayer(targetId);
        String targetName = targetPlayer.getName() != null ? targetPlayer.getName() : "Unknown";

        bloodManager.revivePlayer(targetId);

        // Only grant achievement if player is online
        if (targetPlayer.isOnline()) {
            plugin.getAchievementManager().onPlayerRevived(targetPlayer.getPlayer());
        }

        // Close inventory
        player.closeInventory();

        // Effects and messages
        player.playSound(player.getLocation(), Sound.ITEM_TOTEM_USE, 1.0f, 1.0f);
        player.sendMessage(Component.text("You have revived ", NamedTextColor.GREEN)
                .append(Component.text(targetName, NamedTextColor.GOLD))
                .append(Component.text("!", NamedTextColor.GREEN)));



        // Broadcast to server
        Bukkit.broadcast(Component.text(targetName, NamedTextColor.GOLD)
                .append(Component.text(" has been revived from death ban by ", NamedTextColor.LIGHT_PURPLE))
                .append(Component.text(player.getName(), NamedTextColor.GOLD))
                .append(Component.text("!", NamedTextColor.LIGHT_PURPLE)));

        plugin.getLogger().info(player.getName() + " revived " + targetName + " from death ban.");
    }
}
