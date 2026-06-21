package dev.bloodlust.items;

import dev.bloodlust.BloodLust;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ReapersScytheListener implements Listener {

    private final BloodLust plugin;
    private final ReapersScythe scythe;
    private final Map<UUID, Long> abilityCooldown;
    private BukkitTask darknessTask;

    private static final long ABILITY_COOLDOWN_MS = 120000; // 120 second cooldown
    private static final int DARKNESS_RADIUS = 30;
    private static final int SCULK_RADIUS = 15;
    private static final int DARKNESS_DURATION_TICKS = 60; // 3 seconds, refreshed constantly

    // Blocks that can be replaced with sculk
    private static final Set<Material> REPLACEABLE_BLOCKS = Set.of(
            Material.STONE, Material.COBBLESTONE, Material.MOSSY_COBBLESTONE,
            Material.GRANITE, Material.DIORITE, Material.ANDESITE,
            Material.DEEPSLATE, Material.COBBLED_DEEPSLATE,
            Material.DIRT, Material.GRASS_BLOCK, Material.PODZOL, Material.MYCELIUM,
            Material.COARSE_DIRT, Material.ROOTED_DIRT, Material.MUD, Material.MUDDY_MANGROVE_ROOTS,
            Material.SAND, Material.RED_SAND, Material.GRAVEL,
            Material.SANDSTONE, Material.RED_SANDSTONE,
            Material.TERRACOTTA, Material.WHITE_TERRACOTTA, Material.ORANGE_TERRACOTTA,
            Material.MAGENTA_TERRACOTTA, Material.LIGHT_BLUE_TERRACOTTA, Material.YELLOW_TERRACOTTA,
            Material.LIME_TERRACOTTA, Material.PINK_TERRACOTTA, Material.GRAY_TERRACOTTA,
            Material.LIGHT_GRAY_TERRACOTTA, Material.CYAN_TERRACOTTA, Material.PURPLE_TERRACOTTA,
            Material.BLUE_TERRACOTTA, Material.BROWN_TERRACOTTA, Material.GREEN_TERRACOTTA,
            Material.RED_TERRACOTTA, Material.BLACK_TERRACOTTA,
            Material.NETHERRACK, Material.BASALT, Material.BLACKSTONE,
            Material.END_STONE, Material.CLAY,
            Material.SNOW_BLOCK, Material.PACKED_ICE, Material.BLUE_ICE,
            Material.SOUL_SAND, Material.SOUL_SOIL,
            Material.CALCITE, Material.TUFF, Material.DRIPSTONE_BLOCK
    );

    public ReapersScytheListener(BloodLust plugin, ReapersScythe scythe) {
        this.plugin = plugin;
        this.scythe = scythe;
        this.abilityCooldown = new HashMap<>();

        startDarknessAuraTask();
    }

    private void startDarknessAuraTask() {
        darknessTask = new BukkitRunnable() {
            @Override
            public void run() {
                for (Player holder : Bukkit.getOnlinePlayers()) {
                    // Check if player is holding the scythe in main hand
                    ItemStack mainHand = holder.getInventory().getItemInMainHand();
                    if (!scythe.isReapersScythe(mainHand)) {
                        continue;
                    }

                    // Apply darkness to all nearby players
                    for (Player target : Bukkit.getOnlinePlayers()) {
                        if (target.equals(holder)) {
                            continue;
                        }

                        if (target.getWorld().equals(holder.getWorld()) &&
                            target.getLocation().distance(holder.getLocation()) <= DARKNESS_RADIUS) {
                            target.addPotionEffect(new PotionEffect(
                                    PotionEffectType.DARKNESS,
                                    DARKNESS_DURATION_TICKS,
                                    0,
                                    false,
                                    false,
                                    true
                            ));
                        }
                    }
                }
            }
        }.runTaskTimer(plugin, 20L, 40L); // Check every 2 seconds
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();

        // Must be sneaking to activate
        if (!player.isSneaking()) {
            return;
        }

        // Check if the dropped item is the Reaper's Scythe
        ItemStack droppedItem = event.getItemDrop().getItemStack();
        if (!scythe.isReapersScythe(droppedItem)) {
            return;
        }

        // Cancel the drop and activate ability
        event.setCancelled(true);
        activateSculkCorruption(player);
    }

    /**
     * Triggered when a modded client sends the ability keybind.
     * Checks if player is holding the scythe and activates the ability.
     */
    public void triggerAbilityFromClient(Player player) {
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        if (scythe.isReapersScythe(mainHand)) {
            activateSculkCorruption(player);
        }
    }

    private void activateSculkCorruption(Player wielder) {
        // Check cooldown
        long currentTime = System.currentTimeMillis();
        Long lastUse = abilityCooldown.get(wielder.getUniqueId());
        if (lastUse != null && (currentTime - lastUse) < ABILITY_COOLDOWN_MS) {
            long remainingSeconds = (ABILITY_COOLDOWN_MS - (currentTime - lastUse)) / 1000;
            wielder.sendMessage(Component.text("Sculk Corruption on cooldown! ", NamedTextColor.RED)
                    .append(Component.text(remainingSeconds + "s remaining", NamedTextColor.GRAY)));
            return;
        }

        // Set cooldown
        abilityCooldown.put(wielder.getUniqueId(), currentTime);

        wielder.sendMessage(Component.text("You unleash Sculk Corruption!", NamedTextColor.DARK_AQUA));

        Location center = wielder.getLocation();
        int blocksCorrupted = 0;

        // Create a sphere of sculk
        for (int x = -SCULK_RADIUS; x <= SCULK_RADIUS; x++) {
            for (int y = -SCULK_RADIUS; y <= SCULK_RADIUS; y++) {
                for (int z = -SCULK_RADIUS; z <= SCULK_RADIUS; z++) {
                    // Check if within sphere
                    if (x * x + y * y + z * z <= SCULK_RADIUS * SCULK_RADIUS) {
                        Block block = center.clone().add(x, y, z).getBlock();

                        if (REPLACEABLE_BLOCKS.contains(block.getType())) {
                            block.setType(Material.SCULK);
                            blocksCorrupted++;
                        }
                    }
                }
            }
        }

        wielder.sendMessage(Component.text("Corrupted " + blocksCorrupted + " blocks into Sculk!", NamedTextColor.GRAY));
    }

    public void shutdown() {
        if (darknessTask != null) {
            darknessTask.cancel();
        }
    }

    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        if (!scythe.isReapersScythe(player.getInventory().getItemInMainHand())) return;
        org.bukkit.Location loc = event.getEntity().getLocation().add(0, 1, 0);
        loc.getWorld().spawnParticle(Particle.DUST, loc, 20, 0.3, 0.5, 0.3,
                new Particle.DustOptions(org.bukkit.Color.RED, 1.5f));
    }
}
