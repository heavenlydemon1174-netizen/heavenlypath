package com.heavenlypath;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Animasi partikel yang berjalan selama beberapa tick. */
public final class Effects {
    private static final class Anim {
        final int length;
        final IntConsumer frame;
        int age;
        Anim(int length, IntConsumer frame) { this.length = length; this.frame = frame; }
    }
    private static final List<Anim> active = new ArrayList<>();

    public static void play(int length, IntConsumer frame) { active.add(new Anim(length, frame)); }

    public static void tick(MinecraftServer server) {
        for (Anim a : new ArrayList<>(active)) {
            a.frame.accept(a.age);
            if (++a.age >= a.length) active.remove(a);
        }
    }

    public static void clear() { active.clear(); }

    public static void dot(ServerWorld w, ParticleEffect type, Vec3d p) {
        w.spawnParticles(type, p.x, p.y, p.z, 1, 0, 0, 0, 0);
    }

    public static void breakthrough(ServerPlayerEntity p, boolean newRealm) {
        ServerWorld w = p.getServerWorld();
        w.playSound(null, p.getBlockPos(),
                newRealm ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.ENTITY_PLAYER_LEVELUP,
                SoundCategory.PLAYERS, 1f, 1f);
        play(40, t -> {
            Vec3d base = p.getPos();
            for (int k = 0; k < 2; k++) {
                double a = t * 0.4 + k * Math.PI;
                dot(w, ParticleTypes.END_ROD, base.add(Math.cos(a) * 1.2, t * 0.07, Math.sin(a) * 1.2));
            }
            if (newRealm && t % 10 == 0) {
                w.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, base.x, base.y + 1, base.z, 60, 0.5, 1, 0.5, 0.5);
            }
        });
    }
    private Effects() {}
}
