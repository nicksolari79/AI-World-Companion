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

                    // Find NPC with matching name
                    PlayerNPCEntity targetNpc = findNPCByName(sender, npcName);

                    if (targetNpc != null) {
                        // Send to LLM and respond
                        handleNPCChat(sender, targetNpc, userMessage);
                        // Cancel the original message so it doesn't show in chat
                        // (we'll show our custom format instead)
                    } else {
                        sender.sendMessage(
                                Text.literal("No NPC named '" + npcName + "' found nearby.")
                                        .formatted(Formatting.RED),
                                false
                        );
                    }
                }
            }
        });
    }

    private static PlayerNPCEntity findNPCByName(ServerPlayerEntity player, String name) {
        // Find NPCs within 32 blocks
        List<PlayerNPCEntity> npcs = player.getServerWorld()
                .getEntitiesByClass(
                        PlayerNPCEntity.class,
                        player.getBoundingBox().expand(32.0),
                        npc -> npc.getNpcName().equalsIgnoreCase(name)
                );

        return npcs.isEmpty() ? null : npcs.get(0);
    }

    private static void handleNPCChat(ServerPlayerEntity player, PlayerNPCEntity npc, String message) {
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
        groqClient.sendMessage(npc.getNpcName(), message, null).thenAccept(response -> {
            // Schedule response on server thread
            player.getServer().execute(() -> {
                // Broadcast NPC's response
                player.getServer().getPlayerManager().broadcast(
                        Text.literal(npc.getNpcName() + ": ")
                                .formatted(Formatting.YELLOW)
                                .append(Text.literal(response).formatted(Formatting.WHITE)),
                        false
                );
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