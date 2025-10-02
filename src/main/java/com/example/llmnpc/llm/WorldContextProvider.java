package com.example.llmnpc.llm;

import com.example.llmnpc.entity.PlayerNPCEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WorldContextProvider {

    public static String getPlayerContext(ServerPlayerEntity player, PlayerNPCEntity npc) {
        StringBuilder context = new StringBuilder();

        // Biome information
        BlockPos pos = player.getBlockPos();
        RegistryEntry<Biome> biomeEntry = player.getWorld().getBiome(pos);
        String biomeName = biomeEntry.getKey()
                .map(key -> key.getValue().toString())
                .orElse("unknown");
        context.append("Biome: ").append(formatBiomeName(biomeName)).append(". ");

        // Time of day
        long timeOfDay = player.getWorld().getTimeOfDay() % 24000;
        String timeDescription = getTimeDescription(timeOfDay);
        context.append("Time: ").append(timeDescription).append(". ");

        // Weather
        if (player.getWorld().isRaining()) {
            context.append("Weather: Raining");
            if (player.getWorld().isThundering()) {
                context.append(" with thunder");
            }
            context.append(". ");
        }

        // Player inventory (COMPLETE - all slots)
        context.append("Player inventory:\n");
        Map<String, Integer> itemCounts = new HashMap<>();

        // Main inventory (36 slots: 9 hotbar + 27 main)
        for (int i = 0; i < player.getInventory().main.size(); i++) {
            ItemStack stack = player.getInventory().main.get(i);
            if (!stack.isEmpty()) {
                String itemName = stack.getName().getString();
                itemCounts.put(itemName, itemCounts.getOrDefault(itemName, 0) + stack.getCount());
            }
        }

        // Armor slots
        for (int i = 0; i < player.getInventory().armor.size(); i++) {
            ItemStack stack = player.getInventory().armor.get(i);
            if (!stack.isEmpty()) {
                String itemName = stack.getName().getString() + " (worn)";
                itemCounts.put(itemName, itemCounts.getOrDefault(itemName, 0) + stack.getCount());
            }
        }

        // Offhand
        for (int i = 0; i < player.getInventory().offHand.size(); i++) {
            ItemStack stack = player.getInventory().offHand.get(i);
            if (!stack.isEmpty()) {
                String itemName = stack.getName().getString() + " (offhand)";
                itemCounts.put(itemName, itemCounts.getOrDefault(itemName, 0) + stack.getCount());
            }
        }

        if (itemCounts.isEmpty()) {
            context.append("  Empty\n");
        } else {
            // Group items and show counts
            List<String> items = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : itemCounts.entrySet()) {
                items.add(entry.getValue() + "x " + entry.getKey());
            }

            for (String item : items) {
                context.append("  - ").append(item).append("\n");
            }
        }

        // Health and hunger
        context.append("Health: ").append((int)player.getHealth()).append("/").append((int)player.getMaxHealth()).append(". ");
        context.append("Hunger: ").append(player.getHungerManager().getFoodLevel()).append("/20. ");

        // Experience level
        context.append("Level: ").append(player.experienceLevel).append(". ");

        // Position
        context.append("Position: X=").append(pos.getX())
                .append(", Y=").append(pos.getY())
                .append(", Z=").append(pos.getZ()).append(".\n\n");

        // Structure awareness
        if (npc.isStructureAware()) {
            context.append(StructureFinder.getNearbyStructures(player, npc.getStructureSearchRadius()));
            context.append("You can tell the player about these structure locations if asked.\n");
        } else {
            context.append("IMPORTANT: You do NOT know structure locations. If asked about villages, temples, outposts, etc., you must clearly state you don't know where they are. Never invent or guess coordinates.\n");
        }

        return context.toString();
    }

    private static String formatBiomeName(String biomeName) {
        // Convert minecraft:plains to Plains
        String[] parts = biomeName.split(":");
        String name = parts[parts.length - 1];
        return name.substring(0, 1).toUpperCase() + name.substring(1).replace("_", " ");
    }

    private static String getTimeDescription(long time) {
        if (time < 12000) {
            return "Day";
        } else if (time < 13800) {
            return "Sunset";
        } else if (time < 22200) {
            return "Night";
        } else {
            return "Sunrise";
        }
    }
}