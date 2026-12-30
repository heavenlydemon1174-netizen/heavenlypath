package com.heavenlypath;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class FlyingSword {
    public static final int MIN_REALM = 4; // Core Formation
    private static final String TAG = "heavenlypath_flying";
    private static final Map<UUID, Item> swords = new HashMap<>();

    public static void toggle(ServerPlayerEntity p) {
        if (swords.containsKey(p.getUuid())) {
            stop(p, "Pedang terbang disimpan.");
            return;
        }
        if (p.isSpectator()) return;
        CultivationState.Data d = CultivationState.get(p);
        ItemStack held = p.getMainHandStack();
        if (!d.awakened || d.realm < MIN_REALM) {
            p.sendMessage(Text.literal("Pedang terbang terbuka di " + Realm.NAMES[MIN_REALM] + "."), true);
        } else if (!(held.getItem() instanceof SwordItem)) {
            p.sendMessage(Text.literal("Pegang pedang di tangan."), true);
        } else if (!p.isCreative() && d.qi < cost(d.realm) * 3) {
            p.sendMessage(Text.literal("Qi tidak cukup untuk terbang."), true);
        } else {
            swords.put(p.getUuid(), held.getItem());
            p.addCommandTag(TAG);
            // angkat dari tanah dulu, kalau tidak client langsung mematikan mode terbang
            if (p.isOnGround() && p.getServerWorld().isSpaceEmpty(p, p.getBoundingBox().offset(0, 1.2, 0))) {
                p.requestTeleport(p.getX(), p.getY() + 1.2, p.getZ());
            }
            p.getAbilities().allowFlying = true;
            p.getAbilities().flying = true;
            p.getAbilities().setFlySpeed(0.05f + (d.realm - MIN_REALM) * 0.01f);
            p.sendAbilitiesUpdate();
            p.sendMessage(Text.literal("Kamu menaiki pedang terbang!"), true);
            broadcast(p.getServer());
        }
    }

    private static int cost(int realm) {
        return realm >= Realm.MAX ? 0 : Math.max(2, Realm.requiredQi(realm, 0) / 200);
    }

    public static void stop(ServerPlayerEntity p, String message) {
        swords.remove(p.getUuid());
        if (!p.getCommandTags().contains(TAG)) return;
        p.getCommandTags().remove(TAG);
        p.getAbilities().setFlySpeed(0.05f);
        if (!p.isCreative() && !p.isSpectator()) {
            p.getAbilities().allowFlying = false;
            p.getAbilities().flying = false;
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 200));
        }
        p.sendAbilitiesUpdate();
        if (message != null) p.sendMessage(Text.literal(message), true);
    }

    public static void tick(MinecraftServer server) {
        if (server.getTicks() % 10 != 0) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            Item sword = swords.get(p.getUuid());
            if (sword == null || !p.isAlive()) continue;
            if (p.getInventory().count(sword) == 0) {
                stop(p, "Pedangmu hilang!");
                continue;
            }
            if (!p.getAbilities().flying) continue;
            p.fallDistance = 0;
            if (server.getTicks() % 20 != 0) continue;
            CultivationState.Data d = CultivationState.get(p);
            int cost = p.isCreative() ? 0 : cost(d.realm);
            if (d.qi < cost) {
                stop(p, "Qi habis!");
            } else if (cost > 0) {
                d.qi -= cost;
                CultivationState.of(p).markDirty();
                Cultivation.sync(p);
            }
        }
        broadcast(server);
    }

    private static void broadcast(MinecraftServer server) {
        List<ServerPlayerEntity> flying = new ArrayList<>();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (swords.containsKey(p.getUuid())) flying.add(p);
        }
        for (ServerPlayerEntity to : server.getPlayerManager().getPlayerList()) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeInt(flying.size());
            for (ServerPlayerEntity p : flying) {
                buf.writeUuid(p.getUuid());
                buf.writeItemStack(new ItemStack(swords.get(p.getUuid())));
            }
            ServerPlayNetworking.send(to, HeavenlyPath.FLYERS, buf);
        }
    }
    private FlyingSword() {}
}
