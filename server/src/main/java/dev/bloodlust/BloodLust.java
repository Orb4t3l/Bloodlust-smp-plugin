package dev.bloodlust;

import dev.bloodlust.achievements.BloodLustAchievementManager;
import dev.bloodlust.blood.BloodListener;
import dev.bloodlust.blood.BloodManager;
import dev.bloodlust.bloodmoon.BloodMoonManager;
import dev.bloodlust.client.ModdedClientManager;
import dev.bloodlust.commands.BloodLustCommand;
import dev.bloodlust.commands.RecipeViewer;
import dev.bloodlust.commands.RecipeViewerListener;
import dev.bloodlust.crown.CrimsonCrownManager;
import dev.bloodlust.crown.CrownCosmeticListener;
import dev.bloodlust.items.*;
import dev.bloodlust.listeners.*;
import dev.bloodlust.recipes.BloodRecipeManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class BloodLust extends JavaPlugin {

    private static BloodLust instance;
    private BloodMoonManager bloodMoonManager;
    private ModdedClientManager moddedClientManager;
    private BloodlustBlade bloodlustBlade;
    private BloodlustBladeListener bloodlustBladeListener;
    private BloodboundShield bloodboundShield;
    private BloodboundShieldListener bloodboundShieldListener;
    private CloakOfTheDead cloakOfTheDead;
    private CloakOfTheDeadListener cloakOfTheDeadListener;
    private ReapersScythe reapersScythe;
    private ReapersScytheListener reapersScytheListener;
    private DragonEggListener dragonEggListener;
    private BloodMace bloodMace;
    private BloodManager bloodManager;
    private BloodBottle bloodBottle;
    private DeathRevive deathRevive;
    private BloodMoonCore bloodMoonCore;
    private BloodRecipeManager bloodRecipeManager;
    private LocalStormManager localStormManager;
    private PhantomListener phantomListener;
    private VoltageCrossbow voltageCrossbow;
    private VoltageCrossbowListener voltageCrossbowListener;
    private ThunderboltBow thunderboltBow;
    private ThunderboltBowListener thunderboltBowListener;
    private ScepterOfHades scepterOfHades;
    private ScepterOfHadesListener scepterOfHadesListener;
    private CrimsonCrownManager crimsonCrownManager;
    private CrownCosmeticListener crownCosmeticListener;
    private BloodLustAchievementManager achievementManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();

        bloodMoonManager = new BloodMoonManager(this);

        moddedClientManager = new ModdedClientManager(this);
        Bukkit.getPluginManager().registerEvents(moddedClientManager, this);

        bloodBottle = new BloodBottle(this);
        bloodManager = new BloodManager(this);
        deathRevive = new DeathRevive(this);
        bloodMoonCore = new BloodMoonCore(this);
        bloodRecipeManager = new BloodRecipeManager(this, bloodBottle, deathRevive, bloodMoonCore);
        bloodRecipeManager.registerRecipes();

        bloodlustBlade = new BloodlustBlade(this);
        bloodboundShield = new BloodboundShield(this);
        cloakOfTheDead = new CloakOfTheDead(this);
        reapersScythe = new ReapersScythe(this);
        bloodMace = new BloodMace(this);
        voltageCrossbow = new VoltageCrossbow(this);
        thunderboltBow = new ThunderboltBow(this);
        scepterOfHades = new ScepterOfHades(this);

        bloodlustBladeListener = new BloodlustBladeListener(this, bloodlustBlade, moddedClientManager);
        bloodlustBladeListener.setBloodboundShield(bloodboundShield);
        bloodboundShieldListener = new BloodboundShieldListener(this, bloodboundShield);
        cloakOfTheDeadListener = new CloakOfTheDeadListener(this, cloakOfTheDead, moddedClientManager);
        reapersScytheListener = new ReapersScytheListener(this, reapersScythe);
        voltageCrossbowListener = new VoltageCrossbowListener(this, voltageCrossbow);
        thunderboltBowListener = new ThunderboltBowListener(this, thunderboltBow);
        scepterOfHadesListener = new ScepterOfHadesListener(this, scepterOfHades);

        // All listeners exist now — safe to set callbacks
        moddedClientManager.setBladeAbilityCallback(bloodlustBladeListener::triggerAbilityFromClient);
        moddedClientManager.setCloakAbilityCallback(cloakOfTheDeadListener::triggerAbilityFromClient);
        moddedClientManager.setScytheAbilityCallback(reapersScytheListener::triggerAbilityFromClient);




        Bukkit.getPluginManager().registerEvents(bloodlustBladeListener, this);
        Bukkit.getPluginManager().registerEvents(bloodboundShieldListener, this);
        Bukkit.getPluginManager().registerEvents(cloakOfTheDeadListener, this);
        Bukkit.getPluginManager().registerEvents(reapersScytheListener, this);
        Bukkit.getPluginManager().registerEvents(voltageCrossbowListener, this);
        Bukkit.getPluginManager().registerEvents(thunderboltBowListener, this);
        Bukkit.getPluginManager().registerEvents(scepterOfHadesListener, this);
        achievementManager = new BloodLustAchievementManager(this);
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                achievementManager.checkWeaponMaster(player, bloodlustBlade, bloodboundShield, cloakOfTheDead, reapersScythe);
            }
        }, 100L, 100L);
        crimsonCrownManager = new CrimsonCrownManager(this, bloodManager);
        crownCosmeticListener = new CrownCosmeticListener(this, crimsonCrownManager);

        Bukkit.getPluginManager().registerEvents(new NetheriteArmorBlocker(this), this);
        Bukkit.getPluginManager().registerEvents(new MaceEnchantBlocker(this), this);

        dragonEggListener = new DragonEggListener(this);
        Bukkit.getPluginManager().registerEvents(dragonEggListener, this);

        Bukkit.getPluginManager().registerEvents(new BloodListener(this, bloodManager, bloodBottle), this);
        Bukkit.getPluginManager().registerEvents(new DeathReviveListener(this, deathRevive, bloodManager), this);
        Bukkit.getPluginManager().registerEvents(new BloodMoonCoreListener(this, bloodMoonCore, bloodMoonManager), this);

        // All items initialized above — no nulls here
        Bukkit.getPluginManager().registerEvents(new ItemDespawnBlocker(this, bloodlustBlade,
                bloodboundShield, cloakOfTheDead, reapersScythe, voltageCrossbow, thunderboltBow, scepterOfHades), this);

        RecipeViewer recipeViewer = new RecipeViewer(this, bloodRecipeManager);
        Bukkit.getPluginManager().registerEvents(new RecipeViewerListener(this), this);

        // Use class fields, not local variables
        localStormManager = new LocalStormManager(this);
        phantomListener = new PhantomListener(this, bloodMoonManager);
        Bukkit.getPluginManager().registerEvents(phantomListener, this);

        BloodLustCommand bloodLustCommand = new BloodLustCommand(this, bloodMoonManager,
                bloodlustBlade, bloodboundShield, cloakOfTheDead, reapersScythe, bloodMace, bloodManager,
                bloodBottle, deathRevive, bloodMoonCore, recipeViewer, localStormManager,
                voltageCrossbow, thunderboltBow, scepterOfHades);
        getCommand("bloodlust").setExecutor(bloodLustCommand);
        getCommand("bloodlust").setTabCompleter(bloodLustCommand);

        getLogger().info("BloodLust has been enabled!");
    }

    @Override
    public void onDisable() {
        if (bloodMoonManager != null) bloodMoonManager.shutdown();
        if (moddedClientManager != null) moddedClientManager.shutdown();
        if (reapersScytheListener != null) reapersScytheListener.shutdown();
        if (dragonEggListener != null) dragonEggListener.shutdown();
        if (bloodManager != null) bloodManager.shutdown();
        if (localStormManager != null) localStormManager.shutdown();
        if (phantomListener != null) phantomListener.shutdown();
        if (scepterOfHadesListener != null) scepterOfHadesListener.shutdown();
        if (crimsonCrownManager != null) crimsonCrownManager.shutdown();
        if (crownCosmeticListener != null) crownCosmeticListener.shutdown();

        getLogger().info("BloodLust has been disabled!");
    }

    public static BloodLust getInstance() { return instance; }
    public BloodMoonManager getBloodMoonManager() { return bloodMoonManager; }
    public ModdedClientManager getModdedClientManager() { return moddedClientManager; }
    public BloodlustBlade getBloodlustBlade() { return bloodlustBlade; }
    public BloodlustBladeListener getBloodlustBladeListener() { return bloodlustBladeListener; }
    public BloodboundShield getBloodboundShield() { return bloodboundShield; }
    public BloodboundShieldListener getBloodboundShieldListener() { return bloodboundShieldListener; }
    public CloakOfTheDead getCloakOfTheDead() { return cloakOfTheDead; }
    public CloakOfTheDeadListener getCloakOfTheDeadListener() { return cloakOfTheDeadListener; }
    public ReapersScythe getReapersScythe() { return reapersScythe; }
    public ReapersScytheListener getReapersScytheListener() { return reapersScytheListener; }
    public BloodManager getBloodManager() { return bloodManager; }
    public BloodBottle getBloodBottle() { return bloodBottle; }
    public DeathRevive getDeathRevive() { return deathRevive; }
    public BloodMoonCore getBloodMoonCore() { return bloodMoonCore; }
    public BloodRecipeManager getBloodRecipeManager() { return bloodRecipeManager; }
    public BloodLustAchievementManager getAchievementManager() { return achievementManager; }
    public LocalStormManager getLocalStormManager() { return localStormManager; }
    public PhantomListener getPhantomListener() { return phantomListener; }
    public ScepterOfHadesListener getScepterOfHadesListener() { return scepterOfHadesListener; }
    public CrimsonCrownManager getCrimsonCrownManager() { return crimsonCrownManager; }
    public CrownCosmeticListener getCrownCosmeticListener() { return crownCosmeticListener; }
    public DragonEggListener getDragonEggListener() { return dragonEggListener; }
}