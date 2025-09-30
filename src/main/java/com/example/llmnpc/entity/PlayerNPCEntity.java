package com.example.llmnpc.entity;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.UUID;

public class PlayerNPCEntity extends MobEntity {
    private static final TrackedData<Boolean> FOLLOWING = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<String> NPC_NAME = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<String> SKIN_TEXTURE = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Boolean> SLIM_BODY = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private GameProfile gameProfile;
    private UUID ownerUuid;

    public PlayerNPCEntity(EntityType<? extends MobEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(FOLLOWING, false);
        builder.add(NPC_NAME, "NPC");
        builder.add(SKIN_TEXTURE, "default");
        builder.add(SLIM_BODY, false); // Default to wide (Steve)
    }

    public void setNpcName(String name) {
        this.gameProfile = new GameProfile(UUID.randomUUID(), name);
        this.dataTracker.set(NPC_NAME, name);
        this.setCustomName(Text.literal(name));
        this.setCustomNameVisible(true);
    }

    public String getNpcName() {
        return this.dataTracker.get(NPC_NAME);
    }

    public void setSkinTexture(String texture) {
        this.dataTracker.set(SKIN_TEXTURE, texture);
    }

    public String getSkinTexture() {
        return this.dataTracker.get(SKIN_TEXTURE);
    }

    public void setSlimBody(boolean slim) {
        this.dataTracker.set(SLIM_BODY, slim);
    }

    public boolean isSlimBody() {
        return this.dataTracker.get(SLIM_BODY);
    }

    public void setFollowing(boolean following) {
        this.dataTracker.set(FOLLOWING, following);
        this.initGoals(); // Reinitialize goals when follow state changes
    }

    public boolean isFollowing() {
        return this.dataTracker.get(FOLLOWING);
    }

    public void setOwner(PlayerEntity player) {
        this.ownerUuid = player.getUuid();
    }

    public PlayerEntity getOwner() {
        if (ownerUuid != null && !this.getWorld().isClient) {
            return this.getWorld().getPlayerByUuid(ownerUuid);
        }
        return null;
    }

    public GameProfile getGameProfile() {
        return gameProfile;
    }

    public static DefaultAttributeContainer.Builder createPlayerNPCAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.5)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    protected void initGoals() {
        this.goalSelector.clear(goal -> true);
        this.targetSelector.clear(goal -> true);

        if (isFollowing() && getOwner() != null) {
            this.goalSelector.add(0, new FollowOwnerGoal(this, 1.0, 10.0f, 2.0f, false));
        }

        this.goalSelector.add(1, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        this.goalSelector.add(2, new LookAroundGoal(this));
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (this.getWorld().isClient) {
            // On client side, always open the GUI
            com.example.llmnpc.client.gui.NPCSettingsScreen.open(this);
            return ActionResult.SUCCESS;
        } else {
            // On server side, just verify ownership (but don't prevent interaction)
            if (getOwner() != null && !getOwner().equals(player)) {
                player.sendMessage(Text.literal("This NPC belongs to someone else!"), false);
                return ActionResult.FAIL;
            }
            return ActionResult.SUCCESS;
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("Following", isFollowing());
        nbt.putString("NPCName", getNpcName());
        nbt.putString("SkinTexture", getSkinTexture());
        nbt.putBoolean("SlimBody", isSlimBody());
        if (ownerUuid != null) {
            nbt.putUuid("Owner", ownerUuid);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setFollowing(nbt.getBoolean("Following"));
        setNpcName(nbt.getString("NPCName"));
        if (nbt.contains("SkinTexture")) {
            setSkinTexture(nbt.getString("SkinTexture"));
        }
        if (nbt.contains("SlimBody")) {
            setSlimBody(nbt.getBoolean("SlimBody"));
        }
        if (nbt.containsUuid("Owner")) {
            ownerUuid = nbt.getUuid("Owner");
        }
    }

    // Custom follow goal
    private static class FollowOwnerGoal extends Goal {
        private final PlayerNPCEntity npc;
        private final double speed;
        private final float maxDistance;
        private final float minDistance;

        public FollowOwnerGoal(PlayerNPCEntity npc, double speed, float maxDistance, float minDistance, boolean leavesAllowed) {
            this.npc = npc;
            this.speed = speed;
            this.maxDistance = maxDistance;
            this.minDistance = minDistance;
        }

        @Override
        public boolean canStart() {
            PlayerEntity owner = npc.getOwner();
            if (owner == null || !npc.isFollowing()) {
                return false;
            }
            return npc.squaredDistanceTo(owner) > (minDistance * minDistance);
        }

        @Override
        public boolean shouldContinue() {
            PlayerEntity owner = npc.getOwner();
            if (owner == null || !npc.isFollowing()) {
                return false;
            }
            return npc.squaredDistanceTo(owner) > (minDistance * minDistance);
        }

        @Override
        public void tick() {
            PlayerEntity owner = npc.getOwner();
            if (owner != null) {
                npc.getLookControl().lookAt(owner, 10.0f, npc.getMaxLookPitchChange());

                if (npc.squaredDistanceTo(owner) > (maxDistance * maxDistance)) {
                    npc.getNavigation().startMovingTo(owner, speed);
                } else {
                    npc.getNavigation().stop();
                }
            }
        }
    }
}