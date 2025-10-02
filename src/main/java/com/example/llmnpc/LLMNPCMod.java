package com.example.llmnpc;

import com.example.llmnpc.command.ClearMemoryCommand;
import com.example.llmnpc.command.ConversationStatsCommand;
import com.example.llmnpc.command.SpawnNPCCommand;
import com.example.llmnpc.entity.PlayerNPCEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class LLMNPCMod implements ModInitializer {
    public static final String MOD_ID = "llmnpc";

    public static final EntityType<PlayerNPCEntity> PLAYER_NPC = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(MOD_ID, "player_npc"),
            EntityType.Builder.<PlayerNPCEntity>create(PlayerNPCEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6f, 1.8f)
                    .maxTrackingRange(8)
                    .build()
    );

    @Override
    public void onInitialize() {
        // Register entity attributes
        FabricDefaultAttributeRegistry.register(PLAYER_NPC, PlayerNPCEntity.createPlayerNPCAttributes());

        // Register packets
        com.example.llmnpc.network.NPCSettingsPacket.register();
        com.example.llmnpc.network.OpenNPCScreenPacket.register();

        // Register chat handler for LLM integration
        com.example.llmnpc.chat.ChatHandler.register();

        // Load config
        com.example.llmnpc.config.LLMConfig.getInstance();

        // Load recipe and item data
        com.example.llmnpc.llm.RecipeManager.loadData();

        // Register server lifecycle events for saving conversations
        com.example.llmnpc.llm.ServerLifecycleHandler.register();

        // Register commands
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            SpawnNPCCommand.register(dispatcher);
            ClearMemoryCommand.register(dispatcher);
            com.example.llmnpc.command.ConversationStatsCommand.register(dispatcher);
        });

        System.out.println("LLM NPC Mod initialized!");
    }
}