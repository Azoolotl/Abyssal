package com.azoolotl.abyssal.command;

import com.azoolotl.abyssal.AbyssalJuggernaut;
import com.azoolotl.abyssal.item.HeartOfTheAbyssItem;
import com.azoolotl.abyssal.util.HeartIntegrity;
import com.azoolotl.abyssal.util.HeartState;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.permission.Permission;
import net.minecraft.command.permission.PermissionLevel;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/** OP-only administrative controls for the single world artifact. */
public final class JuggernautCommands {
    private JuggernautCommands() {}

    public static void initialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(literal("juggernaut")
                        .requires(source -> source.getPermissions().hasPermission(new Permission.Level(PermissionLevel.GAMEMASTERS)))
                        .then(literal("spawn")
                                .executes(context -> spawnAtSource(context.getSource()))
                                .then(argument("player", EntityArgumentType.player())
                                        .executes(context -> giveToPlayer(
                                                context.getSource(),
                                                EntityArgumentType.getPlayer(context, "player")
                                        )))
                        )
                        .then(literal("reset")
                                .executes(context -> resetArtifact(context.getSource()))
                        )
                )
        );

        AbyssalJuggernaut.LOGGER.info("Registered /juggernaut spawn and /juggernaut reset.");
    }

    private static int resetArtifact(ServerCommandSource source) {
        HeartIntegrity.resetArtifact(source.getServer());
        source.sendFeedback(() -> Text.literal(
                "The Heart of the Abyss has been reset. Its previous holder and all loaded copies have been cleared; /juggernaut spawn is available again."
        ), true);
        AbyssalJuggernaut.LOGGER.info("{} reset the Heart of the Abyss artifact.",
                source.getName());
        return 1;
    }

    private static int spawnAtSource(ServerCommandSource source) {
        if (heartAlreadyExists(source)) {
            source.sendFeedback(() -> Text.literal("The Heart of the Abyss has already been spawned in this world."), false);
            return 0;
        }

        Vec3d pos = source.getPosition();
        ServerWorld world = source.getWorld();
        boolean spawned = spawnProtectedItem(world, pos,
                HeartOfTheAbyssItem.createCanonicalStack(source.getServer()));
        if (!spawned) {
            source.sendFeedback(() -> Text.literal("The Heart could not be spawned at this location."), false);
            return 0;
        }
        HeartState.get(source.getServer()).markSpawned();
        source.sendFeedback(() -> Text.literal("The Heart of the Abyss has been summoned."), true);
        return 1;
    }

    private static int giveToPlayer(ServerCommandSource source, ServerPlayerEntity target) {
        if (heartAlreadyExists(source)) {
            source.sendFeedback(() -> Text.literal("The Heart of the Abyss has already been spawned in this world."), false);
            return 0;
        }

        ItemStack stack = HeartOfTheAbyssItem.createCanonicalStack(source.getServer());
        if (!target.getInventory().insertStack(stack)) {
            boolean spawned = spawnProtectedItem((ServerWorld) target.getEntityWorld(), target.getEntityPos(), stack);
            if (!spawned) {
                source.sendFeedback(() -> Text.literal("The Heart could not be inserted or safely dropped."), false);
                return 0;
            }
            source.sendFeedback(() -> Text.literal(
                    target.getName().getString() + "'s inventory is full; the Heart was dropped safely at their feet."
            ), true);
        } else {
            target.getInventory().markDirty();
            target.sendMessage(Text.literal("You have been entrusted with the Heart of the Abyss."), true);
            source.sendFeedback(() -> Text.literal(
                    "The Heart of the Abyss was given to " + target.getName().getString() + "."
            ), true);
        }
        HeartState.get(source.getServer()).markSpawned();
        return 1;
    }

    private static boolean heartAlreadyExists(ServerCommandSource source) {
        HeartState state = HeartState.get(source.getServer());
        if (state.hasEverSpawned()) {
            return true;
        }

        // Migration/recovery guard for a canonical item created by an earlier build.
        if (HeartIntegrity.hasCanonicalHeart(source.getServer())) {
            state.markSpawned();
            return true;
        }
        return false;
    }

    private static boolean spawnProtectedItem(ServerWorld world, Vec3d pos, ItemStack stack) {
        ItemEntity entity = new ItemEntity(world, pos.x, pos.y + 0.25, pos.z, stack);
        entity.setInvulnerable(true);
        entity.setNeverDespawn();
        return world.spawnEntity(entity);
    }
}
