package dev.bloodlust.bloodmoon;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class BloodMoonAchievementManager implements Listener {

    private final BloodLust plugin;
    private final BloodMoonManager bloodMoonManager;
    private final NamespacedKey survivorAchievementKey;

    // Tracking sets for the current blood moon
    private final Set<UUID> eligiblePlayers = new HashSet<>();
    private final Set<UUID> damagedPlayers = new HashSet<>();

    public BloodMoonAchievementManager(BloodLust plugin, BloodMoonManager bloodMoonManager) {
        this.plugin = plugin;
        this.bloodMoonManager = bloodMoonManager;
        this.survivorAchievementKey = new NamespacedKey(plugin, "blood_moon_survivor");
    }

    /**
     * Called when a blood moon starts - initialize tracking
     */
    public void onBloodMoonStart() {
        eligiblePlayers.clear();
        damagedPlayers.clear();

        // Add all online players as eligible
        for (Player player : Bukkit.getOnlinePlayers()) {
            eligiblePlayers.add(player.getUniqueId());
        }

        plugin.getLogger().info("Blood Moon achievement tracking started for " + eligiblePlayers.size() + " players");
    }

    /**
     * Called when a blood moon ends - check and grant achievements
     */
    public void onBloodMoonEnd() {
        int awarded = 0;

        for (UUID playerId : eligiblePlayers) {
            // Skip if player took damage
            if (damagedPlayers.contains(playerId)) {
                continue;
            }

            Player player = Bukkit.getPlayer(playerId);
            if (player == null || !player.isOnline()) {
                continue;
            }

            // Check if they already have the achievement
            if (hasAchievement(player)) {
                continue;
            }

            // Grant the achievement!
            grantAchievement(player);
            awarded++;
        }

        plugin.getLogger().info("Blood Moon ended - awarded survivor achievement to " + awarded + " players");

        // Clear tracking
        eligiblePlayers.clear();
        damagedPlayers.clear();
    }

    /**
     * Called when a player joins during an active blood moon
     */
    public void onPlayerJoinDuringBloodMoon(Player player) {
        eligiblePlayers.add(player.getUniqueId());
    }

    /**
     * Called when a player quits during an active blood moon
     */
    public void onPlayerQuitDuringBloodMoon(Player player) {
        // Remove from eligible - they didn't survive the whole night
        eligiblePlayers.remove(player.getUniqueId());
        damagedPlayers.remove(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDamage(EntityDamageEvent event) {
        if (!bloodMoonManager.isBloodMoonActive()) {
            return;
        }

        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        // Mark player as having taken damage
        damagedPlayers.add(player.getUniqueId());
    }

    private boolean hasAchievement(Player player) {
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        return pdc.has(survivorAchievementKey, PersistentDataType.BOOLEAN);
    }

    private void grantAchievement(Player player) {
        // Mark as achieved
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        pdc.set(survivorAchievementKey, PersistentDataType.BOOLEAN, true);

        // Show achievement notification
        Title title = Title.title(
                Component.text("Achievement Unlocked!", NamedTextColor.GOLD, TextDecoration.BOLD),
                Component.text("Blood Moon Survivor", NamedTextColor.DARK_RED),
                Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(3), Duration.ofMillis(500))
        );
        player.showTitle(title);

        // Play sound
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

        // Send chat message
        player.sendMessage(Component.empty());
        player.sendMessage(Component.text("  ★ ", NamedTextColor.GOLD)
                .append(Component.text("Achievement Unlocked: ", NamedTextColor.GREEN))
                .append(Component.text("Blood Moon Survivor", NamedTextColor.DARK_RED, TextDecoration.BOLD)));
        player.sendMessage(Component.text("    Survived a Blood Moon without taking any damage!", NamedTextColor.GRAY));
        player.sendMessage(Component.empty());

        plugin.getLogger().info(player.getName() + " earned the Blood Moon Survivor achievement!");
    }
}
