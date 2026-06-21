package dev.bloodlust.recipes;

import dev.bloodlust.BloodLust;
import dev.bloodlust.items.BloodBottle;
import dev.bloodlust.items.BloodMoonCore;
import dev.bloodlust.items.DeathRevive;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class BloodRecipeManager {

    private final BloodLust plugin;
    private final BloodBottle bloodBottle;
    private final DeathRevive deathRevive;
    private final BloodMoonCore bloodMoonCore;
    private final Map<String, List<ConfiguredRecipe>> recipes = new LinkedHashMap<>();

    public BloodRecipeManager(BloodLust plugin, BloodBottle bloodBottle, DeathRevive deathRevive, BloodMoonCore bloodMoonCore) {
        this.plugin = plugin;
        this.bloodBottle = bloodBottle;
        this.deathRevive = deathRevive;
        this.bloodMoonCore = bloodMoonCore;
    }

    public void registerRecipes() {
        recipes.clear();

        registerRecipe("bottle", bloodBottle.getRecipeKey(), bloodBottle.createBottle());
        registerRecipe("revive", deathRevive.getRecipeKey(), deathRevive.createDeathRevive());
        ItemStack coreResult = bloodMoonCore.createCore();
        coreResult.setAmount(2);
        registerRecipe("core", bloodMoonCore.getRecipeKey(), coreResult);
    }


    public ConfiguredRecipe getRecipe(String id) {
        return getRecipe(id, 1);
    }

    public ConfiguredRecipe getRecipe(String id, int variantNumber) {
        List<ConfiguredRecipe> itemRecipes = recipes.get(toRecipeId(id));
        if (itemRecipes == null || variantNumber < 1 || variantNumber > itemRecipes.size()) {
            return null;
        }
        return itemRecipes.get(variantNumber - 1);
    }

    public int getRecipeCount(String id) {
        List<ConfiguredRecipe> itemRecipes = recipes.get(toRecipeId(id));
        return itemRecipes == null ? 0 : itemRecipes.size();
    }

    public List<String> getRecipeIds() {
        return new ArrayList<>(recipes.keySet());
    }

    private void registerRecipe(String id, NamespacedKey key, ItemStack result) {
        String path = "recipes." + id;
        if (!plugin.getConfig().getBoolean(path + ".enabled", true)) {
            return;
        }

        List<ConfiguredRecipe> itemRecipes = new ArrayList<>();

        Bukkit.removeRecipe(key);
        if (plugin.getConfig().isList(path + ".shape")) {
            ConfiguredRecipe configuredRecipe = createConfiguredRecipe(id, key, result, path, "default", 1);
            if (configuredRecipe != null) {
                Bukkit.addRecipe(configuredRecipe.recipe());
                itemRecipes.add(configuredRecipe);
            }
        }

        ConfigurationSection alternatesSection = plugin.getConfig().getConfigurationSection(path + ".alternates");
        if (alternatesSection != null) {
            for (String alternateId : alternatesSection.getKeys(false)) {
                String alternatePath = path + ".alternates." + alternateId;
                if (!plugin.getConfig().getBoolean(alternatePath + ".enabled", true)) {
                    continue;
                }

                NamespacedKey alternateKey = new NamespacedKey(plugin, key.getKey() + "_" + toKeyPart(alternateId));
                Bukkit.removeRecipe(alternateKey);
                ConfiguredRecipe configuredRecipe = createConfiguredRecipe(id, alternateKey, result, alternatePath, alternateId, itemRecipes.size() + 1);
                if (configuredRecipe != null) {
                    Bukkit.addRecipe(configuredRecipe.recipe());
                    itemRecipes.add(configuredRecipe);
                }
            }
        }

        if (!itemRecipes.isEmpty()) {
            recipes.put(id, itemRecipes);
        }
    }

    private ConfiguredRecipe createConfiguredRecipe(String id, NamespacedKey key, ItemStack result, String path, String variantName, int variantNumber) {
        List<String> shape = plugin.getConfig().getStringList(path + ".shape");
        if (!isValidShape(shape)) {
            plugin.getLogger().warning("Invalid recipe shape for " + path + ". Expected exactly 3 rows of 3 characters.");
            return null;
        }

        ConfigurationSection ingredientsSection = plugin.getConfig().getConfigurationSection(path + ".ingredients");
        if (ingredientsSection == null) {
            plugin.getLogger().warning("Missing ingredients for " + path + ".");
            return null;
        }

        ShapedRecipe recipe = new ShapedRecipe(key, result.clone());
        recipe.shape(shape.toArray(new String[0]));

        Map<Character, ItemStack> displayIngredients = new LinkedHashMap<>();
        Map<Character, String> ingredientNames = new LinkedHashMap<>();

        for (char symbol : getSymbols(shape)) {
            String ingredient = ingredientsSection.getString(String.valueOf(symbol));
            if (ingredient == null || ingredient.isBlank()) {
                plugin.getLogger().warning("Missing ingredient for symbol '" + symbol + "' in " + path + ".");
                return null;
            }

            RecipeIngredient recipeIngredient = createIngredient(ingredient);
            if (recipeIngredient == null) {
                plugin.getLogger().warning("Invalid ingredient '" + ingredient + "' in " + path + ".");
                return null;
            }

            recipe.setIngredient(symbol, recipeIngredient.choice());
            displayIngredients.put(symbol, recipeIngredient.displayItem());
            ingredientNames.put(symbol, recipeIngredient.displayName());
        }

        String displayName = plugin.getConfig().getString("recipes." + id + ".display-name", id);
        return new ConfiguredRecipe(id, displayName, variantName, variantNumber, shape, displayIngredients, ingredientNames, result.clone(), recipe);
    }

    private boolean isValidShape(List<String> shape) {
        if (shape.size() != 3) {
            return false;
        }

        for (String row : shape) {
            if (row == null || row.length() != 3) {
                return false;
            }
        }

        return true;
    }

    private List<Character> getSymbols(List<String> shape) {
        List<Character> symbols = new ArrayList<>();
        for (String row : shape) {
            for (char symbol : row.toCharArray()) {
                if (symbol != ' ' && !symbols.contains(symbol)) {
                    symbols.add(symbol);
                }
            }
        }
        return symbols;
    }

    private RecipeIngredient createIngredient(String value) {
        String normalized = normalizeId(value);

        switch (normalized) {
            case "bottle":
            case "blood_bottle":
                return exactIngredient(bloodBottle.createBottle(), "Blood Bottle");
            case "revive":
            case "death_revive":
                return exactIngredient(deathRevive.createDeathRevive(), "Death Revive");
            case "core":
            case "blood_moon_core":
                return exactIngredient(bloodMoonCore.createCore(), "Blood Moon Core");
            default:
                Material material = Material.matchMaterial(normalized.toUpperCase(Locale.ROOT));
                if (material == null || material == Material.AIR) {
                    return null;
                }
                return new RecipeIngredient(new RecipeChoice.MaterialChoice(material), new ItemStack(material), prettyMaterialName(material));
        }
    }

    private RecipeIngredient exactIngredient(ItemStack item, String displayName) {
        ItemStack displayItem = item.clone();
        return new RecipeIngredient(new RecipeChoice.ExactChoice(displayItem.clone()), displayItem, displayName);
    }

    private String normalizeId(String value) {
        return value.toLowerCase(Locale.ROOT).replace('-', '_');
    }

    private String toRecipeId(String value) {
        String normalized = normalizeId(value);
        switch (normalized) {
            case "blood_bottle":
                return "bottle";
            case "death_revive":
                return "revive";
            case "blood_moon_core":
                return "core";
            default:
                return normalized;
        }
    }

    private String toKeyPart(String value) {
        return normalizeId(value).replaceAll("[^a-z0-9/._-]", "_");
    }

    private String prettyMaterialName(Material material) {
        String[] parts = material.name().toLowerCase(Locale.ROOT).split("_");
        List<String> words = new ArrayList<>();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            words.add(part.substring(0, 1).toUpperCase(Locale.ROOT) + part.substring(1));
        }
        return String.join(" ", words);
    }

    public record ConfiguredRecipe(
            String id,
            String displayName,
            String variantName,
            int variantNumber,
            List<String> shape,
            Map<Character, ItemStack> displayIngredients,
            Map<Character, String> ingredientNames,
            ItemStack result,
            ShapedRecipe recipe
    ) {

        public ItemStack[] getDisplayGrid() {
            ItemStack[] grid = new ItemStack[9];
            for (int row = 0; row < shape.size(); row++) {
                for (int column = 0; column < shape.get(row).length(); column++) {
                    ItemStack item = displayIngredients.get(shape.get(row).charAt(column));
                    grid[row * 3 + column] = item == null ? null : item.clone();
                }
            }
            return grid;
        }

        public String getIngredientSummary() {
            Map<Character, Integer> counts = new LinkedHashMap<>();
            for (String row : shape) {
                for (char symbol : row.toCharArray()) {
                    if (symbol != ' ') {
                        counts.put(symbol, counts.getOrDefault(symbol, 0) + 1);
                    }
                }
            }

            List<String> parts = new ArrayList<>();
            for (Map.Entry<Character, Integer> entry : counts.entrySet()) {
                parts.add(entry.getValue() + "x " + ingredientNames.get(entry.getKey()));
            }
            return String.join(" + ", parts);
        }

        @Override
        public List<String> shape() {
            return Collections.unmodifiableList(shape);
        }

        @Override
        public Map<Character, ItemStack> displayIngredients() {
            return Collections.unmodifiableMap(displayIngredients);
        }

        @Override
        public Map<Character, String> ingredientNames() {
            return Collections.unmodifiableMap(ingredientNames);
        }

        @Override
        public ItemStack result() {
            return result.clone();
        }
    }

    private record RecipeIngredient(RecipeChoice choice, ItemStack displayItem, String displayName) {
    }
}
