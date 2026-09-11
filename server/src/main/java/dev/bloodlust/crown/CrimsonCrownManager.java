package dev.bloodlust.crown;

import dev.bloodlust.BloodLust;
import dev.bloodlust.blood.BloodManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class CrimsonCrownManager {

    private final BloodLust plugin;
    private final BloodManager bloodManager;
    private final File dataFile;
    private final org.bukkit.configuration.file.FileConfiguration dataConfig;
    private final NamespacedKey crownHealthKey;
    private final Set<UUID> crownedPlayers = new HashSet<>();
    private final NamespacedKey crownTag;
    private BukkitTask task;

    public static final int CROWN_MAX_BLOOD = 22;

    public CrimsonCrownManager(BloodLust plugin, BloodManager bloodManager) {
        this.plugin = plugin;
        this.bloodManager = bloodManager;
        this.dataFile = new File(plugin.getDataFolder(), "crimson_crown.yml");
        this.crownHealthKey = new NamespacedKey(plugin, "crown_bonus_health");
        this.crownTag = new NamespacedKey(plugin, "crimson_crowned");

        if (!dataFile.exists()) {
            plugin.getDataFolder().mkdirs();
            try {
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create crimson_crown.yml!");
            }
        }

        dataConfig = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(dataFile);
        if (dataConfig.contains("crowned")) {
            for (String uuidStr : dataConfig.getStringList("crowned")) {
                try {
                    crownedPlayers.add(UUID.fromString(uuidStr));
                } catch (IllegalArgumentException ignored) {}
            }
        }

        startTask();
    }

    public boolean isCrowned(UUID playerId) {
        return crownedPlayers.contains(playerId);
    }

    public boolean isCrowned(Player player) {
        return isCrowned(player.getUniqueId());
    }

    public void grantCrown(Player player) {
        if (crownedPlayers.contains(player.getUniqueId())) return;
        crownedPlayers.add(player.getUniqueId());
        save();

        applyGoldenName(player);
        Bukkit.broadcast(Component.text(player.getName(), NamedTextColor.GOLD, TextDecoration.BOLD)
                .append(Component.text(" has been crowned with the ", NamedTextColor.YELLOW))
                .append(Component.text("Crimson Crown", NamedTextColor.DARK_RED, TextDecoration.BOLD))
                .append(Component.text("!", NamedTextColor.YELLOW)));

        if (plugin.getAchievementManager() != null) {
            plugin.getAchievementManager().grant(player, "king_has_been_crowned");
        }
    }

    private void applyGoldenName(Player player) {
        Component name = Component.text(player.getName(), NamedTextColor.GOLD, TextDecoration.BOLD);
        player.playerListName(name);
        player.customName(name);
        player.setCustomNameVisible(true);
    }

    private void startTask() {
        task = new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!isCrowned(player)) continue;

                    applyGoldenName(player);

                    int blood = bloodManager.getBlood(player);
                    int crownBonusHearts = 0;

                    if (blood >= 21) {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 100, 1, false, false, false));
                        crownBonusHearts++;
                    }
                    if (blood >= 22) {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100, 1, false, false, false));
                        crownBonusHearts++;
                    }

                    applyCrownHealth(player, crownBonusHearts);
                }
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void applyCrownHealth(Player player, int bonusHearts) {
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) return;
        double bonus = bonusHearts * 2.0;

        for (AttributeModifier mod : maxHealth.getModifiers()) {
            if (mod.getKey().equals(crownHealthKey)) {
                if (mod.getAmount() == bonus) return;
                maxHealth.removeModifier(mod);
                break;
            }
        }

        if (bonus > 0) {
            maxHealth.addModifier(new AttributeModifier(crownHealthKey, bonus, AttributeModifier.Operation.ADD_NUMBER));
        }
    }

    public int getMaxBloodFor(Player player) {
        return isCrowned(player) ? CROWN_MAX_BLOOD : BloodManager.MAX_BLOOD;
    }

    private void save() {
        dataConfig.set("crowned", crownedPlayers.stream().map(UUID::toString).toList());
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save crimson_crown.yml!");
        }
    }

    public void shutdown() {
        if (task != null) task.cancel();
        save();
    }
}