package dev.bloodlust.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class BloodLustClient implements ClientModInitializer {

    public static final String MOD_ID = "bloodlust-client";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    // Blood moon state
    private static boolean bloodMoonActive = false;

    // Players with low blood who should have red glow
    private static final Set<UUID> playersWithRedGlow = new HashSet<>();

    // Thread-local for tracking the current item being rendered (for first-person hands only)
    private static final ThreadLocal<ItemStack> currentRenderingItem = ThreadLocal.withInitial(() -> ItemStack.EMPTY);

    // Sky color settings
    private static final float MAX_RED_TINT_INTENSITY = 0.7f;
    private static final float FADE_SPEED = 0.02f; // How fast to fade (per tick)

    // Current intensity (for smooth transitions)
    private static float currentIntensity = 0.0f;

    // Request state
    private static boolean requestPending = false;
    private static int requestDelayTicks = 0;

    // Keybind for abilities
    private static KeyBinding abilityKeybind;

    @Override
    public void onInitializeClient() {
        LOGGER.info("BloodLust Client initializing...");

        // Register custom category and keybind (default: R key)
        KeyBinding.Category bloodlustCategory = KeyBinding.Category.create(
                Identifier.of("bloodlust", "category")
        );
        abilityKeybind = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bloodlust.ability",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                bloodlustCategory
        ));

        // Register payload types
        PayloadTypeRegistry.playS2C().register(BloodMoonPayload.ID, BloodMoonPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(LowBloodGlowPayload.ID, LowBloodGlowPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BloodMoonRequestPayload.ID, BloodMoonRequestPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ClientRegisterPayload.ID, ClientRegisterPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(AbilityTriggerPayload.ID, AbilityTriggerPayload.CODEC);

        // Register plugin message receiver for blood moon state
        ClientPlayNetworking.registerGlobalReceiver(BloodMoonPayload.ID, (payload, context) -> {
            bloodMoonActive = payload.active();
            LOGGER.info("Blood Moon state updated: " + (bloodMoonActive ? "ACTIVE" : "INACTIVE"));
        });

        // Register plugin message receiver for low blood glow
        ClientPlayNetworking.registerGlobalReceiver(LowBloodGlowPayload.ID, (payload, context) -> {
            playersWithRedGlow.clear();
            playersWithRedGlow.addAll(payload.glowingPlayers());
            LOGGER.debug("Updated red glow players: " + playersWithRedGlow.size() + " players");
        });

        // When joining a server, register as modded client and request blood moon state
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            // Set flag to request blood moon state
            requestPending = true;
            requestDelayTicks = 20; // Wait 1 second before requesting
            LOGGER.info("Scheduled blood moon state request and client registration");
        });

        // When disconnecting, reset blood moon state
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            bloodMoonActive = false;
            currentIntensity = 0.0f;
            requestPending = false;
            requestDelayTicks = 0;
            playersWithRedGlow.clear();
            LOGGER.info("Disconnected, reset blood moon state");
        });

        // Register tick event to update fade, handle delayed requests, and check keybind
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            updateFade();
            handlePendingRequest();
            handleAbilityKeybind();
        });

        LOGGER.info("BloodLust Client initialized!");
    }

    private static void updateFade() {
        float targetIntensity = bloodMoonActive ? MAX_RED_TINT_INTENSITY : 0.0f;

        if (currentIntensity < targetIntensity) {
            // Fade in
            currentIntensity = Math.min(currentIntensity + FADE_SPEED, targetIntensity);
        } else if (currentIntensity > targetIntensity) {
            // Fade out
            currentIntensity = Math.max(currentIntensity - FADE_SPEED, targetIntensity);
        }
    }

    private static void handlePendingRequest() {
        if (!requestPending) {
            return;
        }

        if (requestDelayTicks > 0) {
            requestDelayTicks--;
            return;
        }

        // Time to send the requests
        requestPending = false;

        // Register as modded client
        if (ClientPlayNetworking.canSend(ClientRegisterPayload.ID)) {
            ClientPlayNetworking.send(new ClientRegisterPayload());
            LOGGER.info("Registered as modded client with server");
        }

        // Request blood moon state
        if (ClientPlayNetworking.canSend(BloodMoonRequestPayload.ID)) {
            ClientPlayNetworking.send(new BloodMoonRequestPayload());
            LOGGER.info("Sent blood moon state request to server");
        } else {
            LOGGER.warn("Cannot send blood moon request - channel not available");
        }
    }

    private static void handleAbilityKeybind() {
        // Check if ability keybind was pressed
        while (abilityKeybind.wasPressed()) {
            if (ClientPlayNetworking.canSend(AbilityTriggerPayload.ID)) {
                // Send all ability triggers - server will check which item the player has
                ClientPlayNetworking.send(new AbilityTriggerPayload(AbilityTriggerPayload.BLADE_ABILITY));
                ClientPlayNetworking.send(new AbilityTriggerPayload(AbilityTriggerPayload.CLOAK_ABILITY));
                ClientPlayNetworking.send(new AbilityTriggerPayload(AbilityTriggerPayload.SCYTHE_ABILITY));
                ClientPlayNetworking.send(new AbilityTriggerPayload(AbilityTriggerPayload.SCEPTER_ABILITY));
            }
        }
    }

    /**
     * Gets the current keybind name for display in tooltips
     */
    public static String getAbilityKeybindName() {
        if (abilityKeybind == null) {
            return "R"; // Default
        }
        return abilityKeybind.getBoundKeyLocalizedText().getString();
    }

    public static boolean isBloodMoonActive() {
        return bloodMoonActive;
    }

    /**
     * Check if a player should have red glow (low blood during blood moon)
     */
    public static boolean shouldPlayerHaveRedGlow(UUID playerUuid) {
        return bloodMoonActive && playersWithRedGlow.contains(playerUuid);
    }

    public static void setBloodMoonActive(boolean active) {
        bloodMoonActive = active;
    }

    public static float getRedTintIntensity() {
        return currentIntensity;
    }

    public static boolean hasTint() {
        return currentIntensity > 0.001f;
    }

    /**
     * Set the current item being rendered (for first-person hands).
     * Called by HeldItemRendererMixin to track what's being rendered.
     */
    public static void setCurrentRenderingItem(ItemStack stack) {
        currentRenderingItem.set(stack != null ? stack : ItemStack.EMPTY);
    }

    /**
     * Get the current item being rendered.
     */
    public static ItemStack getCurrentRenderingItem() {
        return currentRenderingItem.get();
    }

    /**
     * Check if the current item being rendered should glow.
     * Only returns true if we're actively rendering a bloodlust item.
     */
    public static boolean shouldCurrentItemGlow() {
        return isBloodMoonActive() && isBloodlustItem(currentRenderingItem.get());
    }

    /**
     * Check if the given item is a Bloodlust custom item.
     */
    public static boolean isBloodlustItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }

        CustomModelDataComponent customModelData = stack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
        if (customModelData == null) {
            return false;
        }

        float value = customModelData.floats().isEmpty() ? 0 : customModelData.floats().get(0);

        // Bloodlust Blade
        if (stack.isOf(Items.NETHERITE_SWORD) && value >= 1) {
            return true;
        }
        // Reaper's Scythe
        if (stack.isOf(Items.NETHERITE_AXE) && value >= 1) {
            return true;
        }
        // Bloodbound Shield
        if (stack.isOf(Items.SHIELD) && value >= 1) {
            return true;
        }
        // Cloak of the Dead
        if (stack.isOf(Items.OMINOUS_BOTTLE) && value >= 1) {
            return true;
        }
        // Blood Moon Core
        if (stack.isOf(Items.HEART_OF_THE_SEA) && value >= 2) {
            return true;
        }

        if (stack.isOf(Items.CROSSBOW) && value >= 1) {
            return true;
        }


        if (stack.isOf(Items.BOW) && value >= 1) {
            return true;
        }

        // Inside isBloodlustItem():
        if (stack.isOf(Items.TRIDENT) && value >= 1) return true;

// New method:


        return false;
    }

    public static boolean isScepterOfHades(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isOf(Items.TRIDENT)) return false;
        CustomModelDataComponent cmd = stack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
        if (cmd == null || cmd.floats().isEmpty()) return false;
        return cmd.floats().get(0) >= 1;
    }
}
