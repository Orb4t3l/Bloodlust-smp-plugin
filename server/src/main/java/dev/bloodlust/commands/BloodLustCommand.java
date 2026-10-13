package dev.bloodlust.commands;

import dev.bloodlust.BloodLust;
import dev.bloodlust.blood.BloodManager;
import dev.bloodlust.bloodmoon.BloodMoonManager;
import dev.bloodlust.items.*;
import dev.bloodlust.listeners.LocalStormManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class BloodLustCommand implements CommandExecutor, TabCompleter {

    private final BloodLust plugin;
    private final BloodMoonManager bloodMoonManager;
    private final BloodlustBlade bloodlustBlade;
    private final BloodboundShield bloodboundShield;
    private final CloakOfTheDead cloakOfTheDead;
    private final ReapersScythe reapersScythe;
    private final BloodMace bloodMace;
    private final BloodManager bloodManager;
    private final BloodBottle bloodBottle;
    private final DeathRevive deathRevive;
    private final BloodMoonCore bloodMoonCore;
    private final RecipeViewer recipeViewer;
    private final LocalStormManager localStormManager;
    private final VoltageCrossbow voltageCrossbow;
    private final ThunderboltBow thunderboltBow;
    private final ScepterOfHades scepterOfHades;

    private final List<String> subCommands = Arrays.asList("give", "bloodmoon", "blood", "extract", "recipe", "storm", "achievement", "crown");    private final List<String> itemNames = Arrays.asList("blade", "shield",
            "cloak", "scythe", "mace", "bottle", "revive", "core", "crossbow", "bow", "scepter");
    private final List<String> bloodSubCommands = Arrays.asList("add", "remove");

    public BloodLustCommand(BloodLust plugin, BloodMoonManager bloodMoonManager,
                            BloodlustBlade bloodlustBlade, BloodboundShield bloodboundShield,
                            CloakOfTheDead cloakOfTheDead, ReapersScythe reapersScythe,
                            BloodMace bloodMace, BloodManager bloodManager, BloodBottle bloodBottle,
                            DeathRevive deathRevive, BloodMoonCore bloodMoonCore,
                            RecipeViewer recipeViewer, LocalStormManager localStormManager,
                            VoltageCrossbow voltageCrossbow, ThunderboltBow thunderboltBow, ScepterOfHades scepterOfHades) {
        this.plugin = plugin;
        this.bloodMoonManager = bloodMoonManager;
        this.bloodlustBlade = bloodlustBlade;
        this.bloodboundShield = bloodboundShield;
        this.cloakOfTheDead = cloakOfTheDead;
        this.reapersScythe = reapersScythe;
        this.bloodMace = bloodMace;
        this.bloodManager = bloodManager;
        this.bloodBottle = bloodBottle;
        this.deathRevive = deathRevive;
        this.bloodMoonCore = bloodMoonCore;
        this.recipeViewer = recipeViewer;
        this.localStormManager = localStormManager;
        this.voltageCrossbow = voltageCrossbow;
        this.thunderboltBow = thunderboltBow;
        this.scepterOfHades = scepterOfHades;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "give":
                return handleGive(sender, args);
            case "bloodmoon":
                return handleBloodMoon(sender);
            case "blood":
                return handleBlood(sender, args);
            case "extract":
                return handleExtract(sender);
            case "recipe":
                return handleRecipe(sender, args);
            case "storm":
                return handleStorm(sender, args);

            case "achievement":
                return handleAchievement(sender, args);
            case "crown":
                return handleCrown(sender, args);


            default:
                sender.sendMessage(Component.text("Unknown subcommand: " + subCommand, NamedTextColor.RED));
                sendHelp(sender);
                return true;
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("═══ BloodLust Commands ═══", NamedTextColor.DARK_RED));

        // Admin commands
        if (sender.hasPermission("bloodlust.give")) {
            sender.sendMessage(Component.text("/bl give [item] (player) (amount)", NamedTextColor.RED)
                    .append(Component.text(" - Give a BloodLust item", NamedTextColor.GRAY)));
        }
        if (sender.hasPermission("bloodlust.bloodmoon")) {
            sender.sendMessage(Component.text("/bl bloodmoon", NamedTextColor.RED)
                    .append(Component.text(" - Force start a blood moon", NamedTextColor.GRAY)));
        }
        if (sender.hasPermission("bloodlust.admin")) {
            sender.sendMessage(Component.text("/bl blood add/remove [player] [amount]", NamedTextColor.RED)
                    .append(Component.text(" - Modify player blood", NamedTextColor.GRAY)));
        }

        // Player commands
        sender.sendMessage(Component.text("/bl blood", NamedTextColor.RED)
                .append(Component.text(" - Check your blood count", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/bl extract", NamedTextColor.RED)
                .append(Component.text(" - Extract blood into a bottle", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/bl recipe [item]", NamedTextColor.RED)
                .append(Component.text(" - View crafting recipe for an item", NamedTextColor.GRAY)));

        // Show items only if they have give permission
        if (sender.hasPermission("bloodlust.give")) {
            sender.sendMessage(Component.text("Items: ", NamedTextColor.GRAY)
                    .append(Component.text("blade, shield, cloak, scythe, mace, bottle, revive, core", NamedTextColor.DARK_RED)));
        }
    }

    private boolean handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("bloodlust.give")) {
            sender.sendMessage(Component.text("You don't have permission to use this command!", NamedTextColor.RED));
            return true;
        }

        // /bl give [item] (player) (amount)
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /bl give [item] (player) (amount)", NamedTextColor.RED));
            sender.sendMessage(Component.text("Items: blade, shield, cloak, scythe, mace, bottle, revive, core", NamedTextColor.GRAY));
            return true;
        }

        String itemName = args[1].toLowerCase();

        if (!itemNames.contains(itemName)) {
            sender.sendMessage(Component.text("Unknown item: " + itemName, NamedTextColor.RED));
            sender.sendMessage(Component.text("Items: blade, shield, cloak, scythe, mace, bottle, revive, core", NamedTextColor.GRAY));
            return true;
        }

        // Determine target player
        Player target;
        if (args.length >= 3) {
            target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage(Component.text("Player not found: " + args[2], NamedTextColor.RED));
                return true;
            }
        } else if (sender instanceof Player) {
            target = (Player) sender;
        } else {
            sender.sendMessage(Component.text("Please specify a player!", NamedTextColor.RED));
            return true;
        }

        // Determine amount
        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Integer.parseInt(args[3]);
                if (amount < 1 || amount > 64) {
                    sender.sendMessage(Component.text("Amount must be between 1 and 64!", NamedTextColor.RED));
                    return true;
                }
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid amount: " + args[3], NamedTextColor.RED));
                return true;
            }
        }

        // Create and give item(s)
        ItemStack item;
        String displayName;

        switch (itemName) {
            case "blade":
                item = bloodlustBlade.createBlade();
                displayName = "Bloodlust Blade";
                break;
            case "shield":
                item = bloodboundShield.createShield();
                displayName = "Bloodbound Shield";
                break;
            case "cloak":
                item = cloakOfTheDead.createCloak();
                displayName = "Cloak of the Dead";
                break;
            case "scythe":
                item = reapersScythe.createScythe();
                displayName = "Reaper's Scythe";
                break;
            case "mace":
                item = bloodMace.createMace();
                displayName = "Mace";
                break;
            case "bottle":
                item = bloodBottle.createBottle();
                displayName = "Blood Bottle";
                break;
            case "revive":
                item = deathRevive.createDeathRevive();
                displayName = "Death Revive";
                break;
            case "core":
                item = bloodMoonCore.createCore();
                displayName = "Blood Moon Core";
                break;
            case "crossbow":
                item = voltageCrossbow.createCrossbow();
                displayName = "Voltage Crossbow";
                break;
            case "bow":
                item = thunderboltBow.createBow();
                displayName = "Thunderbolt Bow";
                break;
            case "scepter":
                item = scepterOfHades.createScepter();
                displayName = "Scepter of Hades";
                break;
            default:
                sender.sendMessage(Component.text("Item not yet implemented: " + itemName, NamedTextColor.RED));
                return true;
        }

        // Give items
        for (int i = 0; i < amount; i++) {
            giveOrDrop(target, item.clone());
        }

        String amountStr = amount > 1 ? amount + "x " : "";
        target.sendMessage(Component.text("You received " + amountStr, NamedTextColor.GREEN)
                .append(Component.text(displayName, NamedTextColor.DARK_RED))
                .append(Component.text("!", NamedTextColor.GREEN)));

        if (!sender.equals(target)) {
            sender.sendMessage(Component.text("Gave " + amountStr, NamedTextColor.GREEN)
                    .append(Component.text(displayName, NamedTextColor.DARK_RED))
                    .append(Component.text(" to " + target.getName(), NamedTextColor.GREEN)));
        }

        return true;
    }

    private boolean handleBloodMoon(CommandSender sender) {
        if (!sender.hasPermission("bloodlust.bloodmoon")) {
            sender.sendMessage(Component.text("You don't have permission to use this command!", NamedTextColor.RED));
            return true;
        }

        if (bloodMoonManager.isBloodMoonActive()) {
            sender.sendMessage(Component.text("A Blood Moon is already active!", NamedTextColor.RED));
            return true;
        }

        sender.sendMessage(Component.text("Forcing a Blood Moon...", NamedTextColor.DARK_RED));
        bloodMoonManager.forceBloodMoon();

        return true;
    }

    private boolean handleBlood(CommandSender sender, String[] args) {
        // Check for admin subcommands: /bl blood add/remove [player] [amount]
        if (args.length >= 4 && (args[1].equalsIgnoreCase("add") || args[1].equalsIgnoreCase("remove"))) {
            return handleBloodAdmin(sender, args);
        }

        // Regular blood check
        if (!(sender instanceof Player)) {
            sender.sendMessage(Component.text("This command can only be used by players!", NamedTextColor.RED));
            return true;
        }

        Player player = (Player) sender;
        int blood = bloodManager.getBlood(player);
        int bonusHearts = bloodManager.getBonusHearts(player);

        sender.sendMessage(Component.text("═══ Blood Status ═══", NamedTextColor.DARK_RED));
        sender.sendMessage(Component.text("Blood: ", NamedTextColor.GRAY)
                .append(Component.text(blood + "/" + BloodManager.MAX_BLOOD, NamedTextColor.RED)));

        if (bonusHearts > 0) {
            sender.sendMessage(Component.text("Bonus Hearts (Blood Moon): ", NamedTextColor.GRAY)
                    .append(Component.text("+" + bonusHearts, NamedTextColor.GOLD)));
        }

        return true;
    }

    private boolean handleBloodAdmin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("bloodlust.admin")) {
            sender.sendMessage(Component.text("You don't have permission to use this command!", NamedTextColor.RED));
            return true;
        }

        // /bl blood add/remove [player] [amount]
        String action = args[1].toLowerCase();
        String playerName = args[2];
        int amount;

        try {
            amount = Integer.parseInt(args[3]);
            if (amount < 1) {
                sender.sendMessage(Component.text("Amount must be at least 1!", NamedTextColor.RED));
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(Component.text("Invalid amount: " + args[3], NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found: " + playerName, NamedTextColor.RED));
            return true;
        }

        int oldBlood = bloodManager.getBlood(target);
        int newBlood;

        if (action.equals("add")) {
            bloodManager.addBlood(target, amount);
            newBlood = bloodManager.getBlood(target);
            sender.sendMessage(Component.text("Added " + amount + " blood to " + target.getName() + ". ", NamedTextColor.GREEN)
                    .append(Component.text("(" + oldBlood + " -> " + newBlood + ")", NamedTextColor.GRAY)));
            target.sendMessage(Component.text("An admin added " + amount + " blood to you. ", NamedTextColor.GREEN)
                    .append(Component.text("Blood: " + newBlood + "/" + BloodManager.MAX_BLOOD, NamedTextColor.GRAY)));
        } else if (action.equals("remove")) {
            bloodManager.setBlood(target, oldBlood - amount);
            newBlood = bloodManager.getBlood(target);
            sender.sendMessage(Component.text("Removed " + amount + " blood from " + target.getName() + ". ", NamedTextColor.RED)
                    .append(Component.text("(" + oldBlood + " -> " + newBlood + ")", NamedTextColor.GRAY)));
            target.sendMessage(Component.text("An admin removed " + amount + " blood from you. ", NamedTextColor.RED)
                    .append(Component.text("Blood: " + newBlood + "/" + BloodManager.MAX_BLOOD, NamedTextColor.GRAY)));
        }

        return true;
    }

    private boolean handleExtract(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(Component.text("This command can only be used by players!", NamedTextColor.RED));
            return true;
        }

        Player player = (Player) sender;
        int currentBlood = bloodManager.getBlood(player);

        // Need at least 2 blood to extract (can't extract if it would kill you)
        if (currentBlood <= 1) {
            sender.sendMessage(Component.text("You don't have enough blood to extract!", NamedTextColor.RED));
            sender.sendMessage(Component.text("You need at least 2 blood to extract.", NamedTextColor.GRAY));
            return true;
        }

        // Remove 1 blood
        bloodManager.removeBlood(player, 1);

        // Give blood bottle
        giveOrDrop(player, bloodBottle.createBottle());

        int newBlood = bloodManager.getBlood(player);
        sender.sendMessage(Component.text("You extracted a Blood Bottle. ", NamedTextColor.DARK_RED)
                .append(Component.text("Blood: " + newBlood + "/" + BloodManager.MAX_BLOOD, NamedTextColor.GRAY)));

        return true;
    }

    private boolean handleRecipe(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(Component.text("This command can only be used by players!", NamedTextColor.RED));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /bl recipe [item] [variant]", NamedTextColor.RED));
            sender.sendMessage(Component.text("Craftable items: " + String.join(", ", recipeViewer.getRecipeNames()), NamedTextColor.GRAY));
            return true;
        }

        String itemName = args[1].toLowerCase();

        if (recipeViewer.getRecipeNames().stream().noneMatch(itemName::equalsIgnoreCase)) {
            sender.sendMessage(Component.text("Unknown or non-craftable item: " + itemName, NamedTextColor.RED));
            sender.sendMessage(Component.text("Craftable items: " + String.join(", ", recipeViewer.getRecipeNames()), NamedTextColor.GRAY));
            return true;
        }

        int variantNumber = 1;
        int recipeCount = recipeViewer.getRecipeCount(itemName);
        if (args.length >= 3) {
            try {
                variantNumber = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Variant must be a number.", NamedTextColor.RED));
                return true;
            }

            if (variantNumber < 1 || variantNumber > recipeCount) {
                sender.sendMessage(Component.text("Invalid variant. Available variants: 1-" + recipeCount, NamedTextColor.RED));
                return true;
            }
        }

        Player player = (Player) sender;
        recipeViewer.openRecipe(player, itemName, variantNumber);

        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            // Subcommand completion
            for (String sub : subCommands) {
                if (sub.startsWith(args[0].toLowerCase())) {
                    // Check permissions
                    if (sub.equals("give") && !sender.hasPermission("bloodlust.give")) continue;
                    if (sub.equals("bloodmoon") && !sender.hasPermission("bloodlust.bloodmoon")) continue;
                    completions.add(sub);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            // Item name completion for give
            for (String itemName : itemNames) {
                if (itemName.startsWith(args[1].toLowerCase())) {
                    completions.add(itemName);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("recipe")) {
            // Craftable item completion for recipe
            for (String itemName : recipeViewer.getRecipeNames()) {
                if (itemName.startsWith(args[1].toLowerCase())) {
                    completions.add(itemName);
                }
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("recipe")) {
            int recipeCount = recipeViewer.getRecipeCount(args[1]);
            for (int i = 1; i <= recipeCount; i++) {
                String variant = String.valueOf(i);
                if (variant.startsWith(args[2])) {
                    completions.add(variant);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("blood")) {
            // Blood subcommand completion (add/remove) for admins
            if (sender.hasPermission("bloodlust.admin")) {
                for (String sub : bloodSubCommands) {
                    if (sub.startsWith(args[1].toLowerCase())) {
                        completions.add(sub);
                    }
                }
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            // Player name completion for give
            completions = Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[2].toLowerCase()))
                    .collect(Collectors.toList());
        } else if (args.length == 3 && args[0].equalsIgnoreCase("blood") &&
                   (args[1].equalsIgnoreCase("add") || args[1].equalsIgnoreCase("remove"))) {
            // Player name completion for blood add/remove
            if (sender.hasPermission("bloodlust.admin")) {
                completions = Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(name -> name.toLowerCase().startsWith(args[2].toLowerCase()))
                        .collect(Collectors.toList());
            }
        } else if (args.length == 4 && args[0].equalsIgnoreCase("give")) {
            // Amount completion for give
            completions.addAll(Arrays.asList("1", "2", "4", "8", "16", "32", "64"));
        } else if (args.length == 4 && args[0].equalsIgnoreCase("blood") &&
                   (args[1].equalsIgnoreCase("add") || args[1].equalsIgnoreCase("remove"))) {
            // Amount completion for blood add/remove
            if (sender.hasPermission("bloodlust.admin")) {
                completions.addAll(Arrays.asList("1", "2", "5", "10"));
            }
               } else if (args.length == 2 && args[0].equalsIgnoreCase("storm")) {
       if (sender.hasPermission("bloodlust.admin")) {
           List<String> stormSubs = Arrays.asList("start", "stop", "status");
           stormSubs.stream()
                   .filter(s -> s.startsWith(args[1].toLowerCase()))
                   .forEach(completions::add);
       }
   } else if (args.length >= 3 && args.length <= 6 && args[0].equalsIgnoreCase("storm")
           && args[1].equalsIgnoreCase("start")) {
       if (sender.hasPermission("bloodlust.admin") && sender instanceof Player p) {
           // Suggest ~ relative shorthand for each coordinate
           int coordIndex = args.length - 2; // 1=x1, 2=z1, 3=x2, 4=z2
           String[] labels = {"<x1>", "<z1>", "<x2>", "<z2>"};
           if (coordIndex < labels.length && args[args.length - 1].isEmpty()) {
               completions.add("~");
           }
       }

   } else if (args.length == 7 && args[0].equalsIgnoreCase("storm")
           && args[1].equalsIgnoreCase("start")) {
       if (sender.hasPermission("bloodlust.admin")) {
           completions.addAll(Arrays.asList("30", "60", "120", "300", "600"));
       }

        } else if (args.length == 2 && args[0].equalsIgnoreCase("achievement")) {
            if (sender.hasPermission("bloodlust.admin")) {
                completions = Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("achievement")) {
            if (sender.hasPermission("bloodlust.admin")) {
                List<String> ids = Arrays.asList("phoenix", "aw_dang_it", "better_than_10", "blood_mastery", "weapon_master", "heavens_long_shot", "king_has_been_crowned");
                ids.stream().filter(id -> id.startsWith(args[2].toLowerCase())).forEach(completions::add);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("crown")) {
            if (sender.hasPermission("bloodlust.admin")) {
                completions = Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
        }






        return completions;
    }



    private boolean handleStorm(CommandSender sender, String[] args) {
        if (!sender.hasPermission("bloodlust.admin")) {
            sender.sendMessage(Component.text("You don't have permission to use this command!", NamedTextColor.RED));
            return true;
        }

        if (args.length < 2) {
            sendStormHelp(sender);
            return true;
        }

        switch (args[1].toLowerCase()) {
            case "start":
                return handleStormStart(sender, args);

            case "stop":
                if (!localStormManager.isActive()) {
                    sender.sendMessage(Component.text("There is no active storm to stop.", NamedTextColor.YELLOW));
                } else {
                    localStormManager.stopStorm();
                    sender.sendMessage(Component.text("⛈ Storm stopped.", NamedTextColor.AQUA));
                }
                return true;

            case "status":
                sender.sendMessage(Component.text("Storm status: ", NamedTextColor.GRAY)
                        .append(Component.text(localStormManager.getStatusString(), NamedTextColor.AQUA)));
                return true;

            default:
                sendStormHelp(sender);
                return true;
        }
    }


    private boolean handleStormStart(CommandSender sender, String[] args) {
        // Usage: /bl storm start <x1> <z1> <x2> <z2> <seconds>
        if (args.length < 7) {
            sender.sendMessage(Component.text("Usage: /bl storm start <x1> <z1> <x2> <z2> <seconds>", NamedTextColor.RED));
            return true;
        }

        double relX = (sender instanceof Player p) ? p.getLocation().getX() : 0;
        double relZ = (sender instanceof Player p) ? p.getLocation().getZ() : 0;

        double x1, z1, x2, z2;
        int duration;

        try {
            x1 = parseCoord(args[2], relX);
            z1 = parseCoord(args[3], relZ);
            x2 = parseCoord(args[4], relX);
            z2 = parseCoord(args[5], relZ);
            duration = Integer.parseInt(args[6]);
        } catch (NumberFormatException e) {
            sender.sendMessage(Component.text("Invalid coordinates or duration use numbers or ~ notation.", NamedTextColor.RED));
            return true;
        }

        if (duration < 1) {
            sender.sendMessage(Component.text("Duration must be at least 1 second.", NamedTextColor.RED));
            return true;
        }

        double areaWidth  = Math.abs(x2 - x1);
        double areaLength = Math.abs(z2 - z1);
        if (areaWidth > 2000 || areaLength > 2000) {
            sender.sendMessage(Component.text("Storm area cannot exceed 2000 blocks on either axis.", NamedTextColor.RED));
            return true;
        }

        World world = (sender instanceof Player p)
                ? p.getWorld()
                : Bukkit.getWorlds().get(0);

        localStormManager.startStorm(world, x1, z1, x2, z2, duration);

        sender.sendMessage(Component.text("⛈ Storm started!", NamedTextColor.AQUA));
        sender.sendMessage(Component.text(
                String.format(" From (%.0f, %.0f) to (%.0f, %.0f) for %ds in '%s'",
                        x1, z1, x2, z2, duration, world.getName()),
                NamedTextColor.GRAY));

        return true;
    }


    private boolean handleAchievement(CommandSender sender, String[] args) {
        if (!sender.hasPermission("bloodlust.admin")) {
            sender.sendMessage(Component.text("You don't have permission to use this command!", NamedTextColor.RED));
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(Component.text("Usage: /bl achievement <player> <id>", NamedTextColor.RED));
            sender.sendMessage(Component.text("IDs: phoenix, aw_dang_it, better_than_10, blood_mastery, weapon_master, heavens_long_shot, king_has_been_crowned", NamedTextColor.GRAY));
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found: " + args[1], NamedTextColor.RED));
            return true;
        }

        plugin.getAchievementManager().grant(target, args[2]);
        sender.sendMessage(Component.text("Granted '" + args[2] + "' to " + target.getName(), NamedTextColor.GREEN));
        return true;
    }

    private boolean handleCrown(CommandSender sender, String[] args) {
        if (!sender.hasPermission("bloodlust.admin")) {
            sender.sendMessage(Component.text("You don't have permission to use this command!", NamedTextColor.RED));
            return true;
        }

        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage(Component.text("Player not found: " + args[1], NamedTextColor.RED));
                return true;
            }
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            sender.sendMessage(Component.text("Please specify a player!", NamedTextColor.RED));
            return true;
        }

        plugin.getCrimsonCrownManager().grantCrown(target);
        sender.sendMessage(Component.text("Crowned " + target.getName(), NamedTextColor.GREEN));
        return true;
    }

    private void sendStormHelp(CommandSender sender) {
        sender.sendMessage(Component.text("Storm Commands", NamedTextColor.DARK_AQUA));
        sender.sendMessage(Component.text("/bl storm start <x1> <z1> <x2> <z2> <seconds>", NamedTextColor.AQUA)
                .append(Component.text(" Start lightning in a region", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/bl storm stop", NamedTextColor.AQUA)
                .append(Component.text(" Stop the current storm", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/bl storm status", NamedTextColor.AQUA)
                .append(Component.text(" Check if a storm is active", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("Tip: use ~ for coords relative to your position.", NamedTextColor.DARK_GRAY));
    }

    private double parseCoord(String input, double relativeBase) {
        if (input.startsWith("~")) {
            String offset = input.substring(1);
            return relativeBase + (offset.isEmpty() ? 0 : Double.parseDouble(offset));
        }
        return Double.parseDouble(input);
    }

    private void giveOrDrop(Player player, ItemStack item) {
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(item);
        for (ItemStack remaining : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), remaining);
        }
    }




}
