package com.heavenlypath;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import org.joml.Vector3f;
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

    private static final UUID ARMOR_ID = UUID.fromString("6a1f0c10-1111-4c1a-9a51-000000000004");
    private static final UUID TOUGH_ID = UUID.fromString("6a1f0c10-1111-4c1a-9a51-000000000005");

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
        if (w.getRegistryKey() == ImmortalRealm.KEY) return 25;
        if (w.getRegistryKey() == World.END) return 12;
        if (w.getRegistryKey() == World.NETHER) return 8;
        var biome = w.getBiome(p.getBlockPos());
        if (biome.isIn(BiomeTags.IS_MOUNTAIN)) return 5;
        if (biome.isIn(BiomeTags.IS_FOREST)) return 3;
        return 2;
    }

    /** Pusaran Qi berbentuk topan di sekitar pemain yang bermeditasi. */
    public static void vortex(MinecraftServer server) {
        int t = server.getTicks();
        for (UUID id : meditating.keySet()) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p == null || !p.isAlive()) continue;
            ServerWorld w = p.getServerWorld();
            int realm = CultivationState.get(p).realm;
            Vector3f color = realm >= 9 ? new Vector3f(1f, 0.82f, 0.25f)
                    : realm >= 6 ? new Vector3f(0.7f, 0.35f, 1f)
                    : realm >= 3 ? new Vector3f(0.25f, 0.55f, 1f)
                    : new Vector3f(0.4f, 1f, 0.9f);
            DustParticleEffect dust = new DustParticleEffect(color, 0.8f);
            // 3 lengan spiral, makin lebar ke atas, naik sambil berputar
            for (int arm = 0; arm < 3; arm++) {
                for (int i = 0; i < 8; i++) {
                    double h = ((i + (t % 4) / 4.0) / 8.0) * 2.8;
                    double radius = 0.5 + h * 0.55;
                    double angle = t * 0.45 + h * 2.4 + arm * Math.PI * 2 / 3;
                    Effects.dot(w, dust, p.getPos().add(Math.cos(angle) * radius, h, Math.sin(angle) * radius));
                }
            }
            // Qi dari sekeliling tersedot ke dalam tubuh
            if (t % 2 == 0) {
                double a = p.getRandom().nextDouble() * Math.PI * 2;
                double x = Math.cos(a) * 3, z = Math.sin(a) * 3;
                // count 0: offset dipakai sebagai arah gerak
                w.spawnParticles(ParticleTypes.END_ROD, p.getX() + x, p.getY() + 0.5, p.getZ() + z,
                        0, -x, 0.3, -z, 0.07);
            }
            if (t % 30 == 0) {
                w.playSound(null, p.getBlockPos(), SoundEvents.BLOCK_BEACON_AMBIENT,
                        SoundCategory.PLAYERS, 0.6f, 1.6f);
            }
        }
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
                    addQi(p, (int) (density(p) * (1 + d.realm) * (d.sect == 0 ? 1 : 1.1 + 0.1 * Sects.rank(d.rep))));
                }
            }
            Integer left = tribulation.get(id);
            if (left != null) strike(p, left);
            applyResistance(p);
            // regenerasi 1% HP per detik saat kenyang
            if (CultivationState.get(p).realm > 0 && p.getHungerManager().getFoodLevel() >= 18) {
                p.heal(p.getMaxHealth() * 0.01f);
            }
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
        p.damage(w.getDamageSources().magic(), p.getMaxHealth() * 0.12f);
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
        if (d.qi < Realm.requiredQi(d.realm, d.stage)) {
            say(p, "Qi belum cukup untuk breakthrough.", Formatting.RED);
            return;
        }
        if (d.realm == Realm.MAX && d.stage == 3) {
            d.dao++;
            d.qi = 0;
            CultivationState.of(p).markDirty();
            applyStats(p);
            p.setHealth(p.getMaxHealth());
            Effects.breakthrough(p, true);
            say(p, "Dao Comprehension " + d.dao + "! Max HP +100", Formatting.GOLD);
            sync(p);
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
        Effects.breakthrough(p, d.stage == 0);
        say(p, String.format("Kekuatanmu sekarang x%.1f", power(d.realm, d.stage)), Formatting.AQUA);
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

    /** Pengali kekuatan: tiap realm x1.5, tiap stage x1.1. */
    public static double power(int realm, int stage) {
        return Math.pow(1.5, realm) * Math.pow(1.1, stage);
    }

    public static void applyStats(ServerPlayerEntity p) {
        CultivationState.Data d = CultivationState.get(p);
        int level = d.realm * 4 + d.stage; // 0..43
        double power = power(d.realm, d.stage);
        var add = EntityAttributeModifier.Operation.ADDITION;
        set(p, EntityAttributes.GENERIC_MAX_HEALTH, HEALTH_ID,
                level * 4 + Math.round(20 * (power - 1)) + 100.0 * d.dao, add);
        set(p, EntityAttributes.GENERIC_ATTACK_DAMAGE, DAMAGE_ID, level + 3 * (power - 1), add);
        set(p, EntityAttributes.GENERIC_ARMOR, ARMOR_ID, Math.min(20, level * 0.6), add);
        set(p, EntityAttributes.GENERIC_ARMOR_TOUGHNESS, TOUGH_ID, Math.min(12, level * 0.3), add);
        set(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, SPEED_ID, d.realm * 0.06,
                EntityAttributeModifier.Operation.MULTIPLY_BASE);
        p.removeStatusEffect(StatusEffects.RESISTANCE);
        applyResistance(p);
    }

    private static void applyResistance(ServerPlayerEntity p) {
        int realm = CultivationState.get(p).realm;
        if (realm < 3 || p.hasStatusEffect(StatusEffects.RESISTANCE)) return;
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, StatusEffectInstance.INFINITE,
                Math.min(2, realm / 3 - 1), true, false, true));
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
        buf.writeInt(d.sect);
        buf.writeInt(d.rep);
        buf.writeInt(d.mission);
        buf.writeInt(d.progress);
        ServerPlayNetworking.send(p, HeavenlyPath.SYNC, buf);
    }
    private Cultivation() {}
}
