package dev.bloodlust.blood;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import dev.bloodlust.BloodLust;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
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
    private final NamespacedKey nightHealthKey;

    private final Map<UUID, Integer> playerBlood;
    private final Set<UUID> deathBannedPlayers;
    private final Set<UUID> playersWithBonusHealth;
    private final Set<UUID> playersWithHealthPenalty;
    private final Set<UUID> playersWithNightHealth;
    private BukkitTask bloodMoonHealthTask;

    public static final int DEFAULT_BLOOD = 10;
    public static final int MAX_BLOOD = 20;
    public static final int MIN_BLOOD = 0;
    public static final int BONUS_HEALTH_THRESHOLD = 15;
    public static final double HEALTH_PER_EXTRA_BLOOD = 2.0;
    private static final int EFFECT_DURATION_TICKS = 100;
    private static final String LOW_BLOOD_GLOW_CHANNEL = "bloodlust:low_blood_glow";

    public BloodManager(BloodLust plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "blood_data.yml");
        this.bloodMoonHealthKey = new NamespacedKey(plugin, "blood_bonus_health");
        this.bloodPenaltyHealthKey = new NamespacedKey(plugin, "blood_penalty_health");
        this.nightHealthKey = new NamespacedKey(plugin, "night_bonus_health");
        this.playerBlood = new HashMap<>();
        this.deathBannedPlayers = new HashSet<>();
        this.playersWithBonusHealth = new HashSet<>();
        this.playersWithHealthPenalty = new HashSet<>();
        this.playersWithNightHealth = new HashSet<>();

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
        for (Map.Entry<UUID, Integer> entry : playerBlood.entrySet()) {
            dataConfig.set("blood." + entry.getKey().toString(), entry.getValue());
        }
        dataConfig.set("deathbanned", deathBannedPlayers.stream().map(UUID::toString).toList());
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
        int clamped = Math.max(MIN_BLOOD, Math.min(MAX_BLOOD, amount));
        playerBlood.put(playerId, clamped);
        plugin.getAchievementManager().onBloodChanged(Bukkit.getPlayer(playerId), clamped);
        saveData();
    }

    public void setBlood(Player player, int amount) {
        setBlood(player.getUniqueId(), amount);
    }

    public void addBlood(Player player, int amount) {
        setBlood(player, getBlood(player) + amount);
    }

    public boolean removeBlood(Player player, int amount) {
        int newBlood = getBlood(player) - amount;
        if (newBlood < MIN_BLOOD) return false;
        setBlood(player, newBlood);
        return true;
    }

    public void decreaseBloodOnDeath(Player player) {
        int newBlood = getBlood(player) - 1;
        setBlood(player, newBlood);
        if (newBlood <= MIN_BLOOD) deathBanPlayer(player);
    }

    public void deathBanPlayer(Player player) {
        UUID playerId = player.getUniqueId();
        String playerName = player.getName();
        deathBannedPlayers.add(playerId);
        saveData();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Bukkit.getBanList(BanList.Type.NAME).addBan(playerName,
                    "You have lost all your blood and died permanently. You can be revived by another player.",
                    null, "BloodLust");
            Player online = Bukkit.getPlayer(playerId);
            if (online != null) online.kickPlayer("You have lost all your blood!\nYou are now death banned.\nAnother player must revive you.");
        }, 5L);
    }

    public boolean isDeathBanned(UUID playerId) { return deathBannedPlayers.contains(playerId); }
    public boolean isDeathBanned(Player player) { return isDeathBanned(player.getUniqueId()); }
    public Set<UUID> getDeathBannedPlayers() { return new HashSet<>(deathBannedPlayers); }

    public void revivePlayer(UUID playerId) {
        deathBannedPlayers.remove(playerId);
        setBlood(playerId, 3);
        String playerName = Bukkit.getOfflinePlayer(playerId).getName();
        if (playerName != null) Bukkit.getBanList(BanList.Type.NAME).pardon(playerName);
        saveData();
    }

    public int getBonusHearts(Player player) {
        int blood = getBlood(player);
        return blood > BONUS_HEALTH_THRESHOLD ? blood - BONUS_HEALTH_THRESHOLD : 0;
    }

    private boolean isNight(Player player) {
        long time = player.getWorld().getTime();
        return player.getWorld().getEnvironment() == World.Environment.NORMAL
                && time >= 13000 && time <= 23000;
    }

    private void startBloodMoonHealthTask() {
        bloodMoonHealthTask = new BukkitRunnable() {
            @Override
            public void run() {
                boolean isBloodMoon = plugin.getBloodMoonManager().isBloodMoonActive();
                Set<UUID> playersWithLowBlood = new HashSet<>();

                for (Player player : Bukkit.getOnlinePlayers()) {
                    int bonusHearts = getBonusHearts(player);

                    if (isBloodMoon && bonusHearts > 0) {
                        applyBonusHealth(player, bonusHearts);
                    } else {
                        removeBonusHealth(player);
                    }

                    if (isBloodMoon) {
                        applyLowBloodEffects(player);
                        applyBloodMoonEffects(player);
                        removeNightEffects(player);
                        if (getBlood(player) < 3) playersWithLowBlood.add(player.getUniqueId());
                    } else if (isNight(player)) {
                        removeBloodMoonEffects(player);
                        applyNightEffects(player);
                    } else {
                        removeBloodMoonEffects(player);
                        removeNightEffects(player);
                    }
                }

                sendLowBloodGlowData(playersWithLowBlood);
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void sendLowBloodGlowData(Set<UUID> playersWithLowBlood) {
        if (Bukkit.getOnlinePlayers().isEmpty()) return;
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeInt(playersWithLowBlood.size());
        for (UUID uuid : playersWithLowBlood) {
            out.writeLong(uuid.getMostSignificantBits());
            out.writeLong(uuid.getLeastSignificantBits());
        }
        byte[] data = out.toByteArray();
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendPluginMessage(plugin, LOW_BLOOD_GLOW_CHANNEL, data);
        }
    }

    private void applyLowBloodEffects(Player player) {
        int blood = getBlood(player);

        if (blood < 10) player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, EFFECT_DURATION_TICKS, 0, false, true, true));
        if (blood < 7) player.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, EFFECT_DURATION_TICKS, 0, false, true, true));
        if (blood < 5) player.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, EFFECT_DURATION_TICKS, 0, false, true, true));
        if (blood < 3) player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, EFFECT_DURATION_TICKS, 0, false, true, true));
        if (blood < 2) player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, EFFECT_DURATION_TICKS, 0, false, true, true));

        int heartsToLose = blood < 10 ? (int) Math.ceil((10 - blood) / 3.0) : 0;
        heartsToLose = Math.min(heartsToLose, 3);
        if (heartsToLose > 0) {
            applyHealthPenalty(player, heartsToLose);
        } else {
            removeHealthPenalty(player);
        }
    }

    private void applyBloodMoonEffects(Player player) {
        int blood = getBlood(player);

        if (blood >= 11) player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, EFFECT_DURATION_TICKS, blood >= 15 ? 1 : 0, false, true, true));
        if (blood >= 12) player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, EFFECT_DURATION_TICKS, 0, false, true, true));
        if (blood >= 13) player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, EFFECT_DURATION_TICKS, 0, false, true, true));
        if (blood >= 14) player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, EFFECT_DURATION_TICKS, 0, false, true, true));
    }

    private void applyNightEffects(Player player) {
        int blood = getBlood(player);

        if (blood >= 13) player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, EFFECT_DURATION_TICKS, 0, false, true, true));
        if (blood >= 15) player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, EFFECT_DURATION_TICKS, 0, false, true, true));

        int nightBonusHearts = 0;
        if (blood >= 17) nightBonusHearts++;
        if (blood >= 20) nightBonusHearts++;

        if (nightBonusHearts > 0) {
            applyNightBonusHealth(player, nightBonusHearts);
        } else {
            removeNightBonusHealth(player);
        }
    }

    private void removeNightEffects(Player player) {
        removeNightBonusHealth(player);
    }

    private void applyNightBonusHealth(Player player, int bonusHearts) {
        double bonus = bonusHearts * 2.0;
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) return;

        for (AttributeModifier mod : maxHealth.getModifiers()) {
            if (mod.getKey().equals(nightHealthKey)) {
                if (mod.getAmount() == bonus) return;
                maxHealth.removeModifier(mod);
                break;
            }
        }

        maxHealth.addModifier(new AttributeModifier(nightHealthKey, bonus, AttributeModifier.Operation.ADD_NUMBER));
        playersWithNightHealth.add(player.getUniqueId());
    }

    private void removeNightBonusHealth(Player player) {
        if (!playersWithNightHealth.contains(player.getUniqueId())) return;
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.getModifiers().stream()
                    .filter(mod -> mod.getKey().equals(nightHealthKey))
                    .forEach(maxHealth::removeModifier);
            if (player.getHealth() > maxHealth.getValue()) player.setHealth(maxHealth.getValue());
        }
        playersWithNightHealth.remove(player.getUniqueId());
    }

    private void removeBloodMoonEffects(Player player) {
        removeHealthPenalty(player);
    }

    private void applyHealthPenalty(Player player, int heartsToLose) {
        double penalty = heartsToLose * 2.0;
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) return;
        for (AttributeModifier mod : maxHealth.getModifiers()) {
            if (mod.getKey().equals(bloodPenaltyHealthKey)) {
                if (mod.getAmount() == -penalty) return;
                maxHealth.removeModifier(mod);
                break;
            }
        }
        maxHealth.addModifier(new AttributeModifier(bloodPenaltyHealthKey, -penalty, AttributeModifier.Operation.ADD_NUMBER));
        playersWithHealthPenalty.add(player.getUniqueId());
        if (player.getHealth() > maxHealth.getValue()) player.setHealth(maxHealth.getValue());
    }

    private void removeHealthPenalty(Player player) {
        if (!playersWithHealthPenalty.contains(player.getUniqueId())) return;
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) maxHealth.getModifiers().stream()
                .filter(mod -> mod.getKey().equals(bloodPenaltyHealthKey))
                .forEach(maxHealth::removeModifier);
        playersWithHealthPenalty.remove(player.getUniqueId());
    }

    private void applyBonusHealth(Player player, int bonusHearts) {
        double bonus = bonusHearts * HEALTH_PER_EXTRA_BLOOD;
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) return;

        if (playersWithBonusHealth.contains(player.getUniqueId())) {
            for (AttributeModifier mod : maxHealth.getModifiers()) {
                if (mod.getKey().equals(bloodMoonHealthKey)) {
                    if (mod.getAmount() == bonus) return;
                    maxHealth.removeModifier(mod);
                    break;
                }
            }
        }

        maxHealth.getModifiers().stream()
                .filter(mod -> mod.getKey().equals(bloodMoonHealthKey))
                .forEach(maxHealth::removeModifier);
        maxHealth.addModifier(new AttributeModifier(bloodMoonHealthKey, bonus, AttributeModifier.Operation.ADD_NUMBER));
        playersWithBonusHealth.add(player.getUniqueId());
    }

    private void removeBonusHealth(Player player) {
        if (!playersWithBonusHealth.contains(player.getUniqueId())) return;
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.getModifiers().stream()
                    .filter(mod -> mod.getKey().equals(bloodMoonHealthKey))
                    .forEach(maxHealth::removeModifier);
            if (player.getHealth() > maxHealth.getValue()) player.setHealth(maxHealth.getValue());
        }
        playersWithBonusHealth.remove(player.getUniqueId());
    }

    public void onPlayerJoin(Player player) {
        if (!playerBlood.containsKey(player.getUniqueId())) {
            playerBlood.put(player.getUniqueId(), DEFAULT_BLOOD);
            saveData();
        }
    }

    public void onPlayerQuit(Player player) {
        removeBonusHealth(player);
        removeHealthPenalty(player);
        removeNightBonusHealth(player);
    }

    public void shutdown() {
        if (bloodMoonHealthTask != null) bloodMoonHealthTask.cancel();
        for (Player player : Bukkit.getOnlinePlayers()) {
            removeBonusHealth(player);
            removeHealthPenalty(player);
            removeNightBonusHealth(player);
        }
        Bukkit.getMessenger().unregisterOutgoingPluginChannel(plugin, LOW_BLOOD_GLOW_CHANNEL);
        saveData();
    }
}