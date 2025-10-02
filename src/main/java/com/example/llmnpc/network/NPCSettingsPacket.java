package com.example.llmnpc.network;

import com.example.llmnpc.LLMNPCMod;
import com.example.llmnpc.entity.PlayerNPCEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record NPCSettingsPacket(
        int entityId,
        String name,
        boolean following,
        String personality,
        boolean vulgarAllowed,
        boolean alwaysRespond,
        boolean structureAware,
        int structureRadius
) implements CustomPayload {

    public static final CustomPayload.Id<NPCSettingsPacket> ID =
            new CustomPayload.Id<>(Identifier.of(LLMNPCMod.MOD_ID, "npc_settings"));

    public static final PacketCodec<RegistryByteBuf, NPCSettingsPacket> CODEC = new PacketCodec<>() {
        @Override
        public NPCSettingsPacket decode(RegistryByteBuf buf) {
            int id = buf.readInt();
            String name = buf.readString();
            boolean following = buf.readBoolean();
            String personality = buf.readString();
            boolean vulgarAllowed = buf.readBoolean();
            boolean alwaysRespond = buf.readBoolean();
            boolean structureAware = buf.readBoolean();
            int structureRadius = buf.readInt();
            return new NPCSettingsPacket(id, name, following, personality, vulgarAllowed, alwaysRespond, structureAware, structureRadius);
        }

        @Override
        public void encode(RegistryByteBuf buf, NPCSettingsPacket value) {
            buf.writeInt(value.entityId);
            buf.writeString(value.name);
            buf.writeBoolean(value.following);
            buf.writeString(value.personality);
            buf.writeBoolean(value.vulgarAllowed);
            buf.writeBoolean(value.alwaysRespond);
            buf.writeBoolean(value.structureAware);
            buf.writeInt(value.structureRadius);
        }
    };

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> {
            context.server().execute(() -> {
                var player = context.player();
                var entity = player.getWorld().getEntityById(payload.entityId);

                if (entity instanceof PlayerNPCEntity npc) {
                    // Verify player is owner
                    if (npc.getOwner() != null && npc.getOwner().equals(player)) {
                        npc.setNpcName(payload.name);
                        npc.setFollowing(payload.following);
                        npc.setPersonality(payload.personality);
                        npc.setVulgarAllowed(payload.vulgarAllowed);
                        npc.setAlwaysRespond(payload.alwaysRespond);
                        npc.setStructureAware(payload.structureAware);
                        npc.setStructureSearchRadius(payload.structureRadius);
                    }
                }
            });
        });
    }

    public static void send(int entityId, String name, boolean following, String personality, boolean vulgarAllowed, boolean alwaysRespond, boolean structureAware, int structureRadius) {
        ClientPlayNetworking.send(new NPCSettingsPacket(entityId, name, following, personality, vulgarAllowed, alwaysRespond, structureAware, structureRadius));
    }
}