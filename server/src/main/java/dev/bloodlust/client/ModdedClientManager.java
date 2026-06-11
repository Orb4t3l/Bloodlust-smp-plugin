package dev.bloodlust.client;

import dev.bloodlust.BloodLust;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public class ModdedClientManager implements Listener {

    private static final String CLIENT_REGISTER_CHANNEL = "bloodlust:client_register";
    private static final String ABILITY_TRIGGER_CHANNEL = "bloodlust:ability_trigger";

    private final BloodLust plugin;
    private final Set<UUID> moddedPlayers = new HashSet<>();

    // Callbacks for ability triggers
    private Consumer<Player> bladeAbilityCallback;
    private Consumer<Player> cloakAbilityCallback;
    private Consumer<Player> scytheAbilityCallback;
    private Consumer<Player> scepterAbilityCallback;

    public ModdedClientManager(BloodLust plugin) {
        this.plugin = plugin;
        registerChannels();
    }

    private void registerChannels() {
        // Register incoming channels
        Bukkit.getMessenger().registerIncomingPluginChannel(plugin, CLIENT_REGISTER_CHANNEL,
                (channel, player, message) -> {
                    // Client is registering as modded
                    moddedPlayers.add(player.getUniqueId());
                    plugin.getLogger().info(player.getName() + " registered as modded client");
                });

        Bukkit.getMessenger().registerIncomingPluginChannel(plugin, ABILITY_TRIGGER_CHANNEL,
                (channel, player, message) -> {
                    if (!isModdedPlayer(player)) {
                        return;
                    }

                    // Parse ability type from message
                    if (message.length < 1) {
                        return;
                    }

                    byte abilityType = message[0];
                    handleAbilityTrigger(player, abilityType);
                });
    }

    private void handleAbilityTrigger(Player player, byte abilityType) {
        switch (abilityType) {
            case 0: // Bloodlust Blade ability
                if (bladeAbilityCallback != null) {
                    bladeAbilityCallback.accept(player);
                }
                break;
            case 1: // Cloak of the Dead ability
                if (cloakAbilityCallback != null) {
                    cloakAbilityCallback.accept(player);
                }
                break;
            case 2: // Reaper's Scythe ability
                if (scytheAbilityCallback != null) {
                    scytheAbilityCallback.accept(player);
                }
                break;
            case 3:
                if (scepterAbilityCallback != null) {
                    scepterAbilityCallback.accept(player);
                }
                break;

            default:
                plugin.getLogger().warning("Unknown ability type: " + abilityType);
        }
    }

    public void setBladeAbilityCallback(Consumer<Player> callback) {
        this.bladeAbilityCallback = callback;
    }

    public void setCloakAbilityCallback(Consumer<Player> callback) {
        this.cloakAbilityCallback = callback;
    }

    public void setScytheAbilityCallback(Consumer<Player> callback) {
        this.scytheAbilityCallback = callback;
    }

    public void setScepterAbilityCallback(Consumer<Player> callback) {
        this.scepterAbilityCallback = callback;
    }


    public boolean isModdedPlayer(Player player) {
        return moddedPlayers.contains(player.getUniqueId());
    }

    public boolean isModdedPlayer(UUID playerId) {
        return moddedPlayers.contains(playerId);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        moddedPlayers.remove(event.getPlayer().getUniqueId());
    }

    public void shutdown() {
        Bukkit.getMessenger().unregisterIncomingPluginChannel(plugin, CLIENT_REGISTER_CHANNEL);
        Bukkit.getMessenger().unregisterIncomingPluginChannel(plugin, ABILITY_TRIGGER_CHANNEL);
        moddedPlayers.clear();
    }
}
