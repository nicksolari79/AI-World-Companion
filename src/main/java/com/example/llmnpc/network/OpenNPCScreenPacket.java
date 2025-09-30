package com.example.llmnpc.network;

import com.example.llmnpc.LLMNPCMod;
import com.example.llmnpc.client.gui.NPCSettingsScreen;
import com.example.llmnpc.entity.PlayerNPCEntity;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public record OpenNPCScreenPacket(int entityId) implements CustomPayload {
    public static final CustomPayload.Id<OpenNPCScreenPacket> ID = new CustomPayload.Id<>(Identifier.of(LLMNPCMod.MOD_ID, "open_npc_screen"));
    public static final PacketCodec<RegistryByteBuf, OpenNPCScreenPacket> CODEC = new PacketCodec<>() {
        @Override
        public OpenNPCScreenPacket decode(RegistryByteBuf buf) {
            return new OpenNPCScreenPacket(buf.readInt());
        }

        @Override
        public void encode(RegistryByteBuf buf, OpenNPCScreenPacket value) {
            buf.writeInt(value.entityId);
        }
    };

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);

        ClientPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> {
            context.client().execute(() -> {
                var entity = MinecraftClient.getInstance().world.getEntityById(payload.entityId);
                if (entity instanceof PlayerNPCEntity npc) {
                    MinecraftClient.getInstance().setScreen(new NPCSettingsScreen(npc));
                }
            });
        });
    }

    public static void send(ServerPlayerEntity player, int entityId) {
        ServerPlayNetworking.send(player, new OpenNPCScreenPacket(entityId));
    }
}