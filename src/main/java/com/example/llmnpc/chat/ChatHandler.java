package com.example.llmnpc.chat;

import com.example.llmnpc.entity.PlayerNPCEntity;
import com.example.llmnpc.llm.GroqClient;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class ChatHandler {
    private static final GroqClient groqClient = new GroqClient();

    public static void register() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            String content = message.getContent().getString();

            // Check if message starts with @ (targeting an NPC)
            if (content.startsWith("@")) {
                String[] parts = content.substring(1).split(" ", 2);
                if (parts.length >= 2) {
                    String npcName = parts[0];
                    String userMessage = parts[1];

                    PlayerNPCEntity targetNpc = findNPCByName(sender, npcName);

                    if (targetNpc != null) {
                        handleNPCChat(sender, targetNpc, userMessage);
                    } else {
                        sender.sendMessage(
                                Text.literal("No NPC named '" + npcName + "' found nearby.")
                                        .formatted(Formatting.RED),
                                false
                        );
                    }
                }
            } else {
                // Check for NPCs with "always respond" enabled
                List<PlayerNPCEntity> nearbyNPCs = sender.getServerWorld()
                        .getEntitiesByClass(
                                PlayerNPCEntity.class,
                                sender.getBoundingBox().expand(32.0),
                                npc -> npc.isAlwaysRespond()
                        );

                if (!nearbyNPCs.isEmpty()) {
                    // Use the closest NPC with always respond enabled
                    PlayerNPCEntity closestNpc = nearbyNPCs.stream()
                            .min((npc1, npc2) -> Double.compare(
                                    npc1.squaredDistanceTo(sender),
                                    npc2.squaredDistanceTo(sender)
                            ))
                            .orElse(null);

                    if (closestNpc != null) {
                        handleNPCChat(sender, closestNpc, content);
                    }
                }
            }
        });
    }

    private static PlayerNPCEntity findNPCByName(ServerPlayerEntity player, String name) {
        List<PlayerNPCEntity> npcs = player.getServerWorld()
                .getEntitiesByClass(
                        PlayerNPCEntity.class,
                        player.getBoundingBox().expand(32.0),
                        npc -> npc.getNpcName().equalsIgnoreCase(name)
                );

        return npcs.isEmpty() ? null : npcs.get(0);
    }

    private static void handleNPCChat(ServerPlayerEntity player, PlayerNPCEntity npc, String message) {
        // Check if player is within range (32 blocks)
        double distanceSq = player.squaredDistanceTo(npc);
        double maxDistanceSq = 32.0 * 32.0;

        if (distanceSq > maxDistanceSq) {
            int actualDistance = (int) Math.sqrt(distanceSq);
            player.sendMessage(
                    Text.literal(npc.getNpcName() + " is too far away! You are " + actualDistance + " blocks away. (Max: 32 blocks)")
                            .formatted(Formatting.RED),
                    false
            );
            return;
        }

        // Show the player's message to everyone
        player.getServer().getPlayerManager().broadcast(
                Text.literal(player.getName().getString() + " → " + npc.getNpcName() + ": ")
                        .formatted(Formatting.GRAY)
                        .append(Text.literal(message).formatted(Formatting.WHITE)),
                false
        );

        // Show "typing" indicator
        player.sendMessage(
                Text.literal(npc.getNpcName() + " is thinking...")
                        .formatted(Formatting.ITALIC, Formatting.GRAY),
                false
        );

        // Get LLM response asynchronously
        groqClient.sendMessage(npc, player, message).thenAccept(response -> {
            player.getServer().execute(() -> {
                // Parse response for action commands and execute them
                String displayResponse = com.example.llmnpc.baritone.NPCActionParser.parseAndExecute(
                        response, npc, player
                );

                // Broadcast NPC's response (with action tags removed)
                if (!displayResponse.isEmpty()) {
                    player.getServer().getPlayerManager().broadcast(
                            Text.literal(npc.getNpcName() + ": ")
                                    .formatted(Formatting.YELLOW)
                                    .append(Text.literal(displayResponse).formatted(Formatting.WHITE)),
                            false
                    );
                }
            });
        }).exceptionally(throwable -> {
            player.getServer().execute(() -> {
                player.sendMessage(
                        Text.literal("Failed to get response from " + npc.getNpcName())
                                .formatted(Formatting.RED),
                        false
                );
            });
            throwable.printStackTrace();
            return null;
        });
    }
}