package com.heavenlypath;

import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class ImmortalRealm {
    public static final RegistryKey<World> KEY = RegistryKey.of(RegistryKeys.WORLD, HeavenlyPath.id("immortal"));

    /** Pergi ke Dimensi Immortal, atau pulang ke spawn overworld. */
    public static boolean travel(ServerPlayerEntity p) {
        boolean leaving = p.getServerWorld().getRegistryKey() == KEY;
        if (!leaving && CultivationState.get(p).realm < Realm.MAX) {
            p.sendMessage(Text.literal("Hanya kultivator Immortal Realm yang bisa naik."), true);
            return false;
        }
        ServerWorld target = leaving ? p.getServer().getOverworld() : p.getServer().getWorld(KEY);
        if (target == null) {
            p.sendMessage(Text.literal("Dimensi Immortal tidak termuat."), true);
            return false;
        }
        BlockPos base = leaving ? target.getSpawnPos() : new BlockPos(0, 128, 0);
        target.getChunk(base); // pastikan chunk sudah dibuat
        BlockPos top = target.getTopPosition(Heightmap.Type.MOTION_BLOCKING, base);
        if (top.getY() <= target.getBottomY() + 1) {
            // tidak ada pulau di sini: buat pijakan
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    target.setBlockState(base.add(x, -1, z), Blocks.QUARTZ_BLOCK.getDefaultState());
                }
            }
            top = base;
        }
        p.teleport(target, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, p.getYaw(), p.getPitch());
        Cultivation.sync(p);
        return true;
    }
    private ImmortalRealm() {}
}
