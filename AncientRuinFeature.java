package com.heavenlypath;

import net.minecraft.block.Blocks;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

public class AncientRuinFeature extends Feature<DefaultFeatureConfig> {
    public AncientRuinFeature() {
        super(DefaultFeatureConfig.CODEC);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> ctx) {
        StructureWorldAccess w = ctx.getWorld();
        BlockPos o = ctx.getOrigin();
        Random r = ctx.getRandom();
        if (!w.getBlockState(o.down()).getFluidState().isEmpty()) return false;

        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                setBlockState(w, o.add(x, -1, z), (r.nextBoolean() ? Blocks.MOSSY_STONE_BRICKS
                        : Blocks.CRACKED_STONE_BRICKS).getDefaultState());
                setBlockState(w, o.add(x, -2, z), Blocks.COBBLESTONE.getDefaultState());
                for (int y = 0; y <= 5; y++) setBlockState(w, o.add(x, y, z), Blocks.AIR.getDefaultState());
            }
        }
        for (int x = -4; x <= 4; x += 8) {
            for (int z = -4; z <= 4; z += 8) {
                int height = 2 + r.nextInt(4);
                for (int y = 0; y < height; y++) {
                    setBlockState(w, o.add(x, y, z), Blocks.CHISELED_STONE_BRICKS.getDefaultState());
                }
                setBlockState(w, o.add(x, height, z), Blocks.SOUL_LANTERN.getDefaultState());
            }
        }
        setBlockState(w, o.add(2, 0, 0), ModContent.SPIRIT_ORE.getDefaultState());
        setBlockState(w, o.add(-2, 0, 0), ModContent.SPIRIT_ORE.getDefaultState());
        setBlockState(w, o, Blocks.CHEST.getDefaultState());
        LootableContainerBlockEntity.setLootTable(w, r, o, HeavenlyPath.id("chests/ancient_ruin"));

        BlockPos guard = o.add(0, 0, 3);
        setBlockState(w, guard, Blocks.SPAWNER.getDefaultState());
        if (w.getBlockEntity(guard) instanceof MobSpawnerBlockEntity spawner) {
            spawner.setEntityType(EntityType.SKELETON, r);
        }
        return true;
    }
}
