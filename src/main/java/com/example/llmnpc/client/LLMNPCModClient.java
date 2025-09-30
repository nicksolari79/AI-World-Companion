package com.example.llmnpc.client;

import com.example.llmnpc.LLMNPCMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class LLMNPCModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(LLMNPCMod.PLAYER_NPC, PlayerNPCRenderer::new);
    }
}