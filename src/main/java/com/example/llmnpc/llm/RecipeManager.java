package com.example.llmnpc.llm;

import com.google.gson.*;
import java.io.InputStreamReader;
import java.util.*;

public class RecipeManager {
    private static JsonArray recipes = null;
    private static Map<String, JsonObject> itemsById = new HashMap<>();

    public static void loadData() {
        try {
            // Load items
            InputStreamReader itemsReader = new InputStreamReader(
                    RecipeManager.class.getResourceAsStream("/data/items.json")
            );
            JsonArray items = JsonParser.parseReader(itemsReader).getAsJsonArray();
            for (JsonElement item : items) {
                JsonObject itemObj = item.getAsJsonObject();
                int id = itemObj.get("id").getAsInt();
                itemsById.put(String.valueOf(id), itemObj);
            }
            itemsReader.close();

            // Load recipes
            InputStreamReader recipesReader = new InputStreamReader(
                    RecipeManager.class.getResourceAsStream("/data/recipes.json")
            );
            recipes = JsonParser.parseReader(recipesReader).getAsJsonArray();
            recipesReader.close();

            System.out.println("Loaded " + itemsById.size() + " items and " + recipes.size() + " recipes");
        } catch (Exception e) {
            System.err.println("Failed to load recipe data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static String findRecipe(String itemName) {
        if (recipes == null) {
            return "Recipe database not loaded.";
        }

        itemName = itemName.toLowerCase().trim();

        // Find matching recipes
        List<String> matchingRecipes = new ArrayList<>();

        for (JsonElement recipeEl : recipes) {
            JsonObject recipe = recipeEl.getAsJsonObject();

            // Get result item
            if (!recipe.has("result")) continue;

            JsonObject result = recipe.getAsJsonObject("result");
            if (!result.has("id")) continue;

            int resultId = result.get("id").getAsInt();
            JsonObject resultItem = itemsById.get(String.valueOf(resultId));

            if (resultItem == null) continue;

            String resultName = resultItem.get("name").getAsString();
            String displayName = resultItem.get("displayName").getAsString().toLowerCase();

            // Check if this recipe matches what we're looking for
            if (resultName.contains(itemName) || displayName.contains(itemName)) {
                matchingRecipes.add(formatRecipe(recipe, resultItem));
                if (matchingRecipes.size() >= 3) break; // Limit to 3 recipes
            }
        }

        if (matchingRecipes.isEmpty()) {
            return "No crafting recipe found for '" + itemName + "'. It might be uncraftable, or found/smelted instead.";
        }

        return String.join("\n\n", matchingRecipes);
    }

    private static String formatRecipe(JsonObject recipe, JsonObject resultItem) {
        StringBuilder sb = new StringBuilder();

        String resultName = resultItem.get("displayName").getAsString();
        int count = recipe.getAsJsonObject("result").has("count") ?
                recipe.getAsJsonObject("result").get("count").getAsInt() : 1;

        sb.append("=== Recipe for ").append(resultName);
        if (count > 1) {
            sb.append(" (makes ").append(count).append(")");
        }
        sb.append(" ===\n");

        // Check recipe type
        if (recipe.has("inShape")) {
            // Shaped crafting
            JsonArray shape = recipe.getAsJsonArray("inShape");
            JsonObject ingredients = recipe.getAsJsonObject("ingredients");

            sb.append("Crafting Pattern (3x3 grid):\n");
            for (int i = 0; i < shape.size(); i++) {
                JsonArray row = shape.get(i).getAsJsonArray();
                sb.append("Row ").append(i + 1).append(": ");
                for (int j = 0; j < row.size(); j++) {
                    int itemId = row.get(j).getAsInt();
                    if (itemId == -1) {
                        sb.append("[Empty]");
                    } else {
                        JsonObject item = itemsById.get(String.valueOf(itemId));
                        if (item != null) {
                            sb.append("[").append(item.get("displayName").getAsString()).append("]");
                        } else {
                            sb.append("[Unknown]");
                        }
                    }
                    if (j < row.size() - 1) sb.append(" + ");
                }
                sb.append("\n");
            }
        } else if (recipe.has("ingredients")) {
            // Shapeless crafting
            JsonArray ingredients = recipe.getAsJsonArray("ingredients");
            sb.append("Shapeless Recipe (any arrangement):\n");
            sb.append("Ingredients: ");
            List<String> ingredientNames = new ArrayList<>();
            for (JsonElement ing : ingredients) {
                int itemId = ing.getAsInt();
                JsonObject item = itemsById.get(String.valueOf(itemId));
                if (item != null) {
                    ingredientNames.add(item.get("displayName").getAsString());
                }
            }
            sb.append(String.join(" + ", ingredientNames));
        } else if (recipe.has("ingredient")) {
            // Smelting/Cooking
            int ingredientId = recipe.getAsJsonObject("ingredient").get("id").getAsInt();
            JsonObject ingredient = itemsById.get(String.valueOf(ingredientId));

            if (ingredient != null) {
                sb.append("Smelting Recipe:\n");
                sb.append("Put ").append(ingredient.get("displayName").getAsString());
                sb.append(" in a furnace with fuel");
            }
        }

        return sb.toString();
    }

    public static String getRecipeContext(String query) {
        // Extract potential item names from the query
        query = query.toLowerCase();

        // Common recipe-related keywords
        String[] recipeKeywords = {"craft", "make", "recipe", "how do i get", "how to", "create"};

        boolean isRecipeQuery = false;
        for (String keyword : recipeKeywords) {
            if (query.contains(keyword)) {
                isRecipeQuery = true;
                break;
            }
        }

        if (!isRecipeQuery) {
            return null; // Not a recipe query
        }

        // Try to extract item name
        // Remove common words
        String cleanQuery = query
                .replaceAll("how do i (craft|make|get|create)", "")
                .replaceAll("(what is|what's) the recipe for", "")
                .replaceAll("(how to|can i) (craft|make|get|create)", "")
                .replaceAll("[?.,!]", "")
                .trim();

        if (cleanQuery.isEmpty()) {
            return null;
        }

        // Search for recipe
        String recipeInfo = findRecipe(cleanQuery);

        if (recipeInfo.startsWith("No crafting recipe")) {
            return null; // Let AI respond naturally that it doesn't exist
        }

        return "\n=== RECIPE INFORMATION ===\n" + recipeInfo +
                "\n\nUse this EXACT recipe information to answer the player's question. Do not make up or modify the recipe.";
    }
}