package com.example.llmnpc.llm;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureSet;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.Structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class StructureFinder {

    private static final Map<String, StructureLocation> structureCache = new ConcurrentHashMap<>();
    private static final long CACHE_DURATION = 300000; // 5 minutes

    private static class StructureLocation {
        BlockPos pos;
        long timestamp;

        StructureLocation(BlockPos pos) {
            this.pos = pos;
            this.timestamp = System.currentTimeMillis();
        }

        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > CACHE_DURATION;
        }
    }

    public static String getNearbyStructures(ServerPlayerEntity player, int searchRadius) {
        StringBuilder context = new StringBuilder();
        context.append("Nearby structures within ").append(searchRadius).append(" blocks:\n");

        ServerWorld world = player.getServerWorld();
        BlockPos playerPos = player.getBlockPos();

        List<String> foundStructures = new ArrayList<>();

        // Structure tags to search for
        String[] structureTags = {
                "village",
                "pillager_outpost",
                "mansion",
                "monument",
                "swamp_hut",
                "jungle_temple",
                "desert_pyramid",
                "igloo",
                "shipwreck",
                "ruined_portal",
                "mineshaft",
                "stronghold"
        };

        for (String tagName : structureTags) {
            try {
                String cacheKey = world.getRegistryKey().getValue().toString() + "_" + tagName + "_" +
                        (playerPos.getX() / 1000) + "_" + (playerPos.getZ() / 1000);

                StructureLocation cached = structureCache.get(cacheKey);
                if (cached != null && !cached.isExpired()) {
                    int distance = (int) Math.sqrt(playerPos.getSquaredDistance(cached.pos));
                    if (distance <= searchRadius) {
                        foundStructures.add(formatStructureName(tagName) +
                                " at X=" + cached.pos.getX() + ", Z=" + cached.pos.getZ() +
                                " (" + distance + " blocks away)");
                    }
                    continue;
                }

                // Create structure tag
                TagKey<Structure> structureTag = TagKey.of(
                        RegistryKeys.STRUCTURE,
                        Identifier.of("minecraft", tagName)
                );

                // Locate structure using tag
                BlockPos structurePos = world.locateStructure(
                        structureTag,
                        playerPos,
                        searchRadius / 16, // Convert to chunk radius
                        false
                );

                if (structurePos != null) {
                    int distance = (int) Math.sqrt(playerPos.getSquaredDistance(structurePos));

                    foundStructures.add(formatStructureName(tagName) +
                            " at X=" + structurePos.getX() + ", Z=" + structurePos.getZ() +
                            " (" + distance + " blocks away)");

                    structureCache.put(cacheKey, new StructureLocation(structurePos));
                }
            } catch (Exception e) {
                // Skip structures that cause errors
            }
        }

        if (foundStructures.isEmpty()) {
            context.append("No major structures detected within range.\n");
        } else {
            for (String structure : foundStructures) {
                context.append("- ").append(structure).append("\n");
            }
        }

        return context.toString();
    }

    private static String formatStructureName(String structureTag) {
        // Convert village to "Village", pillager_outpost to "Pillager Outpost"
        String[] words = structureTag.split("_");
        StringBuilder formatted = new StringBuilder();

        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            formatted.append(Character.toUpperCase(word.charAt(0)))
                    .append(word.substring(1));
            if (i < words.length - 1) {
                formatted.append(" ");
            }
        }

        return formatted.toString();
    }
}