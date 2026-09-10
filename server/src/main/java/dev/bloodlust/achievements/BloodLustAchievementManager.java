package dev.bloodlust.achievements;

import dev.bloodlust.BloodLust;
import dev.bloodlust.items.BloodboundShield;
import dev.bloodlust.items.BloodlustBlade;
import dev.bloodlust.items.CloakOfTheDead;
import dev.bloodlust.items.ReapersScythe;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class BloodLustAchievementManager {

    private final BloodLust plugin;
    private final File dataFile;
    private final FileConfiguration dataConfig;
    private final Map<UUID, Set<String>> unlocked = new HashMap<>();

    private static final Map<String, String> TITLES = Map.ofEntries(
            Map.entry("phoenix", "The Phoenix"),
            Map.entry("aw_dang_it", "Aw Dang It"),
            Map.entry("better_than_10", "Better Than 10"),
            Map.entry("blood_mastery", "Blood Mastery"),
            Map.entry("weapon_master", "Weapon Master"),
            Map.entry("heavens_long_shot", "Heaven's Long Shot"),
            Map.entry("king_has_been_crowned", "The King Has Been Crowned")
    );

    public BloodLustAchievementManager(BloodLust plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "achievements.yml");

        if (!dataFile.exists()) {
            plugin.getDataFolder().mkdirs();
            try {
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create achievements.yml!");
            }
        }

        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        load();
    }

    private void load() {
        if (!dataConfig.contains("players")) return;
        for (String uuidStr : dataConfig.getConfigurationSection("players").getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(uuidStr);
                Set<String> achievements = new HashSet<>(dataConfig.getStringList("players." + uuidStr));
                unlocked.put(uuid, achievements);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    private void save() {
        for (Map.Entry<UUID, Set<String>> entry : unlocked.entrySet()) {
            dataConfig.set("players." + entry.getKey(), new java.util.ArrayList<>(entry.getValue()));
        }
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save achievements.yml!");
        }
    }

    public boolean has(Player player, String id) {
        return unlocked.getOrDefault(player.getUniqueId(), Set.of()).contains(id);
    }

    public void grant(Player player, String id) {
        Set<String> playerSet = unlocked.computeIfAbsent(player.getUniqueId(), k -> new HashSet<>());
        if (playerSet.contains(id)) return;

        playerSet.add(id);
        save();

        String title = TITLES.getOrDefault(id, id);
        player.sendMessage(Component.empty());
        player.sendMessage(Component.text("ACHIEVEMENT UNLOCKED", NamedTextColor.GOLD, TextDecoration.BOLD));
        player.sendMessage(Component.text(title, NamedTextColor.YELLOW));
        player.sendMessage(Component.empty());
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
    }

    // Call from PlayerDeathEvent handler where you already know killer/victim
    public void onPlayerDeath(Player victim, Player killer) {
        if (killer != null) {
            checkFirstPlayerKill(killer);
        }
    }

    private final Set<UUID> hasKilledAPlayer = new HashSet<>();

    private void checkFirstPlayerKill(Player killer) {
        if (hasKilledAPlayer.contains(killer.getUniqueId())) return;
        hasKilledAPlayer.add(killer.getUniqueId());
        grant(killer, "aw_dang_it");
    }

    // Call from DeathReviveListener after a successful revive, passing the revived player
    public void onPlayerRevived(Player revivedPlayer) {
        grant(revivedPlayer, "phoenix");
    }

    // Call from BloodManager whenever blood changes
    public void onBloodChanged(Player player, int newBlood) {
        if (newBlood >= 11) grant(player, "better_than_10");
        if (newBlood >= 20) grant(player, "blood_mastery");
    }

    // Call periodically or on inventory change
    public void checkWeaponMaster(Player player, BloodlustBlade blade, BloodboundShield shield,
                                  CloakOfTheDead cloak, ReapersScythe scythe) {
        if (has(player, "weapon_master")) return;

        boolean hasBlade = false, hasShield = false, hasCloak = false, hasScythe = false;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null) continue;
            if (blade.isBloodlustBlade(item)) hasBlade = true;
            if (shield.isBloodboundShield(item)) hasShield = true;
            if (cloak.isCloakOfTheDead(item)) hasCloak = true;
            if (scythe.isReapersScythe(item)) hasScythe = true;
        }

        if (hasBlade && hasShield && hasCloak && hasScythe) {
            grant(player, "weapon_master");
        }
    }

    // Call from ThunderboltBowListener's onProjectileHit, passing distance from shooter to target
    public void checkHeavensLongShot(Player shooter, double distance) {
        if (distance >= 100) {
            grant(shooter, "heavens_long_shot");
        }
    }
}