package com.heavenlypath;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public class HeavenlyPath implements ModInitializer {
    public static final String ID = "heavenlypath";
    public static final Identifier MEDITATE = id("meditate");
    public static final Identifier BREAKTHROUGH = id("breakthrough");
    public static final Identifier SYNC = id("sync");

    public static Identifier id(String path) { return new Identifier(ID, path); }

    @Override
    public void onInitialize() {
        ModContent.register();
        ServerPlayNetworking.registerGlobalReceiver(MEDITATE, (server, player, handler, buf, sender) ->
                server.execute(() -> Cultivation.toggleMeditation(player)));
        ServerPlayNetworking.registerGlobalReceiver(BREAKTHROUGH, (server, player, handler, buf, sender) ->
                server.execute(() -> Cultivation.breakthrough(player)));
        ServerTickEvents.END_SERVER_TICK.register(Cultivation::tick);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            Cultivation.applyStats(p);
            Cultivation.sync(p);
            // Beri manual sekali saat pertama kali bergabung
            if (p.getCommandTags().add("heavenlypath_started")) {
                p.getInventory().insertStack(ModContent.CULTIVATION_MANUAL.getDefaultStack());
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                Cultivation.onDisconnect(handler.player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            newPlayer.getCommandTags().addAll(oldPlayer.getCommandTags());
            Cultivation.applyStats(newPlayer);
            newPlayer.setHealth(newPlayer.getMaxHealth());
            Cultivation.sync(newPlayer);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity p) {
                Cultivation.onDeath(p);
            } else if (entity instanceof HostileEntity && source.getAttacker() instanceof ServerPlayerEntity
                    && entity.getRandom().nextFloat() < 0.15f) {
                entity.dropItem(ModContent.BEAST_CORE);
            }
        });

        // /cultivation setrealm <0-10>  (operator, untuk testing)
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
                CommandManager.literal("cultivation")
                        .then(CommandManager.literal("setrealm")
                                .requires(s -> s.hasPermissionLevel(2))
                                .then(CommandManager.argument("realm",
                                        com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, Realm.MAX))
                                        .executes(ctx -> {
                                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                            CultivationState.Data d = CultivationState.get(p);
                                            d.awakened = true;
                                            d.realm = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "realm");
                                            d.stage = 0;
                                            d.qi = 0;
                                            CultivationState.of(p).markDirty();
                                            Cultivation.applyStats(p);
                                            Cultivation.sync(p);
                                            return 1;
                                        })))));
    }
}
