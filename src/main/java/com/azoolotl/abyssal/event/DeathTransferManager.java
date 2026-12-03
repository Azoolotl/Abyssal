package com.azoolotl.abyssal.event;

import com.azoolotl.abyssal.AbyssalJuggernaut;
import com.azoolotl.abyssal.item.HeartOfTheAbyssItem;
import com.azoolotl.abyssal.util.HeartState;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns the Pass-the-Crown handoff. The death mixin removes the canonical Heart
 * before vanilla inventory drops are generated; AFTER_DEATH then delivers it.
 */
public final class DeathTransferManager {
    private static final Map<UUID, ItemStack> PENDING_HEARTS = new ConcurrentHashMap<>();

    private DeathTransferManager() {}

    public static void initialize() {
        ServerLivingEntityEvents.AFTER_DEATH.register(DeathTransferManager::onAfterDeath);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PENDING_HEARTS.clear());
        AbyssalJuggernaut.LOGGER.info("Registered Pass-the-Crown death transfer.");
    }

    /** Called at the HEAD of ServerPlayerEntity.onDeath, before vanilla drops inventory. */
    public static void captureBeforeDeath(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) {
            return;
        }

        HeartState heartState = HeartState.get(world.getServer());
        PlayerInventory inventory = player.getInventory();
        ItemStack canonical = ItemStack.EMPTY;
        boolean changed = false;

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (!HeartOfTheAbyssItem.isHeart(stack)) {
                continue;
            }

            if (canonical.isEmpty() && HeartOfTheAbyssItem.isCanonical(stack, heartState)) {
                canonical = stack.copy();
            }

            // Remove every Heart-shaped stack from vanilla death drops. Only
            // the first canonical token is retained for the transfer.
            inventory.setStack(slot, ItemStack.EMPTY);
            changed = true;
        }

        // A Heart can briefly be on the cursor or in a currently open menu
        // while a death occurs. Container protections normally prevent this,
        // but capture it here as a final safety net.
        ScreenHandler handler = player.currentScreenHandler;
        for (Slot slot : handler.slots) {
            if (slot.inventory == inventory) {
                continue;
            }
            ItemStack stack = slot.getStack();
            if (!HeartOfTheAbyssItem.isHeart(stack)) {
                continue;
            }
            if (canonical.isEmpty() && HeartOfTheAbyssItem.isCanonical(stack, heartState)) {
                canonical = stack.copy();
            }
            slot.setStack(ItemStack.EMPTY);
            changed = true;
        }

        ItemStack cursorStack = handler.getCursorStack();
        if (HeartOfTheAbyssItem.isHeart(cursorStack)) {
            if (canonical.isEmpty() && HeartOfTheAbyssItem.isCanonical(cursorStack, heartState)) {
                canonical = cursorStack.copy();
            }
            cursorStack.setCount(0);
            changed = true;
        }

        if (changed) {
            inventory.markDirty();
        }
        if (!canonical.isEmpty()) {
            PENDING_HEARTS.put(player.getUuid(), canonical);
        }
    }

    private static void onAfterDeath(LivingEntity entity, DamageSource damageSource) {
        if (!(entity instanceof ServerPlayerEntity deceased)) {
            return;
        }

        ItemStack heart = PENDING_HEARTS.remove(deceased.getUuid());
        if (heart == null || heart.isEmpty()) {
            return;
        }

        MinecraftServer server = ((ServerWorld) deceased.getEntityWorld()).getServer();
        if (server == null) {
            // This should not occur for a server-side death callback. Keep the
            // token in memory rather than silently discarding the only Heart.
            PENDING_HEARTS.put(deceased.getUuid(), heart);
            AbyssalJuggernaut.LOGGER.error("Could not resolve server while transferring Heart from {}; artifact retained for recovery",
                    deceased.getName().getString());
            return;
        }

        Entity attacker = damageSource.getAttacker();
        if (attacker instanceof ServerPlayerEntity killer && !killer.getUuid().equals(deceased.getUuid())) {
            transferToPlayer(server, deceased, killer, heart);
        } else {
            dropAtDeath(server, deceased, heart);
        }
    }

    private static void transferToPlayer(MinecraftServer server, ServerPlayerEntity deceased,
                                         ServerPlayerEntity killer, ItemStack heart) {
        if (killer.getEntityWorld() instanceof ServerWorld world) {
            boolean inserted = killer.getInventory().insertStack(heart);
            if (inserted || heart.isEmpty()) {
                killer.getInventory().markDirty();
            } else {
                SpawnResult result = spawnProtectedHeart(server, world,
                        killer.getX(), killer.getY() + 0.25, killer.getZ(), heart);
                if (!result.spawned()) {
                    AbyssalJuggernaut.LOGGER.error("Failed to spawn the Heart near full-inventory killer {}",
                            killer.getName().getString());
                    killer.sendMessage(Text.literal("The Heart could not be placed; contact an operator immediately.")
                            .formatted(Formatting.RED), true);
                } else if (result.redirected()) {
                    killer.sendMessage(Text.literal("Your inventory was full; the Heart was recovered at the Overworld spawn.")
                            .formatted(Formatting.LIGHT_PURPLE), true);
                } else {
                    killer.sendMessage(Text.literal("Your inventory was full; the Heart of the Abyss has fallen at your feet.")
                            .formatted(Formatting.LIGHT_PURPLE), true);
                }
            }
        } else {
            // ServerPlayerEntity normally always belongs to a ServerWorld, but
            // preserve the artifact if an unusual dimension transition races death.
            SpawnResult result = spawnProtectedHeart(server, server.getOverworld(),
                    killer.getX(), killer.getY() + 0.25, killer.getZ(), heart);
            if (!result.spawned()) {
                AbyssalJuggernaut.LOGGER.error("Failed to spawn the Heart for killer {}", killer.getName().getString());
            }
        }

        killer.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 2));
        killer.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 100, 1));

        Text message = Text.literal("[JUGGERNAUT] ")
                .formatted(Formatting.DARK_PURPLE, Formatting.BOLD)
                .append(killer.getDisplayName().copy().formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD))
                .append(Text.literal(" has claimed the Heart of the Abyss!")
                        .formatted(Formatting.DARK_PURPLE));
        server.getPlayerManager().broadcast(message, false);
        broadcastWardenRoar(server);

        AbyssalJuggernaut.LOGGER.info("{} claimed the Heart of the Abyss after killing {}.",
                killer.getName().getString(), deceased.getName().getString());
    }

    private static void dropAtDeath(MinecraftServer server, ServerPlayerEntity deceased, ItemStack heart) {
        ServerWorld world = deceased.getEntityWorld() instanceof ServerWorld serverWorld
                ? serverWorld : server.getOverworld();

        SpawnResult result = spawnProtectedHeart(server, world, deceased.getX(), deceased.getY() + 0.25,
                deceased.getZ(), heart);
        BlockPos pos = result.redirected()
                ? BlockPos.ofFloored(result.x(), result.y(), result.z())
                : deceased.getBlockPos();
        String dimension = result.world().getRegistryKey().getValue().toString();

        Text message = Text.literal("[JUGGERNAUT] ")
                .formatted(Formatting.DARK_PURPLE, Formatting.BOLD)
                .append(Text.literal(result.redirected()
                                ? "The Heart could not remain at the death site and was recovered at "
                                : "The Heart of the Abyss has been left at ")
                        .formatted(Formatting.LIGHT_PURPLE))
                .append(Text.literal("[" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + "]")
                        .formatted(Formatting.GOLD, Formatting.BOLD))
                .append(Text.literal(" in " + dimension + ".")
                        .formatted(Formatting.LIGHT_PURPLE));

        if (!result.spawned()) {
            message = message.copy().append(Text.literal(" (item spawn failed; notify an operator)")
                    .formatted(Formatting.RED));
            AbyssalJuggernaut.LOGGER.error("Failed to spawn the canonical Heart at {} in {}", pos, dimension);
        }

        server.getPlayerManager().broadcast(message, false);
    }

    private record SpawnResult(boolean spawned, boolean redirected, ServerWorld world,
                               double x, double y, double z) {}

    private static SpawnResult spawnProtectedHeart(MinecraftServer server, ServerWorld preferredWorld,
                                                   double x, double y, double z, ItemStack stack) {
        ItemEntity preferred = createProtectedItem(preferredWorld, x, y, z, stack);
        if (preferredWorld.spawnEntity(preferred)) {
            return new SpawnResult(true, false, preferredWorld, x, y, z);
        }

        // Last-resort recovery: never silently lose the unique artifact if a
        // dimension refuses the original spawn during teardown or a race.
        ServerWorld overworld = server.getOverworld();
        BlockPos spawnPos = overworld.getSpawnPoint().getEntityPos();
        double fallbackX = spawnPos.getX() + 0.5;
        double fallbackY = spawnPos.getY() + 0.5;
        double fallbackZ = spawnPos.getZ() + 0.5;
        ItemEntity fallback = createProtectedItem(overworld, fallbackX, fallbackY, fallbackZ,
                preferred.getStack());
        if (overworld.spawnEntity(fallback)) {
            AbyssalJuggernaut.LOGGER.warn("Heart drop redirected to the Overworld spawn after a failed entity spawn in {}",
                    preferredWorld.getRegistryKey().getValue());
            return new SpawnResult(true, true, overworld, fallbackX, fallbackY, fallbackZ);
        }

        AbyssalJuggernaut.LOGGER.error("Could not spawn protected Heart item in {} or at Overworld spawn",
                preferredWorld.getRegistryKey().getValue());
        return new SpawnResult(false, false, preferredWorld, x, y, z);
    }

    private static ItemEntity createProtectedItem(ServerWorld world, double x, double y, double z, ItemStack stack) {
        ItemEntity item = new ItemEntity(world, x, y, z, stack);
        item.setInvulnerable(true);
        item.setNeverDespawn();
        return item;
    }

    /** Sends a positional sound packet at each recipient, so the entire online server hears it. */
    private static void broadcastWardenRoar(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            player.networkHandler.sendPacket(new PlaySoundS2CPacket(
                    RegistryEntry.of(SoundEvents.ENTITY_WARDEN_ROAR),
                    SoundCategory.PLAYERS,
                    player.getX(), player.getY(), player.getZ(),
                    1.8F, 0.82F,
                    server.getOverworld().getRandom().nextLong()
            ));
        }
    }
}
