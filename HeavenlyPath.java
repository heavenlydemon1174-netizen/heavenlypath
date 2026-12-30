package com.heavenlypath;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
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
    public static final Identifier PALM = id("palm");
    public static final Identifier SWORD = id("sword");
    public static final Identifier SECT = id("sect");
    public static final Identifier THUNDER = id("thunder");
    public static final Identifier FLY = id("fly");
    public static final Identifier FLYERS = id("flyers");
    public static final Identifier SYNC = id("sync");

    public static Identifier id(String path) { return new Identifier(ID, path); }

    @Override
    public void onInitialize() {
        ((com.heavenlypath.mixin.ClampedAttributeAccessor) net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH)
                .heavenlypath$setMaxValue(1.0E9);
        ModContent.register();
        ServerPlayNetworking.registerGlobalReceiver(THUNDER, (server, player, handler, buf, sender) ->
                server.execute(() -> MartialArts.thunder(player)));
        ServerPlayNetworking.registerGlobalReceiver(MEDITATE, (server, player, handler, buf, sender) ->
                server.execute(() -> Cultivation.toggleMeditation(player)));
        ServerPlayNetworking.registerGlobalReceiver(BREAKTHROUGH, (server, player, handler, buf, sender) ->
                server.execute(() -> Cultivation.breakthrough(player)));
        ServerPlayNetworking.registerGlobalReceiver(PALM, (server, player, handler, buf, sender) ->
                server.execute(() -> MartialArts.palm(player)));
        ServerPlayNetworking.registerGlobalReceiver(SWORD, (server, player, handler, buf, sender) ->
                server.execute(() -> MartialArts.sword(player)));
        ServerPlayNetworking.registerGlobalReceiver(SECT, (server, player, handler, buf, sender) -> {
            int action = buf.readInt();
            server.execute(() -> Sects.action(player, action));
        });
        ServerPlayNetworking.registerGlobalReceiver(FLY, (server, player, handler, buf, sender) ->
                server.execute(() -> FlyingSword.toggle(player)));
        ServerTickEvents.END_SERVER_TICK.register(FlyingSword::tick);
        ServerTickEvents.END_SERVER_TICK.register(GateGuardian::tick);
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> GateGuardian.onLoad(entity));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> GateGuardian.clear());
        ServerTickEvents.END_SERVER_TICK.register(Cultivation::tick);
        ServerTickEvents.END_SERVER_TICK.register(Effects::tick);
        ServerTickEvents.END_SERVER_TICK.register(Cultivation::vortex);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Effects.clear());
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> SpiritBeasts.onLoad(entity));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            FlyingSword.stop(p, null);
            Cultivation.applyStats(p);
            Cultivation.sync(p);
            // Beri manual sekali saat pertama kali bergabung
            if (p.getCommandTags().add("heavenlypath_started")) {
                p.getInventory().insertStack(ModContent.CULTIVATION_MANUAL.getDefaultStack());
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            FlyingSword.stop(handler.player, null);
            Cultivation.onDisconnect(handler.player);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            newPlayer.getCommandTags().addAll(oldPlayer.getCommandTags());
            FlyingSword.stop(newPlayer, null);
            Cultivation.applyStats(newPlayer);
            newPlayer.setHealth(newPlayer.getMaxHealth());
            Cultivation.sync(newPlayer);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof HostileEntity && source.getAttacker() instanceof ServerPlayerEntity hunter) {
                Sects.onKill(hunter, entity.getCommandTags().contains("spirit_beast"));
            }
            if (GateGuardian.is(entity) && source.getAttacker() instanceof ServerPlayerEntity victor) {
                GateGuardian.reward(victor);
            }
            if (entity instanceof ServerPlayerEntity p) {
                Cultivation.onDeath(p);
            } else if (entity instanceof HostileEntity mob && mob.getCommandTags().contains("spirit_beast")
                    && source.getAttacker() instanceof ServerPlayerEntity killer) {
                SpiritBeasts.onKilled(mob, killer);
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
