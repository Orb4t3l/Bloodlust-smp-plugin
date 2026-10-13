package dev.bloodlust.bloodmoon;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public class BloodMoonManager {

    private static final String BLOOD_MOON_DAMAGE_KEY = "blood_moon_damage";
    private static final String BLOOD_MOON_CHANNEL = "bloodlust:bloodmoon";
    private static final String BLOOD_MOON_REQUEST_CHANNEL = "bloodlust:bloodmoon_request";
    private static final double STRENGTH_1_DAMAGE_BONUS = 3.0; // Strength 1 adds 3 damage

    private int bloodMoonTicksActive = 0;
    private static final int BLOOD_MOON_DURATION_TICKS = 72000; // 1 hour

    private final BloodLust plugin;
    private final Random random;
    private final Set<UUID> playersWithBonus;
    private final BloodMoonMobHandler mobHandler;
    private final BloodMoonAchievementManager achievementManager;

    private boolean bloodMoonActive;
    private boolean bloodMoonScheduledForNextNight;
    private BossBar bloodMoonBossBar;
    private BukkitTask checkerTask;
    private long lastCheckedDay;

    public BloodMoonManager(BloodLust plugin) {
        this.plugin = plugin;
        this.random = new Random();
        this.playersWithBonus = new HashSet<>();
        this.mobHandler = new BloodMoonMobHandler(this, plugin);
        this.achievementManager = new BloodMoonAchievementManager(plugin, this);
        this.bloodMoonActive = false;
        this.bloodMoonScheduledForNextNight = false;
        this.lastCheckedDay = -1;

        // Register plugin messaging channels for client mod communication
        Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, BLOOD_MOON_CHANNEL);
        Bukkit.getMessenger().registerIncomingPluginChannel(plugin, BLOOD_MOON_REQUEST_CHANNEL,
                (channel, player, message) -> {
                    // Client is requesting blood moon status, send current state
                    sendBloodMoonState(player, bloodMoonActive);
                });

        createBossBar();
        startTimeChecker();
        registerListeners();
    }

    private void createBossBar() {
        bloodMoonBossBar = BossBar.bossBar(
                Component.text("BLOOD MOON", NamedTextColor.DARK_RED, TextDecoration.BOLD),
                1.0f,
                BossBar.Color.RED,
                BossBar.Overlay.PROGRESS
        );
    }

    private void registerListeners() {
        Bukkit.getPluginManager().registerEvents(new BloodMoonListener(this), plugin);
        Bukkit.getPluginManager().registerEvents(mobHandler, plugin);
        Bukkit.getPluginManager().registerEvents(achievementManager, plugin);
    }

    private void startTimeChecker() {
        checkerTask = new BukkitRunnable() {
            @Override
            public void run() {
                for (World world : Bukkit.getWorlds()) {
                    if (world.getEnvironment() != World.Environment.NORMAL) {
                        continue;
                    }
                    checkWorldTime(world);
                }
            }
        }.runTaskTimer(plugin, 20L, 20L); // Check every second
    }

    private void checkWorldTime(World world) {
        long time = world.getTime();
        long fullTime = world.getFullTime();
        long currentDay = fullTime / 24000;

        boolean isNight = time >= 13000 && time < 23000;
        boolean isFullMoon = isFullMoon(world);

        // Check for new night starting
        if (time >= 13000 && time < 13100 && currentDay != lastCheckedDay) {
            lastCheckedDay = currentDay;

            // Check if blood moon should start
            if (bloodMoonScheduledForNextNight) {
                bloodMoonScheduledForNextNight = false;
                // Set moon phase to full moon
                setFullMoon(world);
                startBloodMoon(world, false);
            } else if (isFullMoon && !bloodMoonActive) {
                // 25% chance on full moon
                if (random.nextDouble() < 0.25) {
                    startBloodMoon(world, true);
                }
            }
        }


        if (bloodMoonActive) {
            bloodMoonTicksActive += 20;
            float progress = Math.max(0f, 1f - ((float) bloodMoonTicksActive / BLOOD_MOON_DURATION_TICKS));
            bloodMoonBossBar.progress(progress);
            if (bloodMoonTicksActive >= BLOOD_MOON_DURATION_TICKS) {
                endBloodMoon(world);
            }
        }
    }

    private void updateBossBarProgress(long time) {
        // Night is from 13000 to 23000 (10000 ticks)
        long nightStart = 13000;
        long nightEnd = 23000;
        long nightDuration = nightEnd - nightStart;

        long elapsed = time - nightStart;
        float remaining = 1.0f - ((float) elapsed / nightDuration);

        bloodMoonBossBar.progress(Math.max(0.0f, Math.min(1.0f, remaining)));
    }

    private boolean isFullMoon(World world) {
        // Minecraft moon phases: 0 = full moon, cycles every 8 days
        long fullTime = world.getFullTime();
        int moonPhase = (int) ((fullTime / 24000) % 8);
        return moonPhase == 0;
    }

    private void setFullMoon(World world) {
        long fullTime = world.getFullTime();
        int currentPhase = (int) ((fullTime / 24000) % 8);
        if (currentPhase != 0) {
            // Adjust to make it a full moon while preserving current time of day
            long timeOfDay = fullTime % 24000;
            long currentDay = fullTime / 24000;
            long daysToAdd = (8 - currentPhase) % 8;
            world.setFullTime((currentDay + daysToAdd) * 24000 + timeOfDay);
        }
    }

    public void forceBloodMoon() {
        World world = Bukkit.getWorlds().get(0); // Get overworld

        // Set time to night
        world.setTime(13000);

        // Set to full moon by adjusting full time
        long fullTime = world.getFullTime();
        int currentPhase = (int) ((fullTime / 24000) % 8);
        if (currentPhase != 0) {
            // Adjust to make it a full moon
            long daysToAdd = (8 - currentPhase) % 8;
            world.setFullTime(fullTime + (daysToAdd * 24000) - (fullTime % 24000) + 13000);
        }

        startBloodMoon(world, false);
    }

    public void scheduleBloodMoonForNextNight() {
        bloodMoonScheduledForNextNight = true;
    }

    public boolean isBloodMoonScheduled() {
        return bloodMoonScheduledForNextNight;
    }

    private void startBloodMoon(World world, boolean natural) {
        if (bloodMoonActive) {
            return;
        }

        bloodMoonActive = true;
        bloodMoonTicksActive = 0;
        bloodMoonBossBar.progress(1.0f);
        plugin.getLogger().info("Blood Moon has started! (Natural: " + natural + ")");

        // Start achievement tracking
        achievementManager.onBloodMoonStart();

        // Announce blood moon
        Title title = Title.title(
                Component.text("BLOOD MOON", NamedTextColor.DARK_RED, TextDecoration.BOLD),
                Component.text("The night grows dangerous...", NamedTextColor.RED),
                Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(3), Duration.ofMillis(500))
        );

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showTitle(title);
            player.showBossBar(bloodMoonBossBar);
            applyDamageBonus(player);
            sendBloodMoonState(player, true);
        }

        // Broadcast message
        Bukkit.broadcast(Component.text(" A Blood Moon rises...", NamedTextColor.DARK_RED, TextDecoration.BOLD));
    }

    private void endBloodMoon(World world) {
        if (!bloodMoonActive) {
            return;
        }

        // Check achievements before ending
        achievementManager.onBloodMoonEnd();

        bloodMoonActive = false;
        bloodMoonTicksActive = 0;
        plugin.getLogger().info("Blood Moon has ended!");

        // Announce end
        Title title = Title.title(
                Component.text("DAWN", NamedTextColor.GOLD, TextDecoration.BOLD),
                Component.text("The Blood Moon fades...", NamedTextColor.YELLOW),
                Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(2), Duration.ofMillis(500))
        );

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showTitle(title);
            player.hideBossBar(bloodMoonBossBar);
            removeDamageBonus(player);
            sendBloodMoonState(player, false);
        }

        Bukkit.broadcast(Component.text("☀ The Blood Moon has passed. You survived the night.", NamedTextColor.GOLD));
    }

    private void sendBloodMoonState(Player player, boolean active) {
        // Send plugin message to client mod
        byte[] data = new byte[]{(byte) (active ? 1 : 0)};
        player.sendPluginMessage(plugin, BLOOD_MOON_CHANNEL, data);
    }

    public void applyDamageBonus(Player player) {
        if (!bloodMoonActive || playersWithBonus.contains(player.getUniqueId())) {
            return;
        }

        AttributeInstance attackDamage = player.getAttribute(Attribute.ATTACK_DAMAGE);
        if (attackDamage != null) {
            org.bukkit.NamespacedKey key = new org.bukkit.NamespacedKey(plugin, BLOOD_MOON_DAMAGE_KEY);

            // Remove any existing blood moon modifier first
            attackDamage.getModifiers().stream()
                    .filter(mod -> mod.getKey().equals(key))
                    .forEach(attackDamage::removeModifier);

            // Add new modifier
            AttributeModifier modifier = new AttributeModifier(
                    key,
                    STRENGTH_1_DAMAGE_BONUS,
                    AttributeModifier.Operation.ADD_NUMBER
            );
            attackDamage.addModifier(modifier);
            playersWithBonus.add(player.getUniqueId());
        }
    }

    public void removeDamageBonus(Player player) {
        AttributeInstance attackDamage = player.getAttribute(Attribute.ATTACK_DAMAGE);
        if (attackDamage != null) {
            org.bukkit.NamespacedKey key = new org.bukkit.NamespacedKey(plugin, BLOOD_MOON_DAMAGE_KEY);
            attackDamage.getModifiers().stream()
                    .filter(mod -> mod.getKey().equals(key))
                    .forEach(attackDamage::removeModifier);
        }
        playersWithBonus.remove(player.getUniqueId());
    }

    public void onPlayerJoin(Player player) {
        if (bloodMoonActive) {
            player.showBossBar(bloodMoonBossBar);
            applyDamageBonus(player);
            sendBloodMoonState(player, true);
            achievementManager.onPlayerJoinDuringBloodMoon(player);
        }
    }

    public void onPlayerQuit(Player player) {
        player.hideBossBar(bloodMoonBossBar);
        removeDamageBonus(player);
        if (bloodMoonActive) {
            achievementManager.onPlayerQuitDuringBloodMoon(player);
        }
    }

    public boolean isBloodMoonActive() {
        return bloodMoonActive;
    }

    public void shutdown() {
        if (checkerTask != null) {
            checkerTask.cancel();
        }

        // Clean up boss bars and damage bonuses
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.hideBossBar(bloodMoonBossBar);
            removeDamageBonus(player);
        }

        // Unregister plugin messaging channels
        Bukkit.getMessenger().unregisterOutgoingPluginChannel(plugin, BLOOD_MOON_CHANNEL);
        Bukkit.getMessenger().unregisterIncomingPluginChannel(plugin, BLOOD_MOON_REQUEST_CHANNEL);
    }

    public BloodLust getPlugin() {
        return plugin;
    }
}