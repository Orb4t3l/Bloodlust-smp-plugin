package dev.bloodlust.blood;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import dev.bloodlust.BloodLust;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class BloodManager {

    private final BloodLust plugin;
    private final File dataFile;
    private FileConfiguration dataConfig;
    private final NamespacedKey bloodMoonHealthKey;
    private final NamespacedKey bloodPenaltyHealthKey;

    private final Map<UUID, Integer> playerBlood;
    private final Set<UUID> deathBannedPlayers;
    private final Set<UUID> playersWithBonusHealth;
    private final Set<UUID> playersWithHealthPenalty;
    private BukkitTask bloodMoonHealthTask;

    public static final int DEFAULT_BLOOD = 10;
    public static final int MAX_BLOOD = 20;
    public static final int MIN_BLOOD = 0;
    public static final int BONUS_HEALTH_THRESHOLD = 15;
    public static final double HEALTH_PER_EXTRA_BLOOD = 2.0; // +1 heart per blood over 15
    private static final int EFFECT_DURATION_TICKS = 100; // 5 seconds, refreshed constantly
    private static final String LOW_BLOOD_GLOW_CHANNEL = "bloodlust:low_blood_glow";

    public BloodManager(BloodLust plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "blood_data.yml");
        this.bloodMoonHealthKey = new NamespacedKey(plugin, "blood_bonus_health");
        this.bloodPenaltyHealthKey = new NamespacedKey(plugin, "blood_penalty_health");
        this.playerBlood = new HashMap<>();
        this.deathBannedPlayers = new HashSet<>();
        this.playersWithBonusHealth = new HashSet<>();
        this.playersWithHealthPenalty = new HashSet<>();

        // Register plugin messaging channel for low blood glow
        Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, LOW_BLOOD_GLOW_CHANNEL);

        loadData();
        startBloodMoonHealthTask();
    }

    private void loadData() {
        if (!dataFile.exists()) {
            plugin.getDataFolder().mkdirs();
            try {
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create blood_data.yml!");
                e.printStackTrace();
            }
        }

        dataConfig = YamlConfiguration.loadConfiguration(dataFile);

        // Load player blood counts
        if (dataConfig.contains("blood")) {
            for (String uuidStr : dataConfig.getConfigurationSection("blood").getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    int blood = dataConfig.getInt("blood." + uuidStr);
                    playerBlood.put(uuid, blood);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid UUID in blood data: " + uuidStr);
                }
            }
        }

        // Load death banned players
        if (dataConfig.contains("deathbanned")) {
            for (String uuidStr : dataConfig.getStringList("deathbanned")) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    deathBannedPlayers.add(uuid);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid UUID in death banned list: " + uuidStr);
                }
            }
        }
    }

    public void saveData() {
        // Save player blood counts
        for (Map.Entry<UUID, Integer> entry : playerBlood.entrySet()) {
            dataConfig.set("blood." + entry.getKey().toString(), entry.getValue());
        }

        // Save death banned players
        dataConfig.set("deathbanned", deathBannedPlayers.stream()
                .map(UUID::toString)
                .toList());

        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save blood_data.yml!");
            e.printStackTrace();
        }
    }

    public int getBlood(UUID playerId) {
        return playerBlood.getOrDefault(playerId, DEFAULT_BLOOD);
    }

    public int getBlood(Player player) {
        return getBlood(player.getUniqueId());
    }

    public void setBlood(UUID playerId, int amount) {
        int clampedAmount = Math.max(MIN_BLOOD, Math.min(MAX_BLOOD, amount));
        playerBlood.put(playerId, clampedAmount);
        saveData();
    }

    public void setBlood(Player player, int amount) {
        setBlood(player.getUniqueId(), amount);
    }

    public void addBlood(Player player, int amount) {
        int currentBlood = getBlood(player);
        setBlood(player, currentBlood + amount);
    }

    public boolean removeBlood(Player player, int amount) {
        int currentBlood = getBlood(player);
        int newBlood = currentBlood - amount;

        if (newBlood < MIN_BLOOD) {
            return false; // Can't remove that much
        }

        setBlood(player, newBlood);
        return true;
    }

    public void decreaseBloodOnDeath(Player player) {
        int currentBlood = getBlood(player);
        int newBlood = currentBlood - 1;
        setBlood(player, newBlood);

        if (newBlood <= MIN_BLOOD) {
            deathBanPlayer(player);
        }
    }

    public void deathBanPlayer(Player player) {
        UUID playerId = player.getUniqueId();
        String playerName = player.getName();
        deathBannedPlayers.add(playerId);
        saveData();

        // Delay the ban to let death process normally (items drop, etc.)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            // Ban the player
            Bukkit.getBanList(BanList.Type.NAME).addBan(
                    playerName,
                    "You have lost all your blood and died permanently. You can be revived by another player.",
                    null,
                    "BloodLust"
            );

            // Kick if still online (they might have respawned)
            Player onlinePlayer = Bukkit.getPlayer(playerId);
            if (onlinePlayer != null) {
                onlinePlayer.kickPlayer("You have lost all your blood!\nYou are now death banned.\nAnother player must revive you.");
            }
        }, 5L); // 5 ticks delay (~250ms)
    }

    public boolean isDeathBanned(UUID playerId) {
        return deathBannedPlayers.contains(playerId);
    }

    public boolean isDeathBanned(Player player) {
        return isDeathBanned(player.getUniqueId());
    }

    public Set<UUID> getDeathBannedPlayers() {
        return new HashSet<>(deathBannedPlayers);
    }

    public void revivePlayer(UUID playerId) {
        deathBannedPlayers.remove(playerId);
        setBlood(playerId, 3); // Revive with 3 blood as per TODO

        // Get player name from UUID and unban
        String playerName = Bukkit.getOfflinePlayer(playerId).getName();
        if (playerName != null) {
            Bukkit.getBanList(BanList.Type.NAME).pardon(playerName);
        }

        saveData();
    }

    public int getBonusHearts(Player player) {
        int blood = getBlood(player);
        if (blood > BONUS_HEALTH_THRESHOLD) {
            return blood - BONUS_HEALTH_THRESHOLD;
        }
        return 0;
    }

    private void startBloodMoonHealthTask() {
        bloodMoonHealthTask = new BukkitRunnable() {
            @Override
            public void run() {
                boolean isBloodMoon = plugin.getBloodMoonManager().isBloodMoonActive();

                // Collect players with low blood for red glow
                Set<UUID> playersWithLowBlood = new HashSet<>();

                for (Player player : Bukkit.getOnlinePlayers()) {
                    int bonusHearts = getBonusHearts(player);

                    if (isBloodMoon && bonusHearts > 0) {
                        applyBonusHealth(player, bonusHearts);
                    } else {
                        removeBonusHealth(player);
                    }

                    // Apply blood-based effects during blood moon
                    if (isBloodMoon) {
                        applyBloodMoonEffects(player);

                        // Track players with low blood (< 3) for red glow
                        if (getBlood(player) < 3) {
                            playersWithLowBlood.add(player.getUniqueId());
                        }
                    } else {
                        removeBloodMoonEffects(player);
                    }
                }

                // Send low blood glow data to all clients
                sendLowBloodGlowData(playersWithLowBlood);
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void sendLowBloodGlowData(Set<UUID> playersWithLowBlood) {
        if (Bukkit.getOnlinePlayers().isEmpty()) {
            return;
        }

        // Build the packet data
        // Format: int (count) + UUID[] (each UUID is 2 longs = 16 bytes)
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeInt(playersWithLowBlood.size());
        for (UUID uuid : playersWithLowBlood) {
            out.writeLong(uuid.getMostSignificantBits());
            out.writeLong(uuid.getLeastSignificantBits());
        }

        byte[] data = out.toByteArray();

        // Send to all online players
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendPluginMessage(plugin, LOW_BLOOD_GLOW_CHANNEL, data);
        }
    }

    private void applyBloodMoonEffects(Player player) {
        int blood = getBlood(player);

        // Below 7 blood: Weakness 1
        if (blood < 7) {
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.WEAKNESS,
                    EFFECT_DURATION_TICKS,
                    0, // Weakness 1 (0-indexed)
                    false, true, true
            ));
        }

        // Below 5 blood: Hunger 1
        if (blood < 5) {
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.HUNGER,
                    EFFECT_DURATION_TICKS,
                    0, // Hunger 1 (0-indexed)
                    false, true, true
            ));

            // Below 5 blood: Lose hearts (5 - blood = hearts lost)
            int heartsToLose = 5 - blood;
            applyHealthPenalty(player, heartsToLose);
        } else {
            removeHealthPenalty(player);
        }

        // Below 3 blood: Glowing
        if (blood < 3) {
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.GLOWING,
                    EFFECT_DURATION_TICKS,
                    0,
                    false, true, true
            ));
        }

        // Above 10 blood: Strength 1
        if (blood > 10 && blood < 20) {
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.STRENGTH,
                    EFFECT_DURATION_TICKS,
                    0, // Strength 1 (0-indexed)
                    false, true, true
            ));
        }

        // Above 13 blood: Speed 1
        if (blood > 13 && blood < 20) {
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.SPEED,
                    EFFECT_DURATION_TICKS,
                    0, // Speed 1 (0-indexed)
                    false, true, true
            ));
        }

        // At 20 blood: Strength 2 and Speed 2
        if (blood == 20) {
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.STRENGTH,
                    EFFECT_DURATION_TICKS,
                    1, // Strength 2 (0-indexed)
                    false, true, true
            ));
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.SPEED,
                    EFFECT_DURATION_TICKS,
                    1, // Speed 2 (0-indexed)
                    false, true, true
            ));
        }
    }

    private void removeBloodMoonEffects(Player player) {
        removeHealthPenalty(player);
    }

    private void applyHealthPenalty(Player player, int heartsToLose) {
        double healthPenalty = heartsToLose * 2.0; // 1 heart = 2 health points

        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            // Check if we need to update
            for (AttributeModifier mod : maxHealth.getModifiers()) {
                if (mod.getKey().equals(bloodPenaltyHealthKey)) {
                    if (mod.getAmount() == -healthPenalty) {
                        return; // Already correct
                    }
                    maxHealth.removeModifier(mod);
                    break;
                }
            }

            // Add new modifier
            AttributeModifier modifier = new AttributeModifier(
                    bloodPenaltyHealthKey,
                    -healthPenalty,
                    AttributeModifier.Operation.ADD_NUMBER
            );
            maxHealth.addModifier(modifier);
            playersWithHealthPenalty.add(player.getUniqueId());

            // Clamp health if needed
            if (player.getHealth() > maxHealth.getValue()) {
                player.setHealth(maxHealth.getValue());
            }
        }
    }

    private void removeHealthPenalty(Player player) {
        if (!playersWithHealthPenalty.contains(player.getUniqueId())) {
            return;
        }

        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.getModifiers().stream()
                    .filter(mod -> mod.getKey().equals(bloodPenaltyHealthKey))
                    .forEach(maxHealth::removeModifier);
        }
        playersWithHealthPenalty.remove(player.getUniqueId());
    }

    private void applyBonusHealth(Player player, int bonusHearts) {
        if (playersWithBonusHealth.contains(player.getUniqueId())) {
            // Check if bonus needs updating
            AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
            if (maxHealth != null) {
                double expectedBonus = bonusHearts * HEALTH_PER_EXTRA_BLOOD;
                for (AttributeModifier mod : maxHealth.getModifiers()) {
                    if (mod.getKey().equals(bloodMoonHealthKey)) {
                        if (mod.getAmount() == expectedBonus) {
                            return; // Already correct
                        }
                        // Need to update
                        maxHealth.removeModifier(mod);
                        break;
                    }
                }
            }
        }

        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            // Remove existing modifier
            maxHealth.getModifiers().stream()
                    .filter(mod -> mod.getKey().equals(bloodMoonHealthKey))
                    .forEach(maxHealth::removeModifier);

            // Add new modifier
            double healthBonus = bonusHearts * HEALTH_PER_EXTRA_BLOOD;
            AttributeModifier modifier = new AttributeModifier(
                    bloodMoonHealthKey,
                    healthBonus,
                    AttributeModifier.Operation.ADD_NUMBER
            );
            maxHealth.addModifier(modifier);
            playersWithBonusHealth.add(player.getUniqueId());
        }
    }

    private void removeBonusHealth(Player player) {
        if (!playersWithBonusHealth.contains(player.getUniqueId())) {
            return;
        }

        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.getModifiers().stream()
                    .filter(mod -> mod.getKey().equals(bloodMoonHealthKey))
                    .forEach(maxHealth::removeModifier);

            // Clamp health if needed
            if (player.getHealth() > maxHealth.getValue()) {
                player.setHealth(maxHealth.getValue());
            }
        }
        playersWithBonusHealth.remove(player.getUniqueId());
    }

    public void onPlayerJoin(Player player) {
        // Initialize blood for new players
        if (!playerBlood.containsKey(player.getUniqueId())) {
            playerBlood.put(player.getUniqueId(), DEFAULT_BLOOD);
            saveData();
        }
    }

    public void onPlayerQuit(Player player) {
        removeBonusHealth(player);
        removeHealthPenalty(player);
    }

    public void shutdown() {
        if (bloodMoonHealthTask != null) {
            bloodMoonHealthTask.cancel();
        }

        // Remove bonus health and penalties from all players
        for (Player player : Bukkit.getOnlinePlayers()) {
            removeBonusHealth(player);
            removeHealthPenalty(player);
        }

        // Unregister plugin messaging channel
        Bukkit.getMessenger().unregisterOutgoingPluginChannel(plugin, LOW_BLOOD_GLOW_CHANNEL);

        saveData();
    }
}
