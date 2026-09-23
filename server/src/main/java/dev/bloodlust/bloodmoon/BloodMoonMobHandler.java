package dev.bloodlust.bloodmoon;

import dev.bloodlust.BloodLust;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Random;

public class BloodMoonMobHandler implements Listener {

    private final BloodMoonManager manager;
    private final Random random;
    private final NamespacedKey bloodMoonMobKey;

    public BloodMoonMobHandler(BloodMoonManager manager, BloodLust plugin) {
        this.manager = manager;
        this.random = new Random();
        this.bloodMoonMobKey = new NamespacedKey(plugin, "blood_moon_mob");
    }

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (!manager.isBloodMoonActive()) {
            return;
        }

        // Only affect natural spawns and spawner spawns during blood moon
        if (event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.NATURAL
                && event.getSpawnReason() != CreatureSpawnEvent.SpawnReason.SPAWNER) {
            return;
        }

        Entity entity = event.getEntity();

        if (entity instanceof Skeleton skeleton) {
            tagAsBloodMoonMob(skeleton);
            equipBloodMoonSkeleton(skeleton);
        } else if (entity instanceof Zombie zombie && !(entity instanceof ZombieVillager)) {
            tagAsBloodMoonMob(zombie);
            equipBloodMoonZombie(zombie);
        } else if (entity instanceof Creeper creeper) {
            tagAsBloodMoonMob(creeper);
            makeChargedCreeper(creeper);
        } else if (entity instanceof Spider spider) {
            tagAsBloodMoonMob(spider);
            applySpiderEffects(spider);
        }
    }

    private void tagAsBloodMoonMob(LivingEntity entity) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        pdc.set(bloodMoonMobKey, PersistentDataType.BOOLEAN, true);
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        PersistentDataContainer pdc = entity.getPersistentDataContainer();

        // Check if this is a blood moon mob
        if (pdc.has(bloodMoonMobKey, PersistentDataType.BOOLEAN)) {
            // Clear all drops
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }

    private void equipBloodMoonSkeleton(Skeleton skeleton) {
        EntityEquipment equipment = skeleton.getEquipment();
        if (equipment == null) return;

        // Create maxed out bow
        ItemStack bow = new ItemStack(Material.BOW);
        bow.addUnsafeEnchantment(Enchantment.POWER, 6);
        bow.addEnchantment(Enchantment.PUNCH, 2);
        bow.addEnchantment(Enchantment.FLAME, 1);
        bow.addEnchantment(Enchantment.INFINITY, 1);
        bow.addEnchantment(Enchantment.UNBREAKING, 3);

        equipment.setItemInMainHand(bow);
        equipment.setItemInMainHandDropChance(0.0f); // Don't drop the OP bow

        // Give them some armor too for extra danger
        equipment.setHelmet(new ItemStack(Material.IRON_HELMET));
        equipment.setHelmetDropChance(0.1f);
    }

    private void equipBloodMoonZombie(Zombie zombie) {
        EntityEquipment equipment = zombie.getEquipment();
        if (equipment == null) return;

        // Create maxed out diamond armor
        ItemStack helmet = createMaxedDiamondArmor(Material.DIAMOND_HELMET);
        ItemStack chestplate = createMaxedDiamondArmor(Material.DIAMOND_CHESTPLATE);
        ItemStack leggings = createMaxedDiamondArmor(Material.DIAMOND_LEGGINGS);
        ItemStack boots = createMaxedDiamondArmor(Material.DIAMOND_BOOTS);

        equipment.setHelmet(helmet);
        equipment.setChestplate(chestplate);
        equipment.setLeggings(leggings);
        equipment.setBoots(boots);

        // Low drop chances for the gear
        equipment.setHelmetDropChance(0.05f);
        equipment.setChestplateDropChance(0.05f);
        equipment.setLeggingsDropChance(0.05f);
        equipment.setBootsDropChance(0.05f);

        // Give them a diamond sword too
        ItemStack sword = new ItemStack(Material.DIAMOND_SWORD);
        sword.addEnchantment(Enchantment.SHARPNESS, 5);
        sword.addEnchantment(Enchantment.FIRE_ASPECT, 2);
        sword.addEnchantment(Enchantment.KNOCKBACK, 2);
        sword.addEnchantment(Enchantment.UNBREAKING, 3);

        equipment.setItemInMainHand(sword);
        equipment.setItemInMainHandDropChance(0.05f);
    }

    private ItemStack createMaxedDiamondArmor(Material material) {
        ItemStack armor = new ItemStack(material);
        armor.addEnchantment(Enchantment.PROTECTION, 4);
        armor.addEnchantment(Enchantment.UNBREAKING, 3);

        // Add specific enchantments based on armor type
        if (material == Material.DIAMOND_HELMET) {
            armor.addEnchantment(Enchantment.RESPIRATION, 3);
            armor.addEnchantment(Enchantment.AQUA_AFFINITY, 1);
        } else if (material == Material.DIAMOND_BOOTS) {
            armor.addEnchantment(Enchantment.FEATHER_FALLING, 4);
            armor.addEnchantment(Enchantment.DEPTH_STRIDER, 3);
        }

        return armor;
    }

    private void makeChargedCreeper(Creeper creeper) {
        creeper.setPowered(true);
    }

    private void applySpiderEffects(Spider spider) {
        // Apply random potion effects to spiders
        int effectCount = random.nextInt(2) + 1; // 1-2 effects

        PotionEffectType[] possibleEffects = {
                PotionEffectType.SPEED,
                PotionEffectType.STRENGTH,
                PotionEffectType.REGENERATION,
                PotionEffectType.RESISTANCE,
                PotionEffectType.INVISIBILITY
        };

        for (int i = 0; i < effectCount; i++) {
            PotionEffectType effectType = possibleEffects[random.nextInt(possibleEffects.length)];
            int amplifier = random.nextInt(2); // Level 1 or 2
            int duration = Integer.MAX_VALUE; // Permanent (until mob dies)

            spider.addPotionEffect(new PotionEffect(effectType, duration, amplifier, false, true));
        }
    }
}
