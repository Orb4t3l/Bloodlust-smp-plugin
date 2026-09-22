package dev.bloodlust.achievements;

import dev.bloodlust.BloodLust;
import dev.bloodlust.items.BloodboundShield;
import dev.bloodlust.items.BloodlustBlade;
import dev.bloodlust.items.CloakOfTheDead;
import dev.bloodlust.items.ReapersScythe;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.advancement.Advancement;
import org.bukkit.advancement.AdvancementProgress;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

public class BloodLustAchievementManager {

    private final BloodLust plugin;
    private final Map<String, NamespacedKey> advancementKeys = new LinkedHashMap<>();

    private static final String CRITERIA_ID = "requirement";

    public BloodLustAchievementManager(BloodLust plugin) {
        this.plugin = plugin;
        registerAdvancements();
    }

    private void registerAdvancements() {
        registerRoot("root", "minecraft:nether_star", "BloodLust",
                "Advancements of the Blood Moon", "minecraft:textures/block/nether_wart_block.png");

        registerChild("phoenix", "root", "minecraft:beacon", "The Phoenix",
                "Revive a death banned player", "task");
        registerChild("aw_dang_it", "root", "minecraft:netherite_sword", "Aw Dang It",
                "Kill another player", "task");
        registerChild("better_than_10", "root", "minecraft:golden_apple", "Better Than 10",
                "Raise your blood above 10", "task");
        registerChild("blood_mastery", "better_than_10", "minecraft:heart_of_the_sea", "Blood Mastery",
                "Reach maximum blood", "goal");
        registerChild("weapon_master", "aw_dang_it", "minecraft:netherite_axe", "Weapon Master",
                "Carry all four BloodLust weapons at once", "challenge");
        registerChild("heavens_long_shot", "root", "minecraft:bow", "Heaven's Long Shot",
                "Land a Thunderbolt Bow hit from 100 blocks away", "task");
        registerChild("king_has_been_crowned", "blood_mastery", "minecraft:golden_carrot",
                "The King Has Been Crowned", "Receive the Crimson Crown", "goal");
    }

    private void registerRoot(String id, String icon, String title, String description, String background) {
        NamespacedKey key = new NamespacedKey(plugin, id);
        if (Bukkit.getAdvancement(key) != null) {
            advancementKeys.put(id, key);
            return;
        }

        String json = "{"
                + "\"display\":{"
                + "\"icon\":{\"id\":\"" + icon + "\"},"
                + "\"title\":{\"text\":\"" + escape(title) + "\"},"
                + "\"description\":{\"text\":\"" + escape(description) + "\"},"
                + "\"background\":\"" + background + "\","
                + "\"frame\":\"task\","
                + "\"show_toast\":false,"
                + "\"announce_to_chat\":false"
                + "},"
                + "\"criteria\":{\"" + CRITERIA_ID + "\":{\"trigger\":\"minecraft:tick\"}}"
                + "}";

        Bukkit.getUnsafe().loadAdvancement(key, json);
        advancementKeys.put(id, key);
    }

    private void registerChild(String id, String parentId, String icon, String title, String description, String frame) {
        NamespacedKey key = new NamespacedKey(plugin, id);
        if (Bukkit.getAdvancement(key) != null) {
            advancementKeys.put(id, key);
            return;
        }

        NamespacedKey parentKey = advancementKeys.get(parentId);
        String json = "{"
                + "\"parent\":\"" + parentKey.toString() + "\","
                + "\"display\":{"
                + "\"icon\":{\"id\":\"" + icon + "\"},"
                + "\"title\":{\"text\":\"" + escape(title) + "\"},"
                + "\"description\":{\"text\":\"" + escape(description) + "\"},"
                + "\"frame\":\"" + frame + "\","
                + "\"show_toast\":true,"
                + "\"announce_to_chat\":true"
                + "},"
                + "\"criteria\":{\"" + CRITERIA_ID + "\":{\"trigger\":\"minecraft:impossible\"}}"
                + "}";

        Bukkit.getUnsafe().loadAdvancement(key, json);
        advancementKeys.put(id, key);
    }

    private String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private Advancement getAdvancement(String id) {
        NamespacedKey key = advancementKeys.get(id);
        return key == null ? null : Bukkit.getAdvancement(key);
    }

    public boolean has(Player player, String id) {
        Advancement advancement = getAdvancement(id);
        if (advancement == null) return false;
        return player.getAdvancementProgress(advancement).isDone();
    }

    public void grant(Player player, String id) {
        Advancement advancement = getAdvancement(id);
        if (advancement == null) {
            plugin.getLogger().warning("Unknown achievement id: " + id);
            return;
        }

        AdvancementProgress progress = player.getAdvancementProgress(advancement);
        if (progress.isDone()) return;
        progress.awardCriteria(CRITERIA_ID);
    }

    public void onPlayerDeath(Player victim, Player killer) {
        if (killer != null) {
            grant(killer, "aw_dang_it");
        }
    }

    public void onPlayerRevived(Player revivedPlayer) {
        grant(revivedPlayer, "phoenix");
    }

    public void onBloodChanged(Player player, int newBlood) {
        if (player == null) return;
        if (newBlood >= 11) grant(player, "better_than_10");
        if (newBlood >= 20) grant(player, "blood_mastery");
    }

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

    public void checkHeavensLongShot(Player shooter, double distance) {
        if (distance >= 100) {
            grant(shooter, "heavens_long_shot");
        }
    }
}