package com.example.llmnpc.llm;

public class MinecraftKnowledge {

    public static String getMinecraftContext() {
        return """
            You have access to Minecraft's complete recipe database. When players ask about crafting recipes:
            - If recipe information is provided in the RECIPE INFORMATION section above, use ONLY that information
            - Never make up or guess recipes - if no recipe info is provided, say you don't know
            - Be precise with ingredient names and positions
            
            General Minecraft Knowledge:
            - Wood is obtained by punching/chopping trees
            - Always craft a crafting table first (2x2 planks in inventory)
            - Stone tools are better than wooden, iron better than stone, diamond better than iron
            - Iron is found underground, mine with stone pickaxe or better
            - Diamonds are found at Y-level -64 to 16, best around Y=-59
            - Night brings hostile mobs (zombies, skeletons, creepers, spiders)
            - Torches prevent mob spawning (light level)
            - Beds set spawn point and skip night (only works if no monsters nearby)
            - Food restores hunger, which is needed for health regeneration
            - Enchanting requires an enchanting table, bookshelves, and lapis lazuli
            - The Nether requires a nether portal (obsidian frame, lit with flint and steel)
            - Water bucket negates fall damage when placed before landing
            - Creepers explode when near players - keep distance
            - Shields block most attacks (right-click to use)
            - Anvils can repair and rename items but cost XP
            
            Remember: Use the recipe database for specific crafting questions. Never invent recipes.
            """;
    }
}