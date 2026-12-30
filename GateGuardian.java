package com.heavenlypath;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** Bos di Dimensi Immortal. */
public final class GateGuardian {
    private static final String TAG = "gate_guardian";
    private static final Map<WitherSkeletonEntity, ServerBossBar> bosses = new HashMap<>();

    public static boolean summon(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        if (w.getRegistryKey() != ImmortalRealm.KEY || !bosses.isEmpty()) {
            p.sendMessage(Text.literal("Hanya bisa di Dimensi Immortal, satu Penjaga sekaligus."), true);
            return false;
        }
        WitherSkeletonEntity boss = EntityType.WITHER_SKELETON.create(w);
        if (boss == null) return false;
        boss.refreshPositionAndAngles(p.getX() + 3, p.getY(), p.getZ() + 3, 0, 0);
        boss.addCommandTag("hp_checked");
        boss.addCommandTag(TAG);
        boss.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(8000);
        boss.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(120);
        boss.getAttributeInstance(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE).setBaseValue(1);
        boss.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0.32);
        boss.setHealth(boss.getMaxHealth());
        boss.setCustomName(Text.literal("Penjaga Gerbang Surga").formatted(Formatting.GOLD));
        boss.setPersistent();
        boss.setTarget(p);
        w.spawnEntity(boss);
        return true;
    }

    public static void onLoad(Entity e) {
        if (e instanceof WitherSkeletonEntity boss && boss.getCommandTags().contains(TAG)) {
            bosses.put(boss, new ServerBossBar(Text.literal("Penjaga Gerbang Surga"),
                    BossBar.Color.YELLOW, BossBar.Style.NOTCHED_10));
        }
    }

    public static void tick(MinecraftServer server) {
        if (server.getTicks() % 10 != 0) return;
        for (var entry : new ArrayList<>(bosses.entrySet())) {
            WitherSkeletonEntity boss = entry.getKey();
            ServerBossBar bar = entry.getValue();
            bar.clearPlayers();
            if (boss.isRemoved() || !boss.isAlive()) {
                bosses.remove(boss);
                continue;
            }
            bar.setPercent(boss.getHealth() / boss.getMaxHealth());
            for (ServerPlayerEntity p : ((ServerWorld) boss.getWorld()).getPlayers()) {
                if (p.squaredDistanceTo(boss) < 64 * 64) bar.addPlayer(p);
            }
        }
    }

    public static boolean is(Entity e) { return e.getCommandTags().contains(TAG); }

    public static void reward(ServerPlayerEntity p) {
        CultivationState.Data d = CultivationState.get(p);
        d.dao += 5;
        CultivationState.of(p).markDirty();
        Cultivation.applyStats(p);
        Cultivation.sync(p);
        p.sendMessage(Text.literal("Warisan Penjaga diperoleh! Dao +5 (Max HP +500)").formatted(Formatting.GOLD), false);
    }

    public static void clear() {
        bosses.values().forEach(ServerBossBar::clearPlayers);
        bosses.clear();
    }
    private GateGuardian() {}
}
