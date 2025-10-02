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
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

import java.util.UUID;

public class PlayerNPCEntity extends MobEntity implements Inventory {
    private static final TrackedData<Boolean> FOLLOWING = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<String> NPC_NAME = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<String> SKIN_TEXTURE = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Boolean> SLIM_BODY = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<String> PERSONALITY = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Boolean> VULGAR_ALLOWED = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> ALWAYS_RESPOND = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> STRUCTURE_AWARE = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> STRUCTURE_RADIUS = DataTracker.registerData(PlayerNPCEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private GameProfile gameProfile;
    private UUID ownerUuid;
    private DefaultedList<ItemStack> inventory = DefaultedList.ofSize(27, ItemStack.EMPTY); // Chest size

    public PlayerNPCEntity(EntityType<? extends MobEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(FOLLOWING, false);
        builder.add(NPC_NAME, "NPC");
        builder.add(SKIN_TEXTURE, "default");
        builder.add(SLIM_BODY, false);
        builder.add(PERSONALITY, "");
        builder.add(VULGAR_ALLOWED, false);
        builder.add(ALWAYS_RESPOND, false);
        builder.add(STRUCTURE_AWARE, false);
        builder.add(STRUCTURE_RADIUS, 1000);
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
        this.initGoals();
    }

    public boolean isFollowing() {
        return this.dataTracker.get(FOLLOWING);
    }

    public void setPersonality(String personality) {
        this.dataTracker.set(PERSONALITY, personality);
    }

    public String getPersonality() {
        return this.dataTracker.get(PERSONALITY);
    }

    public void setVulgarAllowed(boolean allowed) {
        this.dataTracker.set(VULGAR_ALLOWED, allowed);
    }

    public boolean isVulgarAllowed() {
        return this.dataTracker.get(VULGAR_ALLOWED);
    }

    public void setAlwaysRespond(boolean alwaysRespond) {
        this.dataTracker.set(ALWAYS_RESPOND, alwaysRespond);
    }

    public boolean isAlwaysRespond() {
        return this.dataTracker.get(ALWAYS_RESPOND);
    }

    public void setStructureAware(boolean aware) {
        this.dataTracker.set(STRUCTURE_AWARE, aware);
    }

    public boolean isStructureAware() {
        return this.dataTracker.get(STRUCTURE_AWARE);
    }

    public void setStructureSearchRadius(int radius) {
        this.dataTracker.set(STRUCTURE_RADIUS, Math.max(100, Math.min(10000, radius)));
    }

    public int getStructureSearchRadius() {
        return this.dataTracker.get(STRUCTURE_RADIUS);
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
            // Don't open GUI on client, let server handle it
            return ActionResult.SUCCESS;
        } else {
            // If no owner is set, allow the first person who interacts to claim it
            if (getOwner() == null) {
                setOwner(player);
                player.sendMessage(Text.literal("You are now the owner of " + getNpcName()), false);
            }

            // Check if the player is the owner
            if (!getOwner().equals(player)) {
                player.sendMessage(Text.literal("This NPC belongs to " + getOwner().getName().getString()), false);
                return ActionResult.FAIL;
            }

            // If player is sneaking, open settings. Otherwise open inventory
            if (player.isSneaking()) {
                com.example.llmnpc.network.OpenNPCScreenPacket.send((ServerPlayerEntity) player, this.getId());
            } else {
                player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                        (syncId, playerInventory, playerEntity) ->
                                GenericContainerScreenHandler.createGeneric9x3(syncId, playerInventory, this),
                        Text.literal(getNpcName() + "'s Inventory")
                ));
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
        nbt.putString("Personality", getPersonality());
        nbt.putBoolean("VulgarAllowed", isVulgarAllowed());
        nbt.putBoolean("AlwaysRespond", isAlwaysRespond());
        nbt.putBoolean("StructureAware", isStructureAware());
        nbt.putInt("StructureRadius", getStructureSearchRadius());
        if (ownerUuid != null) {
            nbt.putUuid("Owner", ownerUuid);
        }
        Inventories.writeNbt(nbt, inventory, getRegistryManager());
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
        if (nbt.contains("Personality")) {
            setPersonality(nbt.getString("Personality"));
        }
        if (nbt.contains("VulgarAllowed")) {
            setVulgarAllowed(nbt.getBoolean("VulgarAllowed"));
        }
        if (nbt.contains("AlwaysRespond")) {
            setAlwaysRespond(nbt.getBoolean("AlwaysRespond"));
        }
        if (nbt.contains("StructureAware")) {
            setStructureAware(nbt.getBoolean("StructureAware"));
        }
        if (nbt.contains("StructureRadius")) {
            setStructureSearchRadius(nbt.getInt("StructureRadius"));
        }
        if (nbt.containsUuid("Owner")) {
            ownerUuid = nbt.getUuid("Owner");
        }
        Inventories.readNbt(nbt, inventory, getRegistryManager());
    }

    // Inventory implementation
    @Override
    public int size() {
        return inventory.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : inventory) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getStack(int slot) {
        return inventory.get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack result = Inventories.splitStack(inventory, slot, amount);
        if (!result.isEmpty()) {
            markDirty();
        }
        return result;
    }

    @Override
    public ItemStack removeStack(int slot) {
        return Inventories.removeStack(inventory, slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        inventory.set(slot, stack);
        if (stack.getCount() > getMaxCountPerStack()) {
            stack.setCount(getMaxCountPerStack());
        }
        markDirty();
    }

    @Override
    public void markDirty() {
        // Inventory changed
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        if (this.isRemoved()) {
            return false;
        }
        return player.squaredDistanceTo(this) <= 64.0;
    }

    @Override
    public void clear() {
        inventory.clear();
    }

    @Override
    public void onClose(PlayerEntity player) {
        if (!this.getWorld().isClient && player instanceof ServerPlayerEntity serverPlayer) {
            // Trigger AI comment about items received
            triggerInventoryComment(serverPlayer);
        }
    }

    private void triggerInventoryComment(ServerPlayerEntity player) {
        // Get list of items in inventory
        StringBuilder itemsList = new StringBuilder();
        int itemCount = 0;

        for (ItemStack stack : inventory) {
            if (!stack.isEmpty()) {
                if (itemCount > 0) {
                    itemsList.append(", ");
                }
                itemsList.append(stack.getCount()).append("x ").append(stack.getName().getString());
                itemCount++;
                if (itemCount >= 5) { // Limit to first 5 items
                    itemsList.append(", and more");
                    break;
                }
            }
        }

        if (itemCount > 0) {
            String message = "The player just gave you items. Comment briefly on what you received: " + itemsList.toString();
            com.example.llmnpc.llm.GroqClient groqClient = new com.example.llmnpc.llm.GroqClient();

            groqClient.sendMessage(this, player, message).thenAccept(response -> {
                player.getServer().execute(() -> {
                    player.getServer().getPlayerManager().broadcast(
                            Text.literal(getNpcName() + ": ")
                                    .formatted(net.minecraft.util.Formatting.YELLOW)
                                    .append(Text.literal(response).formatted(net.minecraft.util.Formatting.WHITE)),
                            false
                    );
                });
            }).exceptionally(throwable -> {
                throwable.printStackTrace();
                return null;
            });
        }
    }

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