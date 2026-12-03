package com.azoolotl.abyssal.util;

import com.azoolotl.abyssal.AbyssalJuggernaut;
import com.azoolotl.abyssal.item.HeartOfTheAbyssItem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/**
 * Periodically reconciles loaded copies of the artifact. The persistent token
 * distinguishes the legitimate item from /give copies and copied stacks.
 */
public final class HeartIntegrity {
    private static int serverTicks;

    private HeartIntegrity() {}

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(HeartIntegrity::onServerTick);
    }

    private static void onServerTick(MinecraftServer server) {
        if (++serverTicks % 10 != 0) {
            return;
        }

        try {
            reconcile(server);
        } catch (RuntimeException exception) {
            AbyssalJuggernaut.LOGGER.error("Failed to reconcile Heart of the Abyss copies", exception);
        }
    }

    private static boolean placeInPlayerInventory(PlayerInventory inventory, ItemStack stack) {
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getStack(slot).isEmpty()) {
                inventory.setStack(slot, stack);
                return true;
            }
        }
        return false;
    }

    private static void spawnRecoveredItem(ServerPlayerEntity player, ItemStack stack) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) {
            return;
        }
        ItemEntity entity = new ItemEntity(world, player.getX(), player.getY() + 0.5, player.getZ(), stack);
        entity.setInvulnerable(true);
        entity.setNeverDespawn();
        world.spawnEntity(entity);
    }

    /**
     * Invalidates the old token, clears loaded Heart stacks immediately, and
     * permits a fresh unique artifact to be created by /juggernaut spawn.
     * Hearts in offline player data or unloaded chunks carry the old token and
     * are rejected by the normal integrity reconciliation when they load.
     */
    public static void resetArtifact(MinecraftServer server) {
        HeartState.get(server).resetArtifact();
        destroyLoadedHearts(server);
    }

    private static void destroyLoadedHearts(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            PlayerInventory inventory = player.getInventory();
            boolean inventoryChanged = false;

            for (int slot = 0; slot < inventory.size(); slot++) {
                if (HeartOfTheAbyssItem.isHeart(inventory.getStack(slot))) {
                    inventory.setStack(slot, ItemStack.EMPTY);
                    inventoryChanged = true;
                }
            }

            ScreenHandler handler = player.currentScreenHandler;
            for (Slot slot : handler.slots) {
                if (slot.inventory != inventory && HeartOfTheAbyssItem.isHeart(slot.getStack())) {
                    slot.setStack(ItemStack.EMPTY);
                }
            }

            ItemStack cursorStack = handler.getCursorStack();
            if (HeartOfTheAbyssItem.isHeart(cursorStack)) {
                cursorStack.setCount(0);
            }

            if (inventoryChanged) {
                inventory.markDirty();
            }
            handler.sendContentUpdates();
        }

        for (ServerWorld world : server.getWorlds()) {
            for (Entity loadedEntity : world.iterateEntities()) {
                if (loadedEntity instanceof ItemEntity itemEntity
                        && HeartOfTheAbyssItem.isHeart(itemEntity.getStack())) {
                    itemEntity.discard();
                }
            }
        }
    }

    /** Returns true when the canonical artifact is presently visible to the loaded server state. */
    public static boolean hasCanonicalHeart(MinecraftServer server) {
        HeartState state = HeartState.get(server);

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            PlayerInventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.size(); slot++) {
                if (HeartOfTheAbyssItem.isCanonical(inventory.getStack(slot), state)) {
                    return true;
                }
            }

            ScreenHandler handler = player.currentScreenHandler;
            for (Slot slot : handler.slots) {
                if (slot.inventory != inventory
                        && HeartOfTheAbyssItem.isCanonical(slot.getStack(), state)) {
                    return true;
                }
            }

            if (HeartOfTheAbyssItem.isCanonical(handler.getCursorStack(), state)) {
                return true;
            }
        }

        for (ServerWorld world : server.getWorlds()) {
            for (Entity loadedEntity : world.iterateEntities()) {
                if (loadedEntity instanceof ItemEntity itemEntity
                        && HeartOfTheAbyssItem.isCanonical(itemEntity.getStack(), state)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static void reconcile(MinecraftServer server) {
        HeartState state = HeartState.get(server);
        boolean[] legitimateCopySeen = {false};

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            PlayerInventory inventory = player.getInventory();

            for (int slot = 0; slot < inventory.size(); slot++) {
                ItemStack stack = inventory.getStack(slot);
                if (!HeartOfTheAbyssItem.isHeart(stack)) {
                    continue;
                }

                if (!HeartOfTheAbyssItem.isCanonical(stack, state) || legitimateCopySeen[0]) {
                    inventory.setStack(slot, ItemStack.EMPTY);
                } else {
                    legitimateCopySeen[0] = true;
                }
            }

            ScreenHandler handler = player.currentScreenHandler;
            for (Slot slot : handler.slots) {
                if (slot.inventory == inventory) {
                    continue;
                }

                ItemStack storedStack = slot.getStack();
                if (HeartOfTheAbyssItem.isHeart(storedStack)) {
                    ItemStack recovered = storedStack.copy();
                    slot.setStack(ItemStack.EMPTY);
                    if (HeartOfTheAbyssItem.isCanonical(recovered, state) && !legitimateCopySeen[0]) {
                        if (!placeInPlayerInventory(inventory, recovered)) {
                            spawnRecoveredItem(player, recovered);
                        }
                        legitimateCopySeen[0] = true;
                    }
                }
            }

            ItemStack cursorStack = handler.getCursorStack();
            if (HeartOfTheAbyssItem.isHeart(cursorStack)) {
                if (!HeartOfTheAbyssItem.isCanonical(cursorStack, state) || legitimateCopySeen[0]) {
                    cursorStack.setCount(0);
                } else {
                    legitimateCopySeen[0] = true;
                }
            }
        }

        for (ServerWorld world : server.getWorlds()) {
            for (Entity loadedEntity : world.iterateEntities()) {
                if (!(loadedEntity instanceof ItemEntity entity)
                        || !HeartOfTheAbyssItem.isHeart(entity.getStack())) {
                    continue;
                }

                ItemStack stack = entity.getStack();
                if (!HeartOfTheAbyssItem.isCanonical(stack, state) || legitimateCopySeen[0]) {
                    entity.discard();
                    continue;
                }

                legitimateCopySeen[0] = true;
                entity.setInvulnerable(true);
                entity.setNeverDespawn();
            }
        }
    }
}
