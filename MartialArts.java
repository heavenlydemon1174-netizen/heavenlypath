package com.heavenlypath;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.item.SwordItem;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;

public final class MartialArts {
    private static final Map<String, Long> ready = new HashMap<>();

    public static void palm(ServerPlayerEntity p) {
        cast(p, "palm", "Telapak Qi", 1, 3, 5, 0.5, 5, 1.5);
    }

    public static void sword(ServerPlayerEntity p) {
        if (!(p.getMainHandStack().getItem() instanceof SwordItem)) {
            warn(p, "Jurus ini butuh pedang di tangan.");
            return;
        }
        cast(p, "sword", "Tebasan Qi Pedang", 2, 6, 14, 0.9, 8, 0.5);
    }

    public static void thunder(ServerPlayerEntity p) {
        CultivationState.Data d = CultivationState.get(p);
        if (!d.thunder) {
            warn(p, "Cari Gulungan Petir Surgawi di Reruntuhan Kuno.");
            return;
        }
        ServerWorld w = p.getServerWorld();
        long now = w.getServer().getTicks();
        String id = p.getUuidAsString() + "thunder";
        long left = ready.getOrDefault(id, 0L) - now;
        if (left > 0 && left <= 240) {
            warn(p, "Cooldown " + (left / 20 + 1) + " detik");
            return;
        }
        int cost = Math.max(20, Realm.requiredQi(d.realm, 0) / 5);
        if (d.qi < cost) {
            warn(p, "Butuh " + cost + " Qi.");
            return;
        }
        d.qi -= cost;
        CultivationState.of(p).markDirty();
        ready.put(id, now + 240);

        Vec3d target = p.raycast(32, 1f, false).getPos();
        float damage = (float) (12 * Cultivation.power(d.realm, d.stage));
        Effects.play(21, t -> {
            if (!p.isAlive() || p.isDisconnected()) return;
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16;
                Effects.dot(w, ParticleTypes.ELECTRIC_SPARK, target.add(Math.cos(a) * 4, 0.2, Math.sin(a) * 4));
            }
            if (t != 20) return;
            LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w);
            if (bolt != null) {
                bolt.setCosmetic(true);
                bolt.refreshPositionAfterTeleport(target);
                w.spawnEntity(bolt);
            }
            w.spawnParticles(ParticleTypes.EXPLOSION, target.x, target.y + 1, target.z, 8, 2, 0.5, 2, 0);
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class,
                    new Box(target, target).expand(4), e -> e != p && e.isAlive())) {
                if (e instanceof TameableEntity pet && pet.isOwner(p)) continue;
                e.damage(p.getDamageSources().playerAttack(p), damage);
            }
        });
        Cultivation.sync(p);
    }

    private static void warn(ServerPlayerEntity p, String msg) {
        p.sendMessage(Text.literal(msg), true);
    }

    /** minDot: seberapa sempit kerucut serangan (mendekati 1 = lurus). */
    private static void cast(ServerPlayerEntity p, String key, String name, int minRealm, int seconds,
                             double range, double minDot, float base, double knockback) {
        CultivationState.Data d = CultivationState.get(p);
        if (!d.awakened || d.realm < minRealm) {
            warn(p, name + " terbuka di " + Realm.NAMES[minRealm] + ".");
            return;
        }
        ServerWorld w = p.getServerWorld();
        long now = w.getServer().getTicks();
        String id = p.getUuidAsString() + key;
        long left = ready.getOrDefault(id, 0L) - now;
        // selisih terlalu besar = sisa dari world sebelumnya
        if (left > 0 && left <= seconds * 20L) {
            warn(p, "Cooldown " + (left / 20 + 1) + " detik");
            return;
        }
        int cost = Math.max(10, Realm.requiredQi(d.realm, 0) / 10);
        if (d.qi < cost) {
            warn(p, "Butuh " + cost + " Qi.");
            return;
        }
        d.qi -= cost;
        CultivationState.of(p).markDirty();
        ready.put(id, now + seconds * 20L);

        Vec3d eye = p.getEyePos();
        Vec3d look = p.getRotationVector();
        Vec3d side = look.crossProduct(new Vec3d(0, 1, 0));
        Vec3d right = side.lengthSquared() < 0.01 ? new Vec3d(1, 0, 0) : side.normalize();
        Vec3d up = right.crossProduct(look).normalize();
        boolean isSword = key.equals("sword");
        float damage = (float) (base * Cultivation.power(d.realm, d.stage)
                * (d.sect == (isSword ? 1 : 2) ? 1.3 : 1));
        int frames = isSword ? 12 : 8;
        Set<LivingEntity> hit = new HashSet<>();

        w.playSound(null, p.getBlockPos(),
                isSword ? SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP : SoundEvents.ENTITY_GENERIC_EXPLODE,
                SoundCategory.PLAYERS, 1f, isSword ? 0.7f : 1.6f);
        p.swingHand(net.minecraft.util.Hand.MAIN_HAND, true);

        Effects.play(frames, t -> {
            if (!p.isAlive() || p.isDisconnected()) return;
            double reach = range * (t + 1) / frames;
            Vec3d center = eye.add(look.multiply(reach)).add(0, -0.3, 0);
            if (isSword) {
                // bulan sabit yang melesat ke depan
                for (int i = -10; i <= 10; i++) {
                    double s = i / 10.0;
                    Vec3d at = center.add(right.multiply(s * 2.2)).add(up.multiply(s * 0.6))
                            .add(look.multiply(-s * s * 1.5));
                    Effects.dot(w, ParticleTypes.SOUL_FIRE_FLAME, at);
                    if (i % 5 == 0) Effects.dot(w, ParticleTypes.SWEEP_ATTACK, at);
                }
            } else {
                // cincin gelombang yang membesar
                double radius = 0.4 + t * 0.3;
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12;
                    Effects.dot(w, ParticleTypes.CLOUD, center
                            .add(right.multiply(Math.cos(a) * radius)).add(up.multiply(Math.sin(a) * radius)));
                }
                if (t == frames - 1) Effects.dot(w, ParticleTypes.EXPLOSION, center);
            }
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(range + 1),
                    e -> e != p && e.isAlive() && !hit.contains(e))) {
                Vec3d to = e.getBoundingBox().getCenter().subtract(eye);
                if (to.length() > reach + 1 || to.normalize().dotProduct(look) < minDot || !p.canSee(e)) continue;
                if (e instanceof TameableEntity pet && pet.isOwner(p)) continue;
                hit.add(e);
                if (e.damage(p.getDamageSources().playerAttack(p), damage)) {
                    e.takeKnockback(knockback, -look.x, -look.z);
                    w.spawnParticles(ParticleTypes.CRIT, e.getX(), e.getBodyY(0.5), e.getZ(), 15, 0.3, 0.3, 0.3, 0.3);
                }
            }
        });
        Cultivation.sync(p);
    }
    private MartialArts() {}
}
