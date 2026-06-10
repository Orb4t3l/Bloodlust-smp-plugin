package dev.bloodlust.commands;

import dev.bloodlust.BloodLust;
import dev.bloodlust.recipes.BloodRecipeManager;
import dev.bloodlust.recipes.BloodRecipeManager.ConfiguredRecipe;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class RecipeViewer {

    private final BloodLust plugin;
    private final BloodRecipeManager bloodRecipeManager;

    // Crafting grid slots (3x3 grid)
    private static final int[] CRAFTING_SLOTS = {11, 12, 13, 20, 21, 22, 29, 30, 31};
    private static final int ARROW_SLOT = 24;
    private static final int RESULT_SLOT = 25;
    private static final int INFO_SLOT = 4;

    public static final String RECIPE_GUI_TITLE_PREFIX = "Recipe: ";

    public RecipeViewer(BloodLust plugin, BloodRecipeManager bloodRecipeManager) {
        this.plugin = plugin;
        this.bloodRecipeManager = bloodRecipeManager;
    }

    public void openRecipe(Player player, String itemName) {
        openRecipe(player, itemName, 1);
    }

    public void openRecipe(Player player, String itemName, int variantNumber) {
        ConfiguredRecipe recipe = bloodRecipeManager.getRecipe(itemName, variantNumber);
        if (recipe == null) {
            player.sendMessage(Component.text("Unknown recipe: " + itemName + " " + variantNumber, NamedTextColor.RED));
            return;
        }

        openConfiguredRecipe(player, recipe);
    }

    public List<String> getRecipeNames() {
        return bloodRecipeManager.getRecipeIds();
    }

    public int getRecipeCount(String itemName) {
        return bloodRecipeManager.getRecipeCount(itemName);
    }

    private void openConfiguredRecipe(Player player, ConfiguredRecipe recipe) {
        int recipeCount = bloodRecipeManager.getRecipeCount(recipe.id());
        String title = recipe.displayName();
        if (recipeCount > 1) {
            title += " " + recipe.variantNumber() + "/" + recipeCount;
        }

        Inventory gui = Bukkit.createInventory(null, 45, Component.text(RECIPE_GUI_TITLE_PREFIX + title, NamedTextColor.DARK_RED));

        fillBackground(gui);

        ItemStack info = createInfoItem(recipe.displayName() + " Recipe",
                recipe.getIngredientSummary(),
                recipeCount > 1 ? "Variant " + recipe.variantNumber() + " of " + recipeCount + ": " + recipe.variantName() : "Loaded from config.yml.");
        gui.setItem(INFO_SLOT, info);

        ItemStack[] grid = recipe.getDisplayGrid();
        for (int i = 0; i < CRAFTING_SLOTS.length; i++) {
            gui.setItem(CRAFTING_SLOTS[i], grid[i]);
        }

        gui.setItem(ARROW_SLOT, createArrow());
        gui.setItem(RESULT_SLOT, recipe.result());

        player.openInventory(gui);
    }

    private void fillBackground(Inventory gui) {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        fillerMeta.displayName(Component.empty());
        filler.setItemMeta(fillerMeta);

        for (int i = 0; i < gui.getSize(); i++) {
            gui.setItem(i, filler.clone());
        }
    }

    private ItemStack createInfoItem(String title, String subtitle, String description) {
        ItemStack info = new ItemStack(Material.BOOK);
        ItemMeta meta = info.getItemMeta();
        meta.displayName(Component.text(title, NamedTextColor.GOLD, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text(subtitle, NamedTextColor.YELLOW)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.empty());
        lore.add(Component.text(description, NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);

        info.setItemMeta(meta);
        return info;
    }

    private ItemStack createArrow() {
        ItemStack arrow = new ItemStack(Material.ARROW);
        ItemMeta meta = arrow.getItemMeta();
        meta.displayName(Component.text("=>", NamedTextColor.WHITE)
                .decoration(TextDecoration.ITALIC, false));
        arrow.setItemMeta(meta);
        return arrow;
    }

    public BloodLust getPlugin() {
        return plugin;
    }
}
