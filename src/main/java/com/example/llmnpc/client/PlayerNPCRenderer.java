package com.example.llmnpc.client;

import com.example.llmnpc.entity.PlayerNPCEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;

public class PlayerNPCRenderer extends MobEntityRenderer<PlayerNPCEntity, PlayerEntityModel<PlayerNPCEntity>> {
    private static final Identifier STEVE_TEXTURE = Identifier.of("minecraft", "textures/entity/player/wide/steve.png");
    private static final Identifier ALEX_TEXTURE = Identifier.of("minecraft", "textures/entity/player/slim/alex.png");

    public PlayerNPCRenderer(EntityRendererFactory.Context context) {
        super(context, new PlayerEntityModel<>(context.getPart(EntityModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public Identifier getTexture(PlayerNPCEntity entity) {
        String skinTexture = entity.getSkinTexture();

        // Support basic built-in skins
        return switch (skinTexture.toLowerCase()) {
            case "alex" -> ALEX_TEXTURE;
            case "steve" -> STEVE_TEXTURE;
            default -> STEVE_TEXTURE; // Default to steve if unknown
        };
    }
}