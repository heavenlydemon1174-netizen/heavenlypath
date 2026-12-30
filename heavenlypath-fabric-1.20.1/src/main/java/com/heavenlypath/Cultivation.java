package com.heavenlypath;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Cultivation {
    private static final Map<UUID, Vec3d> meditating = new HashMap<>();
    private static final Map<UUID, Integer> tribulation = new HashMap<>(); // sisa detik
    private static final UUID HEALTH_ID = UUID.fromString("6a1f0c10-1111-4c1a-9a51-000000000001");
    private static final UUID DAMAGE_ID = UUID.fromString("6a1f0c10-1111-4c1a-9a51-000000000002");
    private static final UUID SPEED_ID = UUID.fromString("6a1f0c10-1111-4c1a-9a51-000000000003");

    private static void say(ServerPlayerEntity p, String msg, Formatting color) {
        p.sendMessage(Text.literal(msg).formatted(color), false);
    }

    public static void toggleMeditation(ServerPlayerEntity p) {
        if (meditating.remove(p.getUuid()) != null) {
            say(p, "Meditasi dihentikan.", Formatting.GRAY);
        } else if (!CultivationState.get(p).awakened) {
            say(p, "Kamu belum tahu cara menyerap Qi. Temukan Manual Kultivasi.", Formatting.RED);
        } else {
            meditating.put(p.getUuid(), p.getPos());
            say(p, "Kamu mulai bermeditasi...", Formatting.AQUA);
        }
    }

    public static void addQi(ServerPlayerEntity p, int amount) {
        CultivationState.Data d = CultivationState.get(p);
        d.qi = Math.min(d.qi + amount, Realm.requiredQi(d.realm, d.stage));
        CultivationState.of(p).markDirty();
        sync(p);
    }

    /** Kepadatan Qi berdasarkan wilayah. */
    private static int density(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        if (w.getRegistryKey() == World.END) return 12;
        if (w.getRegistryKey() == World.NETHER) return 8;
        var biome = w.getBiome(p.getBlockPos());
        if (biome.isIn(BiomeTags.IS_MOUNTAIN)) return 5;
        if (biome.isIn(BiomeTags.IS_FOREST)) return 3;
        return 2;
    }

    public static void tick(MinecraftServer server) {
        if (server.getTicks() % 20 != 0) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.isAlive()) continue;
            UUID id = p.getUuid();
            Vec3d start = meditating.get(id);
            if (start != null) {
                if (start.squaredDistanceTo(p.getPos()) > 0.25 || p.hurtTime > 0) {
                    meditating.remove(id);
                    say(p, "Meditasimu terganggu!", Formatting.RED);
                } else {
                    CultivationState.Data d = CultivationState.get(p);
                    addQi(p, density(p) * (1 + d.realm));
                    p.getServerWorld().spawnParticles(ParticleTypes.END_ROD,
                            p.getX(), p.getY() + 1, p.getZ(), 12, 0.6, 0.6, 0.6, 0.02);
                }
            }
            Integer left = tribulation.get(id);
            if (left != null) strike(p, left);
            sync(p);
        }
    }

    private static void strike(ServerPlayerEntity p, int left) {
        ServerWorld w = p.getServerWorld();
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(p.getPos());
            w.spawnEntity(bolt);
        }
        p.damage(w.getDamageSources().magic(), 2 + CultivationState.get(p).realm);
        if (!p.isAlive()) return; // ditangani onDeath
        if (left <= 1) {
            tribulation.remove(p.getUuid());
            advance(p);
        } else {
            tribulation.put(p.getUuid(), left - 1);
        }
    }

    public static void breakthrough(ServerPlayerEntity p) {
        CultivationState.Data d = CultivationState.get(p);
        if (!d.awakened || tribulation.containsKey(p.getUuid())) return;
        if (d.realm == Realm.MAX && d.stage == 3) {
            say(p, "The Heavenly Dao is not the end. It is only the beginning.", Formatting.GOLD);
            return;
        }
        if (d.qi < Realm.requiredQi(d.realm, d.stage)) {
            say(p, "Qi belum cukup untuk breakthrough.", Formatting.RED);
            return;
        }
        boolean newRealm = d.stage == 3;
        // Mulai Foundation Establishment, naik realm butuh pil
        if (newRealm && d.realm >= 2 && !consumePill(p)) {
            say(p, "Butuh 1 Pil Breakthrough di inventory.", Formatting.RED);
            return;
        }
        meditating.remove(p.getUuid());
        if (newRealm && d.realm >= 3) {
            tribulation.put(p.getUuid(), 3 + d.realm);
            say(p, "Heavenly Tribulation datang! Bertahanlah!", Formatting.DARK_PURPLE);
        } else {
            advance(p);
        }
    }

    private static boolean consumePill(ServerPlayerEntity p) {
        if (p.isCreative()) return true;
        for (int i = 0; i < p.getInventory().size(); i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (s.isOf(ModContent.BREAKTHROUGH_PILL)) {
                s.decrement(1);
                return true;
            }
        }
        return false;
    }

    private static void advance(ServerPlayerEntity p) {
        CultivationState.Data d = CultivationState.get(p);
        if (d.stage < 3) d.stage++;
        else { d.realm++; d.stage = 0; }
        d.qi = 0;
        CultivationState.of(p).markDirty();
        applyStats(p);
        p.setHealth(p.getMaxHealth());
        say(p, "Breakthrough! " + Realm.NAMES[d.realm] + " - " + Realm.STAGES[d.stage] + " Stage",
                Formatting.GOLD);
        sync(p);
    }

    public static void onDeath(ServerPlayerEntity p) {
        meditating.remove(p.getUuid());
        if (tribulation.remove(p.getUuid()) != null) {
            CultivationState.get(p).qi /= 2;
            CultivationState.of(p).markDirty();
            say(p, "Tribulation gagal. Setengah Qi-mu hilang.", Formatting.DARK_RED);
        }
    }

    public static void onDisconnect(ServerPlayerEntity p) {
        meditating.remove(p.getUuid());
        tribulation.remove(p.getUuid()); // harus mengulang; pil tidak kembali
    }

    public static void applyStats(ServerPlayerEntity p) {
        CultivationState.Data d = CultivationState.get(p);
        int level = d.realm * 4 + d.stage; // 0..43
        set(p, EntityAttributes.GENERIC_MAX_HEALTH, HEALTH_ID, level,
                EntityAttributeModifier.Operation.ADDITION);
        set(p, EntityAttributes.GENERIC_ATTACK_DAMAGE, DAMAGE_ID, level * 0.35,
                EntityAttributeModifier.Operation.ADDITION);
        set(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, SPEED_ID, d.realm * 0.04,
                EntityAttributeModifier.Operation.MULTIPLY_BASE);
    }

    private static void set(ServerPlayerEntity p, EntityAttribute attr, UUID id, double value,
                            EntityAttributeModifier.Operation op) {
        EntityAttributeInstance inst = p.getAttributeInstance(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (value > 0) inst.addPersistentModifier(new EntityAttributeModifier(id, "heavenlypath", value, op));
    }

    public static void sync(ServerPlayerEntity p) {
        CultivationState.Data d = CultivationState.get(p);
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(d.awakened);
        buf.writeInt(d.realm);
        buf.writeInt(d.stage);
        buf.writeInt(d.qi);
        ServerPlayNetworking.send(p, HeavenlyPath.SYNC, buf);
    }
    private Cultivation() {}
}
