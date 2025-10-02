package com.example.llmnpc.command;

import com.example.llmnpc.entity.PlayerNPCEntity;
import com.example.llmnpc.llm.ConversationManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class ClearMemoryCommand {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("clearmemory")
                .then(CommandManager.argument("npcName", StringArgumentType.string())
                        .executes(context -> execute(context, StringArgumentType.getString(context, "npcName"))))
        );
    }

    private static int execute(CommandContext<ServerCommandSource> context, String npcName) {
        ServerCommandSource source = context.getSource();

        try {
            ServerPlayerEntity player = source.getPlayerOrThrow();

            // Find NPC with matching name
            List<PlayerNPCEntity> npcs = player.getServerWorld()
                    .getEntitiesByClass(
                            PlayerNPCEntity.class,
                            player.getBoundingBox().expand(32.0),
                            npc -> npc.getNpcName().equalsIgnoreCase(npcName)
                    );

            if (npcs.isEmpty()) {
                source.sendError(Text.literal("No NPC named '" + npcName + "' found nearby."));
                return 0;
            }

            PlayerNPCEntity npc = npcs.get(0);
            ConversationManager.clearHistory(npc.getUuid(), player.getUuid());

            source.sendFeedback(() ->
                            Text.literal("Cleared your conversation history with " + npcName)
                                    .formatted(Formatting.GREEN),
                    false
            );
            return 1;
        } catch (Exception e) {
            source.sendError(Text.literal("Failed to clear memory: " + e.getMessage()));
            return 0;
        }
    }
}