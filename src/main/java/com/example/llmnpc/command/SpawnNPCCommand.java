package com.example.llmnpc.command;

import com.example.llmnpc.LLMNPCMod;
import com.example.llmnpc.entity.PlayerNPCEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

public class SpawnNPCCommand {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("spawnnpc")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.argument("name", StringArgumentType.string())
                        .executes(context -> execute(context, StringArgumentType.getString(context, "name"))))
        );
    }

    private static int execute(CommandContext<ServerCommandSource> context, String name) {
        ServerCommandSource source = context.getSource();

        try {
            ServerPlayerEntity player = source.getPlayerOrThrow();
            Vec3d pos = player.getPos();

            PlayerNPCEntity npc = new PlayerNPCEntity(
                    LLMNPCMod.PLAYER_NPC,
                    player.getServerWorld()
            );

            npc.setNpcName(name);
            npc.setOwner(player);
            npc.refreshPositionAndAngles(pos.x, pos.y, pos.z, player.getYaw(), 0);
            player.getServerWorld().spawnEntity(npc);

            source.sendFeedback(() -> Text.literal("Spawned NPC: " + name + " (Right-click to configure)"), true);
            return 1;
        } catch (Exception e) {
            source.sendError(Text.literal("Failed to spawn NPC: " + e.getMessage()));
            return 0;
        }
    }
}