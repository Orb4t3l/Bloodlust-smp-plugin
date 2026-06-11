package dev.bloodlust;

import dev.bloodlust.blood.BloodListener;
import dev.bloodlust.blood.BloodManager;
import dev.bloodlust.bloodmoon.BloodMoonManager;
import dev.bloodlust.client.ModdedClientManager;
import dev.bloodlust.commands.BloodLustCommand;
import dev.bloodlust.commands.RecipeViewer;
import dev.bloodlust.commands.RecipeViewerListener;
import dev.bloodlust.items.*;
import dev.bloodlust.listeners.*;
import dev.bloodlust.recipes.BloodRecipeManager;
import org.bukkit.Bukkit;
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

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();

        // Initialize Blood Moon Manager
        bloodMoonManager = new BloodMoonManager(this);

        // Initialize Modded Client Manager
        moddedClientManager = new ModdedClientManager(this);
        Bukkit.getPluginManager().registerEvents(moddedClientManager, this);

        // Initialize Blood System
        bloodBottle = new BloodBottle(this);
        bloodManager = new BloodManager(this);
        deathRevive = new DeathRevive(this);
        bloodMoonCore = new BloodMoonCore(this);
        bloodRecipeManager = new BloodRecipeManager(this, bloodBottle, deathRevive, bloodMoonCore);

        // Register recipes
        bloodRecipeManager.registerRecipes();

        // Initialize Items
        bloodlustBlade = new BloodlustBlade(this);
        bloodboundShield = new BloodboundShield(this);
        cloakOfTheDead = new CloakOfTheDead(this);
        reapersScythe = new ReapersScythe(this);
        bloodMace = new BloodMace(this);

        // Initialize Listeners
        bloodlustBladeListener = new BloodlustBladeListener(this, bloodlustBlade, moddedClientManager);
        bloodlustBladeListener.setBloodboundShield(bloodboundShield);
        bloodboundShieldListener = new BloodboundShieldListener(this, bloodboundShield);
        cloakOfTheDeadListener = new CloakOfTheDeadListener(this, cloakOfTheDead, moddedClientManager);
        reapersScytheListener = new ReapersScytheListener(this, reapersScythe);

        // Set up ability callbacks for modded clients
        moddedClientManager.setBladeAbilityCallback(bloodlustBladeListener::triggerAbilityFromClient);
        moddedClientManager.setCloakAbilityCallback(cloakOfTheDeadListener::triggerAbilityFromClient);
        moddedClientManager.setScytheAbilityCallback(reapersScytheListener::triggerAbilityFromClient);
        moddedClientManager.setScepterAbilityCallback(scepterOfHadesListener::triggerAbilityFromClient);


        // Register item listeners
        Bukkit.getPluginManager().registerEvents(bloodlustBladeListener, this);
        Bukkit.getPluginManager().registerEvents(bloodboundShieldListener, this);
        Bukkit.getPluginManager().registerEvents(cloakOfTheDeadListener, this);
        Bukkit.getPluginManager().registerEvents(reapersScytheListener, this);



        // Register netherite armor blocker
        Bukkit.getPluginManager().registerEvents(new NetheriteArmorBlocker(this), this);

        // Register mace enchant blocker
        Bukkit.getPluginManager().registerEvents(new MaceEnchantBlocker(this), this);

        // Register dragon egg listener
        dragonEggListener = new DragonEggListener(this);
        Bukkit.getPluginManager().registerEvents(dragonEggListener, this);

        // Register blood listener
        Bukkit.getPluginManager().registerEvents(new BloodListener(this, bloodManager, bloodBottle), this);

        // Register death revive listener
        Bukkit.getPluginManager().registerEvents(new DeathReviveListener(this, deathRevive, bloodManager), this);

        // Register blood moon core listener
        Bukkit.getPluginManager().registerEvents(new BloodMoonCoreListener(this, bloodMoonCore, bloodMoonManager), this);

        // Register item despawn blocker
        Bukkit.getPluginManager().registerEvents(new ItemDespawnBlocker(this, bloodlustBlade,
                bloodboundShield, cloakOfTheDead,
                reapersScythe, voltageCrossbow, thunderboltBow), this);

        // Initialize recipe viewer
        RecipeViewer recipeViewer = new RecipeViewer(this, bloodRecipeManager);
        Bukkit.getPluginManager().registerEvents(new RecipeViewerListener(this), this);

       LocalStormManager localStormManager = new LocalStormManager(this);
       PhantomListener phantomListener = new PhantomListener(this, bloodMoonManager);
       getServer().getPluginManager().registerEvents(phantomListener, this);

        voltageCrossbow = new VoltageCrossbow(this);
        voltageCrossbowListener = new VoltageCrossbowListener(this, voltageCrossbow);

        thunderboltBow = new ThunderboltBow(this);
        thunderboltBowListener = new ThunderboltBowListener(this, thunderboltBow);
        Bukkit.getPluginManager().registerEvents(voltageCrossbowListener, this);
        Bukkit.getPluginManager().registerEvents(thunderboltBowListener, this);

        scepterOfHades = new ScepterOfHades(this);
        scepterOfHadesListener = new ScepterOfHadesListener(this, scepterOfHades);
        Bukkit.getPluginManager().registerEvents(scepterOfHadesListener, this);

        // Register unified command
        BloodLustCommand bloodLustCommand = new BloodLustCommand(this, bloodMoonManager,
                bloodlustBlade, bloodboundShield, cloakOfTheDead, reapersScythe, bloodMace, bloodManager,
                bloodBottle, deathRevive, bloodMoonCore, recipeViewer, localStormManager, voltageCrossbow, thunderboltBow, scepterOfHades);
        getCommand("bloodlust").setExecutor(bloodLustCommand);
        getCommand("bloodlust").setTabCompleter(bloodLustCommand);

        getLogger().info("BloodLust has been enabled!");
    }

    @Override
    public void onDisable() {
        if (bloodMoonManager != null) {
            bloodMoonManager.shutdown();
        }
        if (moddedClientManager != null) {
            moddedClientManager.shutdown();
        }
        if (reapersScytheListener != null) {
            reapersScytheListener.shutdown();
        }
        if (dragonEggListener != null) {
            dragonEggListener.shutdown();
        }
        if (bloodManager != null) {
            bloodManager.shutdown();
        }
        if (localStormManager != null) {
            localStormManager.shutdown();
        }
        if (phantomListener != null) {
            phantomListener.shutdown();
        }
        if (scepterOfHadesListener != null) {
            scepterOfHadesListener.shutdown();
        }


        getLogger().info("BloodLust has been disabled!");
    }

    public static BloodLust getInstance() {
        return instance;
    }

    public BloodMoonManager getBloodMoonManager() {
        return bloodMoonManager;
    }

    public ModdedClientManager getModdedClientManager() {
        return moddedClientManager;
    }

    public BloodlustBlade getBloodlustBlade() {
        return bloodlustBlade;
    }

    public BloodlustBladeListener getBloodlustBladeListener() {
        return bloodlustBladeListener;
    }

    public BloodboundShield getBloodboundShield() {
        return bloodboundShield;
    }

    public BloodboundShieldListener getBloodboundShieldListener() {
        return bloodboundShieldListener;
    }

    public CloakOfTheDead getCloakOfTheDead() {
        return cloakOfTheDead;
    }

    public CloakOfTheDeadListener getCloakOfTheDeadListener() {
        return cloakOfTheDeadListener;
    }

    public ReapersScythe getReapersScythe() {
        return reapersScythe;
    }

    public ReapersScytheListener getReapersScytheListener() {
        return reapersScytheListener;
    }

    public BloodManager getBloodManager() {
        return bloodManager;
    }

    public BloodBottle getBloodBottle() {
        return bloodBottle;
    }

    public DeathRevive getDeathRevive() {
        return deathRevive;
    }

    public BloodMoonCore getBloodMoonCore() {
        return bloodMoonCore;
    }

    public BloodRecipeManager getBloodRecipeManager() {
        return bloodRecipeManager;
    }
}
